package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.i18n.BnStrings
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AgentChatScreen
import com.example.ui.screens.AiProvidersSettingsScreen
import com.example.ui.screens.AssetsLibraryScreen
import com.example.ui.screens.CodeEditorScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.LicenseGateScreen
import com.example.ui.screens.NewProjectSizeDialog
import com.example.ui.screens.OnboardingTourDialog
import com.example.ui.screens.ProjectsHomeScreen
import com.example.ui.theme.AutomationBanglaTheme
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.MainTab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(EditorColors.Bg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(EditorColors.Bg.toArgb())
        )
        setContent {
            AutomationBanglaTheme {
                AutomationBanglaRootApp()
            }
        }
    }
}

@Composable
fun AutomationBanglaRootApp(
    vm: EditorViewModel = viewModel()
) {
    val isLicensed by vm.isLicensed.collectAsStateWithLifecycle()
    val licenseChecking by vm.licenseChecking.collectAsStateWithLifecycle()
    val licenseError by vm.licenseGateError.collectAsStateWithLifecycle()
    val gateContactLink by vm.gateContactLink.collectAsStateWithLifecycle()
    val announcementBanner by vm.announcementBanner.collectAsStateWithLifecycle()

    val showAdminPanel by vm.showAdminPanel.collectAsStateWithLifecycle()
    val isAdminLoggedIn by vm.isAdminLoggedIn.collectAsStateWithLifecycle()
    val adminLoginError by vm.adminLoginError.collectAsStateWithLifecycle()
    val licenses by vm.allLicenses.collectAsStateWithLifecycle()
    val deviceBindings by vm.allDeviceBindings.collectAsStateWithLifecycle()
    val newlyCreatedKeys by vm.newlyCreatedPlainKeys.collectAsStateWithLifecycle()

    val showOnboarding by vm.showOnboarding.collectAsStateWithLifecycle()
    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val showExportScreen by vm.showExportScreen.collectAsStateWithLifecycle()
    val showNewProjectSizeDialog by vm.showNewProjectSizeDialog.collectAsStateWithLifecycle()
    val isFullScreenPreview by vm.isFullScreenPreview.collectAsStateWithLifecycle()

    val project by vm.project.collectAsStateWithLifecycle()
    val codeText by vm.codeText.collectAsStateWithLifecycle()
    val layerLineRanges by vm.layerLineRanges.collectAsStateWithLifecycle()
    val codeError by vm.codeError.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val currentTimeSec by vm.currentTimeSec.collectAsStateWithLifecycle()
    val selectedLayerId by vm.selectedLayerId.collectAsStateWithLifecycle()
    val activeToolPanel by vm.activeToolPanel.collectAsStateWithLifecycle()
    val safeZoneMode by vm.safeZoneMode.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()

    val showCaptions by vm.showCaptions.collectAsStateWithLifecycle()
    val voicePreviewEnabled by vm.voicePreviewEnabled.collectAsStateWithLifecycle()
    val voiceoverFileName by vm.voiceoverFileName.collectAsStateWithLifecycle()
    val bgMusicFileName by vm.bgMusicFileName.collectAsStateWithLifecycle()
    val selectedDurationSec by vm.selectedDurationSec.collectAsStateWithLifecycle()

    val savedProjects by vm.savedProjects.collectAsStateWithLifecycle()
    val snapshots by vm.snapshots.collectAsStateWithLifecycle()
    val developerModeEnabled by vm.developerModeEnabled.collectAsStateWithLifecycle()
    val activeLicenseId by vm.activeLicenseId.collectAsStateWithLifecycle()
    val providers by vm.providers.collectAsStateWithLifecycle()
    val providerTestStatus by vm.providerTestStatus.collectAsStateWithLifecycle()

    val agentMode by vm.agentMode.collectAsStateWithLifecycle()
    val autoApplyAgentCode by vm.autoApplyAgentCode.collectAsStateWithLifecycle()
    val agentGenerating by vm.agentGenerating.collectAsStateWithLifecycle()
    val agentProgressText by vm.agentProgressText.collectAsStateWithLifecycle()
    val agentMessages by vm.agentMessages.collectAsStateWithLifecycle()

    val exportSettings by vm.exportSettings.collectAsStateWithLifecycle()
    val exportStatus by vm.exportStatus.collectAsStateWithLifecycle()
    val toastMessageBn by vm.toastMessageBn.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
    ) {
        when {
            // 1. Admin Panel Route (/admin)
            showAdminPanel -> {
                BackHandler { vm.setShowAdminPanel(false) }
                AdminPanelScreen(
                    isLoggedIn = isAdminLoggedIn,
                    loginError = adminLoginError,
                    licenses = licenses,
                    devices = deviceBindings,
                    newlyCreatedKeys = newlyCreatedKeys,
                    gateContactLink = gateContactLink,
                    announcementBanner = announcementBanner,
                    onLogin = vm::adminLogin,
                    onLogout = vm::adminLogout,
                    onCreateLicense = vm::createLicense,
                    onClearNewKeys = vm::clearNewlyCreatedKeys,
                    onRevokeLicense = vm::revokeLicense,
                    onExtendLicense = { lic -> vm.extendLicense(lic, 30) },
                    onResetDevices = vm::resetLicenseDevices,
                    onDeleteLicense = vm::deleteLicense,
                    onSaveSettings = vm::updateAdminSettings,
                    onBack = { vm.setShowAdminPanel(false) }
                )
            }

            // 2. Section 5: Licence Gate (Until a valid licence is active, only this screen is reachable)
            !isLicensed -> {
                LicenseGateScreen(
                    isChecking = licenseChecking,
                    errorMessageBn = licenseError,
                    contactLink = gateContactLink,
                    onActivateKey = vm::activateLicenseKey,
                    onOpenAdminPanel = { vm.setShowAdminPanel(true) }
                )
            }

            // 3. Section 14: Export Screen
            showExportScreen -> {
                BackHandler { vm.setShowExportScreen(false) }
                ExportScreen(
                    project = project,
                    settings = exportSettings,
                    status = exportStatus,
                    onUpdateSettings = vm::updateExportSettings,
                    onAutoResizeWithAgent = vm::switchAspectRatio,
                    onStartExport = vm::startMp4Export,
                    onCancelExport = vm::cancelMp4Export,
                    onDownloadMp4 = vm::downloadExportedMp4,
                    onShareMp4 = vm::shareExportedMp4,
                    onExportAgain = vm::resetExportStatus,
                    onBack = { vm.setShowExportScreen(false) }
                )
            }

            // 4. Main Authenticated Studio Workspace
            else -> {
                if (currentTab != MainTab.EDITOR) {
                    BackHandler { vm.setTab(MainTab.EDITOR) }
                } else if (isFullScreenPreview) {
                    BackHandler { vm.setFullScreenPreview(false) }
                } else if (activeToolPanel != null) {
                    BackHandler { vm.openToolPanel(null) }
                } else if (selectedLayerId != null) {
                    BackHandler { vm.selectLayer(null) }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(EditorColors.Bg)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        when (currentTab) {
                            MainTab.PROJECTS -> ProjectsHomeScreen(
                                savedProjects = savedProjects,
                                announcementBanner = announcementBanner,
                                onCreateNewProject = vm::requestCreateNewProject,
                                onOpenProject = vm::openSavedProject,
                                onDuplicateProject = vm::duplicateSavedProject,
                                onDeleteProject = vm::deleteSavedProject,
                                onSelectTemplate = vm::loadTemplate,
                                onExportAllBackup = vm::exportAllProjectsBackupJson,
                                onImportJsonOrBackup = vm::importBackupOrSingleJson,
                                onOpenOnboarding = vm::openOnboarding,
                                onShowToast = vm::showToast
                            )

                            MainTab.EDITOR -> EditorScreen(
                                project = project,
                                currentTimeSec = currentTimeSec,
                                isPlaying = isPlaying,
                                selectedLayerId = selectedLayerId,
                                activeToolPanel = activeToolPanel,
                                safeZoneMode = safeZoneMode,
                                isFullScreen = isFullScreenPreview,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                snapshots = snapshots,
                                savedProjects = savedProjects,
                                codeText = codeText,
                                codeError = codeError,
                                showCaptions = showCaptions,
                                voicePreviewEnabled = voicePreviewEnabled,
                                voiceoverFileName = voiceoverFileName,
                                bgMusicFileName = bgMusicFileName,
                                selectedDurationSec = selectedDurationSec,
                                exportSettings = exportSettings,
                                exportStatus = exportStatus,
                                isAgentGenerating = agentGenerating,
                                agentProgressText = agentProgressText,
                                onBackToProjects = { vm.setTab(MainTab.PROJECTS) },
                                onRenameProject = vm::renameCurrentProject,
                                onSwitchAspectRatio = vm::switchAspectRatio,
                                onToggleSafeZone = vm::toggleSafeZoneMode,
                                onOpenExport = { vm.setShowExportScreen(true) },
                                onTogglePlay = vm::togglePlayPause,
                                onSeek = vm::seekTo,
                                onAdvanceFrame = vm::advancePlaybackFrame,
                                onSelectLayer = vm::selectLayer,
                                onOpenToolPanel = vm::openToolPanel,
                                onSwitchTab = vm::setTab,
                                onUpdateSelectedLayer = vm::updateSelectedLayer,
                                onUpdateLayerById = vm::updateLayerById,
                                onUpdateSceneBackground = vm::updateSceneBackgroundColor,
                                onAddTextLayer = vm::addTextLayer,
                                onAddShapeLayer = vm::addShapeLayer,
                                onAddAudioClip = vm::addAudioClip,
                                onDuplicateSelected = vm::duplicateSelectedLayer,
                                onDeleteSelected = vm::deleteSelectedLayer,
                                onReorderSelected = vm::reorderSelectedLayer,
                                onUndo = vm::undo,
                                onRedo = vm::redo,
                                onToggleFullScreen = vm::setFullScreenPreview,
                                onCreateSnapshot = vm::createSnapshot,
                                onRestoreSnapshot = vm::restoreSnapshot,
                                onRunAiLayerPrompt = { prompt ->
                                    vm.sendAgentPrompt(prompt, overrideMode = "code", feature = "rewrite")
                                },
                                onToggleShowCaptions = vm::setShowCaptions,
                                onToggleVoicePreview = vm::setVoicePreviewEnabled,
                                onSelectVoiceoverFile = vm::setVoiceoverFile,
                                onSelectBgMusicFile = vm::setBgMusicFile,
                                onUpdateExportSettings = vm::updateExportSettings,
                                onStartInlineMp4Export = vm::startMp4Export,
                                onCancelInlineMp4Export = vm::cancelMp4Export,
                                onDownloadMp4 = vm::downloadExportedMp4,
                                onShareMp4 = vm::shareExportedMp4,
                                onGenerateAiScript = vm::generateVideoScriptWithAi,
                                onSetDurationSec = vm::setProjectDurationSeconds,
                                onCodeChanged = vm::onCodeEditorTextChanged,
                                onAskAgentToFix = vm::askAgentToFixBrokenCode,
                                onCreateNewProject = vm::requestCreateNewProject,
                                onOpenSavedProject = vm::openSavedProject,
                                onDuplicateSavedProject = vm::duplicateSavedProject,
                                onDeleteSavedProject = vm::deleteSavedProject,
                                onSelectTemplate = vm::loadTemplate
                            )

                            MainTab.CODE -> CodeEditorScreen(
                                project = project,
                                codeText = codeText,
                                layerLineRanges = layerLineRanges,
                                codeError = codeError,
                                selectedLayerId = selectedLayerId,
                                currentTimeSec = currentTimeSec,
                                isPlaying = isPlaying,
                                onCodeChanged = vm::onCodeEditorTextChanged,
                                onSelectLayer = vm::selectLayer,
                                onAdvanceFrame = vm::advancePlaybackFrame,
                                onSwitchTab = vm::setTab,
                                onOpenExport = { vm.setShowExportScreen(true) },
                                onAskAgentToFix = vm::askAgentToFixBrokenCode,
                                onBackToEditor = { vm.setTab(MainTab.EDITOR) }
                            )

                            MainTab.AGENT -> AgentChatScreen(
                                agentMode = agentMode,
                                autoApply = autoApplyAgentCode,
                                isGenerating = agentGenerating,
                                progressText = agentProgressText,
                                messages = agentMessages,
                                selectedLayerId = selectedLayerId,
                                onSetMode = vm::setAgentMode,
                                onSetAutoApply = vm::setAutoApplyAgentCode,
                                onSendPrompt = { p, m -> vm.sendAgentPrompt(p, m) },
                                onApplyCodeToPreview = vm::applyAgentCodeMessage,
                                onSwitchToEditor = { vm.setTab(MainTab.EDITOR) },
                                onShowToast = vm::showToast
                            )

                            MainTab.ASSETS -> AssetsLibraryScreen(
                                onApplyPaletteColor = { hex ->
                                    if (selectedLayerId != null) {
                                        vm.updateSelectedLayer { l ->
                                            if (l.type == "text") l.copy(color = hex) else l.copy(fill = hex)
                                        }
                                    } else {
                                        vm.updateSceneBackgroundColor(hex)
                                    }
                                },
                                onAddIcon = vm::addIconLayer,
                                onAddShape = vm::addShapeLayer,
                                onAddAudio = vm::addAudioClip,
                                onSwitchToEditor = { vm.setTab(MainTab.EDITOR) },
                                onShowToast = vm::showToast
                            )

                            MainTab.SETTINGS -> AiProvidersSettingsScreen(
                                providers = providers,
                                testStatusMessage = providerTestStatus,
                                developerModeEnabled = developerModeEnabled,
                                activeUserId = activeLicenseId ?: "default_local_user",
                                onToggleDeveloperMode = vm::setDeveloperModeEnabled,
                                onSaveOrUpdateProviderForm = vm::saveOrUpdateProviderFromForm,
                                onAddApiKeyToProvider = vm::addApiKeyToProvider,
                                onRemoveApiKeyFromProvider = vm::removeApiKeyFromProvider,
                                onUpdateProvider = vm::updateProvider,
                                onAddProvider = vm::addProvider,
                                onDeleteProvider = vm::deleteProvider,
                                onTestConnection = vm::testProviderConnection,
                                onLoadModels = vm::loadProviderModels,
                                onOpenAdminPanel = { vm.setShowAdminPanel(true) }
                            )
                        }
                    }

                    // Bottom Tab Bar (প্রজেক্ট | এডিটর | কোড | এজেন্ট | অ্যাসেট | সেটিংস) matching Section 4.7 & Screenshot 1 top bar
                    if (!isFullScreenPreview) {
                        MainBottomModeTabRow(
                            currentTab = currentTab,
                            onSelectTab = vm::setTab
                        )
                    }
                }

                // 4-Card Bengali Onboarding Tour Modal (Section 6a #7)
                if (showOnboarding) {
                    OnboardingTourDialog(
                        onDismiss = vm::dismissOnboarding
                    )
                }

                // Video Size / Aspect Ratio Selection Dialog for "+ নতুন প্রজেক্ট"
                if (showNewProjectSizeDialog) {
                    NewProjectSizeDialog(
                        defaultProjectNumber = savedProjects.size + 1,
                        onCreateBlankProject = { ratioCode, customTitle, durationSec ->
                            vm.createNewProject(
                                ratioLabel = ratioCode,
                                customTitle = customTitle,
                                durationSec = durationSec
                            )
                        },
                        onDismiss = vm::dismissNewProjectSizeDialog
                    )
                }
            }
        }

        // Crisp Bengali Toast Banner
        if (!toastMessageBn.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Accent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = toastMessageBn.orEmpty(),
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = EditorColors.TextPrimary
                )
            }
        }
    }
}

