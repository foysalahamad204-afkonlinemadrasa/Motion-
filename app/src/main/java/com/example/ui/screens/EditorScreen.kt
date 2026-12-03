package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProjectEntity
import com.example.data.SnapshotEntity
import com.example.engine.BuiltInAssets
import com.example.engine.ParseResult
import com.example.engine.Project
import com.example.engine.SceneLayer
import com.example.export.ExportSettings
import com.example.export.ExportStatus
import com.example.i18n.BnStrings
import com.example.ui.components.BrandLogo
import com.example.ui.components.InteractivePreviewCanvas
import com.example.ui.components.SlidingToolPanelContainer
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.MainTab
import java.io.File
import kotlin.math.roundToInt

/**
 * Premium Dark Green & Gold Main Video Creation Studio Screen matching Reference Screenshots 1 & 2.
 * Preserves 100% of existing functionality (Interactive 60fps Video Preview, Multi-Track Timeline,
 * Layer Property Sheets, Voiceover & Background Music Upload, Quality/Resolution Selection,
 * Frame-exact MP4 Generation, AI Script & Scene Generation, Scene Management, Project Management,
 * and Two-Way Synced JSON5 Editor).
 */
@Composable
fun EditorScreen(
    project: Project,
    currentTimeSec: Float,
    isPlaying: Boolean,
    selectedLayerId: String?,
    activeToolPanel: String?,
    safeZoneMode: String?,
    isFullScreen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    snapshots: List<SnapshotEntity>,
    savedProjects: List<ProjectEntity> = emptyList(),
    codeText: String = "",
    codeError: ParseResult.Error? = null,
    showCaptions: Boolean = false,
    voicePreviewEnabled: Boolean = false,
    voiceoverFileName: String? = null,
    bgMusicFileName: String? = null,
    selectedDurationSec: Int = 30,
    exportSettings: ExportSettings = ExportSettings(),
    exportStatus: ExportStatus = ExportStatus.Idle,
    isAgentGenerating: Boolean = false,
    agentProgressText: String = "",
    onBackToProjects: () -> Unit,
    onRenameProject: (String) -> Unit,
    onSwitchAspectRatio: (String) -> Unit,
    onToggleSafeZone: () -> Unit,
    onOpenExport: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onAdvanceFrame: (Float) -> Unit,
    onSelectLayer: (String?) -> Unit,
    onOpenToolPanel: (String?) -> Unit,
    onSwitchTab: (MainTab) -> Unit,
    onUpdateSelectedLayer: ((SceneLayer) -> SceneLayer) -> Unit,
    onUpdateLayerById: (String, (SceneLayer) -> SceneLayer) -> Unit,
    onUpdateSceneBackground: (String) -> Unit,
    onAddTextLayer: (String) -> Unit,
    onAddShapeLayer: (String) -> Unit,
    onAddAudioClip: (String, String) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onReorderSelected: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleFullScreen: (Boolean) -> Unit,
    onCreateSnapshot: (String) -> Unit,
    onRestoreSnapshot: (SnapshotEntity) -> Unit,
    onRunAiLayerPrompt: (String) -> Unit,
    onToggleShowCaptions: (Boolean) -> Unit = {},
    onToggleVoicePreview: (Boolean) -> Unit = {},
    onSelectVoiceoverFile: (String, String) -> Unit = { _, _ -> },
    onSelectBgMusicFile: (String, String) -> Unit = { _, _ -> },
    onUpdateExportSettings: (ExportSettings) -> Unit = {},
    onStartInlineMp4Export: () -> Unit = {},
    onCancelInlineMp4Export: () -> Unit = {},
    onDownloadMp4: (File) -> Unit = {},
    onShareMp4: (File) -> Unit = {},
    onGenerateAiScript: (String, Int, String) -> Unit = { _, _, _ -> },
    onSetDurationSec: (Int) -> Unit = {},
    onCodeChanged: (String, Int?) -> Unit = { _, _ -> },
    onAskAgentToFix: () -> Unit = {},
    onCreateNewProject: () -> Unit = {},
    onOpenSavedProject: (ProjectEntity) -> Unit = {},
    onDuplicateSavedProject: (ProjectEntity) -> Unit = {},
    onDeleteSavedProject: (String) -> Unit = {},
    onSelectTemplate: (Project) -> Unit = {}
) {
    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var showSnapshotsDialog by remember { mutableStateOf(false) }

    // Workspace Sub-Tabs matching Reference Screenshot 2:
    // 0 -> "AI দিয়ে বানান", 1 -> "দৃশ্য", 2 -> "প্রজেক্ট", 3 -> "JSON"
    var workspaceTab by remember { mutableIntStateOf(0) }

    // Video Creation Panel State
    var showQualityDropdown by remember { mutableStateOf(false) }

    // AI Creation Workspace State
    var aiTopicPrompt by remember { mutableStateOf("") }
    var showDurationDropdown by remember { mutableStateOf(false) }
    var showAspectDropdown by remember { mutableStateOf(false) }
    var currentRatioCode by remember(project.meta.width, project.meta.height) {
        mutableStateOf(
            when {
                project.meta.width == 2520 && project.meta.height == 1080 -> "২১:৯"
                project.meta.width == 1440 && project.meta.height == 1080 -> "৪:৩"
                project.meta.width > project.meta.height -> "১৬:৯"
                project.meta.width == project.meta.height -> "১:১"
                project.meta.height == 1350 -> "৪:৫"
                else -> "৯:১৬"
            }
        )
    }

    val selectedLayer = remember(project, selectedLayerId) {
        project.scenes.flatMap { it.layers }.firstOrNull { it.id == selectedLayerId }
    }

    // Helper to resolve display filename from Uri
    fun resolveUriFileName(uri: Uri, fallback: String): String {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex) ?: fallback
                } else fallback
            } ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    // Audio File Pickers for "ভয়েসওভার ফাইল (ঐচ্ছিক)" and "ব্যাকগ্রাউন্ড মিউজিক (ঐচ্ছিক)"
    val voiceoverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveUriFileName(uri, "voiceover_audio.mp3")
            onSelectVoiceoverFile(fileName, uri.toString())
        } else {
            // Fallback for emulator testing when no local audio file is stored on device
            onSelectVoiceoverFile("bangla_voiceover.mp3", "sfx:pop")
        }
    }

    val bgMusicPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveUriFileName(uri, "background_music.mp3")
            onSelectBgMusicFile(fileName, uri.toString())
        } else {
            onSelectBgMusicFile("calm_ambient_bed.mp3", "music:calmPad")
        }
    }

    // Bengali Voice Input Launcher for AI Prompt
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank()) {
                aiTopicPrompt = spoken
            }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PROMPT, BnStrings.VOICE_LISTENING)
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
        }
    }

    if (isFullScreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(EditorColors.Bg)
        ) {
            InteractivePreviewCanvas(
                project = project,
                currentTimeSec = currentTimeSec,
                isPlaying = isPlaying,
                selectedLayerId = selectedLayerId,
                showSelectionOverlay = false,
                showCaptionsOverlay = showCaptions,
                safeZoneMode = safeZoneMode,
                onAdvanceFrame = onAdvanceFrame,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { onToggleFullScreen(false) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(EditorColors.Panel)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FullscreenExit,
                    contentDescription = "ফুল-স্ক্রিন বন্ধ করুন",
                    tint = EditorColors.TextPrimary
                )
            }
        }
        return
    }

    val mainScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(mainScrollState)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // =========================================================================
            // 1. STUDIO HEADER (Matches Reference Screenshot 1 top brand area)
            // =========================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogo(size = 42.dp)

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = BnStrings.APP_NAME,
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = EditorColors.TextPrimary,
                            modifier = Modifier
                                .clickable { showRenameDialog = true }
                                .testTag("project_title_button")
                        )
                    }
                    Text(
                        text = "JSON দিন, ভিডিও পান। দৃশ্য, লেখা, রং, সময়, সবকিছু নিজের মতো এডিট করুন।",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = EditorColors.TextSecondary
                    )
                }

                // Quick "+ নতুন প্রজেক্ট", Undo & AI Provider Settings actions
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorColors.Panel)
                        .border(1.dp, EditorColors.Accent, RoundedCornerShape(8.dp))
                        .clickable { onCreateNewProject() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("header_new_project_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = BnStrings.NEW_PROJECT,
                        tint = EditorColors.Accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = BnStrings.NEW_PROJECT,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = EditorColors.Accent
                    )
                }

                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = "আনডু",
                        tint = if (canUndo) EditorColors.TextSecondary else EditorColors.TextHint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onSwitchTab(MainTab.SETTINGS) },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("header_ai_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "এআই প্রোভাইডার সেটিংস",
                        tint = EditorColors.Accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // =========================================================================
            // 2. CARD A: VIDEO PREVIEW CARD (Matches Reference Screenshot 1)
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EditorColors.Panel)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Large Rounded Black Video Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EditorColors.StageBlack)
                        .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                ) {
                    InteractivePreviewCanvas(
                        project = project,
                        currentTimeSec = currentTimeSec,
                        isPlaying = isPlaying,
                        selectedLayerId = selectedLayerId,
                        showSelectionOverlay = true,
                        showCaptionsOverlay = showCaptions,
                        safeZoneMode = safeZoneMode,
                        onAdvanceFrame = onAdvanceFrame,
                        onSelectLayer = onSelectLayer,
                        onDoubleTapLayer = { layerId ->
                            onSelectLayer(layerId)
                            onOpenToolPanel("text")
                        },
                        onUpdateSelectedLayer = onUpdateSelectedLayer,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top-right Fullscreen & SafeZone subtle overlay controls
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xAA061A14))
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(6.dp))
                                .clickable { onToggleFullScreen(true) }
                                .padding(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fullscreen,
                                contentDescription = "ফুল-স্ক্রিন",
                                tint = EditorColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Playback Control Row: [ |< ]  [ Gold Play/Pause ]  [ Gold Timeline Slider ]  ০:০০ / ০:৩০
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Previous / Restart Button (|<)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EditorColors.Panel3)
                            .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                            .clickable { onSeek(0f) }
                            .testTag("preview_previous_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "শুরুতে যান",
                            tint = EditorColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Warm Gold Play/Pause Square Button
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EditorColors.Accent)
                            .clickable { onTogglePlay() }
                            .testTag("play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "বিরতি" else "চালান",
                            tint = EditorColors.Bg,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Gold Progress Bar & Timeline Slider
                    StudioGoldTimelineSlider(
                        currentTimeSec = currentTimeSec,
                        totalDurationSec = project.totalDuration.coerceAtLeast(1f),
                        onSeek = onSeek,
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                    )

                    // Current Time / Total Time in Bengali digits (e.g. ০:০০ / ০:৩০)
                    Text(
                        text = "${BnStrings.formatTimeBn(currentTimeSec)} / ${BnStrings.formatTimeBn(project.totalDuration)}",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.TextSecondary
                    )
                }

                // Caption Show/Hide & Voice Preview Checkboxes Row matching Reference Screenshot 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleShowCaptions(!showCaptions) }
                            .padding(vertical = 2.dp)
                            .testTag("checkbox_show_captions"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = showCaptions,
                            onCheckedChange = { onToggleShowCaptions(it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = EditorColors.Accent,
                                uncheckedColor = EditorColors.TextSecondary,
                                checkmarkColor = EditorColors.Bg
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ক্যাপশন দেখাও",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 14.sp,
                            color = EditorColors.TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleVoicePreview(!voicePreviewEnabled) }
                            .padding(vertical = 2.dp)
                            .testTag("checkbox_voice_preview"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = voicePreviewEnabled,
                            onCheckedChange = { onToggleVoicePreview(it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = EditorColors.Accent,
                                uncheckedColor = EditorColors.TextSecondary,
                                checkmarkColor = EditorColors.Bg
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ভয়েস প্রিভিউ (শুধু শোনার জন্য)",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 14.sp,
                            color = EditorColors.TextPrimary
                        )
                    }
                }

                // Quick Layer Contextual Tools Pill Row when a layer is selected in the preview
                if (selectedLayer != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "নির্বাচিত লেয়ার: ${selectedLayer.name.ifBlank { selectedLayer.id }}",
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = EditorColors.Accent,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "আনসিলেক্ট",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.TextSecondary,
                                modifier = Modifier
                                    .clickable { onSelectLayer(null) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        EditorBottomToolbar(
                            hasSelectedLayer = true,
                            activeToolPanel = activeToolPanel,
                            onClearSelection = { onSelectLayer(null) },
                            onSelectTool = { toolId ->
                                when (toolId) {
                                    "code_tab" -> workspaceTab = 3
                                    "agent_tab" -> workspaceTab = 0
                                    "asset_tab" -> onSwitchTab(MainTab.ASSETS)
                                    "copy_action" -> onDuplicateSelected()
                                    "delete_action" -> onDeleteSelected()
                                    else -> onOpenToolPanel(toolId)
                                }
                            }
                        )
                    }
                }

                // Sliding Property Sheet for active tool (Color, Font, Size, Animation, Effect, Text, Shape, Audio, AI, Layer)
                AnimatedVisibility(
                    visible = activeToolPanel != null,
                    enter = slideInVertically(animationSpec = tween(180)) { it },
                    exit = slideOutVertically(animationSpec = tween(160)) { it }
                ) {
                    if (activeToolPanel != null) {
                        SlidingToolPanelContainer(
                            activePanel = activeToolPanel,
                            selectedLayer = selectedLayer,
                            onClose = { onOpenToolPanel(null) },
                            onUpdateLayer = onUpdateSelectedLayer,
                            onUpdateBackground = onUpdateSceneBackground,
                            onAddTextLayer = onAddTextLayer,
                            onAddShapeLayer = onAddShapeLayer,
                            onAddAudioClip = onAddAudioClip,
                            onDuplicateLayer = onDuplicateSelected,
                            onDeleteLayer = onDeleteSelected,
                            onReorderLayer = onReorderSelected,
                            onRunAiLayerPrompt = onRunAiLayerPrompt
                        )
                    }
                }
            }

            // =========================================================================
            // 3. CARD B: VIDEO CREATION PANEL ("ভিডিও তৈরি করুন" — Matches Screenshot 1 & 2)
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EditorColors.Panel)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ভিডিও তৈরি করুন",
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = EditorColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "উন্নত এক্সপোর্ট",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 12.sp,
                        color = EditorColors.Accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenExport() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("top_export_button")
                    )
                }

                // মান (Quality / Resolution Dropdown)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "মান",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.TextSecondary
                    )

                    Box {
                        val qualityDisplay = if (exportSettings.quality == "৭২০p") {
                            "৭২০p (দ্রুত, ছোট ফাইল)"
                        } else {
                            "১০৮০p (ফুল এইচডি, উচ্চ মান)"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                .clickable { showQualityDropdown = true }
                                .padding(horizontal = 14.dp)
                                .testTag("quality_dropdown_selector"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = qualityDisplay,
                                fontFamily = HindSiliguriFamily,
                                fontSize = 15.sp,
                                color = EditorColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = EditorColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showQualityDropdown,
                            onDismissRequest = { showQualityDropdown = false },
                            modifier = Modifier.background(EditorColors.Panel)
                        ) {
                            listOf(
                                "৭২০p" to "৭২০p (দ্রুত, ছোট ফাইল)",
                                "১০৮০p" to "১০৮০p (ফুল এইচডি, উচ্চ মান)"
                            ).forEach { (qCode, qLabel) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = qLabel,
                                            fontFamily = HindSiliguriFamily,
                                            fontSize = 14.sp,
                                            color = EditorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showQualityDropdown = false
                                        onUpdateExportSettings(exportSettings.copy(quality = qCode))
                                    }
                                )
                            }
                        }
                    }
                }

                // Voiceover File Upload & Background Music Upload Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left: ভয়েসওভার ফাইল (ঐচ্ছিক)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ভয়েসওভার ফাইল (ঐচ্ছিক)",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 12.sp,
                            color = EditorColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EditorColors.FileButtonBg)
                                    .clickable {
                                        try {
                                            voiceoverPickerLauncher.launch("audio/*")
                                        } catch (_: Exception) {
                                            onSelectVoiceoverFile("bangla_voiceover.mp3", "sfx:pop")
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("choose_voiceover_file_btn")
                            ) {
                                Text(
                                    text = "Choose File",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = EditorColors.TextPrimary
                                )
                            }
                            Text(
                                text = voiceoverFileName ?: "No file chosen",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Right: ব্যাকগ্রাউন্ড মিউজিক (ঐচ্ছিক)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ব্যাকগ্রাউন্ড মিউজিক (ঐচ্ছিক)",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 12.sp,
                            color = EditorColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EditorColors.FileButtonBg)
                                    .clickable {
                                        try {
                                            bgMusicPickerLauncher.launch("audio/*")
                                        } catch (_: Exception) {
                                            onSelectBgMusicFile("calm_ambient_bed.mp3", "music:calmPad")
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("choose_bgm_file_btn")
                            ) {
                                Text(
                                    text = "Choose File",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = EditorColors.TextPrimary
                                )
                            }
                            Text(
                                text = bgMusicFileName ?: "No file chosen",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Inline Export Progress / Result or Primary "ভিডিও তৈরি করো" Gold Button
                when (exportStatus) {
                    is ExportStatus.Running -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Accent, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${BnStrings.EXPORTING_PROGRESS} ${BnStrings.toBnDigits(exportStatus.progressPercent)}%",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = EditorColors.Accent
                                )
                                Text(
                                    text = BnStrings.CANCEL,
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = EditorColors.Red,
                                    modifier = Modifier.clickable { onCancelInlineMp4Export() }
                                )
                            }
                            LinearProgressIndicator(
                                progress = { exportStatus.progressPercent / 100f },
                                color = EditorColors.Accent,
                                trackColor = EditorColors.Panel3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "ফ্রেম ${BnStrings.toBnDigits(exportStatus.currentFrame)}/${BnStrings.toBnDigits(exportStatus.totalFrames)} • ${BnStrings.ESTIMATED_TIME}${BnStrings.toBnDigits(exportStatus.estimatedRemainingSec)} সেকেন্ড",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.TextSecondary
                            )
                        }
                    }

                    is ExportStatus.Completed -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Green, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = EditorColors.Green,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "MP4 ভিডিও সফলভাবে তৈরি হয়েছে!",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = EditorColors.TextPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onDownloadMp4(exportStatus.file) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EditorColors.Accent,
                                        contentColor = EditorColors.Bg
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(BnStrings.DOWNLOAD_MP4, fontFamily = HindSiliguriFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Button(
                                    onClick = { onShareMp4(exportStatus.file) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EditorColors.Panel3,
                                        contentColor = EditorColors.TextPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(BnStrings.SHARE_MP4, fontFamily = HindSiliguriFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    else -> {}
                }

                // Primary Generate Button ("ভিডিও তৈরি করো")
                Button(
                    onClick = onStartInlineMp4Export,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorColors.Accent,
                        contentColor = EditorColors.Bg
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_video_primary_button")
                ) {
                    Text(
                        text = "ভিডিও তৈরি করো",
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            // =========================================================================
            // 4. CARD C: AI CREATION WORKSPACE (AI দিয়ে বানান | দৃশ্য | প্রজেক্ট | JSON)
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EditorColors.Panel)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Workspace 4-Tab Bar with Warm Gold active indicator
                val workspaceTabs = listOf(
                    "AI দিয়ে বানান",
                    "দৃশ্য",
                    "প্রজেক্ট",
                    "JSON"
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        workspaceTabs.forEachIndexed { idx, tabTitle ->
                            val isSelected = workspaceTab == idx
                            Column(
                                modifier = Modifier
                                    .clickable { workspaceTab = idx }
                                    .padding(top = 4.dp)
                                    .testTag("workspace_tab_$idx"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tabTitle,
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = if (isSelected) EditorColors.TextPrimary else EditorColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(if (idx == 0) 96.dp else 48.dp)
                                        .height(2.5.dp)
                                        .background(if (isSelected) EditorColors.Accent else Color.Transparent)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(EditorColors.Line)
                    )
                }

                // Tab Content Switching
                when (workspaceTab) {
                    // -----------------------------------------------------------------
                    // TAB 0: "AI দিয়ে বানান" (Matches Reference Screenshot 2)
                    // -----------------------------------------------------------------
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ভিডিওর বিষয় লিখুন",
                                    fontFamily = HindSiliguriFamily,
                                    fontSize = 13.sp,
                                    color = EditorColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(EditorColors.Panel2)
                                        .border(1.dp, EditorColors.Line, RoundedCornerShape(6.dp))
                                        .clickable { audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("studio_voice_input_chip"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = BnStrings.VOICE_INPUT,
                                        tint = EditorColors.Accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "ভয়েস ইনপুট",
                                        fontFamily = HindSiliguriFamily,
                                        fontSize = 11.sp,
                                        color = EditorColors.Accent
                                    )
                                }
                            }

                            // Large Multi-line AI Prompt Box
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(106.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EditorColors.Panel2)
                                    .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                    .padding(14.dp)
                            ) {
                                if (aiTopicPrompt.isEmpty()) {
                                    Text(
                                        text = "যেমন: সবরের গুরুত্ব, নামাজের উপকারিতা, মা-বাবার হক",
                                        fontFamily = HindSiliguriFamily,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        color = EditorColors.TextHint
                                    )
                                }
                                BasicTextField(
                                    value = aiTopicPrompt,
                                    onValueChange = { aiTopicPrompt = it },
                                    textStyle = TextStyle(
                                        fontFamily = HindSiliguriFamily,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        color = EditorColors.TextPrimary
                                    ),
                                    cursorBrush = SolidColor(EditorColors.Accent),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("ai_topic_prompt_textarea")
                                )
                            }

                            // Quick Topic Suggestion Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "সবরের গুরুত্ব",
                                    "নামাজের উপকারিতা",
                                    "মা-বাবার হক",
                                    "ইউটিউব ইন্ট্রো",
                                    "রিলস হুক",
                                    "নিউজ হেডলাইন",
                                    "উক্তি ও কোট কার্ড"
                                ).forEach { chipTopic ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(EditorColors.Panel2)
                                            .border(1.dp, EditorColors.Line, RoundedCornerShape(8.dp))
                                            .clickable { aiTopicPrompt = chipTopic }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = chipTopic,
                                            fontFamily = HindSiliguriFamily,
                                            fontSize = 12.sp,
                                            color = EditorColors.TextSecondary
                                        )
                                    }
                                }
                            }

                            // দৈর্ঘ্য (Duration) & আকার (Aspect Ratio) Dropdown Row matching Screenshot 2
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Left: দৈর্ঘ্য
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "দৈর্ঘ্য",
                                        fontFamily = HindSiliguriFamily,
                                        fontSize = 13.sp,
                                        color = EditorColors.TextSecondary
                                    )
                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(EditorColors.Panel2)
                                                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                                .clickable { showDurationDropdown = true }
                                                .padding(horizontal = 12.dp)
                                                .testTag("duration_dropdown_selector"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${BnStrings.toBnDigits(selectedDurationSec)} সেকেন্ড",
                                                fontFamily = HindSiliguriFamily,
                                                fontSize = 15.sp,
                                                color = EditorColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = EditorColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = showDurationDropdown,
                                            onDismissRequest = { showDurationDropdown = false },
                                            modifier = Modifier.background(EditorColors.Panel)
                                        ) {
                                            listOf(10, 15, 30, 60).forEach { secVal ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = "${BnStrings.toBnDigits(secVal)} সেকেন্ড",
                                                            fontFamily = HindSiliguriFamily,
                                                            fontSize = 14.sp,
                                                            color = EditorColors.TextPrimary
                                                        )
                                                    },
                                                    onClick = {
                                                        showDurationDropdown = false
                                                        onSetDurationSec(secVal)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Right: আকার
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "আকার",
                                        fontFamily = HindSiliguriFamily,
                                        fontSize = 13.sp,
                                        color = EditorColors.TextSecondary
                                    )
                                    Box {
                                        val ratioDisplay = when (currentRatioCode) {
                                            "১৬:৯" -> "১৬:৯ (ইউটিউব ও টিভি)"
                                            "১:১" -> "১:১ (স্কয়ার পোস্ট)"
                                            "৪:৫" -> "৪:৫ (পোর্ট্রেট ফিড)"
                                            "৪:৩" -> "৪:৩ (ক্লাসিক ভিডিও)"
                                            "২১:৯" -> "২১:৯ (সিনেমাটিক)"
                                            else -> "৯:১৬ (ফোন, রিল ও শর্টস)"
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(EditorColors.Panel2)
                                                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                                .clickable { showAspectDropdown = true }
                                                .padding(horizontal = 12.dp)
                                                .testTag("aspect_ratio_dropdown_selector"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = ratioDisplay,
                                                fontFamily = HindSiliguriFamily,
                                                fontSize = 14.sp,
                                                color = EditorColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = EditorColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = showAspectDropdown,
                                            onDismissRequest = { showAspectDropdown = false },
                                            modifier = Modifier.background(EditorColors.Panel)
                                        ) {
                                            listOf(
                                                "৯:১৬" to "৯:১৬ (ফোন, রিল ও শর্টস)",
                                                "১৬:৯" to "১৬:৯ (ইউটিউব ও টিভি)",
                                                "১:১" to "১:১ (স্কয়ার পোস্ট)",
                                                "৪:৫" to "৪:৫ (পোর্ট্রেট ফিড)",
                                                "৪:৩" to "৪:৩ (ক্লাসিক ভিডিও)",
                                                "২১:৯" to "২১:৯ (সিনেমাটিক ওয়াইড)"
                                            ).forEach { (rCode, rLabel) ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = rLabel,
                                                            fontFamily = HindSiliguriFamily,
                                                            fontSize = 14.sp,
                                                            color = EditorColors.TextPrimary
                                                        )
                                                    },
                                                    onClick = {
                                                        showAspectDropdown = false
                                                        currentRatioCode = rCode
                                                        onSwitchAspectRatio(rCode)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // AI Progress Indicator while generating
                            if (isAgentGenerating) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LinearProgressIndicator(
                                        color = EditorColors.Accent,
                                        trackColor = EditorColors.Panel2,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                    )
                                    Text(
                                        text = agentProgressText.ifBlank { BnStrings.GENERATING },
                                        fontFamily = HindSiliguriFamily,
                                        fontSize = 12.sp,
                                        color = EditorColors.Accent
                                    )
                                }
                            }

                            // Primary Gold AI Script Generation Button ("AI দিয়ে ভিডিওর স্ক্রিপ্ট বানাও")
                            Button(
                                onClick = {
                                    onGenerateAiScript(
                                        aiTopicPrompt.ifBlank { "সবরের গুরুত্ব, নামাজের উপকারিতা ও সুন্দর জীবন" },
                                        selectedDurationSec,
                                        currentRatioCode
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EditorColors.Accent,
                                    contentColor = EditorColors.Bg
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ai_generate_script_button")
                            ) {
                                Text(
                                    text = "AI দিয়ে ভিডিওর স্ক্রিপ্ট বানাও",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }

                            // Footer Note matching Reference Screenshot 2 verbatim
                            Text(
                                text = "বানানোর পর প্রিভিউ দেখে \"দৃশ্য\" ট্যাবে সব বদলাতে পারবেন, তারপর \"ভিডিও তৈরি করো\" চাপুন। AI-র লেখা আয়াত, হাদীস ও রেফারেন্স প্রকাশের আগে নিজে মিলিয়ে নিন।",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = EditorColors.TextSecondary
                            )

                            // Link to full AI Agent Chat & AI Provider Settings
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "পূর্ণ এআই চ্যাট ও পরিকল্পনা →",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = EditorColors.Accent,
                                    modifier = Modifier
                                        .clickable { onSwitchTab(MainTab.AGENT) }
                                        .padding(vertical = 4.dp)
                                )
                                Text(
                                    text = "এআই প্রোভাইডার সেটআপ →",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = EditorColors.Accent,
                                    modifier = Modifier
                                        .clickable { onSwitchTab(MainTab.SETTINGS) }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // TAB 1: "দৃশ্য" (Scene & Layer Management + Multi-Track Timeline)
                    // -----------------------------------------------------------------
                    1 -> {
                        WorkspaceSceneSubTab(
                            project = project,
                            currentTimeSec = currentTimeSec,
                            selectedLayerId = selectedLayerId,
                            currentRatioCode = currentRatioCode,
                            onAddTextLayer = onAddTextLayer,
                            onAddShapeLayer = onAddShapeLayer,
                            onAddAudioClip = onAddAudioClip,
                            onSwitchTab = onSwitchTab,
                            onSeek = onSeek,
                            onSelectLayer = onSelectLayer,
                            onUpdateLayerById = onUpdateLayerById,
                            onOpenToolPanel = onOpenToolPanel,
                            onDuplicateSelected = onDuplicateSelected,
                            onDeleteSelected = onDeleteSelected
                        )
                    }

                    // -----------------------------------------------------------------
                    // TAB 2: "প্রজেক্ট" (Templates, Saved Projects & Snapshots)
                    // -----------------------------------------------------------------
                    2 -> {
                        WorkspaceProjectsSubTab(
                            savedProjects = savedProjects,
                            onCreateNewProject = onCreateNewProject,
                            onOpenSnapshots = { showSnapshotsDialog = true },
                            onSelectTemplate = onSelectTemplate,
                            onOpenSavedProject = onOpenSavedProject,
                            onDuplicateSavedProject = onDuplicateSavedProject,
                            onDeleteSavedProject = onDeleteSavedProject,
                            onBackToProjects = onBackToProjects
                        )
                    }

                    // -----------------------------------------------------------------
                    // TAB 3: "JSON" (Live Two-Way Synced JSON5 Editor)
                    // -----------------------------------------------------------------
                    3 -> {
                        WorkspaceJsonSubTab(
                            codeText = codeText,
                            codeError = codeError,
                            onCodeChanged = onCodeChanged,
                            onAskAgentToFix = onAskAgentToFix,
                            onSwitchTab = onSwitchTab
                        )
                    }
                }
            }
        }
    }

    // Rename Project Dialog
    if (showRenameDialog) {
        var draftName by remember(project.meta.title) { mutableStateOf(project.meta.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = EditorColors.Panel,
            title = {
                Text(
                    text = BnStrings.RENAME_PROJECT,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    color = EditorColors.TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    colors = editorTextFieldColors()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameProject(draftName)
                    showRenameDialog = false
                }) {
                    Text(BnStrings.SAVE, fontFamily = HindSiliguriFamily, color = EditorColors.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(BnStrings.CANCEL, fontFamily = HindSiliguriFamily, color = EditorColors.TextSecondary)
                }
            }
        )
    }

    // Version History Snapshots Dialog
    if (showSnapshotsDialog) {
        var snapName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSnapshotsDialog = false },
            containerColor = EditorColors.Panel,
            title = {
                Text(
                    text = BnStrings.SNAPSHOTS,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    color = EditorColors.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = snapName,
                            onValueChange = { snapName = it },
                            placeholder = { Text("স্নাপশটের নাম...", fontFamily = HindSiliguriFamily, fontSize = 12.sp) },
                            singleLine = true,
                            colors = editorTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            onCreateSnapshot(snapName)
                            snapName = ""
                        }) {
                            Text("সংরক্ষণ", fontFamily = HindSiliguriFamily, color = EditorColors.Accent)
                        }
                    }

                    if (snapshots.isEmpty()) {
                        Text(
                            text = "এখনো কোনো স্নাপশট সংরক্ষণ করা হয়নি",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 12.sp,
                            color = EditorColors.TextSecondary
                        )
                    } else {
                        snapshots.take(6).forEach { snap ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EditorColors.Panel2)
                                    .clickable {
                                        onRestoreSnapshot(snap)
                                        showSnapshotsDialog = false
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = EditorColors.Accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = snap.nameBn,
                                    fontFamily = HindSiliguriFamily,
                                    fontSize = 13.sp,
                                    color = EditorColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "ফিরিয়ে আনুন",
                                    fontFamily = HindSiliguriFamily,
                                    fontSize = 11.sp,
                                    color = EditorColors.Accent
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSnapshotsDialog = false }) {
                    Text("বন্ধ করুন", fontFamily = HindSiliguriFamily, color = EditorColors.TextSecondary)
                }
            }
        )
    }
}

