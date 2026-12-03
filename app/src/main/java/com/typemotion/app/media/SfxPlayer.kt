package com.typemotion.app.media

import android.content.Context
import android.media.MediaPlayer

/**
 * SFX preview playback (Part B / PLAN.md Step 3).
 *
 * One shared [MediaPlayer]: tapping a sound in the browser stops the
 * previous preview and plays the new one from assets. The editor's
 * preview loop also uses this to play placed SFX when the playhead
 * crosses their start time. This is PREVIEW only — the exported MP4
 * is video-only in Step 3 (audio mixdown is a later step; see PLAN.md
 * known limits).
 */
object SfxPlayer {

    private var player: MediaPlayer? = null
    private var currentAssetPath: String? = null

    /** True while [assetPath] is currently preview-playing. */
    fun isPlaying(assetPath: String): Boolean =
        currentAssetPath == assetPath && player?.isPlaying == true

    /** Play [assetPath] from assets at [volume] (0..1). Stops any preview first. */
    fun play(context: Context, assetPath: String, volume: Float = 1f) {
        if (isPlaying(assetPath)) {
            stop()
            return
        }
        stop()
        try {
            val fd = context.assets.openFd(assetPath)
            val mp = MediaPlayer().apply {
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnCompletionListener { stop() }
                prepare()
                start()
            }
            fd.close()
            player = mp
            currentAssetPath = assetPath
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
        currentAssetPath = null
    }
}
