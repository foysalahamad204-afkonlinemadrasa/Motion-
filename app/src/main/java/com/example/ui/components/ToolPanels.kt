package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnimConfig
import com.example.engine.BuiltInAssets
import com.example.engine.CanvasRenderer
import com.example.engine.GlowConfig
import com.example.engine.SceneLayer
import com.example.engine.ShadowConfig
import com.example.i18n.BnStrings
import com.example.ui.screens.editorTextFieldColors
import com.example.ui.theme.AppFontRegistry
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

/**
 * Flat sliding bottom tool panels (Section 3 & 4 & Screenshot 3):
 * Header with Cross (✕) on the left, Title in the centre, and Accent Tick (✓) on the right.
 */
@Composable
fun SlidingToolPanelContainer(
    activePanel: String,
    selectedLayer: SceneLayer?,
    onClose: () -> Unit,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit,
    onUpdateBackground: (String) -> Unit,
    onAddTextLayer: (String) -> Unit,
    onAddShapeLayer: (String) -> Unit,
    onAddAudioClip: (String, String) -> Unit,
    onDuplicateLayer: () -> Unit,
    onDeleteLayer: () -> Unit,
    onReorderLayer: (Boolean) -> Unit,
    onRunAiLayerPrompt: (String) -> Unit
) {
    val titleBn = when (activePanel) {
        "color" -> BnStrings.PANEL_COLOR
        "font" -> BnStrings.PANEL_FONT
        "size" -> BnStrings.PANEL_SIZE_POS
        "anim" -> BnStrings.PANEL_ANIMATION
        "effect" -> BnStrings.PANEL_EFFECT
        "text" -> BnStrings.PANEL_TEXT
        "shape" -> BnStrings.PANEL_SHAPE
        "audio" -> BnStrings.PANEL_AUDIO
        "ai" -> BnStrings.PANEL_AI_EDIT
        "layer" -> BnStrings.PANEL_LAYER
        else -> activePanel
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EditorColors.Panel)
    ) {
        // 1px Top Divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EditorColors.Line)
        )

        // Header: Cross on left, Title in centre, Accent Tick on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("panel_close_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = BnStrings.CANCEL,
                    tint = EditorColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = titleBn,
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = EditorColors.TextPrimary,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("panel_confirm_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = BnStrings.SAVE,
                    tint = EditorColors.Accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Content body per panel
        when (activePanel) {
            "color" -> ColorToolPanel(
                selectedLayer = selectedLayer,
                onUpdateLayer = onUpdateLayer,
                onUpdateBackground = onUpdateBackground
            )
            "font" -> FontToolPanel(
                selectedLayer = selectedLayer,
                onUpdateLayer = onUpdateLayer
            )
            "size" -> SizeAndPositionToolPanel(
                selectedLayer = selectedLayer,
                onUpdateLayer = onUpdateLayer
            )
            "anim" -> AnimationToolPanel(
                selectedLayer = selectedLayer,
                onUpdateLayer = onUpdateLayer
            )
            "effect" -> EffectToolPanel(
                selectedLayer = selectedLayer,
                onUpdateLayer = onUpdateLayer
            )
            "text" -> TextEditToolPanel(
                selectedLayer = selectedLayer,
                onUpdateLayer = onUpdateLayer,
                onAddTextLayer = onAddTextLayer
            )
            "shape" -> ShapePickerToolPanel(
                onAddShape = { shapeId ->
                    onAddShapeLayer(shapeId)
                    onClose()
                }
            )
            "audio" -> AudioPickerToolPanel(
                onAddAudio = { src, label ->
                    onAddAudioClip(src, label)
                }
            )
            "ai" -> AiLayerToolPanel(
                onRunPrompt = { prompt ->
                    onRunAiLayerPrompt(prompt)
                    onClose()
                }
            )
            "layer" -> LayerActionsToolPanel(
                selectedLayer = selectedLayer,
                onUpdateLayer = onUpdateLayer,
                onDuplicate = onDuplicateLayer,
                onDelete = {
                    onDeleteLayer()
                    onClose()
                },
                onReorder = onReorderLayer
            )
        }
    }
}

