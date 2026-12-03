package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agent.AgentMessage
import com.example.engine.ParseResult
import com.example.engine.Project
import com.example.i18n.BnStrings
import com.example.ui.components.InteractivePreviewCanvas
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.MainTab

/**
 * Screenshot 3 ("২. কোড ও এজেন্ট") & Section 4.7 / Section 9:
 * Shrunk 25% live preview on top, mode sub-tab row (কোড | এজেন্ট | অ্যাসেট) with "✓ কোড ঠিক আছে" status,
 * JSON5 syntax-highlighted code editor with Bengali line numbers, selected layer cyan left-bar highlight,
 * quick bracket keys { } [ ] " : , above the keyboard, and the filled cyan "✨ এজেন্টকে বলুন" pill!
 */
@Composable
fun CodeEditorScreen(
    project: Project,
    codeText: String,
    layerLineRanges: Map<String, IntRange>,
    codeError: ParseResult.Error?,
    selectedLayerId: String?,
    currentTimeSec: Float,
    isPlaying: Boolean,
    onCodeChanged: (String, Int?) -> Unit,
    onSelectLayer: (String?) -> Unit,
    onAdvanceFrame: (Float) -> Unit,
    onSwitchTab: (MainTab) -> Unit,
    onOpenExport: () -> Unit,
    onAskAgentToFix: () -> Unit,
    onBackToEditor: () -> Unit
) {
    var tfValue by remember(codeText) {
        mutableStateOf(TextFieldValue(text = codeText, selection = TextRange(codeText.length.coerceAtMost(120))))
    }
    val selectedRange = remember(selectedLayerId, layerLineRanges) {
        selectedLayerId?.let { layerLineRanges[it] }
    }
    val lines = remember(tfValue.text) { tfValue.text.lines() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
    ) {
        // 1. Top Bar (48dp) matching Screenshot 3
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToEditor) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "পিছনে",
                    tint = EditorColors.TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = project.meta.title,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = EditorColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(EditorColors.Accent)
                    .clickable { onOpenExport() }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = BnStrings.EXPORT,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EditorColors.Bg
                )
            }
        }

        // 2. Shrunk Live Preview (~26% height) with time label right next to it matching Screenshot 3
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .background(EditorColors.Bg),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                InteractivePreviewCanvas(
                    project = project,
                    currentTimeSec = currentTimeSec,
                    isPlaying = isPlaying,
                    selectedLayerId = selectedLayerId,
                    showSelectionOverlay = true,
                    onAdvanceFrame = onAdvanceFrame,
                    onSelectLayer = onSelectLayer,
                    modifier = Modifier
                        .width(105.dp)
                        .height(165.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = BnStrings.formatTimeBn(currentTimeSec),
                    fontFamily = HindSiliguriFamily,
                    fontSize = 14.sp,
                    color = EditorColors.TextSecondary
                )
            }
        }

        // 3. Sub-tab header: কোড | এজেন্ট | অ্যাসেট   +   "✓ কোড ঠিক আছে" status on right
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EditorColors.Line)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(EditorColors.Panel)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // কোড (Active with cyan underline)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable { }
                    .padding(end = 18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = BnStrings.TAB_CODE,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = EditorColors.TextPrimary
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(2.5.dp)
                        .background(EditorColors.Accent)
                )
            }

            // এজেন্ট
            Text(
                text = BnStrings.TAB_AGENT,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = EditorColors.TextSecondary,
                modifier = Modifier
                    .clickable { onSwitchTab(MainTab.AGENT) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )

            // অ্যাসেট
            Text(
                text = BnStrings.TAB_ASSETS,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = EditorColors.TextSecondary,
                modifier = Modifier
                    .clickable { onSwitchTab(MainTab.ASSETS) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Validation Status Badge ("✓ কোড ঠিক আছে" in Green #34D399)
            if (codeError == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = EditorColors.Green,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = BnStrings.CODE_VALID,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = EditorColors.Green
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onAskAgentToFix() }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = EditorColors.Red,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "লাইন ${BnStrings.toBnDigits(codeError.line)} ত্রুটি",
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = EditorColors.Red
                    )
                }
            }
        }

        // Error Banner with one-tap "এজেন্টকে ঠিক করতে বলুন" button when JSON is invalid
        if (codeError != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2A1015))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = codeError.messageBn,
                    fontFamily = HindSiliguriFamily,
                    fontSize = 12.sp,
                    color = EditorColors.Red,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EditorColors.Accent)
                        .clickable { onAskAgentToFix() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = BnStrings.ASK_AGENT_TO_FIX,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = EditorColors.Bg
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

        // 4. Touch-friendly JSON5 Code Editor with Bengali line numbers & selected-layer cyan highlight bar
        val vScroll = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(EditorColors.Panel)
                .verticalScroll(vScroll)
                .padding(vertical = 8.dp)
        ) {
            // Background highlight & line numbers column
            Column(modifier = Modifier.fillMaxWidth()) {
                lines.forEachIndexed { idx, _ ->
                    val lineNum = idx + 1
                    val isLineSelected = selectedRange != null && lineNum in selectedRange
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(if (isLineSelected) EditorColors.CodeSelectedBg else Color.Transparent),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 2px Accent Bar on the left for lines of the selected layer (Section 3 spec)
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(if (isLineSelected) EditorColors.Accent else Color.Transparent)
                        )
                        Text(
                            text = BnStrings.toBnDigits(lineNum),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = if (isLineSelected) EditorColors.Accent else EditorColors.TextHint,
                            modifier = Modifier
                                .width(38.dp)
                                .padding(start = 10.dp)
                        )
                    }
                }
            }

            // Editable syntax-highlighted BasicTextField aligned with the 22.dp line rows
            BasicTextField(
                value = tfValue.copy(annotatedString = remember(tfValue.text) { highlightJsonSyntax(tfValue.text) }),
                onValueChange = { newVal ->
                    tfValue = newVal
                    val cursorOffset = newVal.selection.start.coerceIn(0, newVal.text.length)
                    val cursorLine = newVal.text.take(cursorOffset).count { it == '\n' } + 1
                    onCodeChanged(newVal.text, cursorLine)
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                    color = EditorColors.CodeKey
                ),
                cursorBrush = SolidColor(EditorColors.Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 44.dp, end = 12.dp)
                    .testTag("json_code_editor")
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EditorColors.Line)
        )

        // 5. Key Row ({ } [ ] " : ,) + "✨ এজেন্টকে বলুন" Pill matching Screenshot 3
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorColors.Bg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val quickTokens = listOf("{ }" to "{\n  \n}", "[ ]" to "[]", "\" \"" to "\"\"", ":" to ": ", "," to ",")
            quickTokens.forEach { (label, insertStr) ->
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                        .clickable {
                            val sel = tfValue.selection.start.coerceIn(0, tfValue.text.length)
                            val updatedText = tfValue.text.substring(0, sel) + insertStr + tfValue.text.substring(sel)
                            tfValue = TextFieldValue(
                                text = updatedText,
                                selection = TextRange((sel + insertStr.length).coerceAtMost(updatedText.length))
                            )
                            onCodeChanged(updatedText, null)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = EditorColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Filled Accent Pill "✨ এজেন্টকে বলুন" matching Screenshot 3
            Row(
                modifier = Modifier
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(EditorColors.Accent)
                    .clickable { onSwitchTab(MainTab.AGENT) }
                    .padding(horizontal = 16.dp)
                    .testTag("ask_agent_pill_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = EditorColors.Bg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = BnStrings.ASK_AGENT_PILL,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EditorColors.Bg
                )
            }
        }
    }
}

