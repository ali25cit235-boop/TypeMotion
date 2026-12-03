package com.typemotion.app.media

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.SegmentationMask
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * Background remover (Part D / PLAN.md Step 5).
 *
 * ML Kit selfie segmentation, on-device — the SAME approach the
 * reference app uses (its APK bundles ML Kit's selfie-segmentation
 * TFLite model), but the model is DOWNLOADED FROM GOOGLE via the
 * `com.google.mlkit:segmentation-selfie:16.0.0-beta6` dependency —
 * NO model file was copied from the reference APK (its
 * `selfiesegmentation_mlkit-256x256-2021_01_19-v1215.f16.tflite` and
 * `segmentation_graph.binarypb` were never touched).
 *
 * Scope, stated plainly: this segments ONE STILL PHOTO picked from
 * the gallery, once, when it is picked. It does NOT segment video
 * frames — the export path is a CPU Canvas renderer and per-frame
 * segmentation is not feasible in this architecture. The segmented
 * cutout becomes the project's background layer (subject + a solid
 * colour or blurred replacement behind it) and is drawn in every
 * preview/export frame from the stored PNG.
 *
 * Graceful fallback: if Play services / the model download is
 * unavailable, or segmentation finds no person, [segment] returns
 * null and the caller places the photo as-is (ORIGINAL mode) with a
 * clear in-app note — the photo is never lost, the video still works.
 */
object BackgroundRemover {

    /**
     * Segment [bitmap] and return a cutout bitmap (subject opaque,
     * background transparent), same size as [bitmap], or null when
     * segmentation is unavailable / finds no subject.
     *
     * Runs on the caller's coroutine — ML Kit's own Task callbacks
     * are bridged with [suspendCancellableCoroutine]. The segmenter
     * client is closed after every call (single-image mode).
     */
    suspend fun segment(bitmap: Bitmap): Bitmap? {
        return try {
            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .enableRawSizeMask()
                .build()
            val segmenter = Segmentation.getClient(options)
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                val mask: SegmentationMask? = suspendCancellableCoroutine { cont ->
                    segmenter.process(image)
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resume(null) }
                }
                if (mask == null) return null
                return applyMask(bitmap, mask)
            } finally {
                try { segmenter.close() } catch (e: Exception) { /* already closed */ }
            }
        } catch (e: Exception) {
            // Play services missing, model download failed, no network
            // for the first download, or any other ML Kit failure:
            // caller falls back to the unsegmented photo.
            null
        }
    }

    /**
     * Apply a segmentation mask to [bitmap]: each pixel keeps the
     * photo's colour with an alpha from the mask (1 = person, 0 =
     * background). With `enableRawSizeMask` the mask is the same size
     * as the input image; if a smaller mask ever arrives, it is
     * sampled with nearest-neighbour mapping. Returns null when the
     * mask contains no confident foreground at all (no person found).
     */
    private fun applyMask(bitmap: Bitmap, mask: SegmentationMask): Bitmap? {
        val maskW = mask.width
        val maskH = mask.height
        if (maskW <= 0 || maskH <= 0) return null
        val buffer = mask.buffer
        val floats = FloatArray(maskW * maskH)
        buffer.rewind()
        buffer.asFloatBuffer().get(floats)
        var foregroundPixels = 0
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val my = (y * maskH / h).coerceIn(0, maskH - 1)
            for (x in 0 until w) {
                val mx = (x * maskW / w).coerceIn(0, maskW - 1)
                val confidence = floats[my * maskW + mx]
                val alpha = (confidence.coerceIn(0f, 1f) * 255f).roundToInt()
                if (alpha > 128) foregroundPixels++
                val rgb = pixels[y * w + x] and 0x00FFFFFF
                out[y * w + x] = (alpha shl 24) or rgb
            }
        }
        // Less than 1% confident foreground = no person in the photo.
        if (foregroundPixels < w * h / 100) return null
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(out, 0, w, 0, 0, w, h)
        return result
    }
}
