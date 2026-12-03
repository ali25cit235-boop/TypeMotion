package com.typemotion.app.voices

import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Gemini text-to-speech (Part C / PLAN.md Step 4).
 *
 * Verified against the live Gemini API docs + cookbook examples
 * (3 Dec 2026 — do not guess the endpoint from memory):
 *   POST https://generativelanguage.googleapis.com/v1beta/models/
 *        gemini-2.5-flash-preview-tts:generateContent?key=<API_KEY>
 *   body: {"contents":[{"parts":[{"text": "..."}]}],
 *          "generationConfig":{"responseModalities":["AUDIO"],
 *          "speechConfig":{"voiceConfig":
 *          {"prebuiltVoiceConfig":{"voiceName":"Puck"}}}}}
 *   response: candidates[0].content.parts[0].inlineData.data — base64
 *   raw PCM (mimeType "audio/L16;rate=24000": 16-bit mono, 24 kHz).
 *   The voice follows the script's language; there is no separate
 *   language parameter — the same 30 voice names work in every language.
 *
 * Uses plain HttpURLConnection — no new dependency. The user's own
 * Google AI Studio key is passed in by the caller (from [ApiKeysStore]);
 * it is never stored here and never logged. Returns the audio as a WAV
 * byte array so the caller can save it with [VoiceStore].
 */
object GeminiTtsClient {

    /** TTS model (preview). If Google renames it, only this changes. */
    const val MODEL_ID = "gemini-2.5-flash-preview-tts"

    private const val ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/" +
            "$MODEL_ID:generateContent"

    /** Default PCM rate the API returns (parsed from mimeType when present). */
    const val DEFAULT_SAMPLE_RATE = 24_000

    sealed class TtsResult {
        /** WAV bytes + duration in milliseconds. */
        data class Success(val wavBytes: ByteArray, val durationMs: Long) : TtsResult()
        data class Failure(val message: String) : TtsResult()
    }