/**
 * Custom Gold Progress Bar & Interactive Timeline Slider matching Reference Screenshot 1.
 */
@Composable
private fun StudioGoldTimelineSlider(
    currentTimeSec: Float,
    totalDurationSec: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (currentTimeSec / totalDurationSec.coerceAtLeast(0.5f)).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .pointerInput(totalDurationSec) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeek(frac * totalDurationSec)
                }
            }
            .pointerInput(totalDurationSec) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeek(frac * totalDurationSec)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackHeight = 7.dp.toPx()
            val thumbRadius = 8.dp.toPx()
            val usableWidth = (size.width - thumbRadius * 2).coerceAtLeast(1f)
            val thumbX = thumbRadius + usableWidth * progress
            val centerY = size.height / 2f

            // Inactive Track (#2A3B33)
            drawRoundRect(
                color = Color(0xFF2A3B33),
                topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
                size = Size(usableWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )

            // Active Gold Track (#D9B437)
            val activeWidth = (thumbX - thumbRadius).coerceAtLeast(0f)
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = EditorColors.Accent,
                    topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
                    size = Size(activeWidth, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                )
            }

            // Gold Thumb Circle (#D9B437)
            drawCircle(
                color = EditorColors.Accent,
                radius = thumbRadius,
                center = Offset(thumbX, centerY)
            )
        }
    }
}