/**
 * Syntax highlighter matching Section 3 code colours:
 * keys: #E4E4E7, strings: #25F4EE, numbers: #FF5C8A, punctuation: #6B6B73
 */
fun highlightJsonSyntax(code: String): AnnotatedString = buildAnnotatedString {
    append(code)
    addStyle(SpanStyle(color = EditorColors.CodePunctuation), 0, code.length)

    // Numbers (#FF5C8A)
    val numRegex = Regex("(?<=[:\\[\\s,])(-?\\d+(\\.\\d+)?)")
    numRegex.findAll(code).forEach { m ->
        addStyle(SpanStyle(color = EditorColors.CodeNumber), m.range.first, m.range.last + 1)
    }

    // Strings (#25F4EE) vs Keys (#E4E4E7)
    val strRegex = Regex("\"([^\"\\\\]|\\\\.)*\"")
    strRegex.findAll(code).forEach { m ->
        val afterIdx = (m.range.last + 1).coerceAtMost(code.length)
        val rest = code.substring(afterIdx).trimStart()
        val isKey = rest.startsWith(":")
        val color = if (isKey) EditorColors.CodeKey else EditorColors.CodeString
        addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
    }
}

/**
 * Section 11 & Section 6a #2: In-App Agent Chat Screen.
 * - Mode switch at top: পরিকল্পনা (Plan) | কোড (Code), plus স্বয়ংক্রিয়ভাবে বসাও toggle.
 * - Quick prompt chips: নতুন ইন্ট্রো, লোয়ার থার্ড, কোট কার্ড, কাউন্টডাউন, নিউজ হেডলাইন, লোগো রিভিল, রিলস হুক, বাংলা সাবটাইটেল.
 * - Code cards in Code mode with প্রিভিউতে বসাও, কপি, আবার তৈরি করো buttons.
 * - Plan cards in Plan mode with এই পরিকল্পনা থেকে কোড বানাও button.
 * - Bengali voice input button (bn-BD SpeechRecognizer).
 */
