package com.typemotion.app.model

import com.typemotion.app.ui.text.DEFAULT_STICKER_ENTRANCE
import com.typemotion.app.ui.text.STICKER_ANIMATION_DEFAULT_DURATION_SECONDS
import com.typemotion.app.ui.text.StickerEntrance
import java.util.UUID

/**
 * Timeline media (Part B / PLAN.md Step 3): SFX clips and stickers
 * placed on the project timeline, alongside the script [TimelineLine]s.
 *
 * Both are plain data so they serialise into the same project JSON as
 * the lines (see [ProjectRepository]) — no new storage, no new dep.
 */

/** One SFX clip placed on the timeline. */
data class TimelineSfx(
    val id: String = UUID.randomUUID().toString(),
    /** [com.typemotion.app.model.SfxItem.assetPath], e.g. "sfx/01-vine-boom.mp3". */
    val assetPath: String,
    val displayName: String,
    /** Start time on the timeline, milliseconds from 0. */
    val startMs: Long,
    /** Clip length in milliseconds (from the SFX manifest). */
    val durationMs: Long,
    /** Playback volume 0..1. */
    val volume: Float = 1f
) {
    val endMs: Long get() = startMs + durationMs
}

/** Default on-screen time for a newly placed sticker. */
const val DEFAULT_STICKER_DURATION_MS = 3000L
/** Default sticker size as a fraction of the canvas width. */
const val DEFAULT_STICKER_SIZE_FRAC = 0.35f

/** One sticker placed on the canvas + timeline. */
data class TimelineSticker(
    val id: String = UUID.randomUUID().toString(),
    /** [com.typemotion.app.model.StickerItem.assetPath], e.g. "stickers/01-explosion.gif". */
    val assetPath: String,
    val displayName: String,
    /** Start time on the timeline, milliseconds from 0. */
    val startMs: Long,
    /** On-screen duration in milliseconds. */
    val durationMs: Long = DEFAULT_STICKER_DURATION_MS,
    /** Centre position as a fraction of the canvas width/height (0..1). */
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.5f,
    /** Width as a fraction of the canvas width (0.1..0.9). */
    val sizeFrac: Float = DEFAULT_STICKER_SIZE_FRAC,
    /** Entry animation, chosen per sticker in the editor. */
    val entrance: StickerEntrance = DEFAULT_STICKER_ENTRANCE,
    /** Entry-animation duration in milliseconds (0.2–1.5 s slider). */
    val entranceDurationMs: Long =
        (STICKER_ANIMATION_DEFAULT_DURATION_SECONDS * 1000f).toLong()
) {
    val endMs: Long get() = startMs + durationMs
}

/**
 * One generated voice clip placed on the timeline (Part C / Step 4).
 *
 * Follows the [TimelineSfx] pattern: a start time + volume on the
 * timeline, so the audio mixdown treats it like any other clip. The
 * audio itself lives in internal storage ([VoiceStore]); only the file
 * name is stored here, never a full path.
 */
data class TimelineVoice(
    val id: String = UUID.randomUUID().toString(),
    /** File name in the app's internal voices dir, e.g. "voice_<uuid>.wav". */
    val fileName: String,
    val displayName: String,
    /** Gemini voice name ("Puck") or "system" for an offline voice. */
    val voiceName: String,
    /** Language code ("ur", "hi", "en", ...) the clip was generated in. */
    val languageCode: String,
    /** "gemini" or "offline". */
    val source: String,
    /** Start time on the timeline, milliseconds from 0. */
    val startMs: Long,
    /** Clip length in milliseconds. */
    val durationMs: Long,
    /** Playback volume 0..1. */
    val volume: Float = 1f,
    /**
     * Preview playback rate (0.5–2.0x). Preview ONLY — the export always
     * mixes the clip at 1.0x (export-time speed change is not feasible
     * with the platform resampler; see AudioMixer).
     */
    val speed: Float = 1f
) {
    val endMs: Long get() = startMs + durationMs
}

