package com.typemotion.app.media

import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import java.io.File

/**
 * Voice-clip preview playback (Part C / PLAN.md Step 4).
 *
 * One shared [MediaPlayer] for WAV files from internal storage, mirroring
 * the [SfxPlayer] pattern: tapping a voice stops the previous preview
 * and plays the new one. [speed] is a preview-only playback rate
 * (0.5–2.0x); the exported video always mixes the clip at 1.0x.
 * Preview only — the export mixdown lives in AudioMixer.
 */
object VoicePlayer {

    private var player: MediaPlayer? = null
    private var currentFileName: String? = null

    /** True while [fileName] is currently preview-playing. */
    fun isPlaying(fileName: String): Boolean =
        currentFileName == fileName && player?.isPlaying == true

    /** Play [file] at [volume] (0..1) and [speed] (0.5–2.0x). */
    fun play(file: File, volume: Float = 1f, speed: Float = 1f) {
        if (isPlaying(file.name)) {
            stop()
            return
        }
        stop()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = PlaybackParams()
                        .setSpeed(speed.coerceIn(0.5f, 2.0f))
                }
                setOnCompletionListener { stop() }
                prepare()
                start()
            }
            player = mp
            currentFileName = file.name
        } catch (e: Exception) {
            stop()
        }
    }

    /** Stop the current preview, if any, and release the player. */
    fun stop() {
        try {
            player?.stop()
        } catch (e: Exception) {
            // Already stopped / released — nothing to do.
        }
        try {
            player?.release()
        } catch (e: Exception) {
            // Same.
        }
        player = null
        currentFileName = null
    }
}
