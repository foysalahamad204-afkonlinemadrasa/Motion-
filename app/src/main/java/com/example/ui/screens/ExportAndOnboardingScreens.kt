package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Project
import com.example.export.ExportSettings
import com.example.export.ExportStatus
import com.example.i18n.BnStrings
import com.example.ui.components.BrandLogo
import com.example.ui.components.InteractivePreviewCanvas
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import java.io.File

/**
 * Section 14: Export Screen (এক্সপোর্ট).
 * - Ratio (৯:১৬ 1080x1920, ১৬:৯ 1920x1080, ১:১ 1080x1080, ৪:৫ 1080x1350)
 * - Quality (৭২০p, ১০৮০p)
 * - FPS (24, 30, 60)
 * - Format MP4 (H.264 + AAC)
 * - Optional range (সম্পূর্ণ প্রজেক্ট or বর্তমান দৃশ্য)
 * - Keeps screen awake while exporting
 * - Progress bar with Bengali percent and estimated time, cancel button
 * - Result view with preview player, ডাউনলোড, শেয়ার, আবার এক্সপোর্ট
 */
@Composable
fun ExportScreen(
    project: Project,
    settings: ExportSettings,
    status: ExportStatus,
    onUpdateSettings: (ExportSettings) -> Unit,
    onAutoResizeWithAgent: (String) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onDownloadMp4: (File) -> Unit,
    onShareMp4: (File) -> Unit,
    onExportAgain: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var previewTime by remember { mutableFloatStateOf(2.5f) }

    // Keep screen awake while exporting (Section 14 spec)
    DisposableEffect(status) {
        val window = (context as? Activity)?.window
        if (status is ExportStatus.Running) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(EditorColors.Panel)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("export_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "পিছনে",
                    tint = EditorColors.TextPrimary
                )
            }
            Text(
                text = BnStrings.EXPORT_TITLE,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = EditorColors.TextPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorColors.Panel)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                InteractivePreviewCanvas(
                    project = project,
                    currentTimeSec = previewTime,
                    isPlaying = status !is ExportStatus.Running,
                    selectedLayerId = null,
                    showSelectionOverlay = false,
                    onAdvanceFrame = { delta ->
                        previewTime = (previewTime + delta) % project.totalDuration.coerceAtLeast(1f)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            when (status) {
                is ExportStatus.Running -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Accent, RoundedCornerShape(12.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${BnStrings.EXPORTING_PROGRESS} ${BnStrings.toBnDigits(status.progressPercent)}%",
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = EditorColors.Accent
                        )
                        LinearProgressIndicator(
                            progress = { status.progressPercent / 100f },
                            color = EditorColors.Accent,
                            trackColor = EditorColors.Panel3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "ফ্রেম: ${BnStrings.toBnDigits(status.currentFrame)} / ${BnStrings.toBnDigits(status.totalFrames)} • ${BnStrings.ESTIMATED_TIME}${BnStrings.toBnDigits(status.estimatedRemainingSec)} সেকেন্ড",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 13.sp,
                            color = EditorColors.TextSecondary
                        )
                        Button(
                            onClick = onCancelExport,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorColors.Red,
                                contentColor = EditorColors.TextPrimary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = BnStrings.CANCEL,
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                is ExportStatus.Completed -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Green, RoundedCornerShape(12.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = EditorColors.Green,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = "MP4 ভিডিও সফলভাবে তৈরি হয়েছে!",
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = EditorColors.TextPrimary
                        )
                        val kb = (status.sizeBytes / 1024L).coerceAtLeast(1L)
                        Text(
                            text = "${BnStrings.toBnDigits(status.width)}x${BnStrings.toBnDigits(status.height)} • ${BnStrings.formatTimeBn(status.durationSec)} • ${BnStrings.toBnDigits(kb)} KB",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 13.sp,
                            color = EditorColors.TextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onDownloadMp4(status.file) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EditorColors.Accent,
                                    contentColor = EditorColors.Bg
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = BnStrings.DOWNLOAD_MP4,
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = { onShareMp4(status.file) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EditorColors.Panel3,
                                    contentColor = EditorColors.TextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = BnStrings.SHARE_MP4,
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Button(
                            onClick = onExportAgain,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorColors.Panel3,
                                contentColor = EditorColors.Accent
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = BnStrings.EXPORT_AGAIN,
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                else -> {
                    if (status is ExportStatus.Error) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Red, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = status.messageBn,
                                fontFamily = HindSiliguriFamily,
                                fontSize = 13.sp,
                                color = EditorColors.Red
                            )
                        }
                    }

                    // 1. Ratio Selector (৯:১৬, ১৬:৯, ১:১, ৪:৫)
                    ExportOptionGroup(
                        title = BnStrings.RATIO_LABEL,
                        options = listOf(
                            "৯:১৬" to "৯:১৬ (1080x1920)",
                            "১৬:৯" to "১৬:৯ (1920x1080)",
                            "১:১" to "১:১ (1080x1080)",
                            "৪:৫" to "৪:৫ (1080x1350)"
                        ),
                        selectedValue = settings.ratioLabel,
                        onSelect = { r ->
                            onUpdateSettings(settings.copy(ratioLabel = r))
                            onAutoResizeWithAgent(r)
                        }
                    )

                    // 2. Quality Selector (৭২০p, ১০৮০p)
                    ExportOptionGroup(
                        title = BnStrings.QUALITY_LABEL,
                        options = listOf(
                            "৭২০p" to "৭২০p (HD)",
                            "১০৮০p" to "১০৮০p (Full HD)"
                        ),
                        selectedValue = settings.quality,
                        onSelect = { q -> onUpdateSettings(settings.copy(quality = q)) }
                    )

                    // 3. FPS Selector (24, 30, 60)
                    ExportOptionGroup(
                        title = BnStrings.FPS_LABEL,
                        options = listOf(
                            "24" to "২৪ FPS",
                            "30" to "৩০ FPS",
                            "60" to "৬০ FPS"
                        ),
                        selectedValue = settings.fps.toString(),
                        onSelect = { f -> onUpdateSettings(settings.copy(fps = f.toIntOrNull() ?: 30)) }
                    )

                    // 4. Range Selector (সম্পূর্ণ প্রজেক্ট | বর্তমান দৃশ্য)
                    ExportOptionGroup(
                        title = BnStrings.RANGE_LABEL,
                        options = listOf(
                            "all" to BnStrings.RANGE_ALL,
                            "scene" to BnStrings.RANGE_CURRENT_SCENE
                        ),
                        selectedValue = if (settings.wholeProject) "all" else "scene",
                        onSelect = { r -> onUpdateSettings(settings.copy(wholeProject = r == "all")) }
                    )

                    // Start MP4 Export Button
                    Button(
                        onClick = onStartExport,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EditorColors.Accent,
                            contentColor = EditorColors.Bg
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_mp4_export_button")
                    ) {
                        Text(
                            text = BnStrings.START_EXPORT,
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportOptionGroup(
    title: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = EditorColors.TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (code, label) ->
                val selected = selectedValue == code
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EditorColors.Accent else EditorColors.Panel2)
                        .border(
                            width = 1.dp,
                            color = if (selected) EditorColors.Accent else EditorColors.Line,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelect(code) }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (selected) EditorColors.Bg else EditorColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Section 6a #7: 4-Card Bengali Onboarding Tour Modal.
 */
@Composable
fun OnboardingTourDialog(
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val cards = listOf(
        "১. কোড থেকে তাৎক্ষণিক ভিডিও" to "যেকোনো দৃশ্যের JSON কোড পেস্ট বা জেনারেট করলেই ৬০ FPS প্রিভিউ সাথে সাথে চলতে শুরু করবে।",
        "২. ট্যাপ করে এডিট ও দ্বিমুখী সিঙ্ক" to "প্রিভিউয়ের ভেতরে যেকোনো লেখা বা আইকনে ট্যাপ করে রঙ, ফন্ট, আকার ও অ্যানিমেশন বদলান — কোড নিজে থেকেই আপডেট হয়ে যাবে।",
        "৩. এআই এজেন্ট ও ফ্রি-মডেল সাপোর্ট" to "বাংলায় নির্দেশ দিন বা মাইক্রোফোনে কথা বলুন। এআই এজেন্ট আপনার জন্য দৃশ্যের পরিকল্পনা ও সম্পূর্ণ কোড লিখে দেবে।",
        "৪. ফ্রেম-সঠিক MP4 এক্সপোর্ট" to "৯:১৬ রিলস, ১৬:৯ ইউটিউব, ১:১ বা ৪:৫ অনুপাতে ১০৮০p মানের MP4 ভিডিও সরাসরি গ্যালারিতে ডাউনলোড ও শেয়ার করুন।"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color(0xCC000000))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(EditorColors.Panel)
                .border(1.dp, EditorColors.Line, RoundedCornerShape(16.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandLogo(size = 52.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = cards[step].first,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = EditorColors.Accent,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = cards[step].second,
                fontFamily = HindSiliguriFamily,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = EditorColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))

            // 4 dot indicators
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in cards.indices) {
                    Box(
                        modifier = Modifier
                            .size(if (i == step) 20.dp else 8.dp, 8.dp)
                            .clip(CircleShape)
                            .background(if (i == step) EditorColors.Accent else EditorColors.Panel3)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorColors.Panel2,
                        contentColor = EditorColors.TextSecondary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("স্কিপ", fontFamily = HindSiliguriFamily)
                }

                Button(
                    onClick = {
                        if (step < cards.lastIndex) step++ else onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorColors.Accent,
                        contentColor = EditorColors.Bg
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_next_button")
                ) {
                    Text(
                        text = if (step < cards.lastIndex) "পরবর্তী" else "শুরু করুন",
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
