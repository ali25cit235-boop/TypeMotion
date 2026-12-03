package com.typemotion.app.ui.text

import androidx.compose.ui.graphics.Color

/**
 * Text style presets for TypeMotion — bundled offline as pure data.
 *
 * There is NO animation engine here on purpose: Part 4 implements the renderer
 * (Compose Animatable / AnimatedVisibility / GraphicsLayer) on top of these
 * presets. Adding a style later means adding ONE [TextStylePreset] entry to
 * [TextStylePresets.presets]; no per-preset code paths exist anywhere in this
 * file. All sizes are dp, all colours are ARGB [Color] values.
 */

/** Entrance animation of a text style. One preset exists per entrance. */
enum class TextEntrance {
    POP,
    BOUNCE,
    SLIDE,
    FADE,
    TYPEWRITER,
    GLITCH,
    KARAOKE,
    GLOW,
    NEON,
    BLOCK_3D
}

/**
 * One text style.
 *
 * @param id stable id, e.g. "glow".
 * @param displayName name shown in the style picker, e.g. "Glow".
 * @param entrance which entrance animation Part 4 plays for this style.
 * @param description one-line picker subtitle.
 * @param glowColor colour of the outer glow (GLOW, NEON); null = no glow.
 * @param glowRadius glow blur radius in dp (GLOW, NEON).
 * @param outlineWidth text outline stroke width in dp (BLOCK_3D, NEON).
 * @param outlineColor outline / second glitch-copy colour (BLOCK_3D, NEON, GLITCH).
 * @param highlightColor karaoke highlight colour sweeping across the text.
 * @param shadowColor drop-shadow / first glitch-copy colour (BLOCK_3D, GLITCH).
 * @param shadowOffsetY drop-shadow vertical offset in dp (BLOCK_3D).
 * @param letterSpacing extra letter spacing in sp.
 */
data class TextStylePreset(
    val id: String,
    val displayName: String,
    val entrance: TextEntrance,
    val description: String,
    val glowColor: Color? = null,
    val glowRadius: Float = 0f,
    val outlineWidth: Float = 0f,
    val outlineColor: Color? = null,
    val highlightColor: Color? = null,
    val shadowColor: Color? = null,
    val shadowOffsetY: Float = 0f,
    val letterSpacing: Float = 0f
)

object TextStylePresets {

    /**
     * The full preset set — one per [TextEntrance]. DATA-DRIVEN: to add a style,
     * add ONE [TextStylePreset] entry here. [allPresets], [presetById] and
     * [presetsByEntrance] all read this list, so they work for future entries
     * with no code changes.
     */
    val presets: List<TextStylePreset> = listOf(
        TextStylePreset(
            id = "pop",
            displayName = "Pop",
            entrance = TextEntrance.POP,
            description = "Text pops in with a springy scale bounce."
        ),
        TextStylePreset(
            id = "bounce",
            displayName = "Bounce",
            entrance = TextEntrance.BOUNCE,
            description = "Text drops in and bounces on the spot, word by word."
        ),
        TextStylePreset(
            id = "slide",
            displayName = "Slide In",
            entrance = TextEntrance.SLIDE,
            description = "Text slides in from the side and settles into place."
        ),
        TextStylePreset(
            id = "fade",
            displayName = "Fade In",
            entrance = TextEntrance.FADE,
            description = "Text gently fades in — calm, clean, minimal."
        ),
        TextStylePreset(
            id = "typewriter",
            displayName = "Typewriter",
            entrance = TextEntrance.TYPEWRITER,
            description = "Text types itself out letter by letter."
        ),
        TextStylePreset(
            id = "glitch",
            displayName = "Glitch",
            entrance = TextEntrance.GLITCH,
            description = "RGB-split glitch flicker — cyan and magenta copies offset.",
            outlineColor = Color(0xFF00E5FF),
            shadowColor = Color(0xFFFF0055)
        ),
        TextStylePreset(
            id = "karaoke",
            displayName = "Karaoke",
            entrance = TextEntrance.KARAOKE,
            description = "Highlight sweeps across the words as they are spoken.",
            highlightColor = Color(0xFFFFD54A)
        ),
        TextStylePreset(
            id = "glow",
            displayName = "Glow",
            entrance = TextEntrance.GLOW,
            description = "Warm golden glow around the text.",
            glowColor = Color(0xFFFFC94D),
            glowRadius = 12f
        ),
        TextStylePreset(
            id = "neon",
            displayName = "Neon",
            entrance = TextEntrance.NEON,
            description = "Bright neon sign — cyan glow with a thin outline.",
            glowColor = Color(0xFF00E5FF),
            glowRadius = 18f,
            outlineWidth = 1f,
            outlineColor = Color(0xFFB3F5FF)
        ),
        TextStylePreset(
            id = "block-3d",
            displayName = "3D Block",
            entrance = TextEntrance.BLOCK_3D,
            description = "Chunky 3D block letters with outline and drop shadow.",
            outlineWidth = 2f,
            outlineColor = Color(0xFF1A1A1A),
            shadowColor = Color(0xFF000000),
            shadowOffsetY = 4f
        )
    )

    /** All presets, in picker order. */
    fun allPresets(): List<TextStylePreset> = presets

    /** Lookup by [TextStylePreset.id], or null. */
    fun presetById(id: String): TextStylePreset? = presets.firstOrNull { it.id == id }

    /** Presets using one entrance animation. */
    fun presetsByEntrance(entrance: TextEntrance): List<TextStylePreset> =
        presets.filter { it.entrance == entrance }
}

/**
 * Sticker entry animations (from PLAN.md Step 3 — Ali, 3 Dec 2026).
 * One animation per sticker, chosen in the editor; it runs once on entry
 * while the GIF loops underneath. Part 4 implements the renderer
 * (Compose Animatable / AnimatedVisibility + GraphicsLayer).
 */
enum class StickerEntrance {
    SLIDE_FROM_LEFT,
    SLIDE_FROM_RIGHT,
    SLIDE_FROM_TOP,
    SLIDE_FROM_BOTTOM,
    POP_IN,
    FADE_IN,
    BOUNCE,
    ZOOM_IN,
    SPIN_IN
}

/** Sticker entry-animation duration range in seconds (0.2–1.5s slider). */
const val STICKER_ANIMATION_DURATION_MIN_SECONDS = 0.2f
const val STICKER_ANIMATION_DURATION_MAX_SECONDS = 1.5f

/** Default sticker entry-animation duration in seconds. */
const val STICKER_ANIMATION_DEFAULT_DURATION_SECONDS = 0.4f

/** Default sticker entry animation. */
val DEFAULT_STICKER_ENTRANCE: StickerEntrance = StickerEntrance.POP_IN

/**
 * One sticker's entry animation choice. Durations outside
 * [STICKER_ANIMATION_DURATION_MIN_SECONDS]..[STICKER_ANIMATION_DURATION_MAX_SECONDS]
 * must be clamped by the caller (Part 4).
 */
data class StickerAnimation(
    val entrance: StickerEntrance = DEFAULT_STICKER_ENTRANCE,
    val durationSeconds: Float = STICKER_ANIMATION_DEFAULT_DURATION_SECONDS
)