    /**
     * Synthesise [script] with Gemini voice [voiceName] using [apiKey].
     * Runs synchronously — call from Dispatchers.IO. [apiKey] must be
     * non-blank; the caller checks that first and shows the key screen.
     */
    fun synthesize(apiKey: String, script: String, voiceName: String): TtsResult {
        if (apiKey.isBlank()) {
            return TtsResult.Failure(
                "No Gemini API key set. Add your free key in Voices → Settings " +
                    "(get one at aistudio.google.com/apikey)."
            )
        }
        if (script.isBlank()) {
            return TtsResult.Failure("Type a script first.")
        }
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("$ENDPOINT?key=$apiKey")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 15_000
                readTimeout = 120_000
                doOutput = true
            }
            val body = JSONObject().apply {
                put("contents", org.json.JSONArray().put(
                    JSONObject().put("parts", org.json.JSONArray().put(
                        JSONObject().put("text", script)
                    ))
                ))
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", org.json.JSONArray().put("AUDIO"))
                    put("speechConfig", JSONObject().apply {
                        put("voiceConfig", JSONObject().apply {
                            put("prebuiltVoiceConfig", JSONObject().apply {
                                put("voiceName", voiceName)
                            })
                        })
                    })
                })
            }
            connection.outputStream.use { out ->
                out.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                val errorBody = try {
                    connection.errorStream?.bufferedReader()?.readText().orEmpty()
                } catch (e: Exception) {
                    ""
                }
                return TtsResult.Failure(friendlyError(status, errorBody))
            }
            val responseText = connection.inputStream.bufferedReader().readText()
            parseResponse(responseText)
        } catch (e: Exception) {
            TtsResult.Failure(
                "Could not reach Gemini (${e.message ?: "network error"}). " +
                    "Check your connection and try again, or use an offline voice."
            )
        } finally {
            connection?.disconnect()
        }
    }

    /** Pull the base64 PCM out of a generateContent response and wrap it as WAV. */
    private fun parseResponse(responseText: String): TtsResult {
        return try {
            val root = JSONObject(responseText)
            val parts = root
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
            var base64: String? = null
            var sampleRate = DEFAULT_SAMPLE_RATE
            for (i in 0 until parts.length()) {
                val part = parts.getJSONObject(i)
                if (part.has("inlineData")) {
                    val inline = part.getJSONObject("inlineData")
                    base64 = inline.getString("data")
                    val mime = inline.optString("mimeType", "")
                    // "audio/L16;rate=24000" — parse the rate if present.
                    val rateMatch = Regex("rate=(\\d+)").find(mime)
                    if (rateMatch != null) {
                        sampleRate = rateMatch.groupValues[1].toIntOrNull()
                            ?: DEFAULT_SAMPLE_RATE
                    }
                    break
                }
            }
            val data = base64 ?: return TtsResult.Failure(
                "Gemini returned no audio. Try a shorter script or another voice."
            )
            val pcm = Base64.decode(data, Base64.DEFAULT)
            val durationMs = if (sampleRate > 0) (pcm.size / 2L * 1000L / sampleRate) else 0L
            TtsResult.Success(pcmToWav(pcm, sampleRate), durationMs)
        } catch (e: Exception) {
            TtsResult.Failure("Could not read Gemini's reply. Try again.")
        }
    }

    /** Map HTTP failures to something a user can act on (no key material). */
    private fun friendlyError(status: Int, errorBody: String): String {
        var detail = ""
        try {
            val message = JSONObject(errorBody)
                .optJSONObject("error")?.optString("message").orEmpty()
            if (message.isNotEmpty()) detail = " ($message)"
        } catch (e: Exception) {
            // Keep the generic text below.
        }
        return when (status) {
            400 -> "Gemini rejected the request$detail. Try a shorter script."
            401, 403 -> "Gemini rejected the API key$detail. Check the key in " +
                "Voices → Settings — it must be a Google AI Studio key."
            404 -> "Gemini TTS model not found$detail. The model name may " +
                "have changed — update the app."
            429 -> "Gemini is rate-limited right now$detail. Wait a minute " +
                "and try again, or use an offline voice."
            else -> "Gemini returned error $status$detail. Try again later, " +
                "or use an offline voice."
        }
    }

    /** Wrap raw 16-bit mono PCM in a standard 44-byte WAV header. */
    fun pcmToWav(pcm: ByteArray, sampleRate: Int, channels: Int = 1): ByteArray {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use { w ->
            fun writeString(s: String) = w.write(s.toByteArray(Charsets.US_ASCII))
            fun writeIntLe(v: Int) {
                w.write(v and 0xFF)
                w.write((v shr 8) and 0xFF)
                w.write((v shr 16) and 0xFF)
                w.write((v shr 24) and 0xFF)
            }
            fun writeShortLe(v: Int) {
                w.write(v and 0xFF)
                w.write((v shr 8) and 0xFF)
            }
            val byteRate = sampleRate * channels * 2
            val blockAlign = channels * 2
            writeString("RIFF")
            writeIntLe(36 + pcm.size)
            writeString("WAVE")
            writeString("fmt ")
            writeIntLe(16)
            writeShortLe(1) // PCM
            writeShortLe(channels)
            writeIntLe(sampleRate)
            writeIntLe(byteRate)
            writeShortLe(blockAlign)
            writeShortLe(16)
            writeString("data")
            writeIntLe(pcm.size)
            w.write(pcm)
        }
        return out.toByteArray()
    }

    /** Duration of a PCM16 WAV byte array, from its header (0 if unreadable). */
    fun wavDurationMs(wavBytes: ByteArray): Long {
        if (wavBytes.size < 44) return 0L
        fun u16(off: Int) =
            (wavBytes[off].toInt() and 0xFF) or ((wavBytes[off + 1].toInt() and 0xFF) shl 8)
        fun u32(off: Int) =
            (wavBytes[off].toLong() and 0xFF) or
                ((wavBytes[off + 1].toLong() and 0xFF) shl 8) or
                ((wavBytes[off + 2].toLong() and 0xFF) shl 16) or
                ((wavBytes[off + 3].toLong() and 0xFF) shl 24)
        // Standard 44-byte header: sample rate @24, channels @22, data size @40.
        if (wavBytes[0] != 'R'.code.toByte()) return 0L
        val channels = u16(22)
        val sampleRate = u32(24)
        val dataSize = u32(40)
        if (channels <= 0 || sampleRate <= 0) return 0L
        return dataSize * 1000L / (sampleRate * channels * 2)
    }
}
