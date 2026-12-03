package com.typemotion.app.export

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.typemotion.app.media.VoiceStore
import com.typemotion.app.model.Project
import com.typemotion.app.model.SfxLibrary
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Audio mixdown (Part C / PLAN.md Step 4 — the Part B gap).
 *
 * The exported MP4 was video-only in Steps 2–3. This mixes the timeline
 * audio — placed SFX clips + generated voice clips — into the export:
 *
 *   1. [collectClips] gathers every audio clip on the timeline.
 *   2. [mixToAac] decodes each clip to PCM (MP3/WAV via MediaExtractor +
 *      MediaCodec, resampled to 44.1 kHz mono), sums them into one
 *      timeline buffer at each clip's start offset × per-clip volume,
 *      and AAC-encodes the mix to a temp .m4a.
 *   3. [remuxWithAudio] copies the video track and the AAC track into
 *      the final MP4, interleaved by presentation time.
 *
 * Platform APIs only (MediaCodec/MediaExtractor/MediaMuxer) — no native
 * code, no new dependency. If mixing fails for any reason, the caller
 * ([VideoExporter]) falls back to the video-only file instead of
 * failing the whole export, and reports the skip via callback.
 *
 * Known limits:
 * - Export mixes at 1.0x speed. A voice clip's preview speed slider
 *   does not change the export (see TimelineVoice.speed).
 * - AAC encoding adds a small encoder delay (~tens of ms); audio may
 *   start a hair late relative to the picture. Imperceptible for
 *   typography videos, but it is not sample-accurate.
 * - Mixing is plain addition with clamping — two loud clips at the
 *   same instant can clip. Lower a clip's volume slider if it distorts.
 */
object AudioMixer {

    /** Mix sample rate (Hz, mono). */
    const val MIX_SAMPLE_RATE = 44_100

    /** One audio source on the timeline. */
    data class AudioClip(
        val startMs: Long,
        val durationMs: Long,
        val volume: Float,
        /** Asset path (SFX) — exactly one of [assetPath]/[file] is set. */
        val assetPath: String? = null,
        /** Internal-storage file (generated voice). */
        val file: File? = null
    )

    /** Every audio clip on [project]'s timeline, in timeline order. */
    fun collectClips(context: Context, project: Project): List<AudioClip> {
        val clips = ArrayList<AudioClip>()
        for (sfx in project.sfx) {
            // Defensive: the excluded adult-site intro must never be mixed,
            // even if an old project somehow references it.
            if (sfx.assetPath == SfxLibrary.EXCLUDED_ASSET_PATH) continue
            clips.add(
                AudioClip(
                    startMs = sfx.startMs,
                    durationMs = sfx.durationMs,
                    volume = sfx.volume,
                    assetPath = sfx.assetPath
                )
            )
        }
        for (voice in project.voices) {
            val file = VoiceStore.fileForName(context, voice.fileName) ?: continue
            clips.add(
                AudioClip(
                    startMs = voice.startMs,
                    durationMs = voice.durationMs,
                    volume = voice.volume,
                    file = file
                )
            )
        }
        return clips.sortedBy { it.startMs }
    }

