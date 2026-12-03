package com.typemotion.app.model

import android.content.Context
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
        return Project(
            id = obj.optString("id", ""),
            title = obj.optString("title", "Untitled"),
            lines = lines,
            createdAt = obj.optLong("createdAt", 0L),
            updatedAt = obj.optLong("updatedAt", 0L)
        )
    }
}
