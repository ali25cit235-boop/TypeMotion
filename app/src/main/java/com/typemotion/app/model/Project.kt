package com.typemotion.app.model

import java.util.UUID

/**
 * TypeMotion core editor model (Part A / PLAN.md Step 2).
 *
 * A project is a script split into lines. Each line is one typography
 * block on the 9:16 canvas with its own font, entrance animation and
 * timeline slot — mirroring the reference app's "Script to Video" flow:
 * type a script, each line appears on the video in turn.
 *
 * Timing rule (reference behaviour): ~3.7 words per second — a line's
 * default duration is its word count / 3.7 seconds, minimum 0.8s.
 * Lines play back-to-back with a short 150 ms gap.
 */

const val WORDS_PER_SECOND = 3.7f
const val MIN_LINE_DURATION_MS = 800L
const val LINE_GAP_MS = 150L
const val ENTRANCE_DURATION_MS = 500L

/** Maximum export length guard: the on-device encoder caps a project here. */
const val MAX_PROJECT_DURATION_MS = 60_000L

/** 9:16 export canvas (logical preview size is scaled to fit the screen). */
const val EXPORT_WIDTH = 1080
const val EXPORT_HEIGHT = 1920
const val EXPORT_FPS = 30

/** One script line = one typography block on the timeline. */
data class TimelineLine(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    /** Start time on the timeline, milliseconds from 0. */
    val startMs: Long,
    /** On-screen duration in milliseconds. */
    val durationMs: Long,
    /** [com.typemotion.app.ui.fonts.AppFont.id] — "poppins-bold" etc. */
    val fontId: String = DEFAULT_FONT_ID,
    /** [com.typemotion.app.ui.text.TextStylePreset.id] — "pop", "bounce"... */
    val presetId: String = DEFAULT_PRESET_ID
) {
    val endMs: Long get() = startMs + durationMs
    val wordCount: Int get() = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
}

const val DEFAULT_FONT_ID = "poppins-bold"
const val DEFAULT_PRESET_ID = "pop"

/** Default duration for a line from its word count (3.7 words/second). */
fun defaultDurationMs(text: String): Long {
    val words = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }.coerceAtLeast(1)
    val ms = (words / WORDS_PER_SECOND * 1000f).toLong()
    return ms.coerceAtLeast(MIN_LINE_DURATION_MS)
}

/** A whole project: title + ordered script lines + placed media. */
data class Project(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val lines: List<TimelineLine> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** SFX clips placed on the timeline (Part B / Step 3). */
    val sfx: List<TimelineSfx> = emptyList(),
    /** Stickers placed on the canvas + timeline (Part B / Step 3). */
    val stickers: List<TimelineSticker> = emptyList(),
    /** Generated voice clips placed on the timeline (Part C / Step 4). */
    val voices: List<TimelineVoice> = emptyList(),
    /** "TypeMotion" corner watermark on export — on by default (our brand). */
    val watermarkEnabled: Boolean = true,
    /** Colour effect for the whole video (Part D / Step 5). */
    val effect: ProjectEffect = ProjectEffect(),
    /** Background photo layer behind the typography (Part D / Step 5),
     * or null when the video uses the plain dark canvas. */
    val background: TimelineBackground? = null,
    /** Flight Map VFX overlays on the canvas + timeline (Part D). */
    val flightMaps: List<TimelineFlightMap> = emptyList(),
    /** Emoji accents on the canvas + timeline (Part D). */
    val emojis: List<TimelineEmoji> = emptyList()
) {
    /** Total timeline length (end of the last line/clip/sticker/voice, or 0). */
    val totalDurationMs: Long get() = listOf(
        lines.maxOfOrNull { it.endMs } ?: 0L,
        sfx.maxOfOrNull { it.endMs } ?: 0L,
        stickers.maxOfOrNull { it.endMs } ?: 0L,
        voices.maxOfOrNull { it.endMs } ?: 0L,
        flightMaps.maxOfOrNull { it.endMs } ?: 0L,
        emojis.maxOfOrNull { it.endMs } ?: 0L
    ).maxOrNull() ?: 0L
    val isEmpty: Boolean get() = lines.all { it.text.isBlank() }
}

/**
 * Build the default timeline for a raw script: one [TimelineLine] per
 * non-blank line, back-to-back with [LINE_GAP_MS] between lines.
 */
fun linesFromScript(script: String): List<TimelineLine> {
    var cursor = 0L
    return script.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { text ->
            val duration = defaultDurationMs(text)
            TimelineLine(text = text, startMs = cursor, durationMs = duration).also {
                cursor += duration + LINE_GAP_MS
            }
        }
}

/** Re-time lines back-to-back from the first line (used after edits). */
fun retimeLines(lines: List<TimelineLine>): List<TimelineLine> {
    var cursor = 0L
    return lines.map { line ->
        line.copy(startMs = cursor).also { cursor += line.durationMs + LINE_GAP_MS }
    }
}