@Composable
private fun SceneQuickActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(EditorColors.Panel2)
            .border(1.dp, EditorColors.Line, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EditorColors.Accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = EditorColors.TextPrimary
        )
    }
}

/**
 * Colored Multi-Track Timeline harmonized with the Dark Green & Gold theme.
 */
@Composable
private fun EditorTimelineSection(
    project: Project,
    currentTimeSec: Float,
    selectedLayerId: String?,
    onSeek: (Float) -> Unit,
    onSelectLayer: (String?) -> Unit,
    onUpdateLayerWindow: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDur = project.totalDuration.coerceAtLeast(1f)
    val firstScene = project.scenes.firstOrNull()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .pointerInput(totalDur) {
                detectTapGestures { tapOffset ->
                    val frac = (tapOffset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeek(frac * totalDur)
                }
            }
            .pointerInput(totalDur) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeek(frac * totalDur)
                }
            }
    ) {
        val timelineWidthDp = maxWidth
        val timelineWidthPx = with(density) { timelineWidthDp.toPx().coerceAtLeast(1f) }

        Column(modifier = Modifier.fillMaxSize()) {
            // Ruler row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val step = (totalDur / 5f).coerceAtLeast(1f)
                for (i in 0..5) {
                    val sec = (i * step).roundToInt()
                    Text(
                        text = "${BnStrings.toBnDigits(sec)}s",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 11.sp,
                        color = EditorColors.TextHint
                    )
                }
            }

            // Tracks Stack
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TimelineClipBar(
                    label = firstScene?.name ?: "ব্যাকগ্রাউন্ড",
                    startFrac = 0f,
                    endFrac = 0.95f,
                    trackColor = EditorColors.Panel3,
                    textColor = EditorColors.TextPrimary,
                    isSelected = false,
                    timelineWidthPx = timelineWidthPx,
                    onClick = { onSelectLayer(null) }
                )

                firstScene?.layers?.forEach { layer ->
                    val sFrac = (layer.start / totalDur).coerceIn(0f, 0.95f)
                    val eFrac = (layer.end / totalDur).coerceIn(sFrac + 0.08f, 1f)
                    val (bgColor, txtColor) = when (layer.type) {
                        "text", "counter", "codeblock" -> EditorColors.Accent to EditorColors.Bg
                        "icon", "shape" -> EditorColors.Green to EditorColors.Bg
                        else -> EditorColors.Violet to Color.White
                    }
                    val isSelected = layer.id == selectedLayerId

                    TimelineClipBar(
                        label = layer.name.ifBlank { layer.text.ifBlank { layer.id } },
                        startFrac = sFrac,
                        endFrac = eFrac,
                        trackColor = bgColor,
                        textColor = txtColor,
                        isSelected = isSelected,
                        timelineWidthPx = timelineWidthPx,
                        onClick = { onSelectLayer(layer.id) },
                        onDragStartEdge = { deltaFrac ->
                            val newStart = ((sFrac + deltaFrac) * totalDur).coerceIn(0f, layer.end - 0.4f)
                            onUpdateLayerWindow(layer.id, newStart, layer.end)
                        },
                        onDragEndEdge = { deltaFrac ->
                            val newEnd = ((eFrac + deltaFrac) * totalDur).coerceIn(layer.start + 0.4f, totalDur)
                            onUpdateLayerWindow(layer.id, layer.start, newEnd)
                        }
                    )
                }

                project.audio.forEach { clip ->
                    val sFrac = (clip.start / totalDur).coerceIn(0f, 0.92f)
                    val eFrac = ((clip.start + clip.duration) / totalDur).coerceIn(sFrac + 0.1f, 1f)
                    TimelineClipBar(
                        label = clip.name,
                        startFrac = sFrac,
                        endFrac = eFrac,
                        trackColor = EditorColors.Pink,
                        textColor = Color.White,
                        isSelected = false,
                        timelineWidthPx = timelineWidthPx,
                        onClick = {}
                    )
                }
            }
        }

        val playheadFrac = (currentTimeSec / totalDur).coerceIn(0f, 1f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val px = size.width * playheadFrac
            val topY = 18.dp.toPx()
            drawCircle(
                color = EditorColors.Accent,
                radius = 5.dp.toPx(),
                center = Offset(px, topY)
            )
            drawLine(
                color = EditorColors.Accent,
                start = Offset(px, topY),
                end = Offset(px, size.height),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

@Composable
private fun TimelineClipBar(
    label: String,
    startFrac: Float,
    endFrac: Float,
    trackColor: Color,
    textColor: Color,
    isSelected: Boolean,
    timelineWidthPx: Float,
    onClick: () -> Unit,
    onDragStartEdge: ((Float) -> Unit)? = null,
    onDragEndEdge: ((Float) -> Unit)? = null
) {
    val density = LocalDensity.current
    val leftOffsetPx = (timelineWidthPx * startFrac).roundToInt()
    val barWidthDp = with(density) {
        ((timelineWidthPx * (endFrac - startFrac)).coerceAtLeast(48f)).toDp()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(leftOffsetPx, 0) }
                .width(barWidthDp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(trackColor)
                .then(
                    if (isSelected) {
                        Modifier.border(1.8.dp, EditorColors.TextPrimary, RoundedCornerShape(6.dp))
                    } else Modifier
                )
                .clickable { onClick() }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = label,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (onDragStartEdge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(14.dp)
                        .fillMaxHeight()
                        .pointerInput(timelineWidthPx) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                onDragStartEdge(dragAmount / timelineWidthPx)
                            }
                        }
                )
            }
            if (onDragEndEdge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(14.dp)
                        .fillMaxHeight()
                        .pointerInput(timelineWidthPx) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                onDragEndEdge(dragAmount / timelineWidthPx)
                            }
                        }
                )
            }
        }
    }
}

