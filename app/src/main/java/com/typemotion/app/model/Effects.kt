package com.typemotion.app.model

import android.graphics.ColorMatrix

/**
 * Effects (Part D / PLAN.md Step 5) — the colour-effect engine.
 *
 * The reference app's effects are GLSL shaders (LUT, HSL, brightness /
 * contrast, vignette). Our export path is Canvas-based and CPU-bound
 * (FrameRenderer draws into a Bitmap, then converts it to YUV), so a
 * GPU shader CANNOT feed the export frames. Effects are therefore
 * implemented as render-time colour transforms on that same Canvas
 * path — an [android.graphics.ColorMatrix] for the LUT / HSL-ish /
 * brightness / contrast part, plus a radial-gradient overlay for the
 * vignette — applied in [com.typemotion.app.export.FrameRenderer] for
 * export AND in [com.typemotion.app.ui.editor.PreviewCanvas] for the
 * preview, from this ONE definition. An effect that shows in preview
 * but vanishes in export is impossible by construction: both paths call
 * [combinedMatrix] / [vignetteStrength].
 *
 * No AGSL RuntimeShader is used: it is API 33+ only, and it cannot
 * feed the CPU export path, so it would have been preview-only.
 */

/** One colour effect preset (a LUT-style look). */
enum class VideoEffect(val id: String, val label: String, val description: String) {
    NONE("none", "None", "No colour change."),
    WARM("warm", "Warm", "Warm sunset tint, slightly more saturated."),
    COOL("cool", "Cool", "Cool blue tint, slightly more saturated."),
    BLACK_WHITE("bw", "Black & white", "Removes all colour."),
    VINTAGE("vintage", "Vintage", "Faded, warm, low-contrast film look."),
    VIVID("vivid", "Vivid", "Extra saturated, punchy colours."),
    FADED("faded", "Faded", "Washed-out, low-contrast, bright look."),
    GOLDEN("golden", "Golden", "Strong golden-hour tint.");

    companion object {
        fun byId(id: String): VideoEffect =
            values().firstOrNull { it.id == id } ?: NONE
    }
}

/**
 * The project's colour effect: a preset plus the user's own
 * brightness / contrast / saturation / vignette sliders. All values
 * are stored on the project so they survive a save / reload and are
 * baked into the export.
 */
data class ProjectEffect(
    /** [VideoEffect.id] — "none", "warm", ... */
    val effectId: String = VideoEffect.NONE.id,
    /** -0.5 (darker) .. +0.5 (brighter), 0 = unchanged. */
    val brightness: Float = 0f,
    /** 0.5 .. 1.5, 1 = unchanged. */
    val contrast: Float = 1f,
    /** 0 (grey) .. 2 (double colour), 1 = unchanged. */
    val saturation: Float = 1f,
    /** 0 (off) .. 1 (strong dark corners). */
    val vignette: Float = 0f
) {
    val effect: VideoEffect get() = VideoEffect.byId(effectId)
    /** True when anything at all would change the picture. */
    val isIdentity: Boolean get() =
        effect == VideoEffect.NONE && brightness == 0f && contrast == 1f &&
            saturation == 1f && vignette == 0f
}

/**
 * The combined colour matrix for [effect]: preset look first, then
 * the user's sliders on top. Returns null when the matrix is the
 * identity (callers can skip the extra bitmap pass).
 *
 * Preset looks are expressed as saturation + contrast + brightness +
 * a per-channel tint — the same ingredients a LUT bakes in, just
 * applied as a matrix instead of a texture lookup.
 */