    /**
     * Mix [clips] over [totalMs] and AAC-encode to [outFile] (.m4a).
     * Returns [outFile]. Throws on decode/encode failure.
     */
    fun mixToAac(
        context: Context,
        clips: List<AudioClip>,
        totalMs: Long,
        outFile: File
    ): File {
        val totalSamples = ((totalMs * MIX_SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(1)
        val mix = FloatArray(totalSamples)
        for (clip in clips) {
            val pcm = decodeToPcm(context, clip)
            if (pcm.isEmpty()) continue
            val startSample = ((clip.startMs * MIX_SAMPLE_RATE) / 1000L).toInt()
            val volume = clip.volume.coerceIn(0f, 1f)
            for (i in pcm.indices) {
                val dest = startSample + i
                if (dest >= totalSamples) break
                mix[dest] += pcm[i] * volume
            }
        }
        encodeAac(mix, outFile)
        return outFile
    }

    /** Copy the video track of [videoFile] + the audio track of [aacFile] into [outFile]. */
    fun remuxWithAudio(videoFile: File, aacFile: File, outFile: File) {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(aacFile.absolutePath)
            val videoTrack = selectTrack(videoExtractor, "video/")
            val audioTrack = selectTrack(audioExtractor, "audio/")
            require(videoTrack >= 0) { "No video track in export" }
            require(audioTrack >= 0) { "No audio track in mix" }
            videoExtractor.selectTrack(videoTrack)
            audioExtractor.selectTrack(audioTrack)
            val videoOut = muxer.addTrack(videoExtractor.getTrackFormat(videoTrack))
            val audioOut = muxer.addTrack(audioExtractor.getTrackFormat(audioTrack))
            muxer.start()

            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()
            var videoDone = false
            var audioDone = false
            var nextVideoUs = if (!videoDone) videoExtractor.sampleTime else Long.MAX_VALUE
            var nextAudioUs = if (!audioDone) audioExtractor.sampleTime else Long.MAX_VALUE
            // Merge-write by presentation time so the tracks interleave.
            while (!videoDone || !audioDone) {
                if (!audioDone && (videoDone || nextAudioUs <= nextVideoUs)) {
                    buffer.clear()
                    val size = audioExtractor.readSampleData(buffer, 0)
                    if (size < 0) {
                        audioDone = true
                        nextAudioUs = Long.MAX_VALUE
                    } else {
                        info.set(0, size, audioExtractor.sampleTime, audioExtractor.sampleFlags)
                        muxer.writeSampleData(audioOut, buffer, info)
                        audioExtractor.advance()
                        nextAudioUs = if (audioExtractor.sampleTime >= 0) {
                            audioExtractor.sampleTime
                        } else {
                            audioDone = true
                            Long.MAX_VALUE
                        }
                    }
                } else if (!videoDone) {
                    buffer.clear()
                    val size = videoExtractor.readSampleData(buffer, 0)
                    if (size < 0) {
                        videoDone = true
                        nextVideoUs = Long.MAX_VALUE
                    } else {
                        info.set(0, size, videoExtractor.sampleTime, videoExtractor.sampleFlags)
                        muxer.writeSampleData(videoOut, buffer, info)
                        videoExtractor.advance()
                        nextVideoUs = if (videoExtractor.sampleTime >= 0) {
                            videoExtractor.sampleTime
                        } else {
                            videoDone = true
                            Long.MAX_VALUE
                        }
                    }
                }
            }
        } finally {
            try { muxer.stop() } catch (e: Exception) { /* no samples */ }
            muxer.release()
            videoExtractor.release()
            audioExtractor.release()
        }
    }

    private fun selectTrack(extractor: MediaExtractor, prefix: String): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith(prefix)) return i
        }
        return -1
    }

    /**
     * Decode one clip to 16-bit mono PCM at [MIX_SAMPLE_RATE].
     * Returns normalised floats (-1..1). Empty array if undecodable.
     */
    private fun decodeToPcm(context: Context, clip: AudioClip): FloatArray {
        val extractor = MediaExtractor()
        var afd: AssetFileDescriptor? = null
        try {
            if (clip.assetPath != null) {
                afd = context.assets.openFd(clip.assetPath)
                extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } else if (clip.file != null) {
                extractor.setDataSource(clip.file.absolutePath)
            } else {
                return FloatArray(0)
            }
            val track = selectTrack(extractor, "audio/")
            if (track < 0) return FloatArray(0)
            val format = extractor.getTrackFormat(track)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return FloatArray(0)
            extractor.selectTrack(track)

            val decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()
            val pcmBytes = ArrayList<Byte>()
            var sampleRate = MIX_SAMPLE_RATE
            var channelCount = 1
            var sawInputEos = false
            var sawOutputEos = false
            // Guard against a decoder that never emits output EOS:
            // after 100 consecutive empty polls (~1s) with input EOS
            // queued, stop waiting — but keep looping while the
            // decoder is still producing output, so a clip's tail
            // is never truncated by one slow poll.
            var emptyPollsAfterInputEos = 0
            val info = MediaCodec.BufferInfo()
            try {
                while (!sawOutputEos) {
                    if (!sawInputEos) {
                        val inIndex = decoder.dequeueInputBuffer(10_000)
                        if (inIndex >= 0) {
                            val inputBuffer = decoder.getInputBuffer(inIndex)!!
                            val size = extractor.readSampleData(inputBuffer, 0)
                            if (size < 0) {
                                decoder.queueInputBuffer(
                                    inIndex, 0, 0, 0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                sawInputEos = true
                            } else {
                                decoder.queueInputBuffer(
                                    inIndex, 0, size, extractor.sampleTime, 0
                                )
                                extractor.advance()
                            }
                        }
                    }
                    val outIndex = decoder.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFormat = decoder.outputFormat
                            sampleRate = outFormat.getInteger(
                                MediaFormat.KEY_SAMPLE_RATE, MIX_SAMPLE_RATE
                            )
                            channelCount = outFormat.getInteger(
                                MediaFormat.KEY_CHANNEL_COUNT, 1
                            )
                        }
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (sawInputEos) {
                                emptyPollsAfterInputEos++
                                if (emptyPollsAfterInputEos >= 100) sawOutputEos = true
                            }
                        }
                        outIndex >= 0 -> {
                            emptyPollsAfterInputEos = 0
                            val outBuffer = decoder.getOutputBuffer(outIndex)
                            if (outBuffer != null && info.size > 0) {
                                val bytes = ByteArray(info.size)
                                outBuffer.position(info.offset)
                                outBuffer.limit(info.offset + info.size)
                                outBuffer.get(bytes)
                                for (b in bytes) pcmBytes.add(b)
                            }
                            decoder.releaseOutputBuffer(outIndex, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                sawOutputEos = true
                            }
                        }
                    }
                }
            } finally {
                try { decoder.stop() } catch (e: Exception) { /* stopping */ }
                decoder.release()
            }
            if (pcmBytes.isEmpty()) return FloatArray(0)
            val raw = ByteArray(pcmBytes.size) { pcmBytes[it] }
            return convertToMono44100(raw, sampleRate, channelCount)
        } catch (e: Exception) {
            return FloatArray(0)
        } finally {
            try { afd?.close() } catch (e: Exception) { /* ignore */ }
            extractor.release()
        }
    }

    /**
     * 16-bit little-endian PCM → mono float at 44.1 kHz.
     * Channels are averaged; sample rate is converted with linear
     * interpolation (good enough for voice + short SFX).
     */
    private fun convertToMono44100(
        raw: ByteArray,
        sampleRate: Int,
        channelCount: Int
    ): FloatArray {
        val channels = channelCount.coerceAtLeast(1)
        val frameCount = raw.size / 2 / channels
        if (frameCount <= 0) return FloatArray(0)
        // Downmix to mono first.
        val mono = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            var sum = 0f
            for (c in 0 until channels) {
                val off = (f * channels + c) * 2
                val sample = ((raw[off].toInt() and 0xFF) or
                    (raw[off + 1].toInt() shl 8)).toShort().toInt()
                sum += sample / 32768f
            }
            mono[f] = sum / channels
        }
        if (sampleRate == MIX_SAMPLE_RATE) return mono
        if (sampleRate <= 0) return mono
        // Linear-interpolation resample.
        val outCount = (frameCount.toLong() * MIX_SAMPLE_RATE / sampleRate).toInt()
        val out = FloatArray(outCount)
        for (i in 0 until outCount) {
            val pos = i.toDouble() * sampleRate / MIX_SAMPLE_RATE
            val idx = pos.toInt().coerceIn(0, frameCount - 1)
            val frac = (pos - idx).toFloat()
            val next = (idx + 1).coerceIn(0, frameCount - 1)
            out[i] = mono[idx] * (1f - frac) + mono[next] * frac
        }
        return out
    }

    /** AAC-encode a mono float mix (-1..1, clamped) to [outFile] (.m4a). */
    private fun encodeAac(mix: FloatArray, outFile: File) {
        val format = MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC, MIX_SAMPLE_RATE, 1
        ).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(
                MediaFormat.KEY_AAC_PROFILE,
                MediaCodecInfo.CodecProfileLevel.AACObjectLC
            )
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val info = MediaCodec.BufferInfo()
        // AAC frames are 1024 samples.
        val frameSamples = 1024
        var fedSamples = 0
        var eosQueued = false
        var encoderDone = false
        try {
            while (!encoderDone) {
                // Feed one frame (or the end-of-stream signal, retried
                // until an input buffer is free — never lose the EOS).
                if (!eosQueued) {
                    val inIndex = encoder.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        if (fedSamples < mix.size) {
                            val count = minOf(frameSamples, mix.size - fedSamples)
                            val inputBuffer = encoder.getInputBuffer(inIndex)!!
                            inputBuffer.clear()
                            for (i in 0 until count) {
                                val clamped = mix[fedSamples + i].coerceIn(-1f, 1f)
                                val s16 = (clamped * 32767f).roundToInt()
                                    .coerceIn(-32768, 32767).toShort()
                                inputBuffer.putShort(s16)
                            }
                            // Zero-pad a short final frame (AAC needs full frames).
                            for (i in count until frameSamples) inputBuffer.putShort(0)
                            val ptsUs = fedSamples.toLong() * 1_000_000L / MIX_SAMPLE_RATE
                            encoder.queueInputBuffer(
                                inIndex, 0, frameSamples * 2, ptsUs, 0
                            )
                            fedSamples += count
                        } else {
                            val eosPts = fedSamples.toLong() * 1_000_000L / MIX_SAMPLE_RATE
                            encoder.queueInputBuffer(
                                inIndex, 0, 0, eosPts,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            eosQueued = true
                        }
                    }
                }
                // Drain output.
                while (true) {
                    val outIndex = encoder.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("Audio format changed twice")
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIndex >= 0 -> {
                            val outBuffer = encoder.getOutputBuffer(outIndex)
                                ?: error("Null audio encoder output buffer")
                            if (info.size > 0 && muxerStarted) {
                                outBuffer.position(info.offset)
                                outBuffer.limit(info.offset + info.size)
                                muxer.writeSampleData(trackIndex, outBuffer, info)
                            }
                            encoder.releaseOutputBuffer(outIndex, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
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
    }
}