/**
 * Colour Panel matching Screenshot 3:
 * Circular swatches (#FFFFFF, #25F4EE, #FF5C8A, #FFB020, #34D399, #6D6DFF, etc.) + eyedropper circle button,
 * followed by "ঘনত্ব" (Opacity) slider with cyan active track and Bengali integer (০-১০০) on the right,
 * plus Hex field & project palettes.
 */
@Composable
private fun ColorToolPanel(
    selectedLayer: SceneLayer?,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit,
    onUpdateBackground: (String) -> Unit
) {
    val primarySwatches = listOf(
        "#FFFFFF",
        "#25F4EE",
        "#FF5C8A",
        "#FFB020",
        "#34D399",
        "#6D6DFF",
        "#FF4D5E",
        "#A3E635",
        "#38BDF8",
        "#071320",
        "#000000"
    )
    val currentHex = when (selectedLayer?.type) {
        "text", "counter" -> selectedLayer.color
        null -> "#25F4EE"
        else -> selectedLayer.fill
    }
    var showHexInput by remember { mutableStateOf(false) }
    var hexInput by remember(currentHex) { mutableStateOf(currentHex) }
    val currentOpacity = selectedLayer?.opacity ?: 1f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Horizontal row of circular swatches + Eyedropper button matching Screenshot 3
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            primarySwatches.forEach { hex ->
                val isSelected = currentHex.equals(hex, ignoreCase = true)
                val parsedColor = Color(CanvasRenderer.parseColorSafe(hex, android.graphics.Color.WHITE))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) EditorColors.Accent else Color.Transparent)
                        .clickable {
                            if (selectedLayer != null) {
                                onUpdateLayer { l ->
                                    if (l.type == "text" || l.type == "counter") l.copy(color = hex)
                                    else l.copy(fill = hex)
                                }
                            } else {
                                onUpdateBackground(hex)
                            }
                        }
                        .padding(if (isSelected) 3.dp else 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(parsedColor)
                            .border(1.dp, EditorColors.Line, CircleShape)
                    )
                }
            }

            // Eyedropper / Custom Hex toggle button matching Screenshot 3
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, CircleShape)
                    .clickable { showHexInput = !showHexInput },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Colorize,
                    contentDescription = BnStrings.EYEDROPPER,
                    tint = EditorColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Opacity ("ঘনত্ব") Slider Row matching Screenshot 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = BnStrings.OPACITY,
                fontFamily = HindSiliguriFamily,
                fontSize = 14.sp,
                color = EditorColors.TextSecondary,
                modifier = Modifier.width(48.dp)
            )
            Slider(
                value = currentOpacity,
                onValueChange = { newOp ->
                    onUpdateLayer { it.copy(opacity = newOp.coerceIn(0.05f, 1f)) }
                },
                valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = EditorColors.Accent,
                    inactiveTrackColor = EditorColors.Panel3
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = BnStrings.toBnDigits((currentOpacity * 100).roundToInt()),
                fontFamily = HindSiliguriFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = EditorColors.TextPrimary
            )
        }

        if (showHexInput) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = {
                        hexInput = it
                        if (it.startsWith("#") && (it.length == 7 || it.length == 9)) {
                            if (selectedLayer != null) {
                                onUpdateLayer { l ->
                                    if (l.type == "text" || l.type == "counter") l.copy(color = it)
                                    else l.copy(fill = it)
                                }
                            } else {
                                onUpdateBackground(it)
                            }
                        }
                    },
                    label = { Text(BnStrings.HEX_COLOR, fontFamily = HindSiliguriFamily) },
                    singleLine = true,
                    colors = editorTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Font Panel (Section 4 & 9):
 * Scrollable list of all 21 Bengali and Latin fonts rendered in their own typeface
 * with a live Bengali and English sample, plus size, weight, alignment, and line height controls.
 */
