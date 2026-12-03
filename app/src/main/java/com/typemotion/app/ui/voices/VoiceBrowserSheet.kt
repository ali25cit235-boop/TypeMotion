package com.typemotion.app.ui.voices

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.media.SavedVoice
import com.typemotion.app.media.VoicePlayer
import com.typemotion.app.media.VoiceStore

/**
 * Voice browser bottom sheet (Part C / PLAN.md Step 4) — opens over
 * the editor, like the SFX/sticker sheets.
 *
 * Two tabs:
 *  - Generate: script → Gemini / offline voice, then "Add at playhead".
 *  - My voices: previously generated clips, tap Add to place one.
 *
 * Placing a clip creates a [com.typemotion.app.model.TimelineVoice]
 * at [playheadMs] with the chosen volume, so it plays in the preview
 * and is mixed into the export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceBrowserSheet(
    initialScript: String,
    playheadMs: Long,
    onAddVoice: (SavedVoice, Long, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) } // 0 = Generate, 1 = My voices
    var savedVoices by remember { mutableStateOf(VoiceStore.list(context)) }

    DisposableEffect(Unit) { onDispose { VoicePlayer.stop() } }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Add voice",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Generate a voice from a script, or place one you already made.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            TabRow(selectedTabIndex = tab) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("Generate") }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("My voices (${savedVoices.size})") }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (tab == 0) {
                VoiceGeneratorContent(
                    initialScript = initialScript,
                    playheadMs = playheadMs,
                    onVoiceSaved = { savedVoices = VoiceStore.list(context) },
                    onAddAtPlayhead = { saved, atMs, volume ->
                        onAddVoice(saved, atMs, volume)
                    },
                    // The generator is taller than the sheet — scroll it.
                    modifier = Modifier.height(520.dp)
                        .verticalScroll(rememberScrollState())
                )
            } else {
                if (savedVoices.isEmpty()) {
                    Text(
                        text = "No voices yet — generate one on the Generate tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(520.dp)) {
                        items(savedVoices, key = { it.id }) { voice ->
                            SavedVoiceRow(
                                voice = voice,
                                onDelete = {
                                    VoiceStore.delete(context, voice)
                                    savedVoices = VoiceStore.list(context)
                                },
                                onAddAtPlayhead = { saved, atMs, _ ->
                                    onAddVoice(saved, atMs, 1f)
                                },
                                playheadMs = playheadMs
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
