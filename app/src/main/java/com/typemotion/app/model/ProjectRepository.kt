package com.typemotion.app.model

import android.content.Context
import com.typemotion.app.ui.text.DEFAULT_STICKER_ENTRANCE
import com.typemotion.app.ui.text.STICKER_ANIMATION_DEFAULT_DURATION_SECONDS
import org.json.JSONArray
import org.json.JSONObject

/**
 * Project storage (Part A / Step 2).
 *
 * Projects live in SharedPreferences as one JSON array — no database, no
 * new dependency. A project is just its title + script lines (text,
 * start, duration, font, animation), so it serialises to plain JSON.
 * Corrupt stored data never crashes the app: a bad entry is skipped and
 * an unreadable store loads as an empty project list.
 */
object ProjectRepository {

    private const val PREFS_NAME = "typemotion_projects"
    private const val KEY_PROJECTS_JSON = "projects_json_v1"

    fun loadAll(context: Context): List<Project> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PROJECTS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    try {
                        add(projectFromJson(arr.getJSONObject(i)))
                    } catch (e: Exception) {
                        // Skip one corrupt entry; keep the rest.
                    }
                }
            }.sortedByDescending { it.updatedAt }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun load(context: Context, projectId: String): Project? =
        loadAll(context).firstOrNull { it.id == projectId }

    fun save(context: Context, project: Project) {
        val current = loadAll(context).toMutableList()
        val index = current.indexOfFirst { it.id == project.id }
        val stamped = project.copy(updatedAt = System.currentTimeMillis())
        if (index >= 0) current[index] = stamped else current.add(0, stamped)
        persist(context, current)
    }

    fun delete(context: Context, projectId: String) {
        // Delete the project's voice files too, so removed projects
        // don't leave orphaned WAVs in internal storage.
        val project = load(context, projectId)
        if (project != null) {
            com.typemotion.app.media.VoiceStore.deleteFiles(
                context, project.voices.map { it.fileName }
            )
            // Same for background photos (original + cutout + blur).
            val bg = project.background
            if (bg != null) {
                com.typemotion.app.media.BackgroundStore.deleteFiles(
                    context,
                    listOf(bg.originalFileName, bg.cutoutFileName, bg.blurredFileName)
                )
            }
        }
        persist(context, loadAll(context).filter { it.id != projectId })
    }

    private fun persist(context: Context, projects: List<Project>) {
        val arr = JSONArray()
        for (project in projects) arr.put(projectToJson(project))
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROJECTS_JSON, arr.toString())
            .apply()
    }

    private fun projectToJson(project: Project): JSONObject = JSONObject().apply {
        put("id", project.id)
        put("title", project.title)
        put("createdAt", project.createdAt)
        put("updatedAt", project.updatedAt)
        val lines = JSONArray()
        for (line in project.lines) {
            lines.put(JSONObject().apply {
                put("id", line.id)
                put("text", line.text)
                put("startMs", line.startMs)
                put("durationMs", line.durationMs)
                put("fontId", line.fontId)
                put("presetId", line.presetId)
            })
        }
        put("lines", lines)
        // Step 3 media — missing keys load as empty/off defaults, so
        // projects saved by Step 2 still open cleanly.
        val sfx = JSONArray()
        for (clip in project.sfx) {
            sfx.put(JSONObject().apply {
                put("id", clip.id)
                put("assetPath", clip.assetPath)
                put("displayName", clip.displayName)
                put("startMs", clip.startMs)
                put("durationMs", clip.durationMs)
                put("volume", clip.volume.toDouble())
            })
        }
        put("sfx", sfx)
        val stickers = JSONArray()
        for (sticker in project.stickers) {
            stickers.put(JSONObject().apply {
                put("id", sticker.id)
                put("assetPath", sticker.assetPath)
                put("displayName", sticker.displayName)
                put("startMs", sticker.startMs)
                put("durationMs", sticker.durationMs)
                put("xFrac", sticker.xFrac.toDouble())
                put("yFrac", sticker.yFrac.toDouble())
                put("sizeFrac", sticker.sizeFrac.toDouble())
                put("entrance", sticker.entrance.name)
                put("entranceDurationMs", sticker.entranceDurationMs)
            })
        }
        put("stickers", stickers)
        // Step 4 voices — missing keys load as empty, so Step 2/3
        // projects still open cleanly.
        val voices = JSONArray()
        for (voice in project.voices) {
            voices.put(JSONObject().apply {
                put("id", voice.id)
                put("fileName", voice.fileName)
                put("displayName", voice.displayName)
                put("voiceName", voice.voiceName)
                put("languageCode", voice.languageCode)
                put("source", voice.source)
                put("startMs", voice.startMs)
                put("durationMs", voice.durationMs)
                put("volume", voice.volume.toDouble())
                put("speed", voice.speed.toDouble())
            })
        }
        put("voices", voices)
        put("watermarkEnabled", project.watermarkEnabled)
        // Step 5 effect + background + flight maps + emojis — missing
        // keys load as none/empty, so Step 2/3/4 projects still open.
        val effect = JSONObject().apply {
            put("effectId", project.effect.effectId)
            put("brightness", project.effect.brightness.toDouble())
            put("contrast", project.effect.contrast.toDouble())
            put("saturation", project.effect.saturation.toDouble())
            put("vignette", project.effect.vignette.toDouble())
        }
        put("effect", effect)
        val bg = project.background
        if (bg != null) {
            put("background", JSONObject().apply {
                put("originalFileName", bg.originalFileName)
                put("displayName", bg.displayName)
                put("segmented", bg.segmented)
                if (bg.cutoutFileName != null) put("cutoutFileName", bg.cutoutFileName)
                if (bg.blurredFileName != null) put("blurredFileName", bg.blurredFileName)
                put("mode", bg.mode.name)
                put("colorArgb", bg.colorArgb)
            })
        }
        val flightMaps = JSONArray()
        for (map in project.flightMaps) {
            flightMaps.put(JSONObject().apply {
                put("id", map.id)
                put("fromLabel", map.fromLabel)
                put("toLabel", map.toLabel)
                put("startMs", map.startMs)
                put("durationMs", map.durationMs)
                put("xFrac", map.xFrac.toDouble())
                put("yFrac", map.yFrac.toDouble())
                put("sizeFrac", map.sizeFrac.toDouble())
            })
        }
        put("flightMaps", flightMaps)
        val emojis = JSONArray()
        for (emoji in project.emojis) {
            emojis.put(JSONObject().apply {
                put("id", emoji.id)
                put("emoji", emoji.emoji)
                put("displayName", emoji.displayName)
                put("startMs", emoji.startMs)
                put("durationMs", emoji.durationMs)
                put("xFrac", emoji.xFrac.toDouble())
                put("yFrac", emoji.yFrac.toDouble())
                put("sizeFrac", emoji.sizeFrac.toDouble())
            })
        }
        put("emojis", emojis)
    }

    private fun projectFromJson(obj: JSONObject): Project {
        val lines = ArrayList<TimelineLine>()
        val arr = obj.optJSONArray("lines")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val l = arr.getJSONObject(i)
                lines.add(
                    TimelineLine(
                        id = l.optString("id", ""),
                        text = l.optString("text", ""),
                        startMs = l.optLong("startMs", 0L),
                        durationMs = l.optLong("durationMs", MIN_LINE_DURATION_MS),
                        fontId = l.optString("fontId", DEFAULT_FONT_ID),
                        presetId = l.optString("presetId", DEFAULT_PRESET_ID)
                    )
                )
            }
        }
        val sfxList = ArrayList<TimelineSfx>()
        val sfxArr = obj.optJSONArray("sfx")
        if (sfxArr != null) {
            for (i in 0 until sfxArr.length()) {
                val s = sfxArr.getJSONObject(i)
                sfxList.add(
                    TimelineSfx(
                        id = s.optString("id", ""),
                        assetPath = s.optString("assetPath", ""),
                        displayName = s.optString("displayName", ""),
                        startMs = s.optLong("startMs", 0L),
                        durationMs = s.optLong("durationMs", 0L),
                        volume = s.optDouble("volume", 1.0).toFloat()
                    )
                )
            }
        }
        val stickerList = ArrayList<TimelineSticker>()
        val stkArr = obj.optJSONArray("stickers")
        if (stkArr != null) {
            for (i in 0 until stkArr.length()) {
                val s = stkArr.getJSONObject(i)
                val entrance = try {
                    com.typemotion.app.ui.text.StickerEntrance.valueOf(
                        s.optString("entrance", DEFAULT_STICKER_ENTRANCE.name)
                    )
                } catch (e: IllegalArgumentException) {
                    DEFAULT_STICKER_ENTRANCE
                }
                stickerList.add(
                    TimelineSticker(
                        id = s.optString("id", ""),
                        assetPath = s.optString("assetPath", ""),
                        displayName = s.optString("displayName", ""),
                        startMs = s.optLong("startMs", 0L),
                        durationMs = s.optLong("durationMs", DEFAULT_STICKER_DURATION_MS),
                        xFrac = s.optDouble("xFrac", 0.5).toFloat(),
                        yFrac = s.optDouble("yFrac", 0.5).toFloat(),
                        sizeFrac = s.optDouble("sizeFrac", DEFAULT_STICKER_SIZE_FRAC.toDouble()).toFloat(),
                        entrance = entrance,
                        entranceDurationMs = s.optLong(
                            "entranceDurationMs",
                            (STICKER_ANIMATION_DEFAULT_DURATION_SECONDS * 1000f).toLong()
                        )
                    )
                )
            }
        }
        val voiceList = ArrayList<TimelineVoice>()
        val voiceArr = obj.optJSONArray("voices")
        if (voiceArr != null) {
            for (i in 0 until voiceArr.length()) {
                val v = voiceArr.getJSONObject(i)
                voiceList.add(
                    TimelineVoice(
                        id = v.optString("id", ""),
                        fileName = v.optString("fileName", ""),
                        displayName = v.optString("displayName", ""),
                        voiceName = v.optString("voiceName", ""),
                        languageCode = v.optString("languageCode", "en"),
                        source = v.optString("source", "gemini"),
                        startMs = v.optLong("startMs", 0L),
                        durationMs = v.optLong("durationMs", 0L),
                        volume = v.optDouble("volume", 1.0).toFloat(),
                        speed = v.optDouble("speed", 1.0).toFloat()
                    )
                )
            }
        }
        return Project(
            id = obj.optString("id", ""),
            title = obj.optString("title", "Untitled"),
            lines = lines,
            createdAt = obj.optLong("createdAt", 0L),
            updatedAt = obj.optLong("updatedAt", 0L),
            sfx = sfxList,
            stickers = stickerList,
            voices = voiceList,
            watermarkEnabled = obj.optBoolean("watermarkEnabled", true),
            effect = run {
                val e = obj.optJSONObject("effect")
                if (e == null) ProjectEffect() else ProjectEffect(
                    effectId = e.optString("effectId", VideoEffect.NONE.id),
                    brightness = e.optDouble("brightness", 0.0).toFloat(),
                    contrast = e.optDouble("contrast", 1.0).toFloat(),
                    saturation = e.optDouble("saturation", 1.0).toFloat(),
                    vignette = e.optDouble("vignette", 0.0).toFloat()
                )
            },
            background = obj.optJSONObject("background")?.let { b ->
                val mode = try {
                    BackgroundMode.valueOf(b.optString("mode", BackgroundMode.SOLID.name))
                } catch (e: IllegalArgumentException) {
                    BackgroundMode.SOLID
                }
                TimelineBackground(
                    originalFileName = b.optString("originalFileName", ""),
                    displayName = b.optString("displayName", ""),
                    segmented = b.optBoolean("segmented", false),
                    cutoutFileName = b.optString("cutoutFileName", "").takeIf { it.isNotEmpty() },
                    blurredFileName = b.optString("blurredFileName", "").takeIf { it.isNotEmpty() },
                    mode = mode,
                    colorArgb = b.optInt("colorArgb", 0xFF1E3A5F.toInt())
                )
            },
            flightMaps = run {
                val list = ArrayList<TimelineFlightMap>()
                val arr = obj.optJSONArray("flightMaps")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val m = arr.getJSONObject(i)
                        list.add(
                            TimelineFlightMap(
                                id = m.optString("id", ""),
                                fromLabel = m.optString("fromLabel", "Home"),
                                toLabel = m.optString("toLabel", "Destination"),
                                startMs = m.optLong("startMs", 0L),
                                durationMs = m.optLong("durationMs", DEFAULT_FLIGHT_MAP_DURATION_MS),
                                xFrac = m.optDouble("xFrac", 0.5).toFloat(),
                                yFrac = m.optDouble("yFrac", 0.5).toFloat(),
                                sizeFrac = m.optDouble("sizeFrac", 0.8).toFloat()
                            )
                        )
                    }
                }
                list
            },
            emojis = run {
                val list = ArrayList<TimelineEmoji>()
                val arr = obj.optJSONArray("emojis")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val m = arr.getJSONObject(i)
                        list.add(
                            TimelineEmoji(
                                id = m.optString("id", ""),
                                emoji = m.optString("emoji", "🔥"),
                                displayName = m.optString("displayName", ""),
                                startMs = m.optLong("startMs", 0L),
                                durationMs = m.optLong("durationMs", DEFAULT_EMOJI_DURATION_MS),
                                xFrac = m.optDouble("xFrac", 0.5).toFloat(),
                                yFrac = m.optDouble("yFrac", 0.5).toFloat(),
                                sizeFrac = m.optDouble("sizeFrac", DEFAULT_EMOJI_SIZE_FRAC.toDouble()).toFloat()
                            )
                        )
                    }
                }
                list
            }
        )
    }
}