@Composable
private fun FontToolPanel(
    selectedLayer: SceneLayer?,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit
) {
    val currentFont = selectedLayer?.font ?: "Hind Siliguri"
    val currentSize = selectedLayer?.size ?: 96f
    val currentAlign = selectedLayer?.align ?: "center"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Alignment & Size quick row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${BnStrings.FONT_SIZE}: ${BnStrings.toBnDigits(currentSize.roundToInt())}",
                fontFamily = HindSiliguriFamily,
                fontSize = 13.sp,
                color = EditorColors.TextSecondary
            )
            Slider(
                value = currentSize.coerceIn(28f, 220f),
                onValueChange = { s -> onUpdateLayer { it.copy(size = s) } },
                valueRange = 28f..220f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = EditorColors.Accent,
                    inactiveTrackColor = EditorColors.Panel3
                ),
                modifier = Modifier.weight(1f)
            )
            listOf("left" to BnStrings.ALIGN_LEFT, "center" to BnStrings.ALIGN_CENTER, "right" to BnStrings.ALIGN_RIGHT).forEach { (alignCode, label) ->
                val active = currentAlign == alignCode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) EditorColors.Accent else EditorColors.Panel2)
                        .clickable { onUpdateLayer { it.copy(align = alignCode) } }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = label,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) EditorColors.Bg else EditorColors.TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Scrollable list of all built-in Bengali & Latin fonts
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(AppFontRegistry.builtInFonts, key = { it.name }) { fontInfo ->
                val isSelected = currentFont.equals(fontInfo.name, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) EditorColors.Panel3 else EditorColors.Panel2)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) EditorColors.Accent else EditorColors.Line,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            onUpdateLayer { it.copy(font = fontInfo.name) }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (fontInfo.isBengali) fontInfo.sampleBn else fontInfo.sampleEn,
                            fontFamily = fontInfo.composeFamily,
                            fontSize = 16.sp,
                            color = EditorColors.TextPrimary
                        )
                        Text(
                            text = "${fontInfo.name} • ${if (fontInfo.isBengali) "বাংলা ফন্ট" else "English Display"}",
                            fontFamily = HindSiliguriFamily,
                            fontSize = 11.sp,
                            color = if (isSelected) EditorColors.Accent else EditorColors.TextSecondary
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = EditorColors.Accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SizeAndPositionToolPanel(
    selectedLayer: SceneLayer?,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit
) {
    if (selectedLayer == null) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LabeledSliderRow(
            label = if (selectedLayer.type == "text") "লেখার আকার" else "প্রস্থ (Width)",
            value = if (selectedLayer.type == "text") selectedLayer.size else selectedLayer.width,
            range = 24f..900f,
            onChange = { v ->
                onUpdateLayer { l ->
                    if (l.type == "text") l.copy(size = v) else l.copy(width = v, height = v)
                }
            }
        )
        LabeledSliderRow(
            label = "স্কেল (Scale)",
            value = selectedLayer.scaleX * 100f,
            range = 25f..250f,
            onChange = { v ->
                val s = (v / 100f).coerceIn(0.25f, 2.5f)
                onUpdateLayer { it.copy(scaleX = s, scaleY = s) }
            }
        )
        LabeledSliderRow(
            label = "ঘূর্ণন (Rotation°)",
            value = selectedLayer.rotation,
            range = -180f..180f,
            onChange = { v ->
                onUpdateLayer { it.copy(rotation = v) }
            }
        )
    }
}