@Composable
fun AgentChatScreen(
    agentMode: String,
    autoApply: Boolean,
    isGenerating: Boolean,
    progressText: String,
    messages: List<AgentMessage>,
    selectedLayerId: String?,
    onSetMode: (String) -> Unit,
    onSetAutoApply: (Boolean) -> Unit,
    onSendPrompt: (String, String?) -> Unit,
    onApplyCodeToPreview: (String) -> Unit,
    onSwitchToEditor: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var inputPrompt by remember { mutableStateOf("") }

    // Bengali Voice Input Launcher (bn-BD)
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank()) {
                inputPrompt = spoken
                onSendPrompt(spoken, null)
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
            onShowToast("এই ডিভাইসে বাংলা ভয়েস রিকগনিশন উপলব্ধ নেই")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorColors.Bg)
    ) {
        // Top Header with Mode Switch (পরিকল্পনা | কোড) & Auto-apply toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorColors.Panel)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode Switch Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(EditorColors.Panel2)
                    .padding(3.dp)
            ) {
                listOf("plan" to BnStrings.MODE_PLAN, "code" to BnStrings.MODE_CODE).forEach { (mCode, label) ->
                    val active = agentMode == mCode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) EditorColors.Accent else Color.Transparent)
                            .clickable { onSetMode(mCode) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("agent_mode_$mCode")
                    ) {
                        Text(
                            text = label,
                            fontFamily = HindSiliguriFamily,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (active) EditorColors.Bg else EditorColors.TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = BnStrings.AUTO_APPLY,
                fontFamily = HindSiliguriFamily,
                fontSize = 12.sp,
                color = EditorColors.TextSecondary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = autoApply,
                onCheckedChange = onSetAutoApply,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EditorColors.Bg,
                    checkedTrackColor = EditorColors.Accent,
                    uncheckedThumbColor = EditorColors.TextSecondary,
                    uncheckedTrackColor = EditorColors.Panel2
                )
            )
        }

        // Thin Accent Progress Line while generating (Section 11 spec)
        if (isGenerating) {
            LinearProgressIndicator(
                color = EditorColors.Accent,
                trackColor = EditorColors.Panel2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
            Text(
                text = progressText.ifBlank { BnStrings.GENERATING },
                fontFamily = HindSiliguriFamily,
                fontSize = 12.sp,
                color = EditorColors.Accent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Quick Prompts Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorColors.Bg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BnStrings.QUICK_PROMPTS.forEach { chip ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Line, RoundedCornerShape(8.dp))
                        .clickable { onSendPrompt(chip, null) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = chip,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 12.sp,
                        color = EditorColors.TextPrimary
                    )
                }
            }
        }

        if (selectedLayerId != null) {
            Text(
                text = "নির্বাচিত লেয়ার: $selectedLayerId (এজেন্ট এই লেয়ারটি সম্পাদনা করবে)",
                fontFamily = HindSiliguriFamily,
                fontSize = 11.sp,
                color = EditorColors.Accent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        // Messages List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                if (msg.isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(EditorColors.Panel2)
                                .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = msg.content,
                                fontFamily = HindSiliguriFamily,
                                fontSize = 14.sp,
                                color = EditorColors.TextPrimary
                            )
                        }
                    }
                } else if (msg.mode == "code") {
                    // Section 11: In code mode, the UI shows a code card (panel-2 with 1px line border), never chat prose!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = EditorColors.Accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "প্রজেক্ট JSON কোড (${msg.providerUsed})",
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = EditorColors.Accent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(EditorColors.Panel)
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = highlightJsonSyntax(msg.content),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Buttons: প্রিভিউতে বসাও (filled accent), কপি, আবার তৈরি করো
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onApplyCodeToPreview(msg.content)
                                    onSwitchToEditor()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EditorColors.Accent,
                                    contentColor = EditorColors.Bg
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("apply_agent_code_button")
                            ) {
                                Text(
                                    text = BnStrings.APPLY_TO_PREVIEW,
                                    fontFamily = HindSiliguriFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    onShowToast("কোড কপি করা হয়েছে")
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EditorColors.Panel3)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = BnStrings.COPY_CODE,
                                    tint = EditorColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onSendPrompt("আবার নতুনভাবে তৈরি করো", "code") },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EditorColors.Panel3)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = BnStrings.REGENERATE,
                                    tint = EditorColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Plan Mode Card with "এই পরিকল্পনা থেকে কোড বানাও" button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EditorColors.Panel2)
                            .border(1.dp, EditorColors.Line, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = msg.content,
                            fontFamily = HindSiliguriFamily,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = EditorColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onSetMode("code")
                                onSendPrompt("এই পরিকল্পনা অনুযায়ী সম্পূর্ণ প্রজেক্ট JSON কোড তৈরি করো:\n${msg.content}", "code")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorColors.Accent,
                                contentColor = EditorColors.Bg
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = BnStrings.BUILD_CODE_FROM_PLAN,
                                fontFamily = HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Bottom Input Bar with Bengali Mic Button & Send Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorColors.Panel)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Panel2)
                    .testTag("agent_voice_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = BnStrings.VOICE_INPUT,
                    tint = EditorColors.Accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            OutlinedTextField(
                value = inputPrompt,
                onValueChange = { inputPrompt = it },
                placeholder = {
                    Text(
                        text = BnStrings.AGENT_PROMPT_HINT,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.TextHint
                    )
                },
                singleLine = true,
                colors = editorTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("agent_prompt_input")
            )

            IconButton(
                onClick = {
                    if (inputPrompt.isNotBlank()) {
                        onSendPrompt(inputPrompt, null)
                        inputPrompt = ""
                    }
                },
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Accent)
                    .testTag("agent_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = BnStrings.SEND,
                    tint = EditorColors.Bg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
