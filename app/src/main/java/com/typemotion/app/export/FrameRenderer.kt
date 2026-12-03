package com.typemotion.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.typemotion.app.media.BackgroundStore
import com.typemotion.app.media.GifMovie
import com.typemotion.app.model.BackgroundMode
import com.typemotion.app.model.EntranceState
import com.typemotion.app.model.Project
import com.typemotion.app.model.ProjectEffect
import com.typemotion.app.model.TimelineBackground
import com.typemotion.app.model.TimelineEmoji
import com.typemotion.app.model.TimelineFlightMap
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.model.combinedMatrix
import com.typemotion.app.model.entranceState
import com.typemotion.app.model.stickerEntranceState
import com.typemotion.app.ui.fonts.FontRegistry
import com.typemotion.app.ui.text.TextEntrance
import com.typemotion.app.ui.text.TextStylePresets
import kotlin.math.atan2

/**
 * Export frame renderer (Part A / Step 2).
 *
 * Draws ONE video frame (1080×1920) for a given timeline time: dark
 * canvas, the active line's text centred with its font + entrance
 * animation, and the small "TypeMotion" watermark in the bottom-right
 * corner. The Compose preview canvas uses the same [entranceState]
 * maths, so preview and export match frame for frame.
 *
 * The watermark draw hook lives here by design (PLAN.md Step 3 scope):
 * it is minimal — small, corner, semi-transparent — and [drawWatermark]
 * is a single flag the Step 3 settings toggle will drive.
 */
object FrameRenderer {

    /** Canvas background — the parked theme's dark surface. */
    val BACKGROUND_COLOR: Int = 0xFF0C0A09.toInt()
    val TEXT_COLOR: Int = Color.WHITE
    const val WATERMARK_TEXT = "TypeMotion"

    /** Base text size as a fraction of the canvas width. */
    private const val TEXT_SIZE_FRAC = 0.085f
    private const val SIDE_MARGIN_FRAC = 0.08f
    private const val WATERMARK_SIZE_FRAC = 0.028f

    /**
     * Render the frame at [timeMs] into a fresh 1080×1920 bitmap.
     * Caller owns the bitmap and must recycle it.
     *
     * Step 5: the project's colour effect is applied here, AFTER all
     * layers are drawn — so the effect covers text, stickers, flight
     * maps, emoji and the background alike, exactly as the preview
     * shows it (PreviewCanvas calls [applyEffect] on its own frame
     * bitmap with the same [ProjectEffect]).
     */
    fun renderFrame(context: Context, project: Project, timeMs: Long, drawWatermark: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawFrame(context, canvas, project, timeMs, drawWatermark)
        return applyEffect(bitmap, project.effect)
    }

    /** Draw the frame at [timeMs] onto an existing [canvas] (1080×1920). */
    fun drawFrame(context: Context, canvas: Canvas, project: Project, timeMs: Long, drawWatermark: Boolean = true) {
        canvas.drawColor(BACKGROUND_COLOR)
        // Step 5 background layer sits BEHIND everything else.
        drawBackground(context, canvas, project.background, 1080f, 1920f)
        val line = activeLineAt(project, timeMs)
        if (line != null) drawLine(context, canvas, line, timeMs - line.startMs)
        drawStickers(context, canvas, project, timeMs)
        drawFlightMaps(canvas, project, timeMs)
        drawEmojis(canvas, project, timeMs)
        if (drawWatermark) drawWatermark(canvas)
    }

    // ---- Step 5: effects (shared by preview + export) ----

