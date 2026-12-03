package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agent.AiProviderConfig
import com.example.agent.AiProviderEngine
import com.example.data.ProjectEntity
import com.example.engine.BuiltInAssets
import com.example.engine.CanvasRenderer
import com.example.engine.Project
import com.example.engine.SceneJsonParser
import com.example.i18n.BnStrings
import com.example.ui.components.BrandLogo
import com.example.ui.components.InteractivePreviewCanvas
import com.example.ui.theme.AppFontRegistry
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

/**
 * Section 4.7 & Section 6a (#3 Template gallery with live moving thumbnails, #7 Onboarding tour, #8 Backup/Restore):
 * Projects Home Screen (প্রজেক্ট).
 */
@Composable
fun ProjectsHomeScreen(
    savedProjects: List<ProjectEntity>,
    announcementBanner: String,
    onCreateNewProject: () -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onDuplicateProject: (ProjectEntity) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSelectTemplate: (Project) -> Unit,
    onExportAllBackup: suspend () -> String,
    onImportJsonOrBackup: (String) -> Unit,
    onOpenOnboarding: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var previewTimeSec by remember { mutableFloatStateOf(2.6f) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row with Brand Logo, Title, Onboarding Tour & Backup Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogo(size = 38.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = BnStrings.APP_NAME,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = EditorColors.TextPrimary
                    )
                    Text(
                        text = BnStrings.APP_SUBTITLE,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 12.sp,
                        color = EditorColors.TextSecondary
                    )
                }
                IconButton(onClick = onOpenOnboarding) {
                    Icon(
                        imageVector = Icons.Outlined.HelpOutline,
                        contentDescription = BnStrings.ONBOARDING_TOUR,
                        tint = EditorColors.Accent
                    )
                }
            }
        }

        if (announcementBanner.isNotBlank()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Accent, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = announcementBanner,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.Accent
                    )
                }
            }
        }

        // Big "নতুন প্রজেক্ট" Accent Button + Backup / Import Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onCreateNewProject,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorColors.Accent,
                        contentColor = EditorColors.Bg
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("new_project_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = BnStrings.NEW_PROJECT,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                            .clickable {
                                scope.launch {
                                    val json = onExportAllBackup()
                                    clipboard.setText(AnnotatedString(json))
                                    onShowToast("সব প্রজেক্ট ব্যাকআপ JSON ক্লিপবোর্ডে কপি হয়েছে")
                                }
                            }
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = EditorColors.Accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(BnStrings.BACKUP_ALL, fontFamily = HindSiliguriFamily, fontSize = 12.sp, color = EditorColors.TextPrimary)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                            .clickable { showImportDialog = true }
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = EditorColors.Pink, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(BnStrings.RESTORE_BACKUP, fontFamily = HindSiliguriFamily, fontSize = 12.sp, color = EditorColors.TextPrimary)
                    }
                }
            }
        }

        // Template Gallery (13 Complete Project JSON Templates with Live Moving Thumbnails)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${BnStrings.TEMPLATE_GALLERY} (${BnStrings.toBnDigits(BuiltInAssets.templates.size)}টি রেডি টেমপ্লেট)",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = EditorColors.TextPrimary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BuiltInAssets.templates.forEach { tpl ->
                        Column(
                            modifier = Modifier
                                .width(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                                .clickable { onSelectTemplate(tpl.project) }
                                .padding(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EditorColors.Bg)
                            ) {
                                InteractivePreviewCanvas(
                                    project = tpl.project,
                                    currentTimeSec = previewTimeSec % tpl.project.totalDuration.coerceAtLeast(1f),
                                    isPlaying = true,
                                    selectedLayerId = null,
                                    showSelectionOverlay = false,
                                    onAdvanceFrame = { delta ->
                                        previewTimeSec = (previewTimeSec + delta * 0.25f) % 10f
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(EditorColors.Panel2)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = tpl.ratioLabelBn,
                                        fontFamily = HindSiliguriFamily,
                                        fontSize = 10.sp,
                                        color = EditorColors.Accent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tpl.titleBn,
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = EditorColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tpl.categoryBn,
                                fontFamily = HindSiliguriFamily,
                                fontSize = 11.sp,
                                color = EditorColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Recent Projects List with Live Thumbnails
        item {
            Text(
                text = BnStrings.RECENT_PROJECTS,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = EditorColors.TextPrimary
            )
        }

        items(savedProjects, key = { it.id }) { projEntity ->
            val parsedProj = remember(projEntity.jsonContent) {
                (SceneJsonParser.parseAndValidate(projEntity.jsonContent) as? com.example.engine.ParseResult.Success)?.project
                    ?: BuiltInAssets.defaultHookProject()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                    .clickable { onOpenProject(projEntity) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 84.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorColors.Bg)
                ) {
                    InteractivePreviewCanvas(
                        project = parsedProj,
                        currentTimeSec = 2.5f,
                        isPlaying = false,
                        selectedLayerId = null,
                        showSelectionOverlay = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = projEntity.title,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EditorColors.TextPrimary
                    )
                    Text(
                        text = "${BnStrings.toBnDigits(projEntity.width)}x${BnStrings.toBnDigits(projEntity.height)} • ${BnStrings.formatTimeBn(projEntity.duration)}",
                        fontFamily = HindSiliguriFamily,
                        fontSize = 12.sp,
                        color = EditorColors.TextSecondary
                    )
                }

                IconButton(onClick = { onDuplicateProject(projEntity) }) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "কপি",
                        tint = EditorColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = { onDeleteProject(projEntity.id) }) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "মুছুন",
                        tint = EditorColors.Red,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = EditorColors.Panel,
            title = {
                Text(
                    text = "JSON বা ব্যাকআপ পেস্ট করুন",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    color = EditorColors.TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("এখানে JSON কোড পেস্ট করুন...", fontFamily = HindSiliguriFamily) },
                    colors = editorTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (importText.isNotBlank()) {
                        onImportJsonOrBackup(importText)
                        showImportDialog = false
                    }
                }) {
                    Text("ইমপোর্ট করুন", fontFamily = HindSiliguriFamily, color = EditorColors.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(BnStrings.CANCEL, fontFamily = HindSiliguriFamily, color = EditorColors.TextSecondary)
                }
            }
        )
    }
}