@Composable
private fun AnimationToolPanel(
    selectedLayer: SceneLayer?,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit
) {
    val activeAnim = selectedLayer?.anim?.firstOrNull() ?: AnimConfig()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Horizontal preset chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuiltInAssets.animationPresets.forEach { (presetId, labelBn) ->
                val selected = activeAnim.preset == presetId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) EditorColors.Accent else EditorColors.Panel2)
                        .border(1.dp, if (selected) EditorColors.Accent else EditorColors.Line, RoundedCornerShape(8.dp))
                        .clickable {
                            onUpdateLayer { layer ->
                                val updatedAnim = activeAnim.copy(preset = presetId)
                                layer.copy(anim = listOf(updatedAnim))
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = labelBn,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (selected) EditorColors.Bg else EditorColors.TextPrimary
                    )
                }
            }
        }

        // Easing selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${BnStrings.ANIM_EASE}:",
                fontFamily = HindSiliguriFamily,
                fontSize = 12.sp,
                color = EditorColors.TextSecondary
            )
            BuiltInAssets.easings.forEach { easeName ->
                val selected = activeAnim.ease == easeName
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) EditorColors.Panel3 else EditorColors.Panel2)
                        .border(1.dp, if (selected) EditorColors.Accent else EditorColors.Line, RoundedCornerShape(6.dp))
                        .clickable {
                            onUpdateLayer { layer ->
                                layer.copy(anim = listOf(activeAnim.copy(ease = easeName)))
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = easeName,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = if (selected) EditorColors.Accent else EditorColors.TextSecondary
                    )
                }
            }
        }

        // Duration slider
        LabeledSliderRow(
            label = BnStrings.ANIM_DURATION,
            value = activeAnim.duration * 10f,
            range = 2f..30f,
            displayOverride = BnStrings.toBnDigits("%.1f".format(activeAnim.duration)) + "s",
            onChange = { v ->
                val dur = (v / 10f).coerceIn(0.2f, 3.0f)
                onUpdateLayer { layer ->
                    layer.copy(anim = listOf(activeAnim.copy(duration = dur)))
                }
            }
        )
    }
}