private data class BottomNavTabItem(
    val tab: MainTab,
    val labelBn: String,
    val icon: ImageVector
)

/**
 * Full-screen modes bottom tab row (Section 4.7 & Screenshot 1 top preview):
 * প্রজেক্ট, এডিটর, কোড, এজেন্ট, অ্যাসেট, সেটিংস
 */
@Composable
private fun MainBottomModeTabRow(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val navItems = listOf(
        BottomNavTabItem(MainTab.PROJECTS, BnStrings.TAB_PROJECTS, Icons.Outlined.Folder),
        BottomNavTabItem(MainTab.EDITOR, BnStrings.TAB_EDITOR, Icons.Outlined.MovieCreation),
        BottomNavTabItem(MainTab.CODE, BnStrings.TAB_CODE, Icons.Outlined.Code),
        BottomNavTabItem(MainTab.AGENT, BnStrings.TAB_AGENT, Icons.Outlined.AutoAwesome),
        BottomNavTabItem(MainTab.ASSETS, BnStrings.TAB_ASSETS, Icons.AutoMirrored.Outlined.LibraryBooks),
        BottomNavTabItem(MainTab.SETTINGS, BnStrings.TAB_SETTINGS, Icons.Outlined.Settings)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EditorColors.Bg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EditorColors.Line)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { item ->
                val isSelected = currentTab == item.tab
                val tint = if (isSelected) EditorColors.Accent else EditorColors.TextSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectTab(item.tab) }
                        .testTag("bottom_tab_${item.tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.labelBn,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.labelBn,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
