package com.typemotion.app.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import com.typemotion.app.model.EXPORT_FPS
import com.typemotion.app.model.EXPORT_HEIGHT
import com.typemotion.app.model.EXPORT_WIDTH
import com.typemotion.app.model.MAX_PROJECT_DURATION_MS
import com.typemotion.app.model.Project
import java.io.File

/**
 * On-device MP4 export (Part A / Step 2).
 *
 * Renders the timeline to 1080×1920 @ 30 fps with MediaCodec (AVC) +
 * MediaMuxer — no server, no network, exactly like the reference app's
 * native export engine (which also mentions 30 fps). Each frame is drawn
 * by [FrameRenderer] (same entrance maths as the preview) and fed to the
 * encoder as YUV420 ByteBuffers.
 *
 * [onProgress] is called with 0..100 on the calling thread; export runs
 * on the caller's thread, so the foreground service runs it on a worker
 * thread. Throws on encoder failure — the caller reports "Export Failed".
 */
object VideoExporter {

    /**
     * Export [project] to [outputFile] (an .mp4 path the caller owns).
     * Returns the file on success.
     */
    fun export(
        context: Context,
        project: Project,
        outputFile: File,
        onProgress: (Int) -> Unit = {}
    ): File {
        val totalMs = project.totalDurationMs.coerceAtMost(MAX_PROJECT_DURATION_MS)
        require(totalMs > 0) { "Project has no lines to export" }
        val totalFrames = ((totalMs * EXPORT_FPS) / 1000L).toInt().coerceAtLeast(1)
        val frameDurationUs = 1_000_000L / EXPORT_FPS

        val (encoder, semiPlanar) = createAvcEncoder()
        val format = MediaFormat.createVideoFormat(
            MediaFormat.MIMETYPE_VIDEO_AVC, EXPORT_WIDTH, EXPORT_HEIGHT
        ).apply {
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                if (semiPlanar) MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
                else MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            )
            setInteger(MediaFormat.KEY_BIT_RATE, 8_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, EXPORT_FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()
        try {
            var frameIndex = 0
            var encoderDone = false
            while (!encoderDone) {
                // Feed one frame (or the end-of-stream signal).
                if (frameIndex < totalFrames) {
                    val inputIndex = encoder.dequeueInputBuffer(10_000)
                    if (inputIndex >= 0) {
                        val timeMs = frameIndex * 1000L / EXPORT_FPS
                        val bitmap = FrameRenderer.renderFrame(
                            context, project, timeMs, project.watermarkEnabled
                        )
                        try {
                            val yuv = FrameRenderer.bitmapToYuv420(bitmap, semiPlanar)
                            val inputBuffer = encoder.getInputBuffer(inputIndex)!!
                            inputBuffer.clear()
                            inputBuffer.put(yuv)
                            encoder.queueInputBuffer(
                                inputIndex, 0, yuv.size,
                                frameIndex * frameDurationUs, 0
                            )
                        } finally {
                            bitmap.recycle()
                        }
                        frameIndex++
                        onProgress((frameIndex * 100 / totalFrames).coerceIn(0, 100))
                    }
                } else {
                    val inputIndex = encoder.dequeueInputBuffer(10_000)
                    if (inputIndex >= 0) {
                        encoder.queueInputBuffer(
                            inputIndex, 0, 0,
                            frameIndex * frameDurationUs,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                    }
                }
                // Drain output.
                while (true) {
                    val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
                    when {
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("Format changed twice")
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outputIndex >= 0 -> {
                            val outputBuffer = encoder.getOutputBuffer(outputIndex)
                                ?: error("Null encoder output buffer")
                            if (bufferInfo.size > 0 && muxerStarted) {
                                outputBuffer.position(bufferInfo.offset)
                                outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outputBuffer, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outputIndex, false)
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                encoderDone = true
                                break
                            }
                        }
                    }
                }
            }
        } finally {
            try { encoder.stop() } catch (e: Exception) { /* already stopping */ }
            encoder.release()
            try { if (muxerStarted) muxer.stop() } catch (e: Exception) { /* no samples */ }
            muxer.release()
        }
        onProgress(100)
        return outputFile
    }

    /** Pick the first AVC encoder that takes a YUV420 ByteBuffer format. */
    private fun createAvcEncoder(): Pair<MediaCodec, Boolean> {
        val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
        for (info in codecList.codecInfos) {
            if (!info.isEncoder) continue
            for (type in info.supportedTypes) {
                if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) {
                    val caps = info.getCapabilitiesForType(type)
                    val semiPlanar = MediaCodecInfo.CodecCapabilities
                        .COLOR_FormatYUV420SemiPlanar in caps.colorFormats
                    val planar = MediaCodecInfo.CodecCapabilities
                        .COLOR_FormatYUV420Planar in caps.colorFormats
                    if (semiPlanar || planar) {
                        return MediaCodec.createByCodecName(info.name) to semiPlanar
                    }
                }
            }
        }
        // Fallback: platform default encoder (may still accept YUV420).
        return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC) to true
    }
}
