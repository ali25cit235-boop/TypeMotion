package com.typemotion.app.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Background-photo storage (Part D / PLAN.md Step 5).
 *
 * Photos picked from the gallery for the background layer are copied
 * into the app's internal `backgrounds/` dir (like VoiceStore does for
 * voices). Only file names are stored in the project JSON, never a
 * content URI — a gallery URI can stop resolving, an internal copy
 * cannot. Cutout PNGs and blurred copies produced by the background
 * remover live in the same dir.
 */
object BackgroundStore {

    private const val DIR_NAME = "backgrounds"

    private fun dir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    /** Copy the gallery image at [uri] into internal storage. */
    fun saveImage(context: Context, uri: Uri, displayName: String): String? {
        return try {
            val fileName = "bg_${UUID.randomUUID()}.jpg"
            val outFile = File(dir(context), fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            } ?: return null
            fileName
        } catch (e: Exception) {
            null
        }
    }

    /** Save a bitmap as a PNG under [fileName] (cutouts keep transparency). */
    fun savePng(context: Context, bitmap: Bitmap, fileName: String): String? {
        return try {
            val outFile = File(dir(context), fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            fileName
        } catch (e: Exception) {
            null
        }
    }

    /** Save a bitmap as a JPEG under [fileName] (blurred copies). */
    fun saveJpg(context: Context, bitmap: Bitmap, fileName: String): String? {
        return try {
            val outFile = File(dir(context), fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            fileName
        } catch (e: Exception) {
            null
        }
    }

    fun fileForName(context: Context, fileName: String): File? {
        val file = File(dir(context), fileName)
        return if (file.exists()) file else null
    }

    /**
     * Decode a stored image, sampled down so its longest side is at
     * most [maxSide] px (1080 by default — the export canvas width).
     * Full-resolution gallery photos would waste memory per export
     * frame; the canvas never needs more than this.
     */
    fun decodeSampled(context: Context, fileName: String, maxSide: Int = 1080): Bitmap? {
        val file = fileForName(context, fileName) ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > maxSide) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (e: Exception) {
            null
        }
    }

    /** Delete stored background files (when a project removes its layer). */
    fun deleteFiles(context: Context, fileNames: List<String?>) {
        for (name in fileNames) {
            if (name.isNullOrEmpty()) continue
            try { File(dir(context), name).delete() } catch (e: Exception) { /* keep going */ }
        }
    }

    /**
     * Cheap blur: downscale the bitmap to ~1/8 size, run a few box-blur
     * passes on the small copy, then upscale. No RenderScript, no new
     * dependency — and it only ever runs ONCE, when the photo is
     * picked (the blurred copy is saved, the render path just draws it).
     */
    fun blurredCopy(source: Bitmap): Bitmap {
        val smallW = (source.width / 8).coerceAtLeast(1)
        val smallH = (source.height / 8).coerceAtLeast(1)
        var small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        repeat(3) { small = boxBlurOnce(small) }
        val out = Bitmap.createScaledBitmap(small, source.width, source.height, true)
        if (out != small) small.recycle()
        return out
    }

    /** One 3×3 box-blur pass (integer maths, on a small bitmap). */
    private fun boxBlurOnce(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var r = 0; var g = 0; var b = 0; var n = 0
                for (dy in -1..1) {
                    val yy = (y + dy).coerceIn(0, h - 1)
                    for (dx in -1..1) {
                        val xx = (x + dx).coerceIn(0, w - 1)
                        val p = pixels[yy * w + xx]
                        r += (p shr 16) and 0xFF
                        g += (p shr 8) and 0xFF
                        b += p and 0xFF
                        n++
                    }
                }
                out[y * w + x] = (0xFF shl 24) or
                    ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
            }
        }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(out, 0, w, 0, 0, w, h)
        return result
    }
}
