package com.typemotion.app.media

import android.content.Context
import com.typemotion.app.model.VoiceSource
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Generated-voice storage (Part C / PLAN.md Step 4).
 *
 * Voice clips are WAV files in the app's internal storage
 * (`filesDir/voices/` — private to the app, no permission needed, never
 * in the repo). A small SharedPreferences index holds the metadata so
 * the "My voices" list survives restarts; the project JSON only stores
 * the file name of a placed clip (see TimelineVoice).
 */

/** One saved voice clip (metadata index entry). */
data class SavedVoice(
    val id: String = UUID.randomUUID().toString(),
    /** File name in the internal voices dir, e.g. "voice_<uuid>.wav". */
    val fileName: String,
    /** Display name — first words of the script it was made from. */
    val displayName: String,
    /** Gemini voice name ("Puck") or "system" for an offline voice. */
    val voiceName: String,
    val languageCode: String,
    val source: VoiceSource,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis()
)

object VoiceStore {

    private const val PREFS_NAME = "typemotion_voices"
    private const val KEY_SAVED_VOICES_JSON = "saved_voices_json_v1"
    private const val VOICES_DIR = "voices"

    /** The internal directory holding voice WAV files (created on demand). */
    fun voicesDir(context: Context): File =
        File(context.filesDir, VOICES_DIR).apply { if (!exists()) mkdirs() }

    /** File for a saved voice, or null if it is gone from disk. */
    fun fileFor(context: Context, saved: SavedVoice): File? {
        val file = File(voicesDir(context), saved.fileName)
        return if (file.exists()) file else null
    }

    /** File for a timeline clip's file name, or null if it is gone. */
    fun fileForName(context: Context, fileName: String): File? {
        val file = File(voicesDir(context), fileName)
        return if (file.exists()) file else null
    }

    /** Save WAV [bytes] as a new voice clip and index it. */
    fun saveWav(
        context: Context,
        bytes: ByteArray,
        displayName: String,
        voiceName: String,
        languageCode: String,
        source: VoiceSource,
        durationMs: Long
    ): SavedVoice {
        val saved = SavedVoice(
            fileName = "voice_${UUID.randomUUID()}.wav",
            displayName = displayName,
            voiceName = voiceName,
            languageCode = languageCode,
            source = source,
            durationMs = durationMs
        )
        File(voicesDir(context), saved.fileName).writeBytes(bytes)
        val current = list(context).toMutableList()
        current.add(0, saved)
        persist(context, current)
        return saved
    }

    /** All saved voices, newest first. Entries whose file is gone are dropped. */
    fun list(context: Context): List<SavedVoice> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_VOICES_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    try {
                        val o = arr.getJSONObject(i)
                        val saved = SavedVoice(
                            id = o.optString("id", ""),
                            fileName = o.optString("fileName", ""),
                            displayName = o.optString("displayName", ""),
                            voiceName = o.optString("voiceName", ""),
                            languageCode = o.optString("languageCode", "en"),
                            source = try {
                                VoiceSource.valueOf(o.optString("source", "GEMINI"))
                            } catch (e: IllegalArgumentException) {
                                VoiceSource.GEMINI
                            },
                            durationMs = o.optLong("durationMs", 0L),
                            createdAt = o.optLong("createdAt", 0L)
                        )
                        if (saved.fileName.isNotEmpty() &&
                            File(voicesDir(context), saved.fileName).exists()
                        ) {
                            add(saved)
                        }
                    } catch (e: Exception) {
                        // Skip one corrupt entry.
                    }
                }
            }.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Delete a saved voice (file + index entry). */
    fun delete(context: Context, saved: SavedVoice) {
        File(voicesDir(context), saved.fileName).delete()
        persist(context, list(context).filter { it.id != saved.id })
    }

    /** Delete voice files by file name (used when a project is deleted). */
    fun deleteFiles(context: Context, fileNames: List<String>) {
        val dir = voicesDir(context)
        for (name in fileNames) File(dir, name).delete()
    }

    private fun persist(context: Context, voices: List<SavedVoice>) {
        val arr = JSONArray()
        for (v in voices) {
            arr.put(JSONObject().apply {
                put("id", v.id)
                put("fileName", v.fileName)
                put("displayName", v.displayName)
                put("voiceName", v.voiceName)
                put("languageCode", v.languageCode)
                put("source", v.source.name)
                put("durationMs", v.durationMs)
                put("createdAt", v.createdAt)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_VOICES_JSON, arr.toString())
            .apply()
    }
}
