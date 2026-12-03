package com.typemotion.app.ui.voices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.typemotion.app.media.SavedVoice
import com.typemotion.app.media.VoicePlayer
import com.typemotion.app.media.VoiceStore
import com.typemotion.app.voices.ApiKeysStore

/**
 * Standalone Voices screen (Part C / PLAN.md Step 4) — the bottom-nav
 * "Voices" tab.
 *
 * Three parts, mirroring the reference app's Script-to-Voice flow:
 *  1. Settings — the user's own Google AI Studio (Gemini) key, stored
 *     on-device only, plus the optional Groq key (transcription is a
 *     follow-up, not built yet — see the note in that section).
 *  2. Generate — script → Gemini or offline voice (shared
 *     [VoiceGeneratorContent] with the editor sheet).
 *  3. My voices — every generated clip, with play + delete. Adding a
 *     clip to a video happens inside a project editor.
 */
@Composable
fun VoicesScreen(
    onBackToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var savedVoices by remember { mutableStateOf(VoiceStore.list(context)) }
    var showKeys by remember { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { VoicePlayer.stop() } }

    fun refreshVoices() {
        savedVoices = VoiceStore.list(context)
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp)
    ) {
        TextButton(onClick = onBackToProjects) { Text("‹ Projects") }
        Text(
            text = "Voices",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Turn a script into a voice — Gemini AI voices or the " +
                "phone's own offline voices. Generate here, then add the " +
                "clip to a video from the editor.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Settings (keys) — collapsible, since most days it stays set.
            OutlinedButton(
                onClick = { showKeys = !showKeys },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (showKeys) "Settings — hide" else "Settings — API keys " +
                        if (ApiKeysStore.geminiKey(context) != null) "(Gemini key saved ✓)"
                        else "(no Gemini key)"
                )
            }
            if (showKeys) {
                ApiKeysSection()
            }
            VoiceGeneratorContent(
                initialScript = "",
                onVoiceSaved = { refreshVoices() }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "My voices (${savedVoices.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (savedVoices.isEmpty()) {
                Text(
                    text = "No voices yet — generate one above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(savedVoices, key = { it.id }) { voice ->
                        SavedVoiceRow(
                            voice = voice,
                            onDelete = {
                                VoiceStore.delete(context, voice)
                                refreshVoices()
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** One saved voice row: name, voice, duration, play + delete. */
@Composable
fun SavedVoiceRow(
    voice: SavedVoice,
    onDelete: () -> Unit,
    onAddAtPlayhead: ((SavedVoice, Long, Float) -> Unit)? = null,
    playheadMs: Long = 0L,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = voice.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${voice.voiceName} · ${voice.languageCode} · " +
                    (if (voice.source.name == "GEMINI") "Gemini" else "Offline") +
                    " · ${voice.durationMs / 1000.0}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val file = VoiceStore.fileFor(context, voice)
        OutlinedButton(
            onClick = {
                if (file == null) return@OutlinedButton
                if (playing) {
                    VoicePlayer.stop()
                    playing = false
                } else {
                    VoicePlayer.play(file)
                    playing = true
                }
            },
            enabled = file != null
        ) { Text(if (playing) "■" else "▶") }
        if (onAddAtPlayhead != null) {
            Button(onClick = { onAddAtPlayhead(voice, playheadMs, 1f) }) {
                Text("Add")
            }
        } else {
            TextButton(onClick = onDelete) { Text("Delete") }
        }
    }
}

/**
 * API-key settings.
 *
 * Gemini key: the user's own Google AI Studio key — paste it here, it
 * stays on this phone only (never in code, never in the repo, never
 * logged). Get one free at aistudio.google.com/apikey.
 *
 * Groq key: optional, off by default. Transcription (sending audio to
 * Groq) is NOT built in this part — the key field + this disclosure are
 * here so the follow-up can land without another settings change.
 */
@Composable
fun ApiKeysSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var geminiField by remember {
        mutableStateOf(ApiKeysStore.geminiKey(context) ?: "")
    }
    var groqField by remember {
        mutableStateOf(ApiKeysStore.groqKey(context) ?: "")
    }
    var showGemini by remember { mutableStateOf(false) }
    var showGroq by remember { mutableStateOf(false) }
    var savedNote by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Gemini API key",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Your own free Google AI Studio key. It stays on this phone " +
                "only — it is never uploaded anywhere except to Google when " +
                "you generate a voice. Get one at aistudio.google.com/apikey.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = geminiField,
            onValueChange = { geminiField = it },
            label = { Text("Gemini API key") },
            singleLine = true,
            visualTransformation = if (showGemini) VisualTransformation.None
            else PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { showGemini = !showGemini }) {
                Text(if (showGemini) "Hide" else "Show")
            }
            Button(
                onClick = {
                    ApiKeysStore.setGeminiKey(context, geminiField)
                    savedNote = "Gemini key saved on this device."
                },
                modifier = Modifier.weight(1f)
            ) { Text("Save Gemini key") }
            OutlinedButton(onClick = {
                ApiKeysStore.clearGeminiKey(context)
                geminiField = ""
                savedNote = "Gemini key removed."
            }) { Text("Clear") }
        }
        Text(
            text = "Groq API key (optional — transcription)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Transcription is not built yet (follow-up). When it lands, " +
                "adding a Groq key here will enable it — and your audio " +
                "would be sent to Groq's servers (api.groq.com) for " +
                "transcription. It stays off until you add a key AND run it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = groqField,
            onValueChange = { groqField = it },
            label = { Text("Groq API key (optional)") },
            singleLine = true,
            visualTransformation = if (showGroq) VisualTransformation.None
            else PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { showGroq = !showGroq }) {
                Text(if (showGroq) "Hide" else "Show")
            }
            Button(
                onClick = {
                    ApiKeysStore.setGroqKey(context, groqField)
                    savedNote = "Groq key saved on this device."
                },
                modifier = Modifier.weight(1f)
            ) { Text("Save Groq key") }
            OutlinedButton(onClick = {
                ApiKeysStore.clearGroqKey(context)
                groqField = ""
                savedNote = "Groq key removed."
            }) { Text("Clear") }
        }
        savedNote?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
