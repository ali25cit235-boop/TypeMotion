package com.typemotion.app.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Movie
import java.io.ByteArrayOutputStream

/**
 * Animated-GIF decoding via the platform's [Movie] (Part B / Step 3).
 *
 * No new dependency was needed for GIFs: [Movie] decodes GIF89a, seeks
 * to a time with [Movie.setTime] and draws that frame — which is exactly
 * what the preview canvas, the browser's animated preview and the export
 * renderer all need, from the SAME code path, so preview = export for
 * stickers too (including the GIF looping underneath the entry
 * animation). Coil (coil-compose + coil-gif) was considered and NOT
 * added: it would only have served the browser thumbnails, while the
 * canvas and export still need [Movie] anyway.
 *
 * Threading: a [Movie] instance is mutated by setTime/draw, so one
 * instance must never be shared across threads. The export renderer
 * runs on a worker thread while the preview runs on the main thread, so
 * the cache is [ThreadLocal] — one Movie per thread per asset. The raw
 * bytes are cached globally (read once from assets).
 */
object GifMovie {

    private val bytesCache = HashMap<String, ByteArray?>()
    private val movieCache = ThreadLocal.withInitial { HashMap<String, Movie?>() }

    /** Raw asset bytes, cached; null if the asset cannot be read. */
    fun bytesFor(context: Context, assetPath: String): ByteArray? {
        synchronized(bytesCache) {
            if (bytesCache.containsKey(assetPath)) return bytesCache[assetPath]
            val bytes = try {
                context.assets.open(assetPath).use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var n: Int
                    while (input.read(buf).also { n = it } >= 0) out.write(buf, 0, n)
                    out.toByteArray()
                }
            } catch (e: Exception) {
                null
            }
            bytesCache[assetPath] = bytes
            return bytes
        }
    }

    /** The [Movie] for an asset on THIS thread, or null if undecodable. */
    @Suppress("DEPRECATION")
    fun movieFor(context: Context, assetPath: String): Movie? {
        val cache = movieCache.get()!!
        if (cache.containsKey(assetPath)) return cache[assetPath]
        val movie = try {
            val bytes = bytesFor(context, assetPath) ?: return null.also { cache[assetPath] = null }
            Movie.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
        cache[assetPath] = movie
        return movie
    }

    /**
     * First frame as a static bitmap (browser grid thumbnails). Decodes
     * fresh each call — the grid only composes visible items, so this
     * stays bounded; do NOT call it per frame.
     */
    fun firstFrameBitmap(context: Context, assetPath: String): Bitmap? {
        return try {
            val bytes = bytesFor(context, assetPath) ?: return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
    }
}
