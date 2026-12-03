package com.typemotion.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.typemotion.app.media.GifMovie
import com.typemotion.app.model.EntranceState
import com.typemotion.app.model.Project
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.model.entranceState
import com.typemotion.app.model.stickerEntranceState
import com.typemotion.app.ui.fonts.FontRegistry
import com.typemotion.app.ui.text.TextEntrance
import com.typemotion.app.ui.text.TextStylePresets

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
     */
    fun renderFrame(context: Context, project: Project, timeMs: Long, drawWatermark: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawFrame(context, canvas, project, timeMs, drawWatermark)
        return bitmap
    }

    /** Draw the frame at [timeMs] onto an existing [canvas] (1080×1920). */
    fun drawFrame(context: Context, canvas: Canvas, project: Project, timeMs: Long, drawWatermark: Boolean = true) {
        canvas.drawColor(BACKGROUND_COLOR)
        val line = activeLineAt(project, timeMs)
        if (line != null) drawLine(context, canvas, line, timeMs - line.startMs)
        drawStickers(context, canvas, project, timeMs)
        if (drawWatermark) drawWatermark(canvas)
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
