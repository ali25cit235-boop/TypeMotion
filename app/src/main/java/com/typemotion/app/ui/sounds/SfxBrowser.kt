package com.typemotion.app.ui.sounds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.media.SfxPlayer
import com.typemotion.app.model.SfxBeat
import com.typemotion.app.model.SfxItem
import com.typemotion.app.model.SfxLibrary
import com.typemotion.app.model.SfxSource

/**
 * SFX browser (Part B / PLAN.md Step 3).
 *
 * Two tabs — "Meme" (MyInstants 99, copyright warning shown in-app) and
 * "Safe" (CC0 37, public domain). Tap a row to preview it (MediaPlayer);
 * tapping again stops it. The 12 UNCERTAIN meme sounds carry a
 * "verify before posting" flag. SFX #38 (Hub Intro Sound) is excluded
 * by rule and never appears here — it is not in [SfxLibrary] at all.
 *
 * When [onAddSfx] is given (editor bottom sheet), the footer bar adds
 * the selected sound to the timeline at [playheadMs] with the chosen
 * volume. When it is null (standalone Sounds tab), the browser is
 * preview-only and a hint explains to open a project to add sounds.
 */
@Composable
fun SfxBrowserContent(
    playheadMs: Long,
    onAddSfx: ((SfxItem, Long, Float) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(SfxSource.MEME) }
    var selected by remember { mutableStateOf<SfxItem?>(null) }
    var volume by remember { mutableStateOf(1f) }
    var playingId by remember { mutableStateOf<String?>(null) }

    // Stop any preview when the browser goes away.
    DisposableEffect(Unit) { onDispose { SfxPlayer.stop() } }

    val list = if (tab == SfxSource.MEME) SfxLibrary.memeSounds else SfxLibrary.safeSounds

    Column(modifier = modifier.fillMaxWidth()) {
        TabRow(selectedTabIndex = if (tab == SfxSource.MEME) 0 else 1) {
            Tab(
                selected = tab == SfxSource.MEME,
                onClick = { tab = SfxSource.MEME },
                text = { Text("Meme (${SfxLibrary.memeSounds.size})") }
            )
            Tab(
                selected = tab == SfxSource.SAFE,
                onClick = { tab = SfxSource.SAFE },
                text = { Text("Safe (${SfxLibrary.safeSounds.size})") }
            )
        }
        if (tab == SfxSource.MEME) {
            Text(
                text = "⚠ " + SfxLibrary.MEME_COPYRIGHT_WARNING,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            Text(
                text = "CC0 public domain — free for commercial use, no attribution needed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(list, key = { it.id }) { item ->
                val isPlaying = playingId == item.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = item
                            if (isPlaying) {
                                SfxPlayer.stop()
                                playingId = null
                            } else {
                                SfxPlayer.play(context, item.assetPath, volume)
                                playingId = item.id
                            }
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPlaying) "■" else "▶",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.displayName +
                                if (item.id == selected?.id) "  •  selected" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (item.id == selected?.id)
                                FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = "${item.durationMs / 1000.0}s · ${item.category} · " +
                                if (item.beat == SfxBeat.FUNNY) "FUNNY" else "SERIOUS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.uncertain) {
                            Text(
                                text = "⚠ Verify before posting — content not fully confirmed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        // Footer: volume + add-at-playhead (editor only).
        val sel = selected
        if (sel != null && onAddSfx != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Volume: ${(volume * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = volume,
                onValueChange = { volume = it },
                valueRange = 0f..1f,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onAddSfx(sel, playheadMs, volume) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add \"${sel.displayName}\" at ${playheadMs / 1000.0}s")
            }
        } else if (onAddSfx == null) {
            Text(
                text = "Tap a sound to preview it. Open a project to add sounds to a video.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

/** Editor bottom sheet wrapping [SfxBrowserContent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SfxBrowserSheet(
    playheadMs: Long,
    onAddSfx: (SfxItem, Long, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Add sound",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap to preview, then add it at the playhead.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            SfxBrowserContent(
                playheadMs = playheadMs,
                onAddSfx = onAddSfx,
                modifier = Modifier.height(520.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
