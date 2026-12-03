package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.agent.AgentMessage
import com.example.agent.AiProviderConfig
import com.example.agent.AiProviderEngine
import com.example.agent.ProviderAllowPermissions
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.DeviceBindingEntity
import com.example.data.LicenseCrypto
import com.example.data.LicenseEntity
import com.example.data.ProjectEntity
import com.example.data.SnapshotEntity
import com.example.data.UserAssetEntity
import com.example.engine.AnimConfig
import com.example.engine.AudioClip
import com.example.engine.BuiltInAssets
import com.example.engine.ParseResult
import com.example.engine.Project
import com.example.engine.SceneJsonParser
import com.example.engine.SceneLayer
import com.example.engine.SoundSynthesizer
import com.example.export.ExportSettings
import com.example.export.ExportStatus
import com.example.export.Mp4VideoExporter
import com.example.i18n.BnStrings
import com.example.ui.theme.AppFontRegistry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class MainTab {
    PROJECTS, EDITOR, CODE, AGENT, ASSETS, SETTINGS
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = AppRepository(db.appDao())
    private val prefs = application.getSharedPreferences("automation_bangla_prefs", Context.MODE_PRIVATE)

    // Device UUID for license binding
    val deviceId: String = prefs.getString("device_uuid", null) ?: run {
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString("device_uuid", generated).apply()
        generated
    }

    // License Gate State
    private val _isLicensed = MutableStateFlow(false)
    val isLicensed: StateFlow<Boolean> = _isLicensed.asStateFlow()

    private val _activeLicenseId = MutableStateFlow<String?>(prefs.getString("active_license_id", null))
    val activeLicenseId: StateFlow<String?> = _activeLicenseId.asStateFlow()

    private val _licenseGateError = MutableStateFlow<String?>(null)
    val licenseGateError: StateFlow<String?> = _licenseGateError.asStateFlow()

    private val _licenseChecking = MutableStateFlow(false)
    val licenseChecking: StateFlow<Boolean> = _licenseChecking.asStateFlow()

    // Admin Panel Route & Session
    private val _showAdminPanel = MutableStateFlow(false)
    val showAdminPanel: StateFlow<Boolean> = _showAdminPanel.asStateFlow()

    private val _isAdminLoggedIn = MutableStateFlow(false)
    val isAdminLoggedIn: StateFlow<Boolean> = _isAdminLoggedIn.asStateFlow()

    private val _adminLoginError = MutableStateFlow<String?>(null)
    val adminLoginError: StateFlow<String?> = _adminLoginError.asStateFlow()

    private val _newlyCreatedPlainKeys = MutableStateFlow<List<String>>(emptyList())
    val newlyCreatedPlainKeys: StateFlow<List<String>> = _newlyCreatedPlainKeys.asStateFlow()

    private val _gateContactLink = MutableStateFlow(
        prefs.getString("gate_contact_link", "https://t.me/automationbangla") ?: "https://t.me/automationbangla"
    )
    val gateContactLink: StateFlow<String> = _gateContactLink.asStateFlow()

    private val _announcementBanner = MutableStateFlow(
        prefs.getString("announcement_banner", "") ?: ""
    )
    val announcementBanner: StateFlow<String> = _announcementBanner.asStateFlow()

    // Onboarding Tour
    private val _showOnboarding = MutableStateFlow(!prefs.getBoolean("onboarding_completed", false))
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    // Navigation & Screens
    private val _currentTab = MutableStateFlow(MainTab.EDITOR)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _showExportScreen = MutableStateFlow(false)
    val showExportScreen: StateFlow<Boolean> = _showExportScreen.asStateFlow()

    private val _showNewProjectSizeDialog = MutableStateFlow(false)
    val showNewProjectSizeDialog: StateFlow<Boolean> = _showNewProjectSizeDialog.asStateFlow()

    private val _isFullScreenPreview = MutableStateFlow(false)
    val isFullScreenPreview: StateFlow<Boolean> = _isFullScreenPreview.asStateFlow()

    // Active Project & Two-Way Synced Code
    private val _currentProjectId = MutableStateFlow("proj-default-intro")
    val currentProjectId: StateFlow<String> = _currentProjectId.asStateFlow()

    private val initialDefaultProject = BuiltInAssets.defaultHookProject()
    private val initialSerialized = SceneJsonParser.serialize(initialDefaultProject)

    private val _project = MutableStateFlow(initialDefaultProject)
    val project: StateFlow<Project> = _project.asStateFlow()

    private val _codeText = MutableStateFlow(initialSerialized.first)
    val codeText: StateFlow<String> = _codeText.asStateFlow()

    private val _layerLineRanges = MutableStateFlow(initialSerialized.second)
    val layerLineRanges: StateFlow<Map<String, IntRange>> = _layerLineRanges.asStateFlow()

    private val _codeError = MutableStateFlow<ParseResult.Error?>(null)
    val codeError: StateFlow<ParseResult.Error?> = _codeError.asStateFlow()

    // Playback & Timeline State
    private val _isPlaying = MutableStateFlow(true)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTimeSec = MutableStateFlow(3.0f)
    val currentTimeSec: StateFlow<Float> = _currentTimeSec.asStateFlow()

    private val _timelineZoom = MutableStateFlow(1.0f)
    val timelineZoom: StateFlow<Float> = _timelineZoom.asStateFlow()

    // Selection & Tool Panels
    private val _selectedLayerId = MutableStateFlow<String?>("title-welcome")
    val selectedLayerId: StateFlow<String?> = _selectedLayerId.asStateFlow()

    private val _activeToolPanel = MutableStateFlow<String?>(null) // "color" | "font" | "size" | "anim" | "effect" | "text" | "shape" | "audio" | "ai" | "layer"
    val activeToolPanel: StateFlow<String?> = _activeToolPanel.asStateFlow()

    private val _safeZoneMode = MutableStateFlow<String?>(null) // null | "Reels" | "Shorts" | "TikTok" | "YouTube"
    val safeZoneMode: StateFlow<String?> = _safeZoneMode.asStateFlow()

    // Video Studio Controls (Reference Screenshot 1 & 2)
    private val _showCaptions = MutableStateFlow(false)
    val showCaptions: StateFlow<Boolean> = _showCaptions.asStateFlow()

    private val _voicePreviewEnabled = MutableStateFlow(false)
    val voicePreviewEnabled: StateFlow<Boolean> = _voicePreviewEnabled.asStateFlow()

    private val _voiceoverFileName = MutableStateFlow<String?>(null)
    val voiceoverFileName: StateFlow<String?> = _voiceoverFileName.asStateFlow()

    private val _bgMusicFileName = MutableStateFlow<String?>(null)
    val bgMusicFileName: StateFlow<String?> = _bgMusicFileName.asStateFlow()

    private val _selectedDurationSec = MutableStateFlow(30)
    val selectedDurationSec: StateFlow<Int> = _selectedDurationSec.asStateFlow()

    // Undo / Redo History (100+ steps shared across manual, code, and agent edits)
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    // Toast / Banner notification in Bengali
    private val _toastMessageBn = MutableStateFlow<String?>(null)
    val toastMessageBn: StateFlow<String?> = _toastMessageBn.asStateFlow()

    // Database Flows
    val savedProjects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLicenses: StateFlow<List<LicenseEntity>> = repository.allLicenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDeviceBindings: StateFlow<List<DeviceBindingEntity>> = repository.allDeviceBindings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUserAssets: StateFlow<List<UserAssetEntity>> = repository.allUserAssets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _snapshots = MutableStateFlow<List<SnapshotEntity>>(emptyList())
    val snapshots: StateFlow<List<SnapshotEntity>> = _snapshots.asStateFlow()

    // AI Providers & Agent State (Settings -> Developer Mode -> AI Providers)
    private val _developerModeEnabled = MutableStateFlow(prefs.getBoolean("developer_mode_enabled", true))
    val developerModeEnabled: StateFlow<Boolean> = _developerModeEnabled.asStateFlow()

    private val _providers = MutableStateFlow<List<AiProviderConfig>>(emptyList())
    val providers: StateFlow<List<AiProviderConfig>> = _providers.asStateFlow()

    private val _providerTestStatus = MutableStateFlow<String?>(null)
    val providerTestStatus: StateFlow<String?> = _providerTestStatus.asStateFlow()

    private val _agentMode = MutableStateFlow("code") // "plan" | "code"
    val agentMode: StateFlow<String> = _agentMode.asStateFlow()

    private val _autoApplyAgentCode = MutableStateFlow(true)
    val autoApplyAgentCode: StateFlow<Boolean> = _autoApplyAgentCode.asStateFlow()

    private val _agentGenerating = MutableStateFlow(false)
    val agentGenerating: StateFlow<Boolean> = _agentGenerating.asStateFlow()

    private val _agentProgressText = MutableStateFlow("")
    val agentProgressText: StateFlow<String> = _agentProgressText.asStateFlow()

    private val _agentMessages = MutableStateFlow<List<AgentMessage>>(
        listOf(
            AgentMessage(
                id = "welcome-msg",
                isUser = false,
                mode = "code",
                content = initialSerialized.first,
                isCodeValid = true,
                providerUsed = "অটোমেশন বাংলা এজেন্ট"
            )
        )
    )
    val agentMessages: StateFlow<List<AgentMessage>> = _agentMessages.asStateFlow()

    // Export State
    private val _exportSettings = MutableStateFlow(ExportSettings())
    val exportSettings: StateFlow<ExportSettings> = _exportSettings.asStateFlow()

    private val _exportStatus = MutableStateFlow<ExportStatus>(ExportStatus.Idle)
    val exportStatus: StateFlow<ExportStatus> = _exportStatus.asStateFlow()

    private var exportJob: Job? = null
    private var codeDebounceJob: Job? = null
    private var providersObserveJob: Job? = null

    init {
        AppFontRegistry.preloadAll(application)
        // Initialize internal server JWT secret silently on device without environment variables
        LicenseCrypto.getOrCreateInternalJwtSecret(application)
        viewModelScope.launch {
            repository.ensureStarterDataSeeded(initialSerialized.first)
            verifyStoredLicenseOnLaunch()
            observeUserProvidersInRoom()
            observeCurrentProjectSnapshots()
        }
    }

    private fun observeCurrentProjectSnapshots() {
        viewModelScope.launch {
            repository.getSnapshots(_currentProjectId.value).collect { list ->
                _snapshots.value = list
            }
        }
    }

    fun showToast(msgBn: String) {
        _toastMessageBn.value = msgBn
        viewModelScope.launch {
            delay(3200)
            if (_toastMessageBn.value == msgBn) {
                _toastMessageBn.value = null
            }
        }
    }

    fun dismissOnboarding() {
        prefs.edit().putBoolean("onboarding_completed", true).apply()
        _showOnboarding.value = false
    }

    fun openOnboarding() {
        _showOnboarding.value = true
    }

    // =========================================================================
    // 1. LICENSE GATE & DEVICE BINDING
    // =========================================================================

    private suspend fun verifyStoredLicenseOnLaunch() {
        val savedLicId = prefs.getString("active_license_id", null)
        if (savedLicId.isNullOrBlank()) {
            _isLicensed.value = false
            return
        }
        val lic = repository.getLicenseById(savedLicId)
        val now = System.currentTimeMillis()
        if (lic == null || lic.status == "revoked") {
            clearActiveLicense()
            _licenseGateError.value = BnStrings.ERR_REVOKED_KEY
            return
        }
        if (lic.expiresAt != null && now > lic.expiresAt) {
            repository.upsertLicense(lic.copy(status = "expired"))
            clearActiveLicense()
            _licenseGateError.value = BnStrings.ERR_EXPIRED_KEY
            return
        }
        // Update device lastSeen
        repository.upsertDeviceBinding(
            DeviceBindingEntity(
                licenseId = lic.id,
                deviceId = deviceId,
                deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                lastSeen = now
            )
        )
        prefs.edit().putLong("last_license_check_ms", now).apply()
        _isLicensed.value = true
    }

    fun activateLicenseKey(rawKey: String) {
        val cleanKey = rawKey.trim().uppercase()
        if (!LicenseCrypto.isValidKeyFormat(cleanKey)) {
            _licenseGateError.value = BnStrings.ERR_INVALID_KEY
            return
        }
        viewModelScope.launch {
            _licenseChecking.value = true
            _licenseGateError.value = null
            delay(250)

            val hash = LicenseCrypto.sha256(cleanKey)
            val lic = repository.getLicenseByHash(hash)
            val now = System.currentTimeMillis()

            if (lic == null) {
                _licenseChecking.value = false
                _licenseGateError.value = BnStrings.ERR_INVALID_KEY
                return@launch
            }
            if (lic.status == "revoked") {
                _licenseChecking.value = false
                _licenseGateError.value = BnStrings.ERR_REVOKED_KEY
                return@launch
            }
            if (lic.expiresAt != null && now > lic.expiresAt) {
                repository.upsertLicense(lic.copy(status = "expired"))
                _licenseChecking.value = false
                _licenseGateError.value = BnStrings.ERR_EXPIRED_KEY
                return@launch
            }

            val boundDevices = repository.getDevicesForLicense(lic.id)
            val alreadyBound = boundDevices.any { it.deviceId == deviceId }
            if (!alreadyBound && boundDevices.size >= lic.deviceLimit) {
                _licenseChecking.value = false
                _licenseGateError.value = BnStrings.ERR_DEVICE_LIMIT
                return@launch
            }

            repository.upsertDeviceBinding(
                DeviceBindingEntity(
                    licenseId = lic.id,
                    deviceId = deviceId,
                    deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                    lastSeen = now
                )
            )

            prefs.edit()
                .putString("active_license_id", lic.id)
                .putLong("last_license_check_ms", now)
                .apply()

            _activeLicenseId.value = lic.id
            _licenseChecking.value = false
            _isLicensed.value = true
            observeUserProvidersInRoom()
            showToast(BnStrings.LICENSE_SUCCESS)
        }
    }

    private fun clearActiveLicense() {
        prefs.edit().remove("active_license_id").apply()
        _activeLicenseId.value = null
        _isLicensed.value = false
    }

    // =========================================================================
    // 2. ADMIN PANEL
    // =========================================================================

    fun setShowAdminPanel(show: Boolean) {
        _showAdminPanel.value = show
    }

    fun adminLogin(username: String, password: String, totp: String) {
        val expectedUser = prefs.getString("admin_username", LicenseCrypto.DEFAULT_ADMIN_USER)
            ?.ifBlank { LicenseCrypto.DEFAULT_ADMIN_USER } ?: LicenseCrypto.DEFAULT_ADMIN_USER
        val expectedPass = prefs.getString("admin_password", LicenseCrypto.DEFAULT_ADMIN_PASS)
            ?.ifBlank { LicenseCrypto.DEFAULT_ADMIN_PASS } ?: LicenseCrypto.DEFAULT_ADMIN_PASS
        val inputHash = LicenseCrypto.sha256CaseSensitive("${username.trim()}:${password.trim()}")
        val expectedHash = LicenseCrypto.sha256CaseSensitive("$expectedUser:$expectedPass")

        if (inputHash == expectedHash) {
            _isAdminLoggedIn.value = true
            _adminLoginError.value = null
            showToast("অ্যাডমিন প্যানেলে স্বাগতম")
        } else {
            _adminLoginError.value = "ভুল ইউজারনেম বা পাসওয়ার্ড (ডিফল্ট: admin / ab2026)"
        }
    }

    fun adminLogout() {
        _isAdminLoggedIn.value = false
    }

    fun createLicense(
        customerLabel: String,
        durationDays: Int,
        deviceLimit: Int,
        dailyTokenCap: Int,
        note: String,
        bulkCount: Int = 1
    ) {
        viewModelScope.launch {
            val count = bulkCount.coerceIn(1, 50)
            val generatedPlainKeys = mutableListOf<String>()
            val now = System.currentTimeMillis()
            val expiresAt = if (durationDays > 0) now + durationDays * 86_400_000L else null

            for (i in 1..count) {
                val plainKey = LicenseCrypto.generateRandomKey()
                generatedPlainKeys.add(plainKey)
                val label = if (count > 1) "$customerLabel (#${BnStrings.toBnDigits(i)})" else customerLabel.ifBlank { "গ্রাহক" }
                val entity = LicenseEntity(
                    id = "lic-${UUID.randomUUID().toString().take(8)}",
                    keyPrefix = LicenseCrypto.maskKeyPrefix(plainKey),
                    keyHash = LicenseCrypto.sha256(plainKey),
                    customerLabel = label,
                    durationDays = durationDays,
                    deviceLimit = deviceLimit.coerceAtLeast(1),
                    dailyTokenCap = dailyTokenCap.coerceAtLeast(1000),
                    note = note,
                    status = "active",
                    createdAt = now,
                    expiresAt = expiresAt
                )
                repository.upsertLicense(entity)
            }
            _newlyCreatedPlainKeys.value = generatedPlainKeys
            showToast("${BnStrings.toBnDigits(count)}টি নতুন লাইসেন্স কী তৈরি হয়েছে")
        }
    }

    fun clearNewlyCreatedKeys() {
        _newlyCreatedPlainKeys.value = emptyList()
    }

    fun revokeLicense(license: LicenseEntity) {
        viewModelScope.launch {
            repository.upsertLicense(license.copy(status = "revoked"))
            if (_activeLicenseId.value == license.id) {
                clearActiveLicense()
            }
            showToast("লাইসেন্স বাতিল করা হয়েছে")
        }
    }

    fun extendLicense(license: LicenseEntity, extraDays: Int = 30) {
        viewModelScope.launch {
            val baseTime = maxOf(System.currentTimeMillis(), license.expiresAt ?: System.currentTimeMillis())
            val newExpiry = baseTime + extraDays * 86_400_000L
            repository.upsertLicense(
                license.copy(
                    status = "active",
                    durationDays = license.durationDays + extraDays,
                    expiresAt = newExpiry
                )
            )
            showToast("লাইসেন্সের মেয়াদ ${BnStrings.toBnDigits(extraDays)} দিন বাড়ানো হয়েছে")
        }
    }

    fun resetLicenseDevices(licenseId: String) {
        viewModelScope.launch {
            repository.clearDevicesForLicense(licenseId)
            showToast("ডিভাইস তালিকা রিসেট করা হয়েছে")
        }
    }

    fun deleteLicense(licenseId: String) {
        viewModelScope.launch {
            repository.clearDevicesForLicense(licenseId)
            repository.deleteLicenseById(licenseId)
            if (_activeLicenseId.value == licenseId) {
                clearActiveLicense()
            }
            showToast("লাইসেন্স মুছে ফেলা হয়েছে")
        }
    }

    fun updateAdminSettings(contactLink: String, announcement: String, managedApiKey: String) {
        prefs.edit()
            .putString("gate_contact_link", contactLink.trim())
            .putString("announcement_banner", announcement.trim())
            .apply()
        _gateContactLink.value = contactLink.trim()
        _announcementBanner.value = announcement.trim()

        if (managedApiKey.isNotBlank()) {
            val adminProv = _providers.value.firstOrNull { it.isManagedByAdmin }
                ?: AiProviderEngine.defaultProviders().first { it.isManagedByAdmin }
            val updatedKeys = (listOf(managedApiKey.trim()) + adminProv.activeApiKeys).distinct()
            updateProvider(adminProv.copy(apiKeys = updatedKeys, enabled = true, lastStatus = "সক্রিয়"))
        }
        showToast("অ্যাডমিন সেটিংস সংরক্ষিত হয়েছে")
    }

    // =========================================================================
    // 3. TWO-WAY SYNC: PREVIEW <-> CODE & LAYER MANIPULATION
    // =========================================================================

    fun setTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun togglePlayPause() {
        _isPlaying.value = !_isPlaying.value
    }

    fun seekTo(timeSec: Float) {
        _currentTimeSec.value = timeSec.coerceIn(0f, _project.value.totalDuration)
    }

    fun advancePlaybackFrame(deltaSec: Float) {
        if (!_isPlaying.value) return
        val total = _project.value.totalDuration.coerceAtLeast(0.5f)
        var next = _currentTimeSec.value + deltaSec
        if (next > total) next = 0f
        _currentTimeSec.value = next
    }

    fun setTimelineZoom(zoom: Float) {
        _timelineZoom.value = zoom.coerceIn(0.5f, 3.0f)
    }

    fun selectLayer(layerId: String?) {
        _selectedLayerId.value = layerId
        if (layerId == null) {
            _activeToolPanel.value = null
        }
    }

    fun openToolPanel(panel: String?) {
        _activeToolPanel.value = if (_activeToolPanel.value == panel) null else panel
    }

    fun toggleSafeZoneMode() {
        val modes = listOf(null, "Reels", "Shorts", "TikTok", "YouTube")
        val currentIdx = modes.indexOf(_safeZoneMode.value)
        val next = modes[(currentIdx + 1) % modes.size]
        _safeZoneMode.value = next
        showToast(if (next == null) "সেফ-জোন বন্ধ" else "সেফ-জোন: $next")
    }

    fun setFullScreenPreview(full: Boolean) {
        _isFullScreenPreview.value = full
    }

    fun getSelectedLayer(): SceneLayer? {
        val id = _selectedLayerId.value ?: return null
        return _project.value.scenes.flatMap { it.layers }.firstOrNull { it.id == id }
    }

    private fun pushUndoSnapshot(jsonToSave: String) {
        if (undoStack.lastOrNull() == jsonToSave) return
        undoStack.addLast(jsonToSave)
        if (undoStack.size > 110) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        updateUndoRedoFlags()
    }

    private fun updateUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val currentJson = _codeText.value
        val previousJson = undoStack.removeLast()
        redoStack.addLast(currentJson)
        updateUndoRedoFlags()
        applyValidatedJsonImmediate(previousJson, recordUndo = false)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val currentJson = _codeText.value
        val nextJson = redoStack.removeLast()
        undoStack.addLast(currentJson)
        updateUndoRedoFlags()
        applyValidatedJsonImmediate(nextJson, recordUndo = false)
    }

    /**
     * Manual edit in Preview / Timeline / Property Sheet -> immediately updates Project AND rewrites JSON code.
     */
    fun updateProjectFromManualEdit(newProject: Project, recordUndo: Boolean = true) {
        if (recordUndo) {
            pushUndoSnapshot(_codeText.value)
        }
        val (formattedJson, lineRanges) = SceneJsonParser.serialize(newProject)
        _project.value = newProject
        _codeText.value = formattedJson
        _layerLineRanges.value = lineRanges
        _codeError.value = null
        autoSaveCurrentProject(newProject, formattedJson)
    }

    fun updateSelectedLayer(transform: (SceneLayer) -> SceneLayer) {
        val targetId = _selectedLayerId.value ?: return
        updateLayerById(targetId, transform)
    }

    fun updateLayerById(layerId: String, transform: (SceneLayer) -> SceneLayer) {
        val current = _project.value
        val updatedScenes = current.scenes.map { scene ->
            scene.copy(
                layers = scene.layers.map { layer ->
                    if (layer.id == layerId && !layer.locked) transform(layer) else layer
                }
            )
        }
        updateProjectFromManualEdit(current.copy(scenes = updatedScenes))
    }

    fun updateSceneBackgroundColor(colorHex: String) {
        val current = _project.value
        val firstScene = current.scenes.firstOrNull() ?: return
        val updatedScene = firstScene.copy(
            background = com.example.engine.Fill.Gradient(
                kind = "linear",
                angle = 135f,
                stops = listOf(colorHex to 0f, "#071320" to 1f)
            )
        )
        updateProjectFromManualEdit(
            current.copy(
                meta = current.meta.copy(background = colorHex),
                scenes = listOf(updatedScene) + current.scenes.drop(1)
            )
        )
    }

    fun addTextLayer(text: String = "নতুন লেখা") {
        val current = _project.value
        val firstScene = current.scenes.firstOrNull() ?: return
        val newId = "text-${System.currentTimeMillis() % 10000}"
        val newLayer = SceneLayer(
            id = newId,
            name = text.take(14),
            type = "text",
            text = text,
            font = "Hind Siliguri",
            size = 92f,
            weight = 700,
            color = "#FFFFFF",
            x = current.meta.width / 2f,
            y = current.meta.height / 2f,
            start = 0f,
            end = firstScene.duration,
            anim = listOf(AnimConfig("popIn", 0f, 0.55f, "easeOutBack"))
        )
        val updatedScene = firstScene.copy(layers = firstScene.layers + newLayer)
        updateProjectFromManualEdit(current.copy(scenes = listOf(updatedScene) + current.scenes.drop(1)))
        _selectedLayerId.value = newId
    }

    fun addShapeLayer(shapeName: String = "roundedCard") {
        val current = _project.value
        val firstScene = current.scenes.firstOrNull() ?: return
        val newId = "shape-${System.currentTimeMillis() % 10000}"
        val newLayer = SceneLayer(
            id = newId,
            name = "শেপ ($shapeName)",
            type = "shape",
            shape = shapeName,
            width = 280f,
            height = 280f,
            radius = 48f,
            fill = "#25F4EE",
            x = current.meta.width / 2f,
            y = current.meta.height / 2f,
            start = 0f,
            end = firstScene.duration,
            anim = listOf(AnimConfig("scaleIn", 0f, 0.5f, "easeOutBack"))
        )
        val updatedScene = firstScene.copy(layers = firstScene.layers + newLayer)
        updateProjectFromManualEdit(current.copy(scenes = listOf(updatedScene) + current.scenes.drop(1)))
        _selectedLayerId.value = newId
    }

    fun addIconLayer(iconName: String, labelBn: String) {
        val current = _project.value
        val firstScene = current.scenes.firstOrNull() ?: return
        val newId = "icon-${System.currentTimeMillis() % 10000}"
        val newLayer = SceneLayer(
            id = newId,
            name = labelBn,
            type = "icon",
            iconName = iconName,
            width = 210f,
            height = 210f,
            radius = 56f,
            fill = "#25F4EE",
            iconColor = "#000000",
            x = current.meta.width / 2f,
            y = current.meta.height * 0.35f,
            start = 0f,
            end = firstScene.duration,
            anim = listOf(AnimConfig("popIn", 0f, 0.5f, "easeOutBack"))
        )
        val updatedScene = firstScene.copy(layers = firstScene.layers + newLayer)
        updateProjectFromManualEdit(current.copy(scenes = listOf(updatedScene) + current.scenes.drop(1)))
        _selectedLayerId.value = newId
    }

    fun addAudioClip(src: String, labelBn: String) {
        val current = _project.value
        val shortName = src.substringAfter(":")
        val newClip = AudioClip(
            id = "sfx-${System.currentTimeMillis() % 10000}",
            src = src,
            name = shortName,
            start = _currentTimeSec.value.coerceIn(0f, (current.totalDuration - 1f).coerceAtLeast(0f)),
            duration = if (src.startsWith("music:")) 6.0f else 1.8f,
            volume = 0.8f
        )
        SoundSynthesizer.playPreviewSfx(viewModelScope, src, 0.9f, 0.75f)
        updateProjectFromManualEdit(current.copy(audio = current.audio + newClip))
        showToast("অডিও যুক্ত হয়েছে: $labelBn")
    }

    fun duplicateSelectedLayer() {
        val target = getSelectedLayer() ?: return
        val current = _project.value
        val newId = "${target.id}-copy"
        val copyLayer = target.copy(
            id = newId,
            name = "${target.name} (কপি)",
            x = (target.x + 48f).coerceAtMost(current.meta.width - 60f),
            y = (target.y + 48f).coerceAtMost(current.meta.height - 60f)
        )
        val updatedScenes = current.scenes.map { scene ->
            if (scene.layers.any { it.id == target.id }) {
                scene.copy(layers = scene.layers + copyLayer)
            } else scene
        }
        updateProjectFromManualEdit(current.copy(scenes = updatedScenes))
        _selectedLayerId.value = newId
        showToast("লেয়ার কপি করা হয়েছে")
    }

    fun deleteSelectedLayer() {
        val targetId = _selectedLayerId.value ?: return
        val current = _project.value
        val updatedScenes = current.scenes.map { scene ->
            scene.copy(layers = scene.layers.filterNot { it.id == targetId })
        }
        _selectedLayerId.value = null
        _activeToolPanel.value = null
        updateProjectFromManualEdit(current.copy(scenes = updatedScenes))
        showToast("লেয়ার মুছে ফেলা হয়েছে")
    }

    fun reorderSelectedLayer(moveUp: Boolean) {
        val targetId = _selectedLayerId.value ?: return
        val current = _project.value
        val updatedScenes = current.scenes.map { scene ->
            val idx = scene.layers.indexOfFirst { it.id == targetId }
            if (idx == -1) return@map scene
            val targetIdx = if (moveUp) (idx + 1).coerceAtMost(scene.layers.lastIndex) else (idx - 1).coerceAtLeast(0)
            if (idx == targetIdx) return@map scene
            val mutable = scene.layers.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(targetIdx, item)
            scene.copy(layers = mutable)
        }
        updateProjectFromManualEdit(current.copy(scenes = updatedScenes))
    }

    /**
     * Code Editor -> Preview sync (debounced 250ms per Section 9).
     */
    fun onCodeEditorTextChanged(newText: String, cursorLineOneBased: Int? = null) {
        _codeText.value = newText
        if (cursorLineOneBased != null) {
            val matchedLayerId = SceneJsonParser.findLayerIdAtLine(_layerLineRanges.value, cursorLineOneBased)
            if (matchedLayerId != null && _project.value.scenes.any { s -> s.layers.any { it.id == matchedLayerId } }) {
                _selectedLayerId.value = matchedLayerId
            }
        }
        codeDebounceJob?.cancel()
        codeDebounceJob = viewModelScope.launch {
            delay(250)
            applyValidatedJsonImmediate(newText, recordUndo = true)
        }
    }

    fun applyValidatedJsonImmediate(rawJson: String, recordUndo: Boolean = true) {
        when (val result = SceneJsonParser.parseAndValidate(rawJson)) {
            is ParseResult.Success -> {
                if (recordUndo) {
                    pushUndoSnapshot(SceneJsonParser.serialize(_project.value).first)
                }
                _project.value = result.project
                _layerLineRanges.value = result.lineMap
                _codeError.value = null
                autoSaveCurrentProject(result.project, rawJson)
            }
            is ParseResult.Error -> {
                // Keep last valid project playing and display Bengali error with line number
                _codeError.value = result
            }
        }
    }

    fun renameCurrentProject(newTitle: String) {
        val clean = newTitle.trim().ifBlank { "আমার ইন্ট্রো" }
        val current = _project.value
        updateProjectFromManualEdit(current.copy(meta = current.meta.copy(title = clean)))
    }

    /**
     * Auto-resize (Section 6a #5): switching the ratio reflows all layer positions proportionally.
     */
    fun switchAspectRatio(ratioLabel: String) {
        val current = _project.value
        val (newW, newH) = BuiltInAssets.resolveDimensionsForRatio(ratioLabel)
        val scaleX = newW.toFloat() / current.meta.width.toFloat().coerceAtLeast(1f)
        val scaleY = newH.toFloat() / current.meta.height.toFloat().coerceAtLeast(1f)

        val reflowedScenes = current.scenes.map { scene ->
            scene.copy(
                layers = scene.layers.map { l ->
                    l.copy(
                        x = l.x * scaleX,
                        y = l.y * scaleY
                    )
                }
            )
        }
        updateProjectFromManualEdit(
            current.copy(
                meta = current.meta.copy(width = newW, height = newH),
                scenes = reflowedScenes
            )
        )
        _exportSettings.value = _exportSettings.value.copy(ratioLabel = ratioLabel)
        showToast("লেআউট $ratioLabel অনুপাতে সাজানো হয়েছে")
    }

    fun setShowCaptions(show: Boolean) {
        _showCaptions.value = show
        showToast(if (show) "ক্যাপশন চালু করা হয়েছে" else "ক্যাপশন বন্ধ করা হয়েছে")
    }

    fun setVoicePreviewEnabled(enabled: Boolean) {
        _voicePreviewEnabled.value = enabled
        if (enabled) {
            SoundSynthesizer.playPreviewSfx(viewModelScope, "sfx:chime", 0.9f, 0.8f)
            showToast("ভয়েস প্রিভিউ (শুধু শোনার জন্য) চালু হয়েছে")
        } else {
            showToast("ভয়েস প্রিভিউ বন্ধ করা হয়েছে")
        }
    }

    fun setVoiceoverFile(fileName: String, uriOrSrc: String = "sfx:pop") {
        val cleanName = fileName.trim().ifBlank { "voiceover.mp3" }
        _voiceoverFileName.value = cleanName
        val current = _project.value
        val existingFiltered = current.audio.filterNot { it.id == "voiceover-track" }
        val clip = AudioClip(
            id = "voiceover-track",
            src = if (uriOrSrc.startsWith("sfx:") || uriOrSrc.startsWith("music:")) uriOrSrc else "sfx:pop",
            name = "ভয়েসওভার: $cleanName",
            start = 0f,
            duration = current.totalDuration.coerceAtLeast(3f),
            volume = 1.0f
        )
        SoundSynthesizer.playPreviewSfx(viewModelScope, "sfx:pop", 0.8f, 0.8f)
        updateProjectFromManualEdit(current.copy(audio = existingFiltered + clip))
        showToast("ভয়েসওভার ফাইল যুক্ত হয়েছে: $cleanName")
    }

    fun setBgMusicFile(fileName: String, uriOrSrc: String = "music:calmPad") {
        val cleanName = fileName.trim().ifBlank { "background_music.mp3" }
        _bgMusicFileName.value = cleanName
        val current = _project.value
        val existingFiltered = current.audio.filterNot { it.id == "bgm-track" }
        val clip = AudioClip(
            id = "bgm-track",
            src = if (uriOrSrc.startsWith("sfx:") || uriOrSrc.startsWith("music:")) uriOrSrc else "music:calmPad",
            name = "মিউজিক: $cleanName",
            start = 0f,
            duration = current.totalDuration.coerceAtLeast(5f),
            volume = 0.65f
        )
        SoundSynthesizer.playPreviewSfx(viewModelScope, "music:calmPad", 1.2f, 0.7f)
        updateProjectFromManualEdit(current.copy(audio = existingFiltered + clip))
        showToast("ব্যাকগ্রাউন্ড মিউজিক যুক্ত হয়েছে: $cleanName")
    }

    fun setProjectDurationSeconds(seconds: Int) {
        val targetDur = seconds.coerceIn(5, 180).toFloat()
        _selectedDurationSec.value = seconds.coerceIn(5, 180)
        val current = _project.value
        val firstScene = current.scenes.firstOrNull() ?: return
        val oldDur = firstScene.duration.coerceAtLeast(1f)
        val ratio = targetDur / oldDur
        val scaledScene = firstScene.copy(
            duration = targetDur,
            layers = firstScene.layers.map { layer ->
                layer.copy(
                    start = (layer.start * ratio).coerceAtMost(targetDur - 0.5f),
                    end = (layer.end * ratio).coerceIn(0.5f, targetDur)
                )
            }
        )
        updateProjectFromManualEdit(current.copy(scenes = listOf(scaledScene) + current.scenes.drop(1)))
    }

    fun generateVideoScriptWithAi(topicPrompt: String, durationSec: Int, ratioCode: String) {
        val cleanTopic = topicPrompt.trim().ifBlank { "সবরের গুরুত্ব ও সুন্দর জীবনের শিক্ষা" }
        setProjectDurationSeconds(durationSec)
        switchAspectRatio(ratioCode)
        val fullPrompt = "$cleanTopic (দৈর্ঘ্য: ${BnStrings.toBnDigits(durationSec)} সেকেন্ড, আকার: $ratioCode)"
        sendAgentPrompt(prompt = fullPrompt, overrideMode = "code", feature = "agent")
    }

    // =========================================================================
    // 4. PROJECTS, TEMPLATES, SNAPSHOTS & BACKUP
    // =========================================================================

    private fun autoSaveCurrentProject(proj: Project, json: String) {
        viewModelScope.launch {
            repository.upsertProject(
                ProjectEntity(
                    id = _currentProjectId.value,
                    title = proj.meta.title,
                    jsonContent = json,
                    width = proj.meta.width,
                    height = proj.meta.height,
                    duration = proj.totalDuration,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun requestCreateNewProject() {
        _showNewProjectSizeDialog.value = true
    }

    fun dismissNewProjectSizeDialog() {
        _showNewProjectSizeDialog.value = false
    }

    /**
     * Creates a brand-new, 100% clean blank project (NO demo layers or demo audio)
     * with the user's selected video size/aspect ratio.
     */
    fun createNewProject(
        ratioLabel: String = "৯:১৬",
        customTitle: String = "",
        durationSec: Int = 30
    ) {
        val newId = "proj-${System.currentTimeMillis()}"
        val (width, height) = BuiltInAssets.resolveDimensionsForRatio(ratioLabel)
        val defaultTitle = "নতুন প্রজেক্ট ${BnStrings.toBnDigits(savedProjects.value.size + 1)}"
        val finalTitle = customTitle.trim().ifBlank { defaultTitle }
        val cleanDuration = durationSec.coerceIn(5, 180)

        val proj = BuiltInAssets.blankProject(
            title = finalTitle,
            width = width,
            height = height,
            durationSec = cleanDuration.toFloat()
        )

        _showNewProjectSizeDialog.value = false
        _currentProjectId.value = newId
        _selectedLayerId.value = null
        _activeToolPanel.value = null
        _isPlaying.value = false
        _currentTimeSec.value = 0f
        _voiceoverFileName.value = null
        _bgMusicFileName.value = null
        _selectedDurationSec.value = cleanDuration
        _exportSettings.value = _exportSettings.value.copy(ratioLabel = ratioLabel)
        undoStack.clear()
        redoStack.clear()
        updateUndoRedoFlags()

        observeCurrentProjectSnapshots()
        updateProjectFromManualEdit(proj, recordUndo = false)
        _currentTab.value = MainTab.EDITOR
        showToast("নতুন প্রজেক্ট ($ratioLabel • ${BnStrings.toBnDigits(width)}×${BnStrings.toBnDigits(height)}) তৈরি হয়েছে")
    }

    fun openSavedProject(entity: ProjectEntity) {
        _currentProjectId.value = entity.id
        observeCurrentProjectSnapshots()
        applyValidatedJsonImmediate(entity.jsonContent, recordUndo = false)
        _codeText.value = entity.jsonContent
        _currentTab.value = MainTab.EDITOR
    }

    fun loadTemplate(templateProject: Project) {
        val newId = "proj-${System.currentTimeMillis()}"
        _currentProjectId.value = newId
        observeCurrentProjectSnapshots()
        updateProjectFromManualEdit(templateProject, recordUndo = false)
        _currentTab.value = MainTab.EDITOR
        showToast("টেমপ্লেট লোড হয়েছে: ${templateProject.meta.title}")
    }

    fun duplicateSavedProject(entity: ProjectEntity) {
        viewModelScope.launch {
            val copyId = "proj-${System.currentTimeMillis()}"
            repository.upsertProject(
                entity.copy(
                    id = copyId,
                    title = "${entity.title} (কপি)",
                    updatedAt = System.currentTimeMillis()
                )
            )
            showToast("প্রজেক্ট ডুপ্লিকেট করা হয়েছে")
        }
    }

    fun deleteSavedProject(id: String) {
        viewModelScope.launch {
            repository.deleteProjectById(id)
            showToast("প্রজেক্ট মুছে ফেলা হয়েছে")
        }
    }

    fun createSnapshot(nameBn: String) {
        viewModelScope.launch {
            val label = nameBn.trim().ifBlank { "স্নাপশট ${BnStrings.toBnDigits(_snapshots.value.size + 1)}" }
            repository.insertSnapshot(
                SnapshotEntity(
                    projectId = _currentProjectId.value,
                    nameBn = label,
                    jsonContent = _codeText.value
                )
            )
            showToast("স্নাপশট সংরক্ষিত হয়েছে: $label")
        }
    }

    fun restoreSnapshot(snapshot: SnapshotEntity) {
        _codeText.value = snapshot.jsonContent
        applyValidatedJsonImmediate(snapshot.jsonContent, recordUndo = true)
        showToast("স্নাপশট পুনরুদ্ধার করা হয়েছে: ${snapshot.nameBn}")
    }

    suspend fun exportAllProjectsBackupJson(): String {
        val all = repository.getAllProjectsOnce()
        val arr = JSONArray()
        for (p in all) {
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("title", p.title)
            obj.put("jsonContent", p.jsonContent)
            obj.put("width", p.width)
            obj.put("height", p.height)
            obj.put("duration", p.duration.toDouble())
            arr.put(obj)
        }
        return JSONObject().put("automationBanglaBackup", 1).put("projects", arr).toString(2)
    }

    fun importBackupOrSingleJson(rawContent: String) {
        viewModelScope.launch {
            try {
                val root = JSONObject(SceneJsonParser.cleanJson5(rawContent))
                if (root.has("automationBanglaBackup")) {
                    val arr = root.optJSONArray("projects") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        repository.upsertProject(
                            ProjectEntity(
                                id = item.optString("id", "proj-${System.currentTimeMillis()}-$i"),
                                title = item.optString("title", "ইমপোর্ট করা প্রজেক্ট"),
                                jsonContent = item.optString("jsonContent", ""),
                                width = item.optInt("width", 1080),
                                height = item.optInt("height", 1920),
                                duration = item.optDouble("duration", 10.0).toFloat()
                            )
                        )
                    }
                    showToast("${BnStrings.toBnDigits(arr.length())}টি প্রজেক্ট ব্যাকআপ থেকে ইমপোর্ট হয়েছে")
                } else {
                    _codeText.value = rawContent
                    applyValidatedJsonImmediate(rawContent, recordUndo = true)
                    showToast("JSON প্রজেক্ট সফলভাবে লোড হয়েছে")
                }
            } catch (_: Exception) {
                showToast("ইমপোর্ট ব্যর্থ হয়েছে: বৈধ JSON ফাইল দিন")
            }
        }
    }

    // =========================================================================
    // 5. AI PROVIDERS (Settings -> Developer Mode -> AI Providers) & AGENT CHAT
    // =========================================================================

    fun currentOwnerUserId(): String {
        return _activeLicenseId.value ?: "default_local_user"
    }

    fun setDeveloperModeEnabled(enabled: Boolean) {
        _developerModeEnabled.value = enabled
        prefs.edit().putBoolean("developer_mode_enabled", enabled).apply()
        showToast(if (enabled) "ডেভেলপার মোড চালু করা হয়েছে" else "ডেভেলপার মোড বন্ধ করা হয়েছে")
    }

    private fun observeUserProvidersInRoom() {
        providersObserveJob?.cancel()
        val ownerId = currentOwnerUserId()
        providersObserveJob = viewModelScope.launch {
            val existing = repository.getAiProvidersForUserOnce(ownerId)
            if (existing.isEmpty()) {
                val defaults = AiProviderEngine.defaultProviders()
                defaults.forEachIndexed { idx, config ->
                    repository.upsertAiProvider(
                        AiProviderEngine.toEntity(
                            context = getApplication(),
                            config = config.copy(priorityOrder = idx),
                            ownerUserId = ownerId
                        )
                    )
                }
            }
            repository.getAiProvidersForUser(ownerId).collect { entities ->
                val configs = entities.map { entity ->
                    AiProviderEngine.fromEntity(getApplication(), entity)
                }
                _providers.value = if (configs.isEmpty()) AiProviderEngine.defaultProviders() else configs
            }
        }
    }

    fun updateProvider(updated: AiProviderConfig) {
        viewModelScope.launch {
            val ownerId = currentOwnerUserId()
            if (updated.isDefault) {
                repository.setDefaultAiProvider(ownerId, "${ownerId}::${updated.id}")
            }
            repository.upsertAiProvider(
                AiProviderEngine.toEntity(
                    context = getApplication(),
                    config = updated,
                    ownerUserId = ownerId
                )
            )
        }
    }

    fun addProvider(newProvider: AiProviderConfig) {
        viewModelScope.launch {
            val ownerId = currentOwnerUserId()
            val nextPriority = (_providers.value.maxOfOrNull { it.priorityOrder } ?: 0) + 1
            val toSave = newProvider.copy(
                priorityOrder = nextPriority,
                models = (listOf(newProvider.model) + newProvider.models).filter { it.isNotBlank() }.distinct()
            )
            if (toSave.isDefault) {
                repository.setDefaultAiProvider(ownerId, "${ownerId}::${toSave.id}")
            }
            repository.upsertAiProvider(
                AiProviderEngine.toEntity(
                    context = getApplication(),
                    config = toSave,
                    ownerUserId = ownerId
                )
            )
            showToast("প্রোভাইডার সংরক্ষিত হয়েছে: ${toSave.name}")
        }
    }

    fun saveOrUpdateProviderFromForm(
        existingId: String?,
        name: String,
        baseUrl: String,
        apiKeys: List<String>,
        modelId: String,
        format: String = "openai",
        setAsDefault: Boolean = false
    ) {
        val cleanName = name.trim().ifBlank { "Custom AI Provider" }
        val cleanUrl = baseUrl.trim().ifBlank { "https://api.openai.com/v1" }
        val cleanModel = modelId.trim().ifBlank { "gpt-4o" }
        val cleanKeys = apiKeys.map { it.trim() }.filter { it.isNotBlank() }.distinct()

        val existing = existingId?.let { id -> _providers.value.firstOrNull { it.id == id } }
        if (existing != null) {
            val mergedModels = (listOf(cleanModel) + existing.models).distinct()
            updateProvider(
                existing.copy(
                    name = cleanName,
                    baseUrl = cleanUrl,
                    format = format,
                    apiKeys = cleanKeys,
                    model = cleanModel,
                    models = mergedModels,
                    isDefault = if (setAsDefault) true else existing.isDefault,
                    lastStatus = if (cleanKeys.isNotEmpty()) "কী সংরক্ষিত (${BnStrings.toBnDigits(cleanKeys.size)}টি)" else "কী নেই"
                )
            )
            showToast("প্রোভাইডার আপডেট হয়েছে: $cleanName")
        } else {
            val newProv = AiProviderConfig(
                id = "prov-${System.currentTimeMillis()}",
                name = cleanName,
                format = format,
                baseUrl = cleanUrl,
                apiKeys = cleanKeys,
                model = cleanModel,
                models = listOf(cleanModel),
                enabled = true,
                isDefault = setAsDefault || _providers.value.none { it.isDefault },
                lastStatus = if (cleanKeys.isNotEmpty()) "কী সংরক্ষিত (${BnStrings.toBnDigits(cleanKeys.size)}টি)" else "কী নেই"
            )
            addProvider(newProv)
        }
    }

    fun addApiKeyToProvider(providerId: String, newApiKey: String) {
        val cleanKey = newApiKey.trim()
        if (cleanKey.isBlank()) {
            showToast("অনুগ্রহ করে বৈধ API Key দিন")
            return
        }
        val target = _providers.value.firstOrNull { it.id == providerId } ?: return
        val updatedKeys = (target.activeApiKeys + cleanKey).distinct()
        updateProvider(
            target.copy(
                apiKeys = updatedKeys,
                lastStatus = "কী সংরক্ষিত (${BnStrings.toBnDigits(updatedKeys.size)}টি)"
            )
        )
        showToast("${target.name}-এ নতুন API Key যুক্ত হয়েছে (মোট ${BnStrings.toBnDigits(updatedKeys.size)}টি)")
    }

    fun removeApiKeyFromProvider(providerId: String, keyIndex: Int) {
        val target = _providers.value.firstOrNull { it.id == providerId } ?: return
        val currentKeys = target.activeApiKeys.toMutableList()
        if (keyIndex in currentKeys.indices) {
            currentKeys.removeAt(keyIndex)
            updateProvider(
                target.copy(
                    apiKeys = currentKeys,
                    lastStatus = if (currentKeys.isEmpty()) "কী নেই" else "কী সংরক্ষিত (${BnStrings.toBnDigits(currentKeys.size)}টি)"
                )
            )
            showToast("API Key মুছে ফেলা হয়েছে")
        }
    }

    fun deleteProvider(providerId: String) {
        if (providerId == "freemodel" || providerId == "admin-managed") return
        viewModelScope.launch {
            val ownerId = currentOwnerUserId()
            repository.deleteAiProvider(ownerId, "${ownerId}::${providerId}")
            showToast("প্রোভাইডার মুছে ফেলা হয়েছে")
        }
    }

    fun testProviderConnection(provider: AiProviderConfig) {
        viewModelScope.launch {
            _providerTestStatus.value = "${provider.name} সংযোগ পরীক্ষা করা হচ্ছে..."
            val res = AiProviderEngine.testConnection(provider)
            res.fold(
                onSuccess = { msg ->
                    _providerTestStatus.value = msg
                    updateProvider(provider.copy(lastStatus = "সংযোগ সফল"))
                    showToast(msg)
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: "সংযোগ ব্যর্থ হয়েছে"
                    _providerTestStatus.value = errMsg
                    updateProvider(provider.copy(lastStatus = "সংযোগ ব্যর্থ"))
                    showToast(errMsg)
                }
            )
            // Automatically refresh available models if supported by the endpoint
            AiProviderEngine.fetchModels(provider).onSuccess { loadedModels ->
                if (loadedModels.isNotEmpty()) {
                    val merged = (listOf(provider.model) + loadedModels).filter { it.isNotBlank() }.distinct()
                    updateProvider(
                        provider.copy(
                            models = merged,
                            model = if (provider.model.isNotBlank()) provider.model else merged.first(),
                            lastStatus = "সংযোগ সফল (${BnStrings.toBnDigits(merged.size)}টি মডেল)"
                        )
                    )
                }
            }
        }
    }

    fun loadProviderModels(provider: AiProviderConfig) {
        viewModelScope.launch {
            _providerTestStatus.value = "মডেল তালিকা লোড হচ্ছে..."
            val res = AiProviderEngine.fetchModels(provider)
            res.fold(
                onSuccess = { models ->
                    val merged = (listOf(provider.model) + models).filter { it.isNotBlank() }.distinct()
                    updateProvider(
                        provider.copy(
                            models = merged,
                            model = if (provider.model in merged) provider.model else merged.first(),
                            lastStatus = "${BnStrings.toBnDigits(merged.size)}টি মডেল প্রস্তুত"
                        )
                    )
                    _providerTestStatus.value = "${BnStrings.toBnDigits(merged.size)}টি মডেল লোড হয়েছে"
                },
                onFailure = { err ->
                    _providerTestStatus.value = err.localizedMessage ?: "মডেল লোড ব্যর্থ হয়েছে"
                }
            )
        }
    }

    fun setAgentMode(mode: String) {
        _agentMode.value = mode
    }

    fun setAutoApplyAgentCode(auto: Boolean) {
        _autoApplyAgentCode.value = auto
    }

    fun sendAgentPrompt(
        prompt: String,
        overrideMode: String? = null,
        feature: String = "agent"
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _agentGenerating.value) return
        val mode = overrideMode ?: _agentMode.value

        val userMsg = AgentMessage(
            id = "u-${System.currentTimeMillis()}",
            isUser = true,
            mode = mode,
            content = cleanPrompt
        )
        _agentMessages.value = _agentMessages.value + userMsg

        viewModelScope.launch {
            _agentGenerating.value = true
            _agentProgressText.value = BnStrings.GENERATING
            try {
                val (replyContent, providerName) = AiProviderEngine.runAgentRequest(
                    providers = _providers.value,
                    feature = feature,
                    mode = mode,
                    userPrompt = cleanPrompt,
                    currentProject = _project.value,
                    selectedLayerId = _selectedLayerId.value,
                    onProgress = { status -> _agentProgressText.value = status },
                    onFailoverOccurred = { failedIds, activeId, failoverAttempts ->
                        _providers.value.forEach { p ->
                            if (p.id in failedIds) {
                                updateProvider(
                                    p.copy(
                                        failoverCount = p.failoverCount + 1,
                                        lastStatus = "কোটা শেষ/ব্যর্থ (ফেইলওভার সক্রিয়)"
                                    )
                                )
                            } else if (p.id == activeId) {
                                updateProvider(
                                    p.copy(
                                        lastStatus = "সক্রিয় (ফেইলওভার #${BnStrings.toBnDigits(failoverAttempts)})"
                                    )
                                )
                            }
                        }
                    }
                )

                val isValidCode = if (mode == "code") {
                    SceneJsonParser.parseAndValidate(replyContent) is ParseResult.Success
                } else true

                val agentMsg = AgentMessage(
                    id = "a-${System.currentTimeMillis()}",
                    isUser = false,
                    mode = mode,
                    content = replyContent,
                    isCodeValid = isValidCode,
                    providerUsed = providerName
                )
                _agentMessages.value = _agentMessages.value + agentMsg

                if (mode == "code" && isValidCode && _autoApplyAgentCode.value) {
                    _codeText.value = replyContent
                    applyValidatedJsonImmediate(replyContent, recordUndo = true)
                    showToast("এজেন্টের কোড প্রিভিউতে বসানো হয়েছে")
                }

                // Increment license agent token usage counter
                _activeLicenseId.value?.let { licId ->
                    repository.getLicenseById(licId)?.let { lic ->
                        repository.upsertLicense(
                            lic.copy(agentTokensUsed = lic.agentTokensUsed + (replyContent.length / 3).coerceAtLeast(120))
                        )
                    }
                }
            } catch (e: Exception) {
                showToast("এজেন্ট ত্রুটি: ${e.localizedMessage ?: "আবার চেষ্টা করুন"}")
            } finally {
                _agentGenerating.value = false
                _agentProgressText.value = ""
            }
        }
    }

    fun applyAgentCodeMessage(codeContent: String) {
        _codeText.value = codeContent
        applyValidatedJsonImmediate(codeContent, recordUndo = true)
        showToast("কোড প্রিভিউতে বসানো হয়েছে")
    }

    fun askAgentToFixBrokenCode() {
        val err = _codeError.value ?: return
        _currentTab.value = MainTab.AGENT
        _agentMode.value = "code"
        sendAgentPrompt(
            prompt = "এই কোডের ত্রুটি ঠিক করো: ${err.messageBn}",
            overrideMode = "code",
            feature = "autoFix"
        )
    }

    // =========================================================================
    // 6. EXPORT MP4 WORKFLOW
    // =========================================================================

    fun setShowExportScreen(show: Boolean) {
        _showExportScreen.value = show
        if (!show && _exportStatus.value !is ExportStatus.Running) {
            _exportStatus.value = ExportStatus.Idle
        }
    }

    fun updateExportSettings(newSettings: ExportSettings) {
        _exportSettings.value = newSettings
    }

    fun startMp4Export() {
        if (_exportStatus.value is ExportStatus.Running) return
        _isPlaying.value = false
        exportJob = viewModelScope.launch {
            val res = Mp4VideoExporter.exportProjectToMp4(
                context = getApplication(),
                project = _project.value,
                settings = _exportSettings.value,
                onStatus = { status -> _exportStatus.value = status }
            )
            if (res.isSuccess) {
                _activeLicenseId.value?.let { licId ->
                    repository.getLicenseById(licId)?.let { lic ->
                        repository.upsertLicense(lic.copy(exportsCount = lic.exportsCount + 1))
                    }
                }
            }
        }
    }

    fun cancelMp4Export() {
        exportJob?.cancel()
        _exportStatus.value = ExportStatus.Idle
        showToast("এক্সপোর্ট বাতিল করা হয়েছে")
    }

    fun downloadExportedMp4(file: File) {
        viewModelScope.launch {
            val res = Mp4VideoExporter.saveMp4ToGallery(
                context = getApplication(),
                sourceFile = file,
                title = _project.value.meta.title
            )
            res.fold(
                onSuccess = { msg -> showToast(msg) },
                onFailure = { err -> showToast(err.localizedMessage ?: "ডাউনলোড ব্যর্থ") }
            )
        }
    }

    fun shareExportedMp4(file: File) {
        Mp4VideoExporter.shareMp4File(getApplication(), file)
    }

    fun resetExportStatus() {
        _exportStatus.value = ExportStatus.Idle
    }
}
