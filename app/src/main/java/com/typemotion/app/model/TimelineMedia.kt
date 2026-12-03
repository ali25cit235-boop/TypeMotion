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