private data class ToolbarActionItem(
    val id: String,
    val labelBn: String,
    val icon: ImageVector
)

@Composable
private fun EditorBottomToolbar(
    hasSelectedLayer: Boolean,
    activeToolPanel: String?,
    onClearSelection: () -> Unit,
    onSelectTool: (String) -> Unit
) {
    val items = remember(hasSelectedLayer) {
        if (hasSelectedLayer) {
            listOf(
                ToolbarActionItem("color", BnStrings.CTX_COLOR, Icons.Outlined.Palette),
                ToolbarActionItem("font", BnStrings.CTX_FONT, Icons.Outlined.TextFields),
                ToolbarActionItem("size", BnStrings.CTX_SIZE, Icons.Outlined.OpenWith),
                ToolbarActionItem("anim", BnStrings.CTX_ANIMATION, Icons.Outlined.AutoFixHigh),
                ToolbarActionItem("effect", BnStrings.CTX_EFFECT, Icons.Outlined.AutoAwesome),
                ToolbarActionItem("ai", BnStrings.CTX_AI, Icons.Outlined.Animation),
                ToolbarActionItem("layer", BnStrings.CTX_LAYER, Icons.Outlined.Layers),
                ToolbarActionItem("copy_action", BnStrings.CTX_COPY, Icons.Outlined.ContentCopy),
                ToolbarActionItem("delete_action", BnStrings.CTX_DELETE, Icons.Outlined.Delete)
            )
        } else {
            listOf(
                ToolbarActionItem("code_tab", BnStrings.TOOL_CODE, Icons.Outlined.Code),
                ToolbarActionItem("agent_tab", BnStrings.TOOL_AGENT, Icons.Outlined.AutoAwesome),
                ToolbarActionItem("text", BnStrings.TOOL_TEXT, Icons.Outlined.TextFields),
                ToolbarActionItem("shape", BnStrings.TOOL_SHAPE, Icons.Outlined.Category),
                ToolbarActionItem("color", BnStrings.TOOL_COLOR, Icons.Outlined.Palette),
                ToolbarActionItem("font", BnStrings.TOOL_FONT, Icons.Outlined.TextFields),
                ToolbarActionItem("anim", BnStrings.TOOL_ANIMATION, Icons.Outlined.AutoFixHigh),
                ToolbarActionItem("effect", BnStrings.TOOL_EFFECT, Icons.Outlined.AutoAwesome),
                ToolbarActionItem("audio", BnStrings.TOOL_AUDIO, Icons.Outlined.MusicNote),
                ToolbarActionItem("asset_tab", BnStrings.TOOL_ASSET, Icons.Outlined.Folder)
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasSelectedLayer) {
            IconButton(
                onClick = onClearSelection,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("deselect_layer_chevron")
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "পিছনে",
                    tint = EditorColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        items.forEach { item ->
            val isActive = activeToolPanel == item.id
            val tint = if (isActive) EditorColors.Accent else EditorColors.TextPrimary
            Column(
                modifier = Modifier
                    .width(60.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isActive) EditorColors.Panel3 else Color.Transparent)
                    .clickable { onSelectTool(item.id) }
                    .padding(vertical = 4.dp)
                    .testTag("toolbar_${item.id}"),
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
                    fontSize = 10.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    color = tint,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Modal Dialog shown whenever the user taps "+ নতুন প্রজেক্ট" anywhere in the app.
 * Lets the user select the video aspect ratio / size (৯:১৬, ১৬:৯, ১:১, ৪:৫, ৪:৩, ২১:৯),
 * optional project name, and initial video duration, then creates a 100% clean blank project
 * without any pre-populated demo content.
 */
@Composable
fun NewProjectSizeDialog(
    defaultProjectNumber: Int,
    onCreateBlankProject: (ratioCode: String, customTitle: String, durationSec: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedRatioCode by remember { mutableStateOf("৯:১৬") }
    var projectTitle by remember(defaultProjectNumber) {
        mutableStateOf("নতুন প্রজেক্ট ${BnStrings.toBnDigits(defaultProjectNumber)}")
    }
    var selectedDurationSec by remember { mutableIntStateOf(30) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EditorColors.Panel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "নতুন প্রজেক্টের ভিডিও সাইজ নির্বাচন করুন",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = EditorColors.TextPrimary
                )
                Text(
                    text = "কোন সাইজের ভিডিও বানাতে চান তা বেছে নিন। নতুন প্রজেক্টে কোনো ডেমো থাকবে না—সম্পূর্ণ খালি ক্যানভাস থেকে শুরু হবে।",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = EditorColors.TextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Project Title Input
                OutlinedTextField(
                    value = projectTitle,
                    onValueChange = { projectTitle = it },
                    label = {
                        Text(
                            text = "প্রজেক্টের নাম",
                            fontFamily = HindSiliguriFamily
                        )
                    },
                    singleLine = true,
                    colors = editorTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_project_title_input")
                )

                // Initial Duration Selection Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "প্রাথমিক ভিডিওর দৈর্ঘ্য",
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = EditorColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 15, 30, 60).forEach { sec ->
                            val isSelectedDur = selectedDurationSec == sec
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelectedDur) EditorColors.Accent else EditorColors.Panel2)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelectedDur) EditorColors.Accent else EditorColors.Line,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedDurationSec = sec }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${BnStrings.toBnDigits(sec)} সে.",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = if (isSelectedDur) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = if (isSelectedDur) EditorColors.Bg else EditorColors.TextPrimary
                                )
                            }
                        }
                    }
                }

                // Video Aspect Ratio / Size Options
                Text(
                    text = "ভিডিওর আকার (Aspect Ratio)",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = EditorColors.TextSecondary
                )

                BuiltInAssets.videoSizePresets.forEach { preset ->
                    val isSelected = selectedRatioCode == preset.ratioCode
                    val aspectFloat = preset.width.toFloat() / preset.height.toFloat().coerceAtLeast(1f)
                    val boxW = if (aspectFloat >= 1f) 34.dp else (34.dp * aspectFloat).coerceAtLeast(18.dp)
                    val boxH = if (aspectFloat <= 1f) 34.dp else (34.dp / aspectFloat).coerceAtLeast(16.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) EditorColors.Panel3 else EditorColors.Panel2)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) EditorColors.Accent else EditorColors.Line,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedRatioCode = preset.ratioCode }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("new_project_size_${preset.ratioCode}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Visual proportional frame preview box
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = boxW, height = boxH)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isSelected) EditorColors.Accent.copy(alpha = 0.22f)
                                        else EditorColors.Bg
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) EditorColors.Accent else EditorColors.TextSecondary,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.titleBn,
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isSelected) EditorColors.Accent else EditorColors.TextPrimary
                            )
                            Text(
                                text = preset.platformHintBn,
                                fontFamily = HindSiliguriFamily,
                                fontSize = 11.sp,
                                color = EditorColors.TextSecondary
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "নির্বাচিত",
                                tint = EditorColors.Accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreateBlankProject(selectedRatioCode, projectTitle, selectedDurationSec)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Accent,
                    contentColor = EditorColors.Bg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("confirm_new_project_size_button")
            ) {
                Text(
                    text = "সাইজ নির্বাচন করে নতুন প্রজেক্ট শুরু করুন ($selectedRatioCode)",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = BnStrings.CANCEL,
                    fontFamily = HindSiliguriFamily,
                    color = EditorColors.TextSecondary
                )
            }
        }
    )
}

