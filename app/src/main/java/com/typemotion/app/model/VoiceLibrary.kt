package com.typemotion.app.model

/**
 * Voice library (Part C / PLAN.md Step 4) — Gemini TTS voices + languages,
 * mirroring the reference app (v3.9.8, see INVENTORY.md §5.5):
 *
 * - 22 languages: am ar bn de en es fr gu hi hy id ja kn ml mr ne pa pt
 *   ta te ur zh. Urdu / Hindi / English first in our UI.
 * - 30 prebuilt Gemini voices for ur/hi/en (same 30 names in each):
 *   Achernar, Achird, Algenib, Algieba, Alnilam, Aoede, Autonoe,
 *   Callirrhoe, Charon, Despina, Enceladus, Erinome, Fenrir, Gacrux,
 *   Iapetus, Kore, Laomedeia, Leda, Orus, Puck, Pulcherrima, Rasalgethi,
 *   Sadachbia, Sadaltager, Schedar, Sulafat, Umbriel, Vindemiatrix,
 *   Zephyr, Zubenelgenubi.
 * - Bengali ships 11 voices in the reference app; every other language
 *   ships 1. The reference inventory does not name WHICH voices those
 *   are, so Bengali takes the first 11 of the list and the single-voice
 *   languages take "Kore" — the Gemini API itself accepts any of the 30
 *   voices in any language (the voice follows the script's language),
 *   so this is a UI mirror of the reference list, not an API limit.
 *
 * Offline voices (on-device Android TextToSpeech, no key needed) cover
 * en/hi in the reference app; we offer en/hi plus ur when the device
 * actually has that TTS data installed (see OfflineTts).
 */

/** One Gemini TTS language, as listed by the reference app. */
data class VoiceLanguage(
    /** BCP-47-ish code used by the app: "ur", "hi", "en", ... */
    val code: String,
    val displayName: String
)

/** The 30 prebuilt Gemini voices (same names in every language). */
val GEMINI_VOICE_NAMES: List<String> = listOf(
    "Achernar", "Achird", "Algenib", "Algieba", "Alnilam", "Aoede",
    "Autonoe", "Callirrhoe", "Charon", "Despina", "Enceladus", "Erinome",
    "Fenrir", "Gacrux", "Iapetus", "Kore", "Laomedeia", "Leda", "Orus",
    "Puck", "Pulcherrima", "Rasalgethi", "Sadachbia", "Sadaltager",
    "Schedar", "Sulafat", "Umbriel", "Vindemiatrix", "Zephyr",
    "Zubenelgenubi"
)

/** The 22 languages from the reference app — Urdu/Hindi/English first. */
val VOICE_LANGUAGES: List<VoiceLanguage> = listOf(
    VoiceLanguage("ur", "Urdu"),
    VoiceLanguage("hi", "Hindi"),
    VoiceLanguage("en", "English"),
    VoiceLanguage("am", "Amharic"),
    VoiceLanguage("ar", "Arabic"),
    VoiceLanguage("bn", "Bengali"),
    VoiceLanguage("de", "German"),
    VoiceLanguage("es", "Spanish"),
    VoiceLanguage("fr", "French"),
    VoiceLanguage("gu", "Gujarati"),
    VoiceLanguage("hy", "Armenian"),
    VoiceLanguage("id", "Indonesian"),
    VoiceLanguage("ja", "Japanese"),
    VoiceLanguage("kn", "Kannada"),
    VoiceLanguage("ml", "Malayalam"),
    VoiceLanguage("mr", "Marathi"),
    VoiceLanguage("ne", "Nepali"),
    VoiceLanguage("pa", "Punjabi"),
    VoiceLanguage("pt", "Portuguese"),
    VoiceLanguage("ta", "Tamil"),
    VoiceLanguage("te", "Telugu"),
    VoiceLanguage("zh", "Chinese")
)

/**
 * Voices offered for [languageCode], mirroring the reference app's
 * per-language counts (30 for ur/hi/en, 11 for bn, 1 for the rest).
 */
fun geminiVoicesFor(languageCode: String): List<String> = when (languageCode) {
    "ur", "hi", "en" -> GEMINI_VOICE_NAMES
    "bn" -> GEMINI_VOICE_NAMES.take(11)
    else -> listOf("Kore")
}

/** Short sample sentence for a per-voice preview, in the language. */
fun voiceSampleText(languageCode: String): String = when (languageCode) {
    "ur" -> "السلام علیکم! یہ اس آواز کا پیش نظارہ ہے۔"
    "hi" -> "नमस्ते! यह इस आवाज़ का पूर्वावलोकन है।"
    else -> "Hello! This is a preview of this voice."
}

/** Where a generated voice clip came from. */
enum class VoiceSource {
    GEMINI, OFFLINE
}

/** Preview playback-rate range (preview only — export is always 1.0x). */
const val MIN_VOICE_SPEED = 0.5f
const val MAX_VOICE_SPEED = 2.0f
const val DEFAULT_VOICE_SPEED = 1.0f

/** Gemini TTS input cap for one generation (keeps calls fast + in quota). */
const val MAX_VOICE_SCRIPT_CHARS = 2000
