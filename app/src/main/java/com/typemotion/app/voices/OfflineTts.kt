package com.typemotion.app.voices

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Offline voices (Part C / PLAN.md Step 4) — on-device Android
 * TextToSpeech, no key and no network needed. The reference app ships
 * 10 offline voices each for en/hi; we list the device's own installed
 * voices for the chosen language (up to 10) instead of inventing names.
 *
 * Two uses:
 *  - Preview: [speak] reads text aloud at the chosen speed (the speed
 *    slider affects previews only).
 *  - Generate: [synthesizeToFile] writes a WAV file at 1.0x speed, so
 *    the exported video always mixes the clip at 1.0x (export-time
 *    speed change is not supported — see AudioMixer).
 *
 * Languages: en/hi are the reference app's offline languages; ur is
 * offered too when the device actually has Urdu TTS data installed
 * (many phones do not — the UI shows that instead of failing silently).
 */
class OfflineTts(context: Context) {

    /** True once the engine has initialised successfully. */
    var isReady by mutableStateOf(false)
        private set

    /** True if the engine failed to start at all (no TTS on the device). */
    var failed by mutableStateOf(false)
        private set

    private val tts = TextToSpeech(context.applicationContext) { status ->
        isReady = status == TextToSpeech.SUCCESS
        failed = status != TextToSpeech.SUCCESS
    }

    /** Release the engine (call when the screen using it goes away). */
    fun shutdown() {
        try {
            tts.stop()
            tts.shutdown()
        } catch (e: Exception) {
            // Already shut down.
        }
    }

    /** Locales the device can actually speak, from en/hi/ur. */
    fun availableLocales(): List<Locale> {
        if (!isReady) return emptyList()
        return listOf(Locale("en"), Locale("hi"), Locale("ur")).filter { locale ->
            when (tts.isLanguageAvailable(locale)) {
                TextToSpeech.LANG_AVAILABLE,
                TextToSpeech.LANG_COUNTRY_AVAILABLE,
                TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE -> true
                else -> false
            }
        }
    }

    /** Installed voices for [locale] (max 10, like the reference app). */
    fun voicesFor(locale: Locale): List<Voice> {
        if (!isReady) return emptyList()
        return try {
            tts.voices
                ?.filter { it.locale.language == locale.language }
                ?.sortedBy { it.name }
                ?.take(10)
                ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Read [text] aloud at [rate] (preview). Stops any current speech first. */
    fun speak(text: String, locale: Locale, voice: Voice?, rate: Float) {
        if (!isReady || text.isBlank()) return
        try {
            tts.stop()
            tts.language = locale
            if (voice != null) tts.voice = voice
            tts.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
            tts.setPitch(1.0f)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        } catch (e: Exception) {
            // Engine gone — the UI falls back to the Gemini path.
        }
    }

    /** Stop any preview speech. */
    fun stop() {
        try {
            tts.stop()
        } catch (e: Exception) {
            // Engine gone.
        }
    }

    /**
     * Synthesise [text] to [outFile] (WAV) at 1.0x speed. Returns the
     * clip duration in ms, or null on failure. Suspends until the
     * engine reports done/error.
     */
    suspend fun synthesizeToFile(
        text: String,
        locale: Locale,
        voice: Voice?,
        outFile: File
    ): Long? {
        if (!isReady || text.isBlank()) return null
        val utteranceId = UUID.randomUUID().toString()
        val done = suspendCancellableCoroutine<Boolean> { cont ->
            try {
                tts.stop()
                tts.language = locale
                if (voice != null) tts.voice = voice
                // Always 1.0x for the saved file — export mixes at 1.0x.
                tts.setSpeechRate(1.0f)
                tts.setPitch(1.0f)
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String) = Unit
                    override fun onDone(id: String) {
                        if (id == utteranceId && cont.isActive) cont.resume(true)
                    }

                    override fun onError(id: String) {
                        if (id == utteranceId && cont.isActive) cont.resume(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String, errorCode: Int) {
                        if (id == utteranceId && cont.isActive) cont.resume(false)
                    }
                })
                val result = tts.synthesizeToFile(text, Bundle(), outFile, utteranceId)
                if (result != TextToSpeech.SUCCESS && cont.isActive) cont.resume(false)
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(false)
            }
        }
        if (!done) return null
        return try {
            GeminiTtsClient.wavDurationMs(outFile.readBytes())
        } catch (e: Exception) {
            0L
        }
    }
}
