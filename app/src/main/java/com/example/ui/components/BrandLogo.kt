package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CanvasRenderer
import com.example.engine.LayerBounds
import com.example.engine.Project
import com.example.engine.SceneLayer
import com.example.ui.theme.EditorColors
import com.example.ui.theme.HindSiliguriFamily
import kotlin.math.abs
import kotlin.math.min

/**
 * Automation Bangla Gold Geometric Star Emblem (Rub el Hizb 8-point star with center dot)
 * matching Reference Screenshot 1 header logo in Warm Gold (#D9B437).
 */
@Composable
fun BrandLogo(
    size: Dp = 44.dp,
    darkVariant: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = min(w, h)
        val goldColor = EditorColors.Accent

        if (darkVariant) {
            drawRoundRect(
                color = EditorColors.Panel2,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(s * 0.24f, s * 0.24f)
            )
        }

        val boxSide = s * 0.56f
        val topLeft = Offset((w - boxSide) / 2f, (h - boxSide) / 2f)
        val strokeStyle = Stroke(
            width = (s * 0.068f).coerceAtLeast(2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // First square (0 degrees)
        drawRoundRect(
            color = goldColor,
            topLeft = topLeft,
            size = Size(boxSide, boxSide),
            cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
            style = strokeStyle
        )

        // Second overlapping square rotated 45 degrees
        rotate(degrees = 45f, pivot = Offset(w / 2f, h / 2f)) {
            drawRoundRect(
                color = goldColor,
                topLeft = topLeft,
                size = Size(boxSide, boxSide),
                cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
                style = strokeStyle
            )
        }

        // Center gold dot
        drawCircle(
            color = goldColor,
            radius = (s * 0.085f).coerceAtLeast(2.5f),
            center = Offset(w / 2f, h / 2f)
        )
    }
}

/**
 * Interactive 60fps Canvas 2D Video Stage powered by CanvasRenderer.renderFrame.
 * Supports tap-to-select, long-press to select underneath, double-tap to inline edit text,
 * drag-to-move with center snap guides + haptics, and optional live Caption overlay ("ক্যাপশন দেখাও").
 */
@Composable
fun InteractivePreviewCanvas(
    project: Project,
    currentTimeSec: Float,
    isPlaying: Boolean,
    selectedLayerId: String?,
    showSelectionOverlay: Boolean = true,
    showCaptionsOverlay: Boolean = false,
    safeZoneMode: String? = null,
    onAdvanceFrame: (Float) -> Unit = {},
    onSelectLayer: (String?) -> Unit = {},
    onDoubleTapLayer: (String) -> Unit = {},
    onUpdateSelectedLayer: ((SceneLayer) -> SceneLayer) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current

    var renderedBounds by remember { mutableStateOf<List<LayerBounds>>(emptyList()) }
    var snapCenterX by remember { mutableStateOf(false) }
    var snapCenterY by remember { mutableStateOf(false) }
    var canvasWidthPx by remember { mutableFloatStateOf(1f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1f) }

    // 60fps requestAnimationFrame loop when playing
    LaunchedEffect(isPlaying, project) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val deltaSec = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)
                    onAdvanceFrame(deltaSec)
                }
                lastNanos = nanos
            }
        }
    }

    fun screenToProjectCoords(offset: Offset): Offset {
        val projW = project.meta.width.toFloat().coerceAtLeast(1f)
        val projH = project.meta.height.toFloat().coerceAtLeast(1f)
        val scale = min(canvasWidthPx / projW, canvasHeightPx / projH).coerceAtLeast(0.001f)
        val offsetX = (canvasWidthPx - projW * scale) / 2f
        val offsetY = (canvasHeightPx - projH * scale) / 2f
        return Offset(
            x = (offset.x - offsetX) / scale,
            y = (offset.y - offsetY) / scale
        )
    }

    val activeCaptionText = remember(project, currentTimeSec, showCaptionsOverlay) {
        if (!showCaptionsOverlay) null
        else {
            var acc = 0f
            var matchedText: String? = null
            for (scene in project.scenes) {
                if (currentTimeSec >= acc && currentTimeSec <= acc + scene.duration) {
                    val localT = currentTimeSec - acc
                    val activeTextLayers = scene.layers.filter {
                        it.opacity > 0f && it.type == "text" && localT >= it.start && localT <= it.end && it.text.isNotBlank()
                    }
                    matchedText = activeTextLayers.joinToString(" • ") { it.text }
                        .ifBlank { scene.name.ifBlank { project.meta.title } }
                    break
                }
                acc += scene.duration
            }
            matchedText ?: project.meta.title
        }
    }

    Box(
        modifier = modifier
            .background(EditorColors.StageBlack)
            .pointerInput(project, selectedLayerId, showSelectionOverlay) {
                if (!showSelectionOverlay) return@pointerInput
                detectTapGestures(
                    onTap = { tapPos ->
                        val pt = screenToProjectCoords(tapPos)
                        val hit = renderedBounds.asReversed().firstOrNull {
                            it.rect.contains(pt.x, pt.y)
                        }
                        if (hit != null) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectLayer(hit.layerId)
                        } else {
                            onSelectLayer(null)
                        }
                    },
                    onLongPress = { tapPos ->
                        val pt = screenToProjectCoords(tapPos)
                        val allHits = renderedBounds.asReversed().filter {
                            it.rect.contains(pt.x, pt.y)
                        }
                        if (allHits.size >= 2) {
                            val under = allHits.firstOrNull { it.layerId != selectedLayerId } ?: allHits[1]
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onSelectLayer(under.layerId)
                        } else if (allHits.isNotEmpty()) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onSelectLayer(allHits.first().layerId)
                        }
                    },
                    onDoubleTap = { tapPos ->
                        val pt = screenToProjectCoords(tapPos)
                        val hit = renderedBounds.asReversed().firstOrNull {
                            it.rect.contains(pt.x, pt.y)
                        }
                        if (hit != null) {
                            onSelectLayer(hit.layerId)
                            onDoubleTapLayer(hit.layerId)
                        }
                    }
                )
            }
            .pointerInput(project, selectedLayerId, showSelectionOverlay) {
                if (!showSelectionOverlay || selectedLayerId == null) return@pointerInput
                detectDragGestures(
                    onDragEnd = {
                        snapCenterX = false
                        snapCenterY = false
                    },
                    onDragCancel = {
                        snapCenterX = false
                        snapCenterY = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val projW = project.meta.width.toFloat().coerceAtLeast(1f)
                        val projH = project.meta.height.toFloat().coerceAtLeast(1f)
                        val scale = min(canvasWidthPx / projW, canvasHeightPx / projH).coerceAtLeast(0.001f)
                        val dx = dragAmount.x / scale
                        val dy = dragAmount.y / scale

                        onUpdateSelectedLayer { layer ->
                            var nx = (layer.x + dx).coerceIn(0f, projW)
                            var ny = (layer.y + dy).coerceIn(0f, projH)

                            val centerX = projW / 2f
                            val centerY = projH / 2f
                            val snappedX = abs(nx - centerX) < 18f
                            val snappedY = abs(ny - centerY) < 18f
                            if (snappedX && !snapCenterX) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            if (snappedY && !snapCenterY) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            snapCenterX = snappedX
                            snapCenterY = snappedY
                            if (snappedX) nx = centerX
                            if (snappedY) ny = centerY

                            layer.copy(x = nx, y = ny)
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            canvasWidthPx = size.width
            canvasHeightPx = size.height
            renderedBounds = CanvasRenderer.renderFrame(
                context = context,
                project = project,
                timeInSeconds = currentTimeSec,
                canvas = drawContext.canvas.nativeCanvas,
                viewportWidth = size.width,
                viewportHeight = size.height,
                selectedLayerId = selectedLayerId,
                showSelectionOverlay = showSelectionOverlay,
                showSnapCenterX = snapCenterX,
                showSnapCenterY = snapCenterY,
                safeZoneMode = safeZoneMode
            )
        }

        // Live Caption / Subtitle Overlay when "ক্যাপশন দেখাও" is checked
        if (showCaptionsOverlay && !activeCaptionText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD9061A14))
                    .border(1.dp, EditorColors.Accent, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = activeCaptionText,
                    fontFamily = HindSiliguriFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = EditorColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