/**
 * Section 13: Built-in Assets Screen (অ্যাসেট).
 * Lists all 12 Colour Palettes, 18 Searchable Icons with Bengali categories, 14 Shapes,
 * 21 Bengali & Latin Fonts, 14 Synthesized WebAudio Sound Effects & Music Beds, and User Photo Picker uploads.
 */
@Composable
fun AssetsLibraryScreen(
    onApplyPaletteColor: (String) -> Unit,
    onAddIcon: (String, String) -> Unit,
    onAddShape: (String) -> Unit,
    onAddAudio: (String, String) -> Unit,
    onSwitchToEditor: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var activeCategory by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    val categories = listOf("আইকন", "শেপ", "রঙ প্যালেট", "সাউন্ড ও মিউজিক", "বাংলা ফন্ট", "আপলোড")

    // Zero-permission Android Photo Picker (compliant with Google Play policy)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onShowToast("ছবি অ্যাসেট হিসেবে যুক্ত হয়েছে")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
    ) {
        // Category Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorColors.Panel)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEachIndexed { idx, title ->
                val selected = activeCategory == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) EditorColors.Accent else EditorColors.Panel2)
                        .clickable { activeCategory = idx }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (selected) EditorColors.Bg else EditorColors.TextPrimary
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(EditorColors.Line))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeCategory) {
                0 -> {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("আইকন বা ক্যাটাগরি খুঁজুন (যেমন: মিডিয়া, প্রযুক্তি)...", fontFamily = HindSiliguriFamily) },
                            singleLine = true,
                            colors = editorTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val filteredIcons = BuiltInAssets.icons.filter {
                        searchQuery.isBlank() ||
                            it.labelBn.contains(searchQuery, ignoreCase = true) ||
                            it.categoryBn.contains(searchQuery, ignoreCase = true) ||
                            it.id.contains(searchQuery, ignoreCase = true)
                    }
                    items(filteredIcons, key = { it.id }) { iconItem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddIcon(iconItem.id, iconItem.labelBn)
                                    onSwitchToEditor()
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EditorColors.Accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = iconItem.id.take(2).uppercase(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = EditorColors.Bg
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = iconItem.labelBn,
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = EditorColors.TextPrimary
                                )
                                Text(
                                    text = "${iconItem.categoryBn} • ${iconItem.id}",
                                    fontFamily = HindSiliguriFamily,
                                    fontSize = 12.sp,
                                    color = EditorColors.TextSecondary
                                )
                            }
                            Text(
                                text = "যুক্ত করুন",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.Accent
                            )
                        }
                    }
                }
                1 -> {
                    items(BuiltInAssets.shapes, key = { it.id }) { shapeItem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddShape(shapeItem.id)
                                    onSwitchToEditor()
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = shapeItem.labelBn,
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = EditorColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "দৃশ্যে যোগ করুন",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.Accent
                            )
                        }
                    }
                }
                2 -> {
                    items(BuiltInAssets.colorPalettes, key = { it.name }) { pal ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "${pal.nameBn} (${pal.name})",
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = EditorColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pal.colors.forEach { hex ->
                                    val c = Color(CanvasRenderer.parseColorSafe(hex, android.graphics.Color.WHITE))
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(1.dp, EditorColors.Line, CircleShape)
                                            .clickable {
                                                onApplyPaletteColor(hex)
                                                onShowToast("রঙ নির্বাচন করা হয়েছে: $hex")
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
                3 -> {
                    items(BuiltInAssets.soundEffects, key = { it.first }) { (src, labelBn) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                .clickable { onAddAudio(src, labelBn) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = EditorColors.Green,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = labelBn,
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = EditorColors.TextPrimary
                                )
                                Text(
                                    text = src,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = EditorColors.TextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = "শুনুন ও যোগ করুন",
                                tint = EditorColors.Accent
                            )
                        }
                    }
                }
                4 -> {
                    items(AppFontRegistry.builtInFonts, key = { it.name }) { fontInfo ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = if (fontInfo.isBengali) fontInfo.sampleBn else fontInfo.sampleEn,
                                fontFamily = fontInfo.composeFamily,
                                fontSize = 18.sp,
                                color = EditorColors.TextPrimary
                            )
                            Text(
                                text = fontInfo.name,
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.Accent
                            )
                        }
                    }
                }
                5 -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "নিজস্ব ছবি গ্যালারি থেকে যুক্ত করুন",
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = EditorColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EditorColors.Accent,
                                    contentColor = EditorColors.Bg
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "ছবি নির্বাচন করুন",
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings -> Developer Mode -> AI Providers (সেটিংস -> ডেভেলপার মোড -> এআই প্রোভাইডার).
 * Allows end users to configure multiple AI providers, multiple encrypted API keys per provider,
 * API Base URL, and preferred Model ID directly inside the app with Test Connection, Save, and Automatic Failover.
 */
@Composable
fun AiProvidersSettingsScreen(
    providers: List<AiProviderConfig>,
    testStatusMessage: String?,
    developerModeEnabled: Boolean = true,
    activeUserId: String = "default_local_user",
    onToggleDeveloperMode: (Boolean) -> Unit = {},
    onSaveOrUpdateProviderForm: (
        existingId: String?,
        name: String,
        baseUrl: String,
        apiKeys: List<String>,
        modelId: String,
        format: String,
        setAsDefault: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onAddApiKeyToProvider: (providerId: String, newKey: String) -> Unit = { _, _ -> },
    onRemoveApiKeyFromProvider: (providerId: String, keyIndex: Int) -> Unit = { _, _ -> },
    onUpdateProvider: (AiProviderConfig) -> Unit,
    onAddProvider: (AiProviderConfig) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onTestConnection: (AiProviderConfig) -> Unit,
    onLoadModels: (AiProviderConfig) -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    // In-App Provider Configuration Form State (Settings -> Developer Mode -> AI Providers)
    var editingProviderId by remember { mutableStateOf<String?>(null) }
    var formProviderName by remember { mutableStateOf("OpenAI / Custom") }
    var formFormat by remember { mutableStateOf("openai") }
    var formBaseUrl by remember { mutableStateOf("https://api.openai.com/v1") }
    var formPrimaryApiKey by remember { mutableStateOf("") }
    var formExtraApiKeys by remember { mutableStateOf(listOf<String>()) }
    var formExtraKeyDraft by remember { mutableStateOf("") }
    var formModelId by remember { mutableStateOf("gpt-4o") }
    var formSetAsDefault by remember { mutableStateOf(true) }

    fun collectFormApiKeys(): List<String> {
        val splitPrimary = formPrimaryApiKey
            .split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val splitDraft = formExtraKeyDraft
            .split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return (splitPrimary + formExtraApiKeys + splitDraft).distinct()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header: Settings -> Developer Mode -> AI Providers + Admin Panel Button
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "সেটিংস → ডেভেলপার মোড → এআই প্রোভাইডার",
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = EditorColors.TextPrimary
                        )
                        Text(
                            text = "Settings → Developer Mode → AI Providers • ইউজার: $activeUserId",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = EditorColors.Accent
                        )
                    }

                    // Admin Panel Route Button (/admin)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Line, RoundedCornerShape(8.dp))
                            .clickable { onOpenAdminPanel() }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("settings_open_admin_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = EditorColors.Amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = BnStrings.ADMIN_PANEL,
                            fontFamily = HindSiliguriFamily,
                            fontSize = 12.sp,
                            color = EditorColors.TextPrimary
                        )
                    }
                }

                // Developer Mode Toggle Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EditorColors.Panel)
                        .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                        .clickable { onToggleDeveloperMode(!developerModeEnabled) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("developer_mode_toggle_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ডেভেলপার মোড (Developer Mode)",
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = EditorColors.TextPrimary
                        )
                        Text(
                            text = "অ্যাপের ভেতর থেকে নিজস্ব AI Provider, Base URL, একাধিক API Key ও Model ID কনফিগার করুন",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 11.sp,
                            color = EditorColors.TextSecondary
                        )
                    }
                    Checkbox(
                        checked = developerModeEnabled,
                        onCheckedChange = { onToggleDeveloperMode(it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = EditorColors.Accent,
                            checkmarkColor = EditorColors.Bg
                        )
                    )
                }
            }
        }

        // Connection / Failover Status Banner
        if (!testStatusMessage.isNullOrBlank()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Accent, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                        .testTag("provider_test_status_banner")
                ) {
                    Text(
                        text = testStatusMessage,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.Accent
                    )
                }
            }
        }

        // In-App AI Provider Configuration Form inside Developer Mode -> AI Providers
        if (developerModeEnabled) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EditorColors.Panel)
                        .border(1.dp, EditorColors.Accent, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingProviderId == null) {
                                "নতুন AI Provider কনফিগারেশন (In-App Setup)"
                            } else {
                                "AI Provider সম্পাদনা করুন"
                            },
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = EditorColors.Accent,
                            modifier = Modifier.weight(1f)
                        )
                        if (editingProviderId != null) {
                            Text(
                                text = "নতুন ফর্ম",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.Pink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EditorColors.Panel2)
                                    .clickable {
                                        editingProviderId = null
                                        formProviderName = "OpenAI"
                                        formBaseUrl = "https://api.openai.com/v1"
                                        formPrimaryApiKey = ""
                                        formExtraApiKeys = emptyList()
                                        formExtraKeyDraft = ""
                                        formModelId = "gpt-4o"
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Quick Preset Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiProviderEngine.providerPresets.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EditorColors.Panel2)
                                    .border(1.dp, EditorColors.Line, RoundedCornerShape(6.dp))
                                    .clickable {
                                        formProviderName = preset.name
                                        formFormat = preset.format
                                        formBaseUrl = preset.baseUrl
                                        formModelId = preset.model
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = preset.name,
                                    fontFamily = HindSiliguriFamily,
                                    fontSize = 11.sp,
                                    color = EditorColors.Accent
                                )
                            }
                        }
                    }

                    // 1. Provider Name Input
                    OutlinedTextField(
                        value = formProviderName,
                        onValueChange = { formProviderName = it },
                        label = { Text("${BnStrings.PROVIDER_NAME} (Provider Name)", fontFamily = HindSiliguriFamily) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_provider_name")
                    )

                    // 2. API Base URL Input
                    OutlinedTextField(
                        value = formBaseUrl,
                        onValueChange = { formBaseUrl = it },
                        label = { Text("${BnStrings.PROVIDER_BASE_URL} (API Base URL)", fontFamily = HindSiliguriFamily) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_provider_base_url")
                    )

                    // 3. API Key Input + Multi-Key Rotation List
                    OutlinedTextField(
                        value = formPrimaryApiKey,
                        onValueChange = { formPrimaryApiKey = it },
                        label = { Text("${BnStrings.PROVIDER_API_KEY} (API Key - কমা দিয়ে একাধিক দেওয়া যাবে)", fontFamily = HindSiliguriFamily) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = editorTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_provider_api_key")
                    )

                    // Additional API Keys Row for Multi-Key Rotation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = formExtraKeyDraft,
                            onValueChange = { formExtraKeyDraft = it },
                            label = { Text("অতিরিক্ত ব্যাকআপ API Key (ঐচ্ছিক)", fontFamily = HindSiliguriFamily) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = editorTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_provider_extra_api_key")
                        )
                        Button(
                            onClick = {
                                val clean = formExtraKeyDraft.trim()
                                if (clean.isNotBlank()) {
                                    formExtraApiKeys = (formExtraApiKeys + clean).distinct()
                                    formExtraKeyDraft = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorColors.Panel2,
                                contentColor = EditorColors.Accent
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("কী যোগ", fontFamily = HindSiliguriFamily, fontSize = 12.sp)
                        }
                    }

                    if (formExtraApiKeys.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            formExtraApiKeys.forEachIndexed { idx, keyStr ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(EditorColors.Panel2)
                                        .border(1.dp, EditorColors.Line, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "কী #${BnStrings.toBnDigits(idx + 2)}: ${AiProviderEngine.maskApiKey(keyStr)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = EditorColors.Green
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "✕",
                                        fontSize = 11.sp,
                                        color = EditorColors.Red,
                                        modifier = Modifier.clickable {
                                            formExtraApiKeys = formExtraApiKeys.filterIndexed { i, _ -> i != idx }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 4. Model ID Input
                    OutlinedTextField(
                        value = formModelId,
                        onValueChange = { formModelId = it },
                        label = { Text("${BnStrings.PROVIDER_MODEL} (Model ID)", fontFamily = HindSiliguriFamily) },
                        singleLine = true,
                        colors = editorTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_provider_model_id")
                    )

                    // Format & Default Checkbox Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("openai" to "OpenAI Format", "anthropic" to "Anthropic Format").forEach { (fmt, label) ->
                            val selected = formFormat == fmt
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) EditorColors.Accent else EditorColors.Panel2)
                                    .clickable { formFormat = fmt }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = if (selected) EditorColors.Bg else EditorColors.TextPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            modifier = Modifier.clickable { formSetAsDefault = !formSetAsDefault },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = formSetAsDefault,
                                onCheckedChange = { formSetAsDefault = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = EditorColors.Accent,
                                    checkmarkColor = EditorColors.Bg
                                ),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ডিফল্ট প্রোভাইডার",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 12.sp,
                                color = EditorColors.TextPrimary
                            )
                        }
                    }

                    // 5. Test Connection & Save Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val keys = collectFormApiKeys()
                                val draftConfig = AiProviderConfig(
                                    id = editingProviderId ?: "draft-test",
                                    name = formProviderName.trim().ifBlank { "Custom Provider" },
                                    format = formFormat,
                                    baseUrl = formBaseUrl.trim(),
                                    apiKeys = keys,
                                    model = formModelId.trim().ifBlank { "gpt-4o" },
                                    models = listOf(formModelId.trim().ifBlank { "gpt-4o" })
                                )
                                onTestConnection(draftConfig)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorColors.Panel2,
                                contentColor = EditorColors.Accent
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .border(1.dp, EditorColors.Accent, RoundedCornerShape(8.dp))
                                .testTag("btn_form_test_connection")
                        ) {
                            Text(
                                text = "${BnStrings.TEST_CONNECTION} (Test)",
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Button(
                            onClick = {
                                val keys = collectFormApiKeys()
                                onSaveOrUpdateProviderForm(
                                    editingProviderId,
                                    formProviderName,
                                    formBaseUrl,
                                    keys,
                                    formModelId,
                                    formFormat,
                                    formSetAsDefault
                                )
                                editingProviderId = null
                                formPrimaryApiKey = ""
                                formExtraApiKeys = emptyList()
                                formExtraKeyDraft = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorColors.Accent,
                                contentColor = EditorColors.Bg
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("btn_form_save_provider")
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${BnStrings.SAVE} (Save)",
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Section Header: Saved Providers & Automatic Failover Order
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "সংরক্ষিত প্রোভাইডার তালিকা ও স্বয়ংক্রিয় ফেইলওভার (${BnStrings.toBnDigits(providers.size)}টি)",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = EditorColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Saved Provider Cards
        items(providers, key = { it.id }) { provider ->
            ProviderConfigCard(
                provider = provider,
                onUpdate = onUpdateProvider,
                onAddApiKey = { newKey -> onAddApiKeyToProvider(provider.id, newKey) },
                onRemoveApiKey = { idx -> onRemoveApiKeyFromProvider(provider.id, idx) },
                onLoadIntoForm = {
                    editingProviderId = provider.id
                    formProviderName = provider.name
                    formFormat = provider.format
                    formBaseUrl = provider.baseUrl
                    formPrimaryApiKey = provider.apiKey
                    formExtraApiKeys = provider.activeApiKeys.drop(1)
                    formModelId = provider.model
                    formSetAsDefault = provider.isDefault
                },
                onDelete = { onDeleteProvider(provider.id) },
                onTestConnection = { onTestConnection(provider) },
                onLoadModels = { onLoadModels(provider) }
            )
        }
    }
}

@Composable
private fun ProviderConfigCard(
    provider: AiProviderConfig,
    onUpdate: (AiProviderConfig) -> Unit,
    onAddApiKey: (String) -> Unit,
    onRemoveApiKey: (Int) -> Unit,
    onLoadIntoForm: () -> Unit,
    onDelete: () -> Unit,
    onTestConnection: () -> Unit,
    onLoadModels: () -> Unit
) {
    var newKeyInput by remember(provider.id) { mutableStateOf("") }
    var customModelDraft by remember(provider.id, provider.model) { mutableStateOf(provider.model) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EditorColors.Panel2)
            .border(
                width = 1.dp,
                color = if (provider.isDefault) EditorColors.Accent else EditorColors.Line,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = provider.name,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EditorColors.TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EditorColors.Panel3)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = provider.lastStatus,
                            fontFamily = HindSiliguriFamily,
                            fontSize = 10.sp,
                            color = if (provider.activeApiKeys.isNotEmpty()) EditorColors.Green else EditorColors.TextSecondary
                        )
                    }
                    if (provider.failoverCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(EditorColors.Panel3)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ফেইলওভার: ${BnStrings.toBnDigits(provider.failoverCount)}",
                                fontFamily = HindSiliguriFamily,
                                fontSize = 10.sp,
                                color = EditorColors.Amber
                            )
                        }
                    }
                }
                Text(
                    text = "${provider.baseUrl} (${provider.format})",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = EditorColors.TextSecondary
                )
            }

            if (provider.isDefault) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EditorColors.Accent)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = BnStrings.DEFAULT_BADGE,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = EditorColors.Bg
                    )
                }
            } else {
                Text(
                    text = BnStrings.SET_DEFAULT,
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp,
                    color = EditorColors.Accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EditorColors.Panel3)
                        .clickable { onUpdate(provider.copy(isDefault = true)) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Masked Stored API Keys (Never exposes raw API keys in UI) + Add Backup Key Input
        if (provider.maskedApiKeys.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "সংরক্ষিত এনক্রিপ্টেড API Key তালিকা (${BnStrings.toBnDigits(provider.maskedApiKeys.size)}টি — কোটা শেষ হলে স্বয়ংক্রিয় রোটেশন):",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 11.sp,
                    color = EditorColors.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    provider.maskedApiKeys.forEachIndexed { index, masked ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EditorColors.Panel3)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "কী #${BnStrings.toBnDigits(index + 1)}: $masked",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = EditorColors.Green
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✕",
                                fontSize = 11.sp,
                                color = EditorColors.Red,
                                modifier = Modifier.clickable { onRemoveApiKey(index) }
                            )
                        }
                    }
                }
            }
        }

        // Add or Replace API Key Input for this Provider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newKeyInput,
                onValueChange = { newKeyInput = it },
                label = {
                    Text(
                        if (provider.activeApiKeys.isEmpty()) "${BnStrings.PROVIDER_API_KEY} পেস্ট করুন"
                        else "নতুন ব্যাকআপ API Key যোগ করুন",
                        fontFamily = HindSiliguriFamily
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = editorTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("provider_key_${provider.id}")
            )
            Button(
                onClick = {
                    if (newKeyInput.isNotBlank()) {
                        onAddApiKey(newKeyInput.trim())
                        newKeyInput = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Panel3,
                    contentColor = EditorColors.Accent
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_key_btn_${provider.id}")
            ) {
                Text(
                    text = BnStrings.SAVE,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Direct Model ID Input + Model Picker Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customModelDraft,
                onValueChange = {
                    customModelDraft = it
                    if (it.isNotBlank()) {
                        val merged = (listOf(it.trim()) + provider.models).distinct()
                        onUpdate(provider.copy(model = it.trim(), models = merged))
                    }
                },
                label = { Text("${BnStrings.PROVIDER_MODEL} (Model ID)", fontFamily = HindSiliguriFamily) },
                singleLine = true,
                colors = editorTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("provider_model_${provider.id}")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            provider.models.forEach { mName ->
                val selected = provider.model == mName
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) EditorColors.Accent else EditorColors.Panel3)
                        .clickable {
                            customModelDraft = mName
                            onUpdate(provider.copy(model = mName))
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = mName,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) EditorColors.Bg else EditorColors.TextPrimary
                    )
                }
            }
        }

        // 4 Feature Permission Checkboxes (agent, autoFix, rewrite, planner)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PermissionChip(
                label = BnStrings.PERM_AGENT,
                checked = provider.allow.agent,
                onToggle = { onUpdate(provider.copy(allow = provider.allow.copy(agent = it))) }
            )
            PermissionChip(
                label = BnStrings.PERM_AUTOFIX,
                checked = provider.allow.autoFix,
                onToggle = { onUpdate(provider.copy(allow = provider.allow.copy(autoFix = it))) }
            )
            PermissionChip(
                label = BnStrings.PERM_REWRITE,
                checked = provider.allow.rewrite,
                onToggle = { onUpdate(provider.copy(allow = provider.allow.copy(rewrite = it))) }
            )
            PermissionChip(
                label = BnStrings.PERM_PLANNER,
                checked = provider.allow.planner,
                onToggle = { onUpdate(provider.copy(allow = provider.allow.copy(planner = it))) }
            )
        }

        // Action Row: সংযোগ পরীক্ষা + মডেল লোড করুন + ফর্মে এডিট + মুছুন
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onTestConnection,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Accent,
                    contentColor = EditorColors.Bg
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("test_connection_${provider.id}")
            ) {
                Text(
                    text = BnStrings.TEST_CONNECTION,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = onLoadModels,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Panel3,
                    contentColor = EditorColors.TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text(
                    text = BnStrings.LOAD_MODELS,
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp
                )
            }

            Button(
                onClick = onLoadIntoForm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Panel3,
                    contentColor = EditorColors.Accent
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text(
                    text = "এডিট",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp
                )
            }

            if (provider.id != "freemodel" && provider.id != "admin-managed") {
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "মুছুন",
                        tint = EditorColors.Red
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionChip(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EditorColors.Panel3)
            .clickable { onToggle(!checked) }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = EditorColors.Accent,
                checkmarkColor = EditorColors.Bg
            ),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = HindSiliguriFamily,
            fontSize = 11.sp,
            color = EditorColors.TextPrimary
        )
    }
}

