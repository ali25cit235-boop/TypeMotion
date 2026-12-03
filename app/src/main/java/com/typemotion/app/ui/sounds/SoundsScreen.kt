package com.typemotion.app.ui.sounds

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.model.SfxLibrary
import com.typemotion.app.model.StickerLibrary

/**
 * Standalone Sounds library (Part B / PLAN.md Step 3) — the bottom-nav
 * "Sounds" tab.
 *
 * Browse + preview the whole library: 99 meme sounds + 37 CC0 sounds,
 * and 114 stickers. Preview-only here: adding sounds/stickers to a
 * video happens inside a project editor, where the same browsers open
 * as bottom sheets with an "Add at playhead" action.
 * Voices (Step 4), Effects (Step 5) and the AI Agent (Step 6) keep their
 * own bottom-nav slots.
 */
@Composable
fun SoundsScreen(
    onBackToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableStateOf(0) } // 0 = sounds, 1 = stickers
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp)
    ) {
        TextButton(onClick = onBackToProjects) { Text("‹ Projects") }
        Text(
            text = "Sounds",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "The full sound + sticker library. Tap to preview — " +
                "open a project to add them to a video.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text("Sounds (${SfxLibrary.memeSounds.size + SfxLibrary.safeSounds.size})") }
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text("Stickers (${StickerLibrary.stickers.size})") }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (tab == 0) {
            SfxBrowserContent(playheadMs = 0L, onAddSfx = null, modifier = Modifier.weight(1f))
        } else {
            StickerBrowserContent(playheadMs = 0L, onAddSticker = null, modifier = Modifier.weight(1f))
        }
    }
}
