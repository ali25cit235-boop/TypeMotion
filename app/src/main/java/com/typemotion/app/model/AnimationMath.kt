package com.typemotion.app.model

import com.typemotion.app.ui.text.StickerEntrance
import com.typemotion.app.ui.text.TextEntrance
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Entrance-animation maths — ONE engine for preview and export.
 *
 * Both the Compose preview canvas and the MediaCodec export renderer call
 * [entranceState] with the same inputs, so what the user sees while
 * editing is exactly what the exported MP4 contains. Only the five
 * starter entrances from the Step 2 spec are animated here (pop, bounce,
 * slide, fade, typewriter); any other preset falls back to a plain fade.
 *
 * @param localMs milliseconds since this line's [TimelineLine.startMs].
 *   Negative = the line has not started yet.
 * @param lineDurationMs the line's full on-screen duration (typewriter
 *   types across the whole duration, not just the entrance window).
 */
data class EntranceState(
    /** False while the line has not started yet. */
    val visible: Boolean,
    /** 0..1 opacity. */
    val alpha: Float,
    /** Scale factor around the text centre. */
    val scale: Float,
    /** Horizontal offset as a fraction of the canvas width (0 = centred). */
    val offsetXFrac: Float,
    /** Vertical offset as a fraction of the canvas height (0 = centred). */
    val offsetYFrac: Float,
    /** Rotation in degrees around the centre (spin-in; 0 for everything else). */
    val rotationDegrees: Float = 0f,
    /** How many characters of the text are visible (typewriter). */
    val visibleChars: Int
)

fun entranceState(
    entrance: TextEntrance,
    localMs: Long,
    lineDurationMs: Long,
    textLength: Int
): EntranceState {
    if (localMs < 0) {
        return EntranceState(
            visible = false, alpha = 0f, scale = 1f,
            offsetXFrac = 0f, offsetYFrac = 0f, visibleChars = 0
        )
    }
    val p = (localMs.toFloat() / ENTRANCE_DURATION_MS).coerceIn(0f, 1f)
    return when (entrance) {
        TextEntrance.POP -> EntranceState(
            visible = true,
            alpha = p,
            scale = easeOutBack(p),
            offsetXFrac = 0f, offsetYFrac = 0f,
            visibleChars = textLength
        )
        TextEntrance.BOUNCE -> EntranceState(
            visible = true,
            alpha = p.coerceAtLeast(0.2f),
            scale = easeOutBounce(p),
            offsetXFrac = 0f,
            // Drops from above and settles: -18% height -> 0.
            offsetYFrac = (1f - easeOutBounce(p)) * -0.18f,
            visibleChars = textLength
        )
        TextEntrance.SLIDE -> EntranceState(
            visible = true,
            alpha = p,
            scale = 1f,
            // Slides in from the left: -60% width -> 0.
            offsetXFrac = (1f - easeOutCubic(p)) * -0.6f,
            offsetYFrac = 0f,
            visibleChars = textLength
        )
        TextEntrance.FADE -> EntranceState(
            visible = true,
            alpha = p,
            scale = 1f,
            offsetXFrac = 0f, offsetYFrac = 0f,
            visibleChars = textLength
        )
        TextEntrance.TYPEWRITER -> {
            val typed = (localMs.toFloat() / lineDurationMs.coerceAtLeast(1L))
                .coerceIn(0f, 1f)
            EntranceState(
                visible = true,
                alpha = 1f,
                scale = 1f,
                offsetXFrac = 0f, offsetYFrac = 0f,
                visibleChars = (typed * textLength).toInt().coerceIn(0, textLength)
            )
        }
        // All other presets (glitch, karaoke, glow, neon, 3D block):
        // entrance is a plain fade in Step 2; their visual styles land
        // with the effects work. Never invisible, never a crash.
        else -> EntranceState(
            visible = true,
            alpha = p,
            scale = 1f,
            offsetXFrac = 0f, offsetYFrac = 0f,
            visibleChars = textLength
        )
    }
}

