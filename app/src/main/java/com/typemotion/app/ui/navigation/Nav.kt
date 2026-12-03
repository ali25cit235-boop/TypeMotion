package com.typemotion.app.ui.navigation

/**
 * Hand-rolled sealed-class navigation (Part A / Step 2).
 *
 * No navigation-compose dependency on purpose — the build stays lean and
 * the graph stays explicit. [BottomSection] is the extensible bottom nav:
 * only Projects is built in Step 2; Sounds (Step 3), Voices (Step 4),
 * Effects (Step 5) and the AI agent (Step 6) already have their slots.
 * Sounds is live since Step 3 (SFX + sticker library); Voices is live
 * since Step 4 (Gemini + offline voices); Effects is live since Step 5
 * (colour effects, background remover, flight map, emoji); only the
 * AI Agent still opens a labelled "coming in Step N" screen instead
 * of a dead end.
 */
sealed class Screen {
    object Home : Screen()
    data class Editor(val projectId: String) : Screen()
    data class Export(val projectId: String) : Screen()
    /** Standalone Sounds library (Part B / Step 3) — browse + preview. */
    object Sounds : Screen()
    /** Standalone Voices screen (Part C / Step 4) — generate + keys. */
    object Voices : Screen()
    /** Standalone Effects screen (Part D / Step 5) — browse + explain;
     *  applying an effect happens inside a project editor. */
    object Effects : Screen()
    data class ComingSoon(val section: BottomSection) : Screen()
}

enum class BottomSection(val label: String, val stepNote: String) {
    PROJECTS("Projects", "Step 2 — core editor"),
    SOUNDS("Sounds", "Step 3 — SFX + stickers"),
    VOICES("Voices", "Step 4 — Gemini + offline voices"),
    EFFECTS("Effects", "Step 5 — background remover + shaders"),
    AI_AGENT("AI Agent", "Step 6 — auto-edit agent")
}
