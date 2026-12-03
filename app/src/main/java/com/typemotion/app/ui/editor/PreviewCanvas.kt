package com.typemotion.app.ui.editor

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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.typemotion.app.export.FrameRenderer
import com.typemotion.app.model.EntranceState
import com.typemotion.app.model.Project
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.model.entranceState
import com.typemotion.app.ui.fonts.FontRegistry
import com.typemotion.app.ui.text.TextEntrance
import com.typemotion.app.ui.text.TextStylePresets

/**
 * 9:16 preview canvas (Part A / Step 2, extended Part B / Step 3).
 *
 * Draws the timeline at [timeMs] with android.graphics.Paint on the
 * Compose Canvas — the same [entranceState] maths and the same word wrap
 * as [FrameRenderer], so the preview is exactly what the export renders.
 * The canvas is dark, the text is centred, and the small "TypeMotion"
 * watermark sits in the bottom-right corner when [drawWatermark] is on
 * (Step 3 toggle; default on).
 *
 * Step 3: stickers placed on the timeline are drawn here too, via
 * [FrameRenderer.drawSticker] — the same function the export renderer
 * calls, so the sticker's GIF frame + entry animation match the export
 * frame for frame. Dragging on the canvas moves the [selectedSticker]
 * (its centre follows the finger); size/duration/animation are edited
 * with the sliders in the editor below.
 */
@Composable
fun PreviewCanvas(
    project: Project,
    timeMs: Long,
    drawWatermark: Boolean = true,
    selectedSticker: TimelineSticker? = null,
    onStickerMoved: ((TimelineSticker, Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Cache the resolved Typefaces per font id for this composition.
    val typefaceCache = remember { mutableMapOf<String, Typeface?>() }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .background(Color(0xFF0C0A09))
            .then(
                if (selectedSticker != null && onStickerMoved != null) {
                    Modifier.pointerInput(selectedSticker.id) {
                        detectDragGestures { change, _ ->
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f) return@detectDragGestures
                            onStickerMoved(
                                selectedSticker,
                                (change.position.x / w).coerceIn(0.05f, 0.95f),
                                (change.position.y / h).coerceIn(0.05f, 0.95f)
                            )
                        }
                    }
                } else Modifier
            )
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val line: TimelineLine? = project.lines.firstOrNull {
            timeMs in it.startMs until it.endMs
        }
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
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
        }
    }
}