/**
 * Background layer (Part D / Step 5): a photo picked from the gallery
 * that sits BEHIND the typography for the whole video (or until it is
 * removed). Only file NAMES are stored here — the image files live in
 * the app's internal backgrounds dir ([BackgroundStore]), never a
 * full path, so a project still loads if storage moves.
 *
 * Background removal: ML Kit selfie segmentation (see
 * [com.typemotion.app.media.BackgroundRemover]) runs ONCE when the
 * photo is picked and saves a transparent cutout PNG
 * ([cutoutFileName]) plus a blurred copy of the photo
 * ([blurredFileName]). The render path only ever draws stored files,
 * never segments per frame.
 */
enum class BackgroundMode {
    /** Solid colour behind the cut-out subject. */
    SOLID,
    /** Blurred copy of the photo behind the cut-out subject. */
    BLUR,
    /** The photo as-is, full-bleed (also the fallback when the
     *  subject could not be segmented — see [BackgroundRemover]). */
    ORIGINAL
}

data class TimelineBackground(
    /** File name of the original photo in the backgrounds dir. */
    val originalFileName: String,
    val displayName: String,
    /** True when a segmented cutout PNG exists ([cutoutFileName]). */
    val segmented: Boolean = false,
    /** Transparent cutout PNG (subject only), or null if not segmented. */
    val cutoutFileName: String? = null,
    /** Blurred copy of the photo (for BLUR mode), or null. */
    val blurredFileName: String? = null,
    /** How the background behind the subject is replaced. */
    val mode: BackgroundMode = BackgroundMode.SOLID,
    /** Solid-colour replacement (ARGB int) for SOLID mode. */
    val colorArgb: Int = 0xFF1E3A5F.toInt()
)

/** Default on-screen time for a newly placed flight-map overlay. */
const val DEFAULT_FLIGHT_MAP_DURATION_MS = 5000L

/**
 * Flight Map VFX (Part D / Step 5): an animated map overlay —
 * stylised map + animated route line + plane marker — drawn by OUR
 * OWN canvas code ([com.typemotion.app.export.FrameRenderer]).
 * NOT the reference app's map bins (countries.bin / map_far.bin /
 * map_near.bin / places.bin): no map data was copied, the map is a
 * drawn dotted-grid + abstract land shapes. Placeable on the timeline
 * like a sticker (start / duration, centre position, width).
 */
data class TimelineFlightMap(
    val id: String = UUID.randomUUID().toString(),
    val fromLabel: String = "Home",
    val toLabel: String = "Destination",
    /** Start time on the timeline, milliseconds from 0. */
    val startMs: Long,
    /** On-screen duration in milliseconds. */
    val durationMs: Long = DEFAULT_FLIGHT_MAP_DURATION_MS,
    /** Centre position as a fraction of the canvas width/height (0..1). */
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.5f,
    /** Panel width as a fraction of the canvas width (0.3..0.95). */
    val sizeFrac: Float = 0.8f
) {
    val endMs: Long get() = startMs + durationMs
}

/** Default on-screen time for a newly placed emoji accent. */
const val DEFAULT_EMOJI_DURATION_MS = 3000L
/** Default emoji size as a fraction of the canvas width. */
const val DEFAULT_EMOJI_SIZE_FRAC = 0.25f

/**
 * Emoji accent (Part D / Step 5): one system Unicode emoji placed on
 * the canvas + timeline like a sticker. Rendered by the system font
 * in [com.typemotion.app.export.FrameRenderer] — no emoji image
 * files are bundled or copied.
 */
data class TimelineEmoji(
    val id: String = UUID.randomUUID().toString(),
    /** The emoji itself, e.g. "🔥". */
    val emoji: String,
    val displayName: String,
    /** Start time on the timeline, milliseconds from 0. */
    val startMs: Long,
    /** On-screen duration in milliseconds. */
    val durationMs: Long = DEFAULT_EMOJI_DURATION_MS,
    /** Centre position as a fraction of the canvas width/height (0..1). */
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.5f,
    /** Height as a fraction of the canvas width (0.1..0.9). */
    val sizeFrac: Float = DEFAULT_EMOJI_SIZE_FRAC
) {
    val endMs: Long get() = startMs + durationMs
}