@Composable
private fun EffectToolPanel(
    selectedLayer: SceneLayer?,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit
) {
    val currentEffect = selectedLayer?.effect ?: "none"
    val hasGlow = selectedLayer?.glow != null
    val hasShadow = selectedLayer?.shadow != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuiltInAssets.textEffects.forEach { (effectId, labelBn) ->
                val selected = currentEffect == effectId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) EditorColors.Accent else EditorColors.Panel2)
                        .clickable {
                            onUpdateLayer { it.copy(effect = effectId) }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = labelBn,
                        fontFamily = HindSiliguriFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (selected) EditorColors.Bg else EditorColors.TextPrimary
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (hasGlow) EditorColors.Accent else EditorColors.Panel2)
                    .clickable {
                        onUpdateLayer { l ->
                            if (l.glow != null) l.copy(glow = null)
                            else l.copy(glow = GlowConfig("#25F4EE", 28f))
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "নিয়ন গ্লো",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (hasGlow) EditorColors.Bg else EditorColors.TextPrimary
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (hasShadow) EditorColors.Accent else EditorColors.Panel2)
                    .clickable {
                        onUpdateLayer { l ->
                            if (l.shadow != null) l.copy(shadow = null)
                            else l.copy(shadow = ShadowConfig("#99000000", 18f, 0f, 8f))
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "ড্রপ শ্যাডো",
                    fontFamily = HindSiliguriFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (hasShadow) EditorColors.Bg else EditorColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun TextEditToolPanel(
    selectedLayer: SceneLayer?,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit,
    onAddTextLayer: (String) -> Unit
) {
    var textValue by remember(selectedLayer?.id) {
        mutableStateOf(selectedLayer?.text ?: "নতুন বাংলা শিরোনাম")
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = textValue,
            onValueChange = {
                textValue = it
                if (selectedLayer != null && selectedLayer.type == "text") {
                    onUpdateLayer { l -> l.copy(text = it, name = it.take(16).ifBlank { l.id }) }
                }
            },
            label = { Text("বাংলা বা ইংরেজি লেখা", fontFamily = HindSiliguriFamily) },
            colors = editorTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        if (selectedLayer == null || selectedLayer.type != "text") {
            Button(
                onClick = { onAddTextLayer(textValue) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Accent,
                    contentColor = EditorColors.Bg
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "নতুন টেক্সট লেয়ার যোগ করুন",
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ShapePickerToolPanel(
    onAddShape: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BuiltInAssets.shapes.forEach { item ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Panel2)
                    .border(1.dp, EditorColors.Line, RoundedCornerShape(10.dp))
                    .clickable { onAddShape(item.id) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = item.labelBn,
                    fontFamily = HindSiliguriFamily,
                    fontSize = 13.sp,
                    color = EditorColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun AudioPickerToolPanel(
    onAddAudio: (String, String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BuiltInAssets.soundEffects.forEach { (src, labelBn) ->
            val isMusic = src.startsWith("music:")
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorColors.Panel2)
                    .border(
                        width = 1.dp,
                        color = if (isMusic) EditorColors.Violet else EditorColors.Green,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onAddAudio(src, labelBn) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = labelBn,
                    fontFamily = HindSiliguriFamily,
                    fontSize = 13.sp,
                    color = EditorColors.TextPrimary
                )
            }
        }
    }
}

/**
 * Section 6a #1: এআই tool in the contextual toolbar — one-line AI edit for the selected layer
 * (shorten the text, make the animation stronger, match the palette).
 */
@Composable
private fun AiLayerToolPanel(
    onRunPrompt: (String) -> Unit
) {
    var customPrompt by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                BnStrings.AI_SHORTEN_TEXT,
                BnStrings.AI_STRONGER_ANIM,
                BnStrings.AI_MATCH_PALETTE
            ).forEach { chip ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorColors.Panel2)
                        .border(1.dp, EditorColors.Accent, RoundedCornerShape(8.dp))
                        .clickable { onRunPrompt(chip) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = chip,
                        fontFamily = HindSiliguriFamily,
                        fontSize = 13.sp,
                        color = EditorColors.Accent
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customPrompt,
                onValueChange = { customPrompt = it },
                placeholder = { Text("এই লেয়ারটি কীভাবে বদলাতে চান লিখুন...", fontFamily = HindSiliguriFamily, fontSize = 13.sp) },
                singleLine = true,
                colors = editorTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { if (customPrompt.isNotBlank()) onRunPrompt(customPrompt) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorColors.Accent,
                    contentColor = EditorColors.Bg
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("প্রয়োগ", fontFamily = HindSiliguriFamily, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LayerActionsToolPanel(
    selectedLayer: SceneLayer?,
    onUpdateLayer: ((SceneLayer) -> SceneLayer) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onReorder: (Boolean) -> Unit
) {
    if (selectedLayer == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LayerActionPill(
            icon = Icons.Outlined.ContentCopy,
            label = BnStrings.LAYER_DUPLICATE,
            onClick = onDuplicate
        )
        LayerActionPill(
            icon = if (selectedLayer.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
            label = if (selectedLayer.locked) BnStrings.LAYER_UNLOCK else BnStrings.LAYER_LOCK,
            onClick = { onUpdateLayer { it.copy(locked = !it.locked) } }
        )
        LayerActionPill(
            icon = if (selectedLayer.hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
            label = if (selectedLayer.hidden) BnStrings.LAYER_SHOW else BnStrings.LAYER_HIDE,
            onClick = { onUpdateLayer { it.copy(hidden = !it.hidden) } }
        )
        LayerActionPill(
            icon = Icons.Outlined.ArrowUpward,
            label = BnStrings.LAYER_UP,
            onClick = { onReorder(true) }
        )
        LayerActionPill(
            icon = Icons.Outlined.ArrowDownward,
            label = BnStrings.LAYER_DOWN,
            onClick = { onReorder(false) }
        )
        LayerActionPill(
            icon = Icons.Outlined.Delete,
            label = BnStrings.LAYER_DELETE,
            tint = EditorColors.Red,
            onClick = onDelete
        )
    }
}

@Composable
private fun LayerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = EditorColors.TextPrimary,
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
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, fontFamily = HindSiliguriFamily, fontSize = 13.sp, color = tint)
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayOverride: String? = null,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = HindSiliguriFamily,
            fontSize = 13.sp,
            color = EditorColors.TextSecondary,
            modifier = Modifier.width(120.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = EditorColors.Accent,
                inactiveTrackColor = EditorColors.Panel3
            ),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = displayOverride ?: BnStrings.toBnDigits(value.roundToInt()),
            fontFamily = HindSiliguriFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = EditorColors.TextPrimary,
            modifier = Modifier.width(42.dp)
        )
    }
}