fun combinedMatrix(effect: ProjectEffect): ColorMatrix? {
    if (effect.isIdentity) return null
    val preset = effect.effect
    // Preset contributions (multiplicative where they stack).
    var saturation = effect.saturation
    var contrast = effect.contrast
    var brightness = effect.brightness
    var tintR = 1f
    var tintG = 1f
    var tintB = 1f
    when (preset) {
        VideoEffect.NONE -> { /* sliders only */ }
        VideoEffect.WARM -> {
            saturation *= 1.15f; contrast *= 1.05f; brightness += 0.02f
            tintR = 1.08f; tintB = 0.92f
        }
        VideoEffect.COOL -> {
            saturation *= 1.10f
            tintR = 0.92f; tintB = 1.08f
        }
        VideoEffect.BLACK_WHITE -> { saturation = 0f }
        VideoEffect.VINTAGE -> {
            saturation *= 0.70f; contrast *= 0.90f; brightness += 0.05f
            tintR = 1.06f; tintB = 0.94f
        }
        VideoEffect.VIVID -> { saturation *= 1.50f; contrast *= 1.15f }
        VideoEffect.FADED -> {
            saturation *= 0.80f; contrast *= 0.80f; brightness += 0.08f
        }
        VideoEffect.GOLDEN -> {
            saturation *= 1.20f; brightness += 0.02f
            tintR = 1.12f; tintG = 1.02f; tintB = 0.85f
        }
    }
    val matrix = ColorMatrix()
    // 1. Saturation.
    matrix.setSaturation(saturation)
    // 2. Contrast + brightness: out = contrast * in + brightness * 255.
    val cb = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, brightness * 255f,
            0f, contrast, 0f, 0f, brightness * 255f,
            0f, 0f, contrast, 0f, brightness * 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    matrix.postConcat(cb)
    // 3. Per-channel tint (the LUT's colour cast).
    val tint = ColorMatrix(
        floatArrayOf(
            tintR, 0f, 0f, 0f, 0f,
            0f, tintG, 0f, 0f, 0f,
            0f, 0f, tintB, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    matrix.postConcat(tint)
    return matrix
}

/** Emoji accents (Part D / Step 5) — SYSTEM Unicode emoji, rendered
 * by the system font. The reference app ships 154 emoji WebP files;
 * we ship NONE of them. A small common set, placeable on the canvas /
 * timeline exactly like a sticker. */
data class EmojiItem(val emoji: String, val label: String)

val EMOJI_ACCENTS: List<EmojiItem> = listOf(
    EmojiItem("😀", "Grinning"), EmojiItem("😂", "Laughing"),
    EmojiItem("😍", "Heart eyes"), EmojiItem("🔥", "Fire"),
    EmojiItem("❤️", "Heart"), EmojiItem("💯", "Hundred"),
    EmojiItem("⭐", "Star"), EmojiItem("✨", "Sparkles"),
    EmojiItem("🎉", "Party"), EmojiItem("👏", "Clapping"),
    EmojiItem("👍", "Thumbs up"), EmojiItem("🙏", "Praying"),
    EmojiItem("😎", "Cool"), EmojiItem("🤔", "Thinking"),
    EmojiItem("😮", "Surprised"), EmojiItem("😢", "Crying"),
    EmojiItem("😡", "Angry"), EmojiItem("🥳", "Celebrating"),
    EmojiItem("💡", "Idea"), EmojiItem("🚀", "Rocket"),
    EmojiItem("🎵", "Music"), EmojiItem("📚", "Books"),
    EmojiItem("⚽", "Football"), EmojiItem("🏆", "Trophy"),
    EmojiItem("💰", "Money"), EmojiItem("🎓", "Graduation"),
    EmojiItem("🌙", "Moon"), EmojiItem("☀️", "Sun"),
    EmojiItem("🌧️", "Rain"), EmojiItem("✈️", "Plane"),
    EmojiItem("🏠", "House"), EmojiItem("📱", "Phone"),
    EmojiItem("💪", "Strong"), EmojiItem("👀", "Eyes"),
    EmojiItem("🎯", "Target"), EmojiItem("💎", "Diamond"),
    EmojiItem("🍕", "Pizza"), EmojiItem("☕", "Tea / coffee"),
    EmojiItem("🌹", "Rose"), EmojiItem("🦁", "Lion"),
    EmojiItem("🐱", "Cat"), EmojiItem("🐶", "Dog"),
    EmojiItem("👑", "Crown"), EmojiItem("🎁", "Gift"),
    EmojiItem("⚠️", "Warning"), EmojiItem("✅", "Check"),
    EmojiItem("❌", "Cross"), EmojiItem("💔", "Broken heart"),
    EmojiItem("🙌", "Raised hands"), EmojiItem("🤲", "Dua")
)