/**
 * Sticker entry animation — the SAME [EntranceState] engine as text
 * (Part B / PLAN.md Step 3). One animation per sticker, chosen in the
 * editor; it runs ONCE on entry while the GIF loops underneath.
 * [durationMs] is the per-sticker slider value (200–1500 ms, default
 * 400 ms). After the entry window the state rests at its final values
 * (alpha 1, scale 1, no offset, no rotation), so the sticker simply
 * stays put and loops.
 *
 * @param localMs milliseconds since this sticker's [TimelineSticker.startMs].
 */
fun stickerEntranceState(
    entrance: StickerEntrance,
    localMs: Long,
    durationMs: Long
): EntranceState {
    if (localMs < 0) {
        return EntranceState(
            visible = false, alpha = 0f, scale = 1f,
            offsetXFrac = 0f, offsetYFrac = 0f, rotationDegrees = 0f,
            visibleChars = 0
        )
    }
    val p = (localMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    return when (entrance) {
        StickerEntrance.SLIDE_FROM_LEFT -> EntranceState(
            visible = true, alpha = p, scale = 1f,
            offsetXFrac = (1f - easeOutCubic(p)) * -0.6f, offsetYFrac = 0f,
            visibleChars = 0
        )
        StickerEntrance.SLIDE_FROM_RIGHT -> EntranceState(
            visible = true, alpha = p, scale = 1f,
            offsetXFrac = (1f - easeOutCubic(p)) * 0.6f, offsetYFrac = 0f,
            visibleChars = 0
        )
        StickerEntrance.SLIDE_FROM_TOP -> EntranceState(
            visible = true, alpha = p, scale = 1f,
            offsetXFrac = 0f,
            offsetYFrac = (1f - easeOutCubic(p)) * -0.6f,
            visibleChars = 0
        )
        StickerEntrance.SLIDE_FROM_BOTTOM -> EntranceState(
            visible = true, alpha = p, scale = 1f,
            offsetXFrac = 0f,
            offsetYFrac = (1f - easeOutCubic(p)) * 0.6f,
            visibleChars = 0
        )
        StickerEntrance.POP_IN -> EntranceState(
            visible = true, alpha = p, scale = easeOutBack(p),
            offsetXFrac = 0f, offsetYFrac = 0f, visibleChars = 0
        )
        StickerEntrance.FADE_IN -> EntranceState(
            visible = true, alpha = p, scale = 1f,
            offsetXFrac = 0f, offsetYFrac = 0f, visibleChars = 0
        )
        StickerEntrance.BOUNCE -> EntranceState(
            visible = true, alpha = p.coerceAtLeast(0.2f), scale = easeOutBounce(p),
            offsetXFrac = 0f, offsetYFrac = 0f, visibleChars = 0
        )
        StickerEntrance.ZOOM_IN -> EntranceState(
            visible = true, alpha = p,
            scale = 0.2f + 0.8f * easeOutCubic(p),
            offsetXFrac = 0f, offsetYFrac = 0f, visibleChars = 0
        )
        StickerEntrance.SPIN_IN -> EntranceState(
            visible = true, alpha = p,
            scale = 0.6f + 0.4f * easeOutCubic(p),
            offsetXFrac = 0f, offsetYFrac = 0f,
            rotationDegrees = (1f - easeOutCubic(p)) * 360f,
            visibleChars = 0
        )
    }
}

fun easeOutCubic(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    return 1f - (1f - t) * (1f - t) * (1f - t)
}

/** Overshooting ease — the "pop" spring (c1 = 1.70158, c3 = c1 + 1). */
fun easeOutBack(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (t - 1f).let { it * it * it } + c1 * (t - 1f).let { it * it }
}

fun easeOutBounce(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    val n1 = 7.5625f
    val d1 = 2.75f
    return when {
        t < 1f / d1 -> n1 * t * t
        t < 2f / d1 -> n1 * (t - 1.5f / d1) * (t - 1.5f / d1) + 0.75f
        t < 2.5f / d1 -> n1 * (t - 2.25f / d1) * (t - 2.25f / d1) + 0.9375f
        else -> n1 * (t - 2.625f / d1) * (t - 2.625f / d1) + 0.984375f
    }
}

/** Small helper used by the preview scrubber (kept here for reuse). */
fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)

@Suppress("unused")
fun bounceOffsetY(p: Float): Float = abs(sin(p * PI.toFloat())) * (1f - p)