    /**
     * Apply [effect] to a finished frame bitmap and return the result.
     * Returns [source] itself when the effect is the identity (no copy,
     * no cost). Otherwise the caller owns the returned bitmap and the
     * source is recycled here.
     */
    fun applyEffect(source: Bitmap, effect: ProjectEffect): Bitmap {
        val matrix = combinedMatrix(effect)
        if (matrix == null && effect.vignette <= 0f) return source
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (matrix != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(matrix)
            }
            canvas.drawBitmap(source, 0f, 0f, paint)
        } else {
            canvas.drawBitmap(source, 0f, 0f, null)
        }
        source.recycle()
        if (effect.vignette > 0f) drawVignette(canvas, out.width.toFloat(), out.height.toFloat(), effect.vignette)
        return out
    }

    /** Dark-corner radial overlay (the vignette half of the effects). */
    fun drawVignette(canvas: Canvas, width: Float, height: Float, strength: Float) {
        val edgeAlpha = (strength.coerceIn(0f, 1f) * 0.60f * 255f).toInt().coerceIn(0, 255)
        if (edgeAlpha <= 0) return
        val shader = RadialGradient(
            width / 2f, height / 2f,
            maxOf(width, height) * 0.72f,
            intArrayOf(Color.TRANSPARENT, Color.argb(edgeAlpha, 0, 0, 0)),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        val paint = Paint().apply { this.shader = shader }
        canvas.drawRect(0f, 0f, width, height, paint)
    }

    // ---- Step 5: background layer ----

    /** Decoded background bitmaps, keyed by file name — export renders
     * 30 frames a second, so the photo is decoded once, not per frame.
     * Capped at 4 entries; the whole cache is dropped (bitmaps recycled)
     * when it would grow past that. */
    private val backgroundBitmapCache = HashMap<String, Bitmap>()

    private fun backgroundBitmap(context: Context, fileName: String): Bitmap? {
        backgroundBitmapCache[fileName]?.let { return it }
        val bitmap = BackgroundStore.decodeSampled(context, fileName) ?: return null
        if (backgroundBitmapCache.size >= 4) {
            for (old in backgroundBitmapCache.values) {
                try { old.recycle() } catch (e: Exception) { /* already gone */ }
            }
            backgroundBitmapCache.clear()
        }
        backgroundBitmapCache[fileName] = bitmap
        return bitmap
    }

    /** Draw a bitmap cover-fit (fill the canvas, cropping the excess). */
    private fun drawCoverBitmap(canvas: Canvas, bitmap: Bitmap, width: Float, height: Float) {
        val scale = maxOf(width / bitmap.width, height / bitmap.height)
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val dst = RectF((width - dw) / 2f, (height - dh) / 2f, (width + dw) / 2f, (height + dh) / 2f)
        canvas.drawBitmap(bitmap, null, dst, null)
    }

    /**
     * Draw the project's background photo layer (Step 5). Segmented:
     * the replacement (solid colour / blurred photo) fills the canvas,
     * then the transparent cutout of the subject is drawn on top.
     * Not segmented (fallback): the photo is drawn as-is, full-bleed.
     * No background set: nothing is drawn (plain dark canvas).
     */
    fun drawBackground(
        context: Context,
        canvas: Canvas,
        background: TimelineBackground?,
        width: Float,
        height: Float
    ) {
        if (background == null) return
        if (background.segmented && background.cutoutFileName != null) {
            when (background.mode) {
                BackgroundMode.SOLID -> canvas.drawColor(background.colorArgb)
                BackgroundMode.BLUR -> {
                    val blurred = background.blurredFileName?.let { backgroundBitmap(context, it) }
                    if (blurred != null) drawCoverBitmap(canvas, blurred, width, height)
                    else canvas.drawColor(background.colorArgb)
                }
                BackgroundMode.ORIGINAL -> {
                    val original = backgroundBitmap(context, background.originalFileName)
                    if (original != null) drawCoverBitmap(canvas, original, width, height)
                }
            }
            val cutout = backgroundBitmap(context, background.cutoutFileName)
            if (cutout != null) drawCoverBitmap(canvas, cutout, width, height)
        } else {
            val original = backgroundBitmap(context, background.originalFileName) ?: return
            drawCoverBitmap(canvas, original, width, height)
        }
    }

    // ---- Step 5: Flight Map VFX ----

    /** Draw every flight-map overlay on screen at [timeMs]. */
    fun drawFlightMaps(
        canvas: Canvas,
        project: Project,
        timeMs: Long,
        canvasWidth: Float = 1080f,
        canvasHeight: Float = 1920f
    ) {
        for (map in project.flightMaps) {
            val localMs = timeMs - map.startMs
            if (localMs < 0 || localMs >= map.durationMs) continue
            drawFlightMap(canvas, map, localMs, canvasWidth, canvasHeight)
        }
    }

    /**
     * One flight map: a rounded panel with our OWN drawn map (dot grid
     * + abstract land shapes — no copied map data), a route line that
     * draws itself across the map as [localMs] runs, and a plane marker
     * (✈) travelling along it. Route progress is localMs / duration,
     * so preview and export agree exactly.
     */
    fun drawFlightMap(
        canvas: Canvas,
        map: TimelineFlightMap,
        localMs: Long,
        canvasWidth: Float,
        canvasHeight: Float
    ) {
        val progress = (localMs.toFloat() / map.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val panelW = (map.sizeFrac * canvasWidth).coerceAtLeast(1f)
        val panelH = panelW * 0.55f
        val left = map.xFrac * canvasWidth - panelW / 2f
        val top = map.yFrac * canvasHeight - panelH / 2f
        val rect = RectF(left, top, left + panelW, top + panelH)

        // Panel.
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE61A2E4A.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, panelW * 0.04f, panelW * 0.04f, panelPaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7FB3D5.toInt()
            style = Paint.Style.STROKE
            strokeWidth = panelW * 0.006f
        }
        canvas.drawRoundRect(rect, panelW * 0.04f, panelW * 0.04f, borderPaint)

        // Clip everything else to the panel.
        canvas.save()
        canvas.clipRect(rect)
        // Dotted grid (the "map").
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x554A90B8.toInt() }
        val stepX = panelW / 14f
        val stepY = panelH / 8f
        var gy = top + stepY
        while (gy < top + panelH) {
            var gx = left + stepX
            while (gx < left + panelW) {
                canvas.drawCircle(gx, gy, panelW * 0.004f, dotPaint)
                gx += stepX
            }
            gy += stepY
        }
        // Abstract land shapes (our own blobs, not real geography).
        val landPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x332E7D9E.toInt() }
        canvas.drawOval(RectF(left + panelW * 0.08f, top + panelH * 0.12f, left + panelW * 0.38f, top + panelH * 0.42f), landPaint)
        canvas.drawOval(RectF(left + panelW * 0.58f, top + panelH * 0.55f, left + panelW * 0.92f, top + panelH * 0.88f), landPaint)
        canvas.drawOval(RectF(left + panelW * 0.62f, top + panelH * 0.08f, left + panelW * 0.86f, top + panelH * 0.30f), landPaint)

        // Route: quadratic bezier from (0.18, 0.68) to (0.82, 0.30),
        // control (0.50, 0.10) — all in panel fractions.
        val p0x = left + panelW * 0.18f
        val p0y = top + panelH * 0.68f
        val cx = left + panelW * 0.50f
        val cy = top + panelH * 0.10f
        val p1x = left + panelW * 0.82f
        val p1y = top + panelH * 0.30f
        fun bezier(t: Float): Pair<Float, Float> {
            val u = 1f - t
            val x = u * u * p0x + 2f * u * t * cx + t * t * p1x
            val y = u * u * p0y + 2f * u * t * cy + t * t * p1y
            return x to y
        }
        val routePath = Path().apply {
            moveTo(p0x, p0y)
            quadTo(cx, cy, p1x, p1y)
        }
        // Faint full route (dashed), then the travelled part solid.
        val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x88FFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = panelW * 0.008f
            pathEffect = DashPathEffect(floatArrayOf(panelW * 0.02f, panelW * 0.018f), 0f)
        }
        canvas.drawPath(routePath, dashedPaint)
        if (progress > 0f) {
            val travelled = Path().apply {
                moveTo(p0x, p0y)
                val steps = 24
                val upto = (progress * steps).toInt().coerceAtLeast(1)
                for (i in 1..upto) {
                    val (x, y) = bezier(i.toFloat() / steps)
                    lineTo(x, y)
                }
            }
            val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFD54F.toInt()
                style = Paint.Style.STROKE
                strokeWidth = panelW * 0.01f
            }
            canvas.drawPath(travelled, solidPaint)
        }
        // Origin / destination dots + labels.
        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(p0x, p0y, panelW * 0.014f, dotFill)
        canvas.drawCircle(p1x, p1y, panelW * 0.014f, dotFill)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = panelW * 0.045f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(map.fromLabel, p0x.coerceIn(left + panelW * 0.1f, left + panelW * 0.9f), p0y + panelH * 0.14f, labelPaint)
        canvas.drawText(map.toLabel, p1x.coerceIn(left + panelW * 0.1f, left + panelW * 0.9f), p1y + panelH * 0.14f, labelPaint)
        // Plane marker at the current route point, rotated along the
        // route's tangent (✈ points up-right by default; +45° aligns it).
        val (px, py) = bezier(progress)
        val t = progress.coerceIn(0f, 0.999f)
        val dx = 2f * (1f - t) * (cx - p0x) + 2f * t * (p1x - cx)
        val dy = 2f * (1f - t) * (cy - p0y) + 2f * t * (p1y - cy)
        val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 45f
        val planePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = panelW * 0.075f
            textAlign = Paint.Align.CENTER
        }
        canvas.save()
        canvas.translate(px, py)
        canvas.rotate(angle)
        canvas.drawText("✈", 0f, planePaint.textSize * 0.35f, planePaint)
        canvas.restore()
        canvas.restore()
    }

    // ---- Step 5: emoji accents ----

    /** Draw every emoji accent on screen at [timeMs]. */
    fun drawEmojis(
        canvas: Canvas,
        project: Project,
        timeMs: Long,
        canvasWidth: Float = 1080f,
        canvasHeight: Float = 1920f
    ) {
        for (emoji in project.emojis) {
            val localMs = timeMs - emoji.startMs
            if (localMs < 0 || localMs >= emoji.durationMs) continue
            drawEmoji(canvas, emoji, canvasWidth, canvasHeight)
        }
    }

    /** One emoji, rendered by the system font (no image files). */
    fun drawEmoji(canvas: Canvas, emoji: TimelineEmoji, canvasWidth: Float, canvasHeight: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT
            textSize = emoji.sizeFrac * canvasWidth
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            emoji.emoji,
            emoji.xFrac * canvasWidth,
            emoji.yFrac * canvasHeight + paint.textSize * 0.35f,
            paint
        )
    }

    /** The line on screen at [timeMs], or null between lines. */
    fun activeLineAt(project: Project, timeMs: Long): TimelineLine? =
        project.lines.firstOrNull { timeMs in it.startMs until it.endMs }

    private fun drawLine(context: Context, canvas: Canvas, line: TimelineLine, localMs: Long) {
        val preset = TextStylePresets.presetById(line.presetId)
        val entrance = preset?.entrance ?: TextEntrance.POP
        val state: EntranceState = entranceState(entrance, localMs, line.durationMs, line.text.length)
        if (!state.visible || state.alpha <= 0f) return
        val visibleText = line.text.take(state.visibleChars)
        if (visibleText.isEmpty()) return

        val font = FontRegistry.fontById(line.fontId)
        val typeface: Typeface? = font?.let { FontRegistry.typefaceFor(context, it) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface ?: Typeface.DEFAULT_BOLD
            textSize = 1080f * TEXT_SIZE_FRAC
            color = TEXT_COLOR
            alpha = (state.alpha * 255f).toInt().coerceIn(0, 255)
            textAlign = Paint.Align.CENTER
        }
        val wrapped = wrapText(visibleText, paint, 1080f * (1f - 2f * SIDE_MARGIN_FRAC))
        val lineHeight = paint.fontSpacing
        val totalHeight = lineHeight * wrapped.size
        var baselineY = 960f - totalHeight / 2f + lineHeight * 0.72f

        canvas.save()
        // Entrance transform around the canvas centre (scale pivots on
        // the centre, so no extra compensation is needed).
        canvas.translate(1080f * state.offsetXFrac, 1920f * state.offsetYFrac)
        canvas.scale(state.scale, state.scale, 540f, 960f)
        for (wrappedLine in wrapped) {
            canvas.drawText(wrappedLine, 540f, baselineY, paint)
            baselineY += lineHeight
        }
        canvas.restore()
    }

    /**
     * Draw every sticker on screen at [timeMs], with its entry animation
     * baked in via the shared [stickerEntranceState] engine — the same
     * maths the preview canvas uses, so preview = export. The GIF frame
     * is the frame at the sticker's local time (it loops underneath the
     * one-shot entry animation).
     */
    fun drawStickers(context: Context, canvas: Canvas, project: Project, timeMs: Long) {
        for (sticker in project.stickers) {
            val localMs = timeMs - sticker.startMs
            if (localMs < 0 || localMs >= sticker.durationMs) continue
            drawSticker(context, canvas, sticker, localMs, 1080f, 1920f)
        }
    }

    /** Draw one sticker on a canvas of [canvasWidth]×[canvasHeight]. */
    fun drawSticker(
        context: Context,
        canvas: Canvas,
        sticker: TimelineSticker,
        localMs: Long,
        canvasWidth: Float,
        canvasHeight: Float
    ) {
        val state: EntranceState =
            stickerEntranceState(sticker.entrance, localMs, sticker.entranceDurationMs)
        if (!state.visible || state.alpha <= 0f) return
        val movie = GifMovie.movieFor(context, sticker.assetPath)
        val cx = sticker.xFrac * canvasWidth
        val cy = sticker.yFrac * canvasHeight
        val width = (sticker.sizeFrac * canvasWidth).coerceAtLeast(1f)
        if (movie != null && movie.width() > 0 && movie.height() > 0) {
            val height = width * movie.height().toFloat() / movie.width().toFloat()
            val left = cx - width / 2f
            val top = cy - height / 2f
            val duration = movie.duration().takeIf { it > 0 } ?: 1000
            @Suppress("DEPRECATION")
            movie.setTime((localMs % duration).toInt())
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (state.alpha * 255f).toInt().coerceIn(0, 255)
            }
            canvas.save()
            canvas.translate(canvasWidth * state.offsetXFrac, canvasHeight * state.offsetYFrac)
            canvas.translate(cx, cy)
            canvas.rotate(state.rotationDegrees)
            canvas.scale(state.scale, state.scale)
            canvas.translate(-cx, -cy)
            canvas.save()
            canvas.translate(left, top)
            canvas.scale(width / movie.width(), height / movie.height())
            @Suppress("DEPRECATION")
            movie.draw(canvas, 0f, 0f, paint)
            canvas.restore()
            canvas.restore()
        } else {
            // Fallback: undecodable GIF — draw its first frame statically.
            val bitmap = GifMovie.firstFrameBitmap(context, sticker.assetPath) ?: return
            val aspect = bitmap.height.toFloat() / bitmap.width.toFloat()
            val height = width * aspect
            val dst = RectF(cx - width / 2f, cy - height / 2f, cx + width / 2f, cy + height / 2f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (state.alpha * 255f).toInt().coerceIn(0, 255)
            }
            canvas.save()
            canvas.translate(canvasWidth * state.offsetXFrac, canvasHeight * state.offsetYFrac)
            canvas.translate(cx, cy)
            canvas.rotate(state.rotationDegrees)
            canvas.scale(state.scale, state.scale)
            canvas.translate(-cx, -cy)
            canvas.drawBitmap(bitmap, null, dst, paint)
            canvas.restore()
            bitmap.recycle()
        }
    }

    private fun drawWatermark(canvas: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textSize = 1080f * WATERMARK_SIZE_FRAC
            color = Color.WHITE
            alpha = 140
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(WATERMARK_TEXT, 1080f - 36f, 1920f - 48f, paint)
    }

    /** Greedy word wrap for one line of text at the given paint. */
    fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = ArrayList<String>()
        for (rawLine in text.split("\n")) {
            var current = StringBuilder()
            for (word in rawLine.split(" ")) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth || current.isEmpty()) {
                    current = StringBuilder(candidate)
                } else {
                    out.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            out.add(current.toString())
        }
        return out
    }

    // ---- Bitmap -> YUV420 (encoder input) ----

    /**
     * Convert an ARGB_8888 bitmap to YUV420. [semiPlanar] = true writes
     * NV12 (interleaved UV, COLOR_FormatYUV420SemiPlanar); false writes
     * I420 (separate U then V planes, COLOR_FormatYUV420Planar).
     * Pure-Kotlin integer maths — no native code, no new dependency.
     * (Export is CPU-bound by this step; a 10 s clip takes on the order
     * of a minute on a mid-range phone. That is the known Step 2 cost;
     * a GPU path is a later optimisation, not a correctness issue.)
     */
    fun bitmapToYuv420(bitmap: Bitmap, semiPlanar: Boolean): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val ySize = width * height
        val uvSize = ySize / 4
        val out = ByteArray(ySize + uvSize * 2)
        var p = 0
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val argb = pixels[row + x]
                val r = (argb shr 16) and 0xFF
                val g = (argb shr 8) and 0xFF
                val b = argb and 0xFF
                // BT.601 full-range-ish conversion, integer only.
                var yy = (66 * r + 129 * g + 25 * b + 128 shr 8) + 16
                if (yy < 16) yy = 16 else if (yy > 235) yy = 235
                out[p++] = yy.toByte()
            }
        }
        if (semiPlanar) {
            // NV12: interleaved U,V at half resolution.
            var uv = ySize
            var y = 0
            while (y < height) {
                var x = 0
                while (x < width) {
                    val argb = pixels[y * width + x]
                    val r = (argb shr 16) and 0xFF
                    val g = (argb shr 8) and 0xFF
                    val b = argb and 0xFF
                    var u = (-38 * r - 74 * g + 112 * b + 128 shr 8) + 128
                    var v = (112 * r - 94 * g - 18 * b + 128 shr 8) + 128
                    if (u < 0) u = 0 else if (u > 255) u = 255
                    if (v < 0) v = 0 else if (v > 255) v = 255
                    out[uv++] = u.toByte()
                    out[uv++] = v.toByte()
                    x += 2
                }
                y += 2
            }
        } else {
            // I420: U plane, then V plane.
            val uPlane = ByteArray(uvSize)
            val vPlane = ByteArray(uvSize)
            var idx = 0
            var y = 0
            while (y < height) {
                var x = 0
                while (x < width) {
                    val argb = pixels[y * width + x]
                    val r = (argb shr 16) and 0xFF
                    val g = (argb shr 8) and 0xFF
                    val b = argb and 0xFF
                    var u = (-38 * r - 74 * g + 112 * b + 128 shr 8) + 128
                    var v = (112 * r - 94 * g - 18 * b + 128 shr 8) + 128
                    if (u < 0) u = 0 else if (u > 255) u = 255
                    if (v < 0) v = 0 else if (v > 255) v = 255
                    uPlane[idx] = u.toByte()
                    vPlane[idx] = v.toByte()
                    idx++
                    x += 2
                }
                y += 2
            }
            System.arraycopy(uPlane, 0, out, ySize, uvSize)
            System.arraycopy(vPlane, 0, out, ySize + uvSize, uvSize)
        }
        return out
    }
}