@Composable
private fun WorkspaceSceneSubTab(
    project: Project,
    currentTimeSec: Float,
    selectedLayerId: String?,
    currentRatioCode: String,
    onAddTextLayer: (String) -> Unit,
    onAddShapeLayer: (String) -> Unit,
    onAddAudioClip: (String, String) -> Unit,
    onSwitchTab: (MainTab) -> Unit,
    onSeek: (Float) -> Unit,
    onSelectLayer: (String?) -> Unit,
    onUpdateLayerById: (String, (SceneLayer) -> SceneLayer) -> Unit,
    onOpenToolPanel: (String?) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick Add Elements Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SceneQuickActionButton(
                label = "+ নতুন লেখা",
                icon = Icons.Outlined.TextFields,
                onClick = { onAddTextLayer("নতুন বাংলা লেখা") }
            )
            SceneQuickActionButton(
                label = "+ শেপ",
                icon = Icons.Outlined.Category,
                onClick = { onAddShapeLayer("roundedCard") }
            )
            SceneQuickActionButton(
                label = "+ অডিও ইফেক্ট",
                icon = Icons.Outlined.MusicNote,
                onClick = { onAddAudioClip("sfx:whoosh", "হুশ সাউন্ড") }
            )
            SceneQuickActionButton(
                label = "অ্যাসেট লাইব্রেরি",
                icon = Icons.Outlined.Folder,
                onClick = { onSwitchTab(MainTab.ASSETS) }
            )
        }

        // Multi-Track Timeline inside Scene Tab
        Text(
            text = "টাইমলাইন ও দৃশ্যের সময়কাল (${BnStrings.formatTimeBn(project.totalDuration)})",
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = EditorColors.TextSecondary
        )

        EditorTimelineSection(
            project = project,
            currentTimeSec = currentTimeSec,
            selectedLayerId = selectedLayerId,
            onSeek = onSeek,
            onSelectLayer = onSelectLayer,
            onUpdateLayerWindow = { layerId, newStart, newEnd ->
                onUpdateLayerById(layerId) { l ->
                    l.copy(start = newStart, end = newEnd)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(EditorColors.Panel2)
                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
        )

        // Scene Layers List with Direct Edit Controls
        Text(
            text = "দৃশ্যের এলিমেন্ট ও লেয়ার তালিকা (ট্যাপ করে এডিট করুন)",
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = EditorColors.TextSecondary
        )

        val allLayers = project.scenes.firstOrNull()?.layers.orEmpty()
        if (allLayers.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "নতুন খালি প্রজেক্ট প্রস্তুত ($currentRatioCode • ${BnStrings.toBnDigits(project.meta.width)}×${BnStrings.toBnDigits(project.meta.height)} px)",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EditorColors.Accent
                )
                Text(
                    text = "এই নতুন প্রজেক্টে কোনো ডেমো রাখা হয়নি। আপনার নিজের মতো কাজ শুরু করতে উপরে '+ নতুন লেখা' বা '+ শেপ' চাপুন, অথবা 'AI দিয়ে বানান' ট্যাবে গিয়ে ভিডিওর স্ক্রিপ্ট তৈরি করুন।",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = EditorColors.TextSecondary
                )
            }
        }

        allLayers.forEach { layer ->
            val isSelected = layer.id == selectedLayerId
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Panel2)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) EditorColors.Accent else EditorColors.Line,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectLayer(layer.id) }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = layer.name.ifBlank { layer.id },
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (isSelected) EditorColors.Accent else EditorColors.TextPrimary
                        )
                        Text(
                            text = "ধরন: ${layer.type} • সময়: ${BnStrings.formatTimeBn(layer.start)} - ${BnStrings.formatTimeBn(layer.end)}",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 11.sp,
                            color = EditorColors.TextSecondary
                        )
                    }

                    IconButton(
                        onClick = {
                            onSelectLayer(layer.id)
                            onOpenToolPanel(if (layer.type == "text") "text" else "color")
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "এডিট",
                            tint = EditorColors.Accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            onSelectLayer(layer.id)
                            onDuplicateSelected()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "কপি",
                            tint = EditorColors.TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            onSelectLayer(layer.id)
                            onDeleteSelected()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "মুছুন",
                            tint = EditorColors.Red,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Inline Text Editor if this is a text layer
                if (layer.type == "text") {
                    OutlinedTextField(
                        value = layer.text,
                        onValueChange = { updatedText ->
                            onUpdateLayerById(layer.id) { l ->
                                l.copy(text = updatedText, name = updatedText.take(16).ifBlank { l.name })
                            }
                        },
                        label = { Text("দৃশ্যের লেখা পরিবর্তন করুন", fontFamily = HindSiliguriFamily, fontSize = 11.sp) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceProjectsSubTab(
    savedProjects: List<ProjectEntity>,
    onCreateNewProject: () -> Unit,
    onOpenSnapshots: () -> Unit,
    onSelectTemplate: (Project) -> Unit,
    onOpenSavedProject: (ProjectEntity) -> Unit,
    onDuplicateSavedProject: (ProjectEntity) -> Unit,
    onDeleteSavedProject: (String) -> Unit,
    onBackToProjects: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCreateNewProject,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Accent,
                    contentColor = EditorColors.Bg
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(BnStrings.NEW_PROJECT, fontFamily = HindSiliguriFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Button(
                onClick = onOpenSnapshots,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Panel2,
                    contentColor = EditorColors.TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(42.dp)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(8.dp))
            ) {
                Icon(Icons.Outlined.History, contentDescription = null, tint = EditorColors.Accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(BnStrings.SNAPSHOTS, fontFamily = HindSiliguriFamily, fontSize = 12.sp)
            }
        }

        // Ready Templates Horizontal Row
        Text(
            text = "${BnStrings.TEMPLATE_GALLERY} (${BnStrings.toBnDigits(BuiltInAssets.templates.size)}টি রেডি টেমপ্লেট)",
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = EditorColors.TextSecondary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BuiltInAssets.templates.forEach { tpl ->
                Column(
                    modifier = Modifier
                        .width(138.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                        .clickable { onSelectTemplate(tpl.project) }
                        .padding(10.dp)
                ) {
                    Text(
                        text = tpl.titleBn,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EditorColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tpl.categoryBn} • ${tpl.ratioLabelBn}",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 11.sp,
                        color = EditorColors.Accent
                    )
                }
            }
        }

        // Saved Projects List
        Text(
            text = BnStrings.RECENT_PROJECTS,
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = EditorColors.TextSecondary
        )

        savedProjects.forEach { projEntity ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                    .clickable { onOpenSavedProject(projEntity) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = projEntity.title,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = EditorColors.TextPrimary
                    )
                    Text(
                        text = "${BnStrings.toBnDigits(projEntity.width)}x${BnStrings.toBnDigits(projEntity.height)} • ${BnStrings.formatTimeBn(projEntity.duration)}",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 11.sp,
                        color = EditorColors.TextSecondary
                    )
                }
                IconButton(onClick = { onDuplicateSavedProject(projEntity) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "কপি", tint = EditorColors.TextSecondary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = { onDeleteSavedProject(projEntity.id) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = EditorColors.Red, modifier = Modifier.size(18.dp))
                }
            }
        }

        Text(
            text = "পূর্ণ প্রজেক্ট ও ব্যাকআপ ম্যানেজার খুলুন →",
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = EditorColors.Accent,
            modifier = Modifier
                .clickable { onBackToProjects() }
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun WorkspaceJsonSubTab(
    codeText: String,
    codeError: ParseResult.Error?,
    onCodeChanged: (String, Int?) -> Unit,
    onAskAgentToFix: () -> Unit,
    onSwitchTab: (MainTab) -> Unit
) {
    var tfValue by remember(codeText) {
        mutableStateOf(
            TextFieldValue(
                text = codeText,
                selection = TextRange(codeText.length.coerceAtMost(120))
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (codeError == null) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = EditorColors.Green,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = BnStrings.CODE_VALID,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = EditorColors.Green,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = EditorColors.Red,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = codeError.messageBn,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = EditorColors.Red,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = BnStrings.ASK_AGENT_TO_FIX,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = EditorColors.Accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EditorColors.Panel2)
                        .clickable { onAskAgentToFix() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Text(
                text = "পূর্ণ স্ক্রিন কোড →",
                fontFamily = HindSiliguriFamily,
                fontSize = 12.sp,
                color = EditorColors.Accent,
                modifier = Modifier.clickable { onSwitchTab(MainTab.CODE) }
            )
        }

        // Inline JSON5 Code Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(EditorColors.Panel2)
                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            BasicTextField(
                value = tfValue.copy(
                    annotatedString = remember(tfValue.text) { highlightJsonSyntax(tfValue.text) }
                ),
                onValueChange = { newVal ->
                    tfValue = newVal
                    val cursorOffset = newVal.selection.start.coerceIn(0, newVal.text.length)
                    val cursorLine = newVal.text.take(cursorOffset).count { it == '\n' } + 1
                    onCodeChanged(newVal.text, cursorLine)
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = EditorColors.CodeKey
                ),
                cursorBrush = SolidColor(EditorColors.Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_json_code_editor")
            )
        }

        // Quick JSON Bracket Tokens Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val quickTokens = listOf("{ }" to "{\n  \n}", "[ ]" to "[]", "\" \"" to "\"\"", ":" to ": ", "," to ",")
            quickTokens.forEach { (label, insertStr) ->
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Line, RoundedCornerShape(8.dp))
                        .clickable {
                            val sel = tfValue.selection.start.coerceIn(0, tfValue.text.length)
                            val updatedText = tfValue.text.substring(0, sel) + insertStr + tfValue.text.substring(sel)
                            tfValue = TextFieldValue(
                                text = updatedText,
                                selection = TextRange((sel + insertStr.length).coerceAtMost(updatedText.length))
                            )
                            onCodeChanged(updatedText, null)
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EditorColors.TextPrimary
                    )
                }
            }
        }
    }
}


