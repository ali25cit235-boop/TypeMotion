package com.typemotion.app.ui.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.typemotion.app.export.FrameRenderer
import com.typemotion.app.model.EntranceState
import com.typemotion.app.model.Project
import com.typemotion.app.model.TimelineEmoji
import com.typemotion.app.model.TimelineFlightMap
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.model.entranceState
import com.typemotion.app.ui.fonts.FontRegistry
import com.typemotion.app.ui.text.TextEntrance
import com.typemotion.app.ui.text.TextStylePresets

/**
 * 9:16 preview canvas (Part A / Step 2, extended Part B / Step 3,
 * Part D / Step 5).
 *
 * Draws the timeline at [timeMs] with android.graphics.Paint on an
 * offscreen bitmap at preview size — the same [entranceState] maths
 * and the same word wrap as [FrameRenderer], and the same layer
 * functions ([FrameRenderer.drawBackground] /
 * [FrameRenderer.drawSticker] / [FrameRenderer.drawFlightMaps] /
 * [FrameRenderer.drawEmojis]) the export renderer calls — so the
 * preview is exactly what the export renders.
 *
 * Step 5: the offscreen frame is passed through
 * [FrameRenderer.applyEffect] (the project's colour effect + vignette)
 * before it is blitted, so an effect looks identical in preview and
 * in the exported MP4. Dragging on the canvas moves the selected
 * sticker, flight map or emoji (whichever is selected).
 */
@Composable
fun PreviewCanvas(
    project: Project,
    timeMs: Long,
    drawWatermark: Boolean = true,
    selectedSticker: TimelineSticker? = null,
    onStickerMoved: ((TimelineSticker, Float, Float) -> Unit)? = null,
    selectedFlightMap: TimelineFlightMap? = null,
    onFlightMapMoved: ((TimelineFlightMap, Float, Float) -> Unit)? = null,
    selectedEmoji: TimelineEmoji? = null,
    onEmojiMoved: ((TimelineEmoji, Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Cache the resolved Typefaces per font id for this composition.
    val typefaceCache = remember { mutableMapOf<String, Typeface?>() }
    // Whichever overlay is selected gets dragged (sticker wins ties).
    val dragTarget = selectedSticker?.id ?: selectedFlightMap?.id ?: selectedEmoji?.id
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .background(Color(0xFF0C0A09))
            .then(
                if (dragTarget != null) {
                    Modifier.pointerInput(dragTarget) {
                        detectDragGestures { change, _ ->
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f) return@detectDragGestures
                            val xFrac = (change.position.x / w).coerceIn(0.05f, 0.95f)
                            val yFrac = (change.position.y / h).coerceIn(0.05f, 0.95f)
                            when {
                                selectedSticker != null && onStickerMoved != null ->
                                    onStickerMoved(selectedSticker, xFrac, yFrac)
                                selectedFlightMap != null && onFlightMapMoved != null ->
                                    onFlightMapMoved(selectedFlightMap, xFrac, yFrac)
                                selectedEmoji != null && onEmojiMoved != null ->
                                    onEmojiMoved(selectedEmoji, xFrac, yFrac)
                            }
                        }
                    }
                } else Modifier
            )
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        if (canvasWidth <= 0f || canvasHeight <= 0f) return@Canvas
        // Render the frame into an offscreen bitmap at preview size,
        // then blit it (with the project effect applied) — one draw
        // path shared with the export renderer.
        val offscreen = Bitmap.createBitmap(
            canvasWidth.toInt(), canvasHeight.toInt(), Bitmap.Config.ARGB_8888
        )
        val native = Canvas(offscreen)
        native.drawColor(FrameRenderer.BACKGROUND_COLOR)
        FrameRenderer.drawBackground(context, native, project.background, canvasWidth, canvasHeight)
        val line: TimelineLine? = project.lines.firstOrNull {
            timeMs in it.startMs until it.endMs
        }
        if (line != null) {
            val preset = TextStylePresets.presetById(line.presetId)
            val entrance = preset?.entrance ?: TextEntrance.POP
            val state: EntranceState = entranceState(
                entrance, timeMs - line.startMs, line.durationMs, line.text.length
            )
            if (state.visible && state.alpha > 0f) {
                val visibleText = line.text.take(state.visibleChars)
                if (visibleText.isNotEmpty()) {
                    val font = FontRegistry.fontById(line.fontId)
                    val typeface: Typeface? = font?.let {
                        typefaceCache.getOrPut(it.id) {
                            FontRegistry.typefaceFor(context, it)
                        }
                    }
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.typeface = typeface ?: Typeface.DEFAULT_BOLD
                        textSize = canvasWidth * 0.085f
                        color = android.graphics.Color.WHITE
                        alpha = (state.alpha * 255f).toInt().coerceIn(0, 255)
                        textAlign = Paint.Align.CENTER
                    }
                    val wrapped = FrameRenderer.wrapText(
                        visibleText, paint, canvasWidth * 0.84f
                    )
                    val lineHeight = paint.fontSpacing
                    val totalHeight = lineHeight * wrapped.size
                    var baselineY = canvasHeight / 2f - totalHeight / 2f + lineHeight * 0.72f
                    native.save()
                    native.translate(
                        canvasWidth * state.offsetXFrac,
                        canvasHeight * state.offsetYFrac
                    )
                    native.scale(state.scale, state.scale, canvasWidth / 2f, canvasHeight / 2f)
                    for (wrappedLine in wrapped) {
                        native.drawText(wrappedLine, canvasWidth / 2f, baselineY, paint)
                        baselineY += lineHeight
                    }
                    native.restore()
                }
            }
        }
        // Stickers — same draw path as export (FrameRenderer).
        for (sticker in project.stickers) {
            val localMs = timeMs - sticker.startMs
            if (localMs < 0 || localMs >= sticker.durationMs) continue
            FrameRenderer.drawSticker(
                context, native, sticker, localMs, canvasWidth, canvasHeight
            )
        }
        // Step 5 overlays — same draw path as export (FrameRenderer).
        FrameRenderer.drawFlightMaps(native, project, timeMs, canvasWidth, canvasHeight)
        FrameRenderer.drawEmojis(native, project, timeMs, canvasWidth, canvasHeight)
        // Watermark (small, corner) — same hook as the export renderer.
        if (drawWatermark) {
            val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.DEFAULT_BOLD
                textSize = canvasWidth * 0.028f
                color = android.graphics.Color.WHITE
                alpha = 140
                textAlign = Paint.Align.RIGHT
            }
            native.drawText(
                FrameRenderer.WATERMARK_TEXT,
                canvasWidth - canvasWidth * 0.033f,
                canvasHeight - canvasHeight * 0.025f,
                watermarkPaint
            )
        }
        // Colour effect + vignette (Step 5) — identical to export.
        val effected = FrameRenderer.applyEffect(offscreen, project.effect)
        drawImage(effected.asImageBitmap())
        effected.recycle()
    }
}
