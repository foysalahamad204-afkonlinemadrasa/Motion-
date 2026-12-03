package com.example.engine

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.i18n.BnStrings
import com.example.ui.theme.AppFontRegistry
import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

object CanvasRenderer {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isSubpixelText = true
    }
    private val selectionLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
    }
    private val handleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#25F4EE")
    }
    private val handleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.BLACK
    }
    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#8825F4EE")
    }

    /**
     * Pure deterministic frame renderer.
     * Returns the list of rendered layer bounding boxes (in project coordinates) from bottom to top for hit-testing.
     */
    fun renderFrame(
        context: Context,
        project: Project,
        timeInSeconds: Float,
        canvas: Canvas,
        viewportWidth: Float = canvas.width.toFloat(),
        viewportHeight: Float = canvas.height.toFloat(),
        selectedLayerId: String? = null,
        showSelectionOverlay: Boolean = false,
        showSnapCenterX: Boolean = false,
        showSnapCenterY: Boolean = false,
        safeZoneMode: String? = null // null | "Reels" | "Shorts" | "TikTok" | "YouTube"
    ): List<LayerBounds> {
        val projW = project.meta.width.toFloat().coerceAtLeast(1f)
        val projH = project.meta.height.toFloat().coerceAtLeast(1f)
        val scale = min(viewportWidth / projW, viewportHeight / projH)
        val offsetX = (viewportWidth - projW * scale) / 2f
        val offsetY = (viewportHeight - projH * scale) / 2f

        val boundsList = mutableListOf<LayerBounds>()

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        canvas.clipRect(0f, 0f, projW, projH)

        // Find active scene at timeInSeconds
        var accTime = 0f
        var activeScene = project.scenes.firstOrNull()
        var localSceneTime = 0f
        for (scene in project.scenes) {
            if (timeInSeconds <= accTime + scene.duration || scene === project.scenes.last()) {
                activeScene = scene
                localSceneTime = (timeInSeconds - accTime).coerceIn(0f, scene.duration)
                break
            }
            accTime += scene.duration
        }

        if (activeScene == null) {
            canvas.drawColor(parseColorSafe(project.meta.background, Color.BLACK))
            canvas.restore()
            return emptyList()
        }

        // 1. Render scene background
        drawBackgroundFill(canvas, activeScene.background, projW, projH, localSceneTime, project.meta.background)

        // 2. Render visible layers bottom-to-top
        for (layer in activeScene.layers) {
            if (layer.hidden) continue
            if (localSceneTime < layer.start || localSceneTime > layer.end) continue

            val layerLocalTime = (localSceneTime - layer.start).coerceAtLeast(0f)
            val animTransform = evaluateAnimations(layer, layerLocalTime)

            val cx = layer.x + animTransform.dx
            val cy = layer.y + animTransform.dy
            val sx = layer.scaleX * animTransform.scaleX
            val sy = layer.scaleY * animTransform.scaleY
            val rot = layer.rotation + animTransform.rotation
            val alpha = (layer.opacity * animTransform.opacity).coerceIn(0f, 1f)

            canvas.save()
            canvas.translate(cx, cy)
            if (rot != 0f) canvas.rotate(rot)
            if (sx != 1f || sy != 1f) canvas.scale(sx, sy)

            val localRect = drawLayerContent(
                context = context,
                canvas = canvas,
                layer = layer,
                layerLocalTime = layerLocalTime,
                alpha = alpha,
                animProgress = animTransform.effectProgress
            )

            canvas.restore()

            // Transform localRect into project coordinates for hit-testing and selection overlay
            val halfW = (localRect.width() * abs(sx)) / 2f
            val halfH = (localRect.height() * abs(sy)) / 2f
            val worldRect = RectF(
                cx - halfW,
                cy - halfH,
                cx + halfW,
                cy + halfH
            )
            boundsList.add(LayerBounds(layer.id, worldRect))
        }

        // 3. Snap guides when dragging
        val invScale = 1f / scale.coerceAtLeast(0.01f)
        if (showSnapCenterX) {
            guidePaint.strokeWidth = 2f * invScale
            canvas.drawLine(projW / 2f, 0f, projW / 2f, projH, guidePaint)
        }
        if (showSnapCenterY) {
            guidePaint.strokeWidth = 2f * invScale
            canvas.drawLine(0f, projH / 2f, projW, projH / 2f, guidePaint)
        }

        // 4. Safe-zone overlay (Reels / Shorts / TikTok / YouTube)
        if (!safeZoneMode.isNullOrBlank()) {
            drawSafeZoneOverlay(canvas, projW, projH, safeZoneMode, invScale)
        }

        // 5. Selection outline & 4 corner accent handles (Section 3 spec: 1.5px white outline, 9px round accent handles with 1.5px black border)
        if (showSelectionOverlay && selectedLayerId != null) {
            val selectedBounds = boundsList.lastOrNull { it.layerId == selectedLayerId }?.rect
            if (selectedBounds != null) {
                val pad = 12f * invScale
                val selRect = RectF(
                    selectedBounds.left - pad,
                    selectedBounds.top - pad,
                    selectedBounds.right + pad,
                    selectedBounds.bottom + pad
                )
                selectionLinePaint.strokeWidth = 2.5f * invScale
                canvas.drawRect(selRect, selectionLinePaint)

                val handleRadius = 8.5f * invScale
                handleStrokePaint.strokeWidth = 2.5f * invScale
                val corners = listOf(
                    selRect.left to selRect.top,
                    selRect.right to selRect.top,
                    selRect.left to selRect.bottom,
                    selRect.right to selRect.bottom
                )
                for ((hx, hy) in corners) {
                    canvas.drawCircle(hx, hy, handleRadius, handleFillPaint)
                    canvas.drawCircle(hx, hy, handleRadius, handleStrokePaint)
                }
            }
        }

        canvas.restore()
        return boundsList
    }

    private fun drawBackgroundFill(
        canvas: Canvas,
        fill: Fill,
        w: Float,
        h: Float,
        time: Float,
        fallbackHex: String
    ) {
        bgPaint.Reset()
        when (fill) {
            is Fill.Solid -> {
                bgPaint.color = parseColorSafe(fill.color, parseColorSafe(fallbackHex, Color.BLACK))
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            is Fill.Gradient -> {
                val colors = fill.stops.map { parseColorSafe(it.first, Color.BLACK) }.toIntArray()
                val positions = fill.stops.map { it.second.coerceIn(0f, 1f) }.toFloatArray()
                val shader: Shader = if (fill.kind == "radial") {
                    RadialGradient(
                        w * 0.5f,
                        h * 0.45f,
                        max(w, h) * 0.7f,
                        colors,
                        positions,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    val rad = (fill.angle * PI / 180.0).toFloat()
                    val cx = w / 2f
                    val cy = h / 2f
                    val dx = cos(rad) * w * 0.6f
                    val dy = sin(rad) * h * 0.6f
                    LinearGradient(
                        cx - dx,
                        cy - dy,
                        cx + dx,
                        cy + dy,
                        colors,
                        positions,
                        Shader.TileMode.CLAMP
                    )
                }
                bgPaint.shader = shader
                canvas.drawRect(0f, 0f, w, h, bgPaint)

                // Add subtle top-right ambient cyan highlight matching the reference screenshots
                val glowShader = RadialGradient(
                    w * 0.82f,
                    h * 0.14f,
                    w * 0.68f,
                    intArrayOf(Color.argb(68, 37, 244, 238), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                bgPaint.shader = glowShader
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            is Fill.Pattern -> {
                bgPaint.color = parseColorSafe(fill.baseColor, Color.parseColor("#06101E"))
                canvas.drawRect(0f, 0f, w, h, bgPaint)

                val patColor = applyAlpha(parseColorSafe(fill.color, Color.parseColor("#25F4EE")), fill.opacity)
                strokePaint.color = patColor
                strokePaint.strokeWidth = 2f
                val step = fill.size.coerceAtLeast(24f)
                val drift = (time * 24f) % step

                when (fill.name) {
                    "dots", "bokeh" -> {
                        shapePaint.Reset()
                        shapePaint.color = patColor
                        val r = if (fill.name == "bokeh") step * 0.25f else 4f
                        var x = drift
                        while (x < w) {
                            var y = drift
                            while (y < h) {
                                canvas.drawCircle(x, y, r, shapePaint)
                                y += step
                            }
                            x += step
                        }
                    }
                    "waves" -> {
                        val path = Path()
                        var y = step
                        while (y < h) {
                            path.reset()
                            path.moveTo(0f, y)
                            var x = 0f
                            while (x <= w) {
                                val wy = y + sin((x / step) + time * 2f) * 16f
                                path.lineTo(x, wy)
                                x += 24f
                            }
                            canvas.drawPath(path, strokePaint)
                            y += step * 1.5f
                        }
                    }
                    "radial" -> {
                        val cx = w / 2f
                        val cy = h / 2f
                        var r = step + drift
                        while (r < max(w, h)) {
                            canvas.drawCircle(cx, cy, r, strokePaint)
                            r += step * 1.4f
                        }
                    }
                    else -> {
                        // Grid / lines
                        var x = drift
                        while (x < w) {
                            canvas.drawLine(x, 0f, x, h, strokePaint)
                            x += step
                        }
                        var y = drift
                        while (y < h) {
                            canvas.drawLine(0f, y, w, y, strokePaint)
                            y += step
                        }
                    }
                }
            }
        }
    }

    private fun drawLayerContent(
        context: Context,
        canvas: Canvas,
        layer: SceneLayer,
        layerLocalTime: Float,
        alpha: Float,
        animProgress: Float
    ): RectF {
        return when (layer.type) {
            "text", "codeblock" -> drawTextLayer(context, canvas, layer, layerLocalTime, alpha, animProgress)
            "counter" -> drawCounterLayer(context, canvas, layer, layerLocalTime, alpha)
            "icon" -> drawIconLayer(canvas, layer, alpha)
            "shape" -> drawShapeLayer(canvas, layer, alpha)
            "chart" -> drawChartLayer(context, canvas, layer, layerLocalTime, alpha)
            "particles" -> drawParticlesLayer(canvas, layer, layerLocalTime, alpha)
            "group" -> {
                var unionRect = RectF(-100f, -100f, 100f, 100f)
                for (child in layer.children) {
                    val r = drawLayerContent(context, canvas, child, layerLocalTime, alpha, animProgress)
                    unionRect.union(r)
                }
                unionRect
            }
            else -> drawShapeLayer(canvas, layer, alpha)
        }
    }

    private fun drawTextLayer(
        context: Context,
        canvas: Canvas,
        layer: SceneLayer,
        layerLocalTime: Float,
        alpha: Float,
        animProgress: Float
    ): RectF {
        val rawText = layer.text.ifEmpty { " " }
        val displayStr = applyTextEffectString(rawText, layer.effect, layerLocalTime, animProgress)

        textPaint.Reset()
        textPaint.isAntiAlias = true
        textPaint.typeface = AppFontRegistry.getTypeface(context, layer.font, layer.weight)
        textPaint.textSize = layer.size.coerceAtLeast(12f)
        val mainColor = applyAlpha(parseColorSafe(layer.color, Color.WHITE), alpha)
        textPaint.color = mainColor

        layer.shadow?.let { s ->
            textPaint.setShadowLayer(
                s.blur.coerceAtLeast(1f),
                s.x,
                s.y,
                applyAlpha(parseColorSafe(s.color, Color.BLACK), alpha)
            )
        }
        if (layer.effect == "neon" || layer.glow != null) {
            val gColor = layer.glow?.color ?: "#25F4EE"
            val gBlur = layer.glow?.blur ?: 24f
            textPaint.setShadowLayer(gBlur, 0f, 0f, applyAlpha(parseColorSafe(gColor, Color.CYAN), alpha))
        }

        // Measure word-wrapped lines without breaking Bengali conjuncts
        val lines = wrapTextLines(displayStr, textPaint, layer.maxWidth.coerceAtLeast(160f))
        val lineSpacing = layer.size * layer.lineHeight.coerceAtLeast(1.25f)
        val totalHeight = lines.size * lineSpacing
        val maxLineW = lines.maxOfOrNull { textPaint.measureText(it) } ?: layer.size

        val bounds = RectF(
            -maxLineW / 2f - 28f,
            -totalHeight / 2f - 18f,
            maxLineW / 2f + 28f,
            totalHeight / 2f + 18f
        )

        // Optional background pill
        if (!layer.bgPillColor.isNullOrBlank()) {
            shapePaint.Reset()
            shapePaint.color = applyAlpha(parseColorSafe(layer.bgPillColor, Color.parseColor("#1C1C1F")), alpha)
            canvas.drawRoundRect(bounds, 28f, 28f, shapePaint)
        }

        // Highlighter swipe effect
        if (layer.effect == "highlighter") {
            shapePaint.Reset()
            shapePaint.color = applyAlpha(Color.parseColor("#3325F4EE"), alpha)
            val swipeW = bounds.width() * (layerLocalTime / 0.8f).coerceIn(0f, 1f)
            canvas.drawRoundRect(
                RectF(bounds.left, bounds.top, bounds.left + swipeW, bounds.bottom),
                18f,
                18f,
                shapePaint
            )
        }

        val fm = textPaint.fontMetrics
        val textCenterOffset = -(fm.ascent + fm.descent) / 2f
        val startY = -totalHeight / 2f + lineSpacing / 2f + textCenterOffset

        for ((idx, line) in lines.withIndex()) {
            val lw = textPaint.measureText(line)
            val lx = when (layer.align) {
                "left" -> -maxLineW / 2f
                "right" -> maxLineW / 2f - lw
                else -> -lw / 2f
            }
            val ly = startY + idx * lineSpacing

            // Glitch RGB offset effect
            if (layer.effect == "glitch") {
                val jitter = sin(layerLocalTime * 35f) * 6f
                textPaint.color = applyAlpha(Color.parseColor("#FF5C8A"), alpha * 0.75f)
                canvas.drawText(line, lx - jitter, ly, textPaint)
                textPaint.color = applyAlpha(Color.parseColor("#25F4EE"), alpha * 0.75f)
                canvas.drawText(line, lx + jitter, ly, textPaint)
                textPaint.color = mainColor
            }

            // Stroke / Outline
            if (layer.effect == "outline" || (!layer.strokeColor.isNullOrBlank() && layer.strokeWidth > 0f)) {
                strokePaint.Reset()
                strokePaint.typeface = textPaint.typeface
                strokePaint.textSize = textPaint.textSize
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = if (layer.strokeWidth > 0f) layer.strokeWidth else 4f
                strokePaint.color = applyAlpha(parseColorSafe(layer.strokeColor ?: "#25F4EE", Color.CYAN), alpha)
                canvas.drawText(line, lx, ly, strokePaint)
            }

            if (layer.effect != "outline") {
                canvas.drawText(line, lx, ly, textPaint)
            }
        }

        return bounds
    }

    private fun drawCounterLayer(
        context: Context,
        canvas: Canvas,
        layer: SceneLayer,
        layerLocalTime: Float,
        alpha: Float
    ): RectF {
        val countAnim = layer.anim.firstOrNull { it.preset == "countUp" }
        val duration = countAnim?.duration ?: (layer.end - layer.start).coerceAtLeast(1f)
        val rawP = (layerLocalTime / duration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
        val easedP = applyEasing(rawP, countAnim?.ease ?: "easeOutExpo")
        val value = layer.counterFrom + (layer.counterTo - layer.counterFrom) * easedP
        val intStr = value.toInt().toString()
        val formatted = when (layer.counterFormat) {
            "en-digits" -> intStr
            "currency" -> "৳" + BnStrings.toBnDigits(intStr)
            "percent" -> BnStrings.toBnDigits(intStr) + "%"
            else -> BnStrings.toBnDigits(intStr)
        }
        val proxyLayer = layer.copy(type = "text", text = formatted)
        return drawTextLayer(context, canvas, proxyLayer, layerLocalTime, alpha, 1f)
    }

    private fun drawIconLayer(
        canvas: Canvas,
        layer: SceneLayer,
        alpha: Float
    ): RectF {
        val w = layer.width.coerceAtLeast(80f)
        val h = layer.height.coerceAtLeast(80f)
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)

        shapePaint.Reset()
        shapePaint.color = applyAlpha(parseColorSafe(layer.fill, Color.parseColor("#25F4EE")), alpha)
        layer.glow?.let { g ->
            shapePaint.setShadowLayer(
                g.blur.coerceAtLeast(1f),
                0f,
                0f,
                applyAlpha(parseColorSafe(g.color, Color.parseColor("#25F4EE")), alpha * 0.65f)
            )
        }
        canvas.drawRoundRect(rect, layer.radius, layer.radius, shapePaint)

        // Draw crisp vector icon glyph in the centre
        val glyphColor = applyAlpha(parseColorSafe(layer.iconColor, Color.BLACK), alpha)
        val s = (min(w, h) * 0.26f)
        strokePaint.Reset()
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = (s * 0.22f).coerceAtLeast(6f)
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeJoin = Paint.Join.ROUND
        strokePaint.color = glyphColor

        val path = Path()
        when (layer.iconName.lowercase()) {
            "zap", "bolt" -> {
                // Lightning bolt matching Screenshot 2
                path.moveTo(s * 0.15f, -s * 0.95f)
                path.lineTo(-s * 0.65f, s * 0.1f)
                path.lineTo(s * 0.05f, s * 0.1f)
                path.lineTo(-s * 0.15f, s * 0.95f)
                path.lineTo(s * 0.65f, -s * 0.1f)
                path.lineTo(-s * 0.05f, -s * 0.1f)
                path.close()
                canvas.drawPath(path, strokePaint)
            }
            "play" -> {
                shapePaint.Reset()
                shapePaint.color = glyphColor
                path.moveTo(-s * 0.45f, -s * 0.7f)
                path.lineTo(-s * 0.45f, s * 0.7f)
                path.lineTo(s * 0.75f, 0f)
                path.close()
                canvas.drawPath(path, shapePaint)
            }
            "code" -> {
                // Brand code-to-video logo
                path.moveTo(-s * 0.45f, -s * 0.55f)
                path.lineTo(-s * 0.95f, 0f)
                path.lineTo(-s * 0.45f, s * 0.55f)
                path.moveTo(s * 0.45f, -s * 0.55f)
                path.lineTo(s * 0.95f, 0f)
                path.lineTo(s * 0.45f, s * 0.55f)
                canvas.drawPath(path, strokePaint)

                shapePaint.Reset()
                shapePaint.color = glyphColor
                val tri = Path()
                tri.moveTo(-s * 0.22f, -s * 0.48f)
                tri.lineTo(-s * 0.22f, s * 0.48f)
                tri.lineTo(s * 0.35f, 0f)
                tri.close()
                canvas.drawPath(tri, shapePaint)
            }
            "check" -> {
                path.moveTo(-s * 0.65f, s * 0.05f)
                path.lineTo(-s * 0.15f, s * 0.55f)
                path.lineTo(s * 0.7f, -s * 0.45f)
                canvas.drawPath(path, strokePaint)
            }
            "star", "sparkles" -> {
                for (i in 0 until 5) {
                    val a1 = (i * 72 - 90) * PI / 180.0
                    val a2 = ((i * 72 + 36) - 90) * PI / 180.0
                    val x1 = (cos(a1) * s * 0.85f).toFloat()
                    val y1 = (sin(a1) * s * 0.85f).toFloat()
                    val x2 = (cos(a2) * s * 0.38f).toFloat()
                    val y2 = (sin(a2) * s * 0.38f).toFloat()
                    if (i == 0) path.moveTo(x1, y1) else path.lineTo(x1, y1)
                    path.lineTo(x2, y2)
                }
                path.close()
                canvas.drawPath(path, strokePaint)
            }
            else -> {
                canvas.drawCircle(0f, 0f, s * 0.7f, strokePaint)
                path.moveTo(-s * 0.25f, -s * 0.35f)
                path.lineTo(-s * 0.25f, s * 0.35f)
                path.lineTo(s * 0.4f, 0f)
                path.close()
                canvas.drawPath(path, strokePaint)
            }
        }
        return rect
    }

    private fun drawShapeLayer(
        canvas: Canvas,
        layer: SceneLayer,
        alpha: Float
    ): RectF {
        val w = layer.width.coerceAtLeast(20f)
        val h = layer.height.coerceAtLeast(20f)
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)

        shapePaint.Reset()
        shapePaint.color = applyAlpha(parseColorSafe(layer.fill, Color.parseColor("#25F4EE")), alpha)

        when (layer.shape) {
            "circle" -> {
                val r = min(w, h) / 2f
                canvas.drawCircle(0f, 0f, r, shapePaint)
            }
            "ring" -> {
                strokePaint.Reset()
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = if (layer.strokeWidth > 0f) layer.strokeWidth else 14f
                strokePaint.color = applyAlpha(parseColorSafe(layer.strokeColor ?: layer.fill, Color.CYAN), alpha)
                canvas.drawCircle(0f, 0f, min(w, h) / 2f, strokePaint)
            }
            "ellipse" -> canvas.drawOval(rect, shapePaint)
            "star", "polygon" -> {
                val points = if (layer.shape == "star") 5 else 6
                val path = Path()
                val rOuter = min(w, h) / 2f
                val rInner = if (layer.shape == "star") rOuter * 0.45f else rOuter
                val totalVertices = if (layer.shape == "star") points * 2 else points
                for (i in 0 until totalVertices) {
                    val r = if (layer.shape == "star" && i % 2 == 1) rInner else rOuter
                    val angle = (i * 360.0 / totalVertices - 90.0) * PI / 180.0
                    val px = (cos(angle) * r).toFloat()
                    val py = (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, shapePaint)
            }
            "arrow" -> {
                strokePaint.Reset()
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = 12f
                strokePaint.strokeCap = Paint.Cap.ROUND
                strokePaint.color = shapePaint.color
                canvas.drawLine(-w / 2f, 0f, w / 2f, 0f, strokePaint)
                canvas.drawLine(w / 2f - 36f, -36f, w / 2f, 0f, strokePaint)
                canvas.drawLine(w / 2f - 36f, 36f, w / 2f, 0f, strokePaint)
            }
            "line" -> {
                strokePaint.Reset()
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = (layer.strokeWidth.takeIf { it > 0f } ?: 8f)
                strokePaint.color = shapePaint.color
                canvas.drawLine(-w / 2f, 0f, w / 2f, 0f, strokePaint)
            }
            else -> {
                canvas.drawRoundRect(rect, layer.radius, layer.radius, shapePaint)
                if (!layer.strokeColor.isNullOrBlank() && layer.strokeWidth > 0f) {
                    strokePaint.Reset()
                    strokePaint.style = Paint.Style.STROKE
                    strokePaint.strokeWidth = layer.strokeWidth
                    strokePaint.color = applyAlpha(parseColorSafe(layer.strokeColor, Color.CYAN), alpha)
                    canvas.drawRoundRect(rect, layer.radius, layer.radius, strokePaint)
                }
            }
        }
        return rect
    }

    private fun drawChartLayer(
        context: Context,
        canvas: Canvas,
        layer: SceneLayer,
        layerLocalTime: Float,
        alpha: Float
    ): RectF {
        val w = layer.width.coerceAtLeast(300f)
        val h = layer.height.coerceAtLeast(240f)
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)
        val progress = (layerLocalTime / 1.0f).coerceIn(0f, 1f)
        val eased = applyEasing(progress, "easeOutExpo")

        val data = layer.chartData.ifEmpty { listOf("ক" to 40f, "খ" to 75f, "গ" to 95f) }
        val maxVal = (data.maxOfOrNull { it.second } ?: 100f).coerceAtLeast(1f)
        val count = data.size
        val slotW = w / count
        val barW = slotW * 0.56f

        textPaint.Reset()
        textPaint.isAntiAlias = true
        textPaint.typeface = AppFontRegistry.getTypeface(context, layer.font, 600)
        textPaint.textSize = 36f
        textPaint.color = applyAlpha(Color.WHITE, alpha)

        for ((i, pair) in data.withIndex()) {
            val barH = (pair.second / maxVal) * (h * 0.75f) * eased
            val bx = -w / 2f + i * slotW + (slotW - barW) / 2f
            val by = h / 2f - 50f - barH
            val colorHex = layer.chartPalette[i % layer.chartPalette.size]
            shapePaint.Reset()
            shapePaint.color = applyAlpha(parseColorSafe(colorHex, Color.CYAN), alpha)
            canvas.drawRoundRect(RectF(bx, by, bx + barW, h / 2f - 50f), 16f, 16f, shapePaint)

            val lw = textPaint.measureText(pair.first)
            canvas.drawText(pair.first, bx + barW / 2f - lw / 2f, h / 2f - 6f, textPaint)
        }
        return rect
    }

    private fun drawParticlesLayer(
        canvas: Canvas,
        layer: SceneLayer,
        layerLocalTime: Float,
        alpha: Float
    ): RectF {
        val rng = java.util.Random(layer.particleSeed.toLong())
        val count = layer.particleCount.coerceIn(5, 120)
        shapePaint.Reset()
        for (i in 0 until count) {
            val baseX = (rng.nextFloat() - 0.5f) * 960f
            val baseY = (rng.nextFloat() - 0.5f) * 1600f
            val speed = 40f + rng.nextFloat() * 140f
            val radius = 5f + rng.nextFloat() * 12f
            val colorHex = layer.particleColors[i % layer.particleColors.size]
            shapePaint.color = applyAlpha(parseColorSafe(colorHex, Color.CYAN), alpha * 0.75f)

            val py = when (layer.particlePreset) {
                "rain", "snow", "confetti" -> ((baseY + layerLocalTime * speed * 2.2f + 800f) % 1600f) - 800f
                else -> baseY - sin(layerLocalTime * 2f + i) * 45f
            }
            val px = baseX + cos(layerLocalTime * 1.5f + i) * 28f
            canvas.drawCircle(px, py, radius, shapePaint)
        }
        return RectF(-400f, -400f, 400f, 400f)
    }

    private fun drawSafeZoneOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        mode: String,
        invScale: Float
    ) {
        strokePaint.Reset()
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 2f * invScale
        strokePaint.pathEffect = DashPathEffect(floatArrayOf(12f * invScale, 12f * invScale), 0f)
        strokePaint.color = Color.parseColor("#AAFFB020")

        val sideMargin = if (h > w) 90f else 120f
        val topMargin = if (h > w) 220f else 90f
        val bottomMargin = when (mode) {
            "TikTok", "Reels", "Shorts" -> if (h > w) 340f else 120f
            else -> if (h > w) 220f else 110f
        }
        canvas.drawRect(
            RectF(sideMargin, topMargin, w - sideMargin, h - bottomMargin),
            strokePaint
        )
        strokePaint.pathEffect = null
    }

    private data class AnimTransform(
        val dx: Float = 0f,
        val dy: Float = 0f,
        val scaleX: Float = 1f,
        val scaleY: Float = 1f,
        val rotation: Float = 0f,
        val opacity: Float = 1f,
        val effectProgress: Float = 1f
    )

    private fun evaluateAnimations(layer: SceneLayer, localTime: Float): AnimTransform {
        var dx = 0f
        var dy = 0f
        var sx = 1f
        var sy = 1f
        var rot = 0f
        var op = 1f
        var eff = 1f

        for (anim in layer.anim) {
            val dur = anim.duration.coerceAtLeast(0.05f)
            val rawT = ((localTime - anim.at) / dur).coerceIn(0f, 1f)
            val p = applyEasing(rawT, anim.ease)

            when (anim.preset) {
                "fadeIn" -> op *= rawT
                "fadeOut" -> if (localTime >= anim.at) op *= (1f - rawT)
                "popIn", "scaleIn" -> {
                    sx *= p
                    sy *= p
                    op *= rawT.coerceIn(0f, 1f)
                }
                "bounceIn" -> {
                    val bp = applyEasing(rawT, "easeOutBounce")
                    sx *= bp
                    sy *= bp
                }
                "scaleOut" -> if (localTime >= anim.at) {
                    sx *= (1f - p)
                    sy *= (1f - p)
                    op *= (1f - rawT)
                }
                "slideUp" -> {
                    dy += (1f - p) * 140f
                    op *= rawT
                }
                "slideDown" -> {
                    dy -= (1f - p) * 140f
                    op *= rawT
                }
                "slideLeft" -> {
                    dx += (1f - p) * 180f
                    op *= rawT
                }
                "slideRight" -> {
                    dx -= (1f - p) * 180f
                    op *= rawT
                }
                "rotateIn" -> {
                    rot += (1f - p) * -45f
                    sx *= p
                    sy *= p
                    op *= rawT
                }
                "flipIn" -> {
                    sx *= p
                    op *= rawT
                }
                "float" -> {
                    if (localTime >= anim.at) {
                        dy += sin((localTime - anim.at) * 3.2f) * 18f
                    }
                }
                "pulse", "heartbeat" -> {
                    if (localTime >= anim.at) {
                        val pulseScale = 1f + sin((localTime - anim.at) * 5f) * 0.06f
                        sx *= pulseScale
                        sy *= pulseScale
                    }
                }
                "shake", "wobble" -> {
                    if (localTime >= anim.at && localTime <= anim.at + dur) {
                        dx += sin(localTime * 36f) * 14f * (1f - rawT)
                    }
                }
                "spin" -> {
                    if (localTime >= anim.at) {
                        rot += rawT * 360f
                    }
                }
                "kenBurns" -> {
                    val kb = 1f + rawT * 0.14f
                    sx *= kb
                    sy *= kb
                }
                "typewriter", "wordByWord", "charByChar" -> {
                    eff = rawT
                }
            }
        }
        return AnimTransform(dx, dy, sx, sy, rot, op, eff)
    }

    fun applyEasing(t: Float, ease: String): Float {
        val x = t.coerceIn(0f, 1f)
        return when (ease) {
            "linear" -> x
            "easeIn" -> x * x * x
            "easeOut" -> 1f - (1f - x).pow(3)
            "easeInOut", "easeInOutCubic" -> if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
            "easeOutBack" -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
            }
            "easeInBack" -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                c3 * x * x * x - c1 * x * x
            }
            "easeOutExpo" -> if (x == 1f) 1f else 1f - 2f.pow(-10f * x)
            "easeOutElastic", "spring" -> {
                if (x == 0f || x == 1f) x
                else 2f.pow(-10f * x) * sin(((x * 10f - 0.75f) * (2.0 * PI / 3.0)).toFloat()) + 1f
            }
            "easeOutBounce" -> {
                val n1 = 7.5625f
                val d1 = 2.75f
                when {
                    x < 1f / d1 -> n1 * x * x
                    x < 2f / d1 -> {
                        val xm = x - 1.5f / d1
                        n1 * xm * xm + 0.75f
                    }
                    x < 2.5f / d1 -> {
                        val xm = x - 2.25f / d1
                        n1 * xm * xm + 0.9375f
                    }
                    else -> {
                        val xm = x - 2.625f / d1
                        n1 * xm * xm + 0.984375f
                    }
                }
            }
            else -> 1f - (1f - x).pow(3)
        }
    }

    /**
     * Uses BreakIterator grapheme clusters so Bengali conjuncts and vowel signs never tear apart.
     */
    private fun applyTextEffectString(
        text: String,
        effect: String,
        localTime: Float,
        animProgress: Float
    ): String {
        val p = if (animProgress < 1f) animProgress else (localTime / 1.2f).coerceIn(0f, 1f)
        return when (effect) {
            "typewriter", "charByChar" -> {
                val clusters = splitGraphemeClusters(text)
                val takeCount = (clusters.size * p).toInt().coerceIn(1, clusters.size)
                clusters.take(takeCount).joinToString("")
            }
            "wordByWord" -> {
                val words = text.split(" ")
                val takeCount = (words.size * p).toInt().coerceIn(1, words.size)
                words.take(takeCount).joinToString(" ")
            }
            else -> text
        }
    }

    fun splitGraphemeClusters(text: String): List<String> {
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(text)
        val clusters = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            clusters.add(text.substring(start, end))
            start = end
            end = iterator.next()
        }
        return if (clusters.isEmpty()) listOf(text) else clusters
    }

    private fun wrapTextLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val paragraphs = text.split("\n")
        val result = mutableListOf<String>()
        for (para in paragraphs) {
            val words = para.split(" ")
            var currentLine = ""
            for (word in words) {
                val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (paint.measureText(candidate) <= maxWidth || currentLine.isEmpty()) {
                    currentLine = candidate
                } else {
                    result.add(currentLine)
                    currentLine = word
                }
            }
            if (currentLine.isNotEmpty()) result.add(currentLine)
        }
        return if (result.isEmpty()) listOf(text) else result
    }

    fun parseColorSafe(hex: String?, defaultColor: Int): Int {
        if (hex.isNullOrBlank()) return defaultColor
        return try {
            Color.parseColor(hex.trim())
        } catch (_: Exception) {
            defaultColor
        }
    }

    private fun applyAlpha(color: Int, alphaFactor: Float): Int {
        val baseA = Color.alpha(color)
        val newA = (baseA * alphaFactor).toInt().coerceIn(0, 255)
        return Color.argb(newA, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun Paint.Reset() {
        reset()
        isAntiAlias = true
    }
}
