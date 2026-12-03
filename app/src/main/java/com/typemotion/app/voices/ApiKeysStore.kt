package com.typemotion.app.voices

import android.content.Context

/**
 * API-key storage (Part C / PLAN.md Step 4).
 *
 * The user's OWN Google AI Studio (Gemini) key and Groq key live in a
 * private SharedPreferences file — ON-DEVICE ONLY. They are never in
 * code, never in the repo, never logged, and never sent anywhere except
 * to the service they belong to (Gemini key → generativelanguage
 * .googleapis.com; Groq key → api.groq.com, only when the user runs a
 * Groq feature). Clearing a key here removes it from the device.
 */
object ApiKeysStore {

    private const val PREFS_NAME = "typemotion_api_keys"
    private const val KEY_GEMINI = "gemini_api_key"
    private const val KEY_GROQ = "groq_api_key"

    fun geminiKey(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GEMINI, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun setGeminiKey(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GEMINI, key.trim())
            .apply()
    }

    fun clearGeminiKey(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_GEMINI)
            .apply()
    }

    fun groqKey(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GROQ, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun setGroqKey(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GROQ, key.trim())
            .apply()
    }

    fun clearGroqKey(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_GROQ)
            .apply()
    }
}
