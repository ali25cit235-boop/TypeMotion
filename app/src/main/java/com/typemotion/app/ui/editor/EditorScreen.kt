package com.typemotion.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.media.SfxPlayer
import com.typemotion.app.model.DEFAULT_FONT_ID
import com.typemotion.app.model.DEFAULT_PRESET_ID
import com.typemotion.app.model.Project
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.TimelineSfx
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.model.defaultDurationMs
import com.typemotion.app.model.linesFromScript
import com.typemotion.app.model.retimeLines
import com.typemotion.app.ui.fonts.FontRegistry
import com.typemotion.app.ui.sounds.SfxBrowserSheet
import com.typemotion.app.ui.sounds.StickerBrowserSheet
import kotlinx.coroutines.delay

/**
 * Editor screen (Part A / Step 2) — the reference app's
 * "Create Kinetic Video" flow:
 *
 * 1. Type a script ("Type your script" — the reference app's own hint).
 * 2. Each line becomes a typography block on the 9:16 canvas.
 * 3. Pick a font (100 bundled, live preview) and an entrance animation
 *    (5 starters) per line; the preview replays the entrance at once.
 * 4. Time each line on the timeline (drag to move, slider for duration).
 * 5. Play / scrub the preview, then Export to MP4 1080×1920 @ 30 fps.
 *
 * Step 3 adds: sounds (Meme/Safe SFX browser) and stickers (7
 * categories) placed at the playhead; per-sticker entry animation +
 * duration, drag the sticker on the canvas to move it, drag its
 * timeline block to move it in time. Placed SFX play during preview
 * playback. The watermark toggle (default on) sits above Export.
 *
 * The project is saved on every edit, so leaving the editor (or the
 * app being killed) never loses work.
 */
@Composable
fun EditorScreen(
    project: Project,
    onProjectChange: (Project) -> Unit,
    onBack: () -> Unit,
    onExport: (Project) -> Unit,
    modifier: Modifier = Modifier
) {
    var scriptText by remember(project.id) {
        mutableStateOf(project.lines.joinToString("\n") { it.text })
    }
    var selectedLineId by remember(project.id) { mutableStateOf<String?>(null) }
    var selectedSfxId by remember(project.id) { mutableStateOf<String?>(null) }
    var selectedStickerId by remember(project.id) { mutableStateOf<String?>(null) }
    var showFontPicker by remember { mutableStateOf(false) }
    var showSfxSheet by remember { mutableStateOf(false) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var timeMs by remember(project.id) { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }

    val context = LocalContext.current
    // Fresh project inside the playback loop (the effect does not restart
    // on every edit, so it must not read a stale snapshot for SFX).
    val currentProject by rememberUpdatedState(project)

    val totalMs = project.totalDurationMs
    val selectedLine = project.lines.firstOrNull { it.id == selectedLineId }
        ?: project.lines.firstOrNull()
    val selectedSfx = project.sfx.firstOrNull { it.id == selectedSfxId }
    val selectedSticker = project.stickers.firstOrNull { it.id == selectedStickerId }
    val selectedFont = FontRegistry.fontById(selectedLine?.fontId ?: DEFAULT_FONT_ID)

    fun updateProject(newProject: Project) {
        onProjectChange(newProject)
    }

    fun updateLine(lineId: String, transform: (TimelineLine) -> TimelineLine) {
        updateProject(
            project.copy(lines = project.lines.map {
                if (it.id == lineId) transform(it) else it
            })
        )
    }

    fun updateSfx(clipId: String, transform: (TimelineSfx) -> TimelineSfx) {
        updateProject(
            project.copy(sfx = project.sfx.map {
                if (it.id == clipId) transform(it) else it
            })
        )
    }

    fun updateSticker(stickerId: String, transform: (TimelineSticker) -> TimelineSticker) {
        updateProject(
            project.copy(stickers = project.stickers.map {
                if (it.id == stickerId) transform(it) else it
            })
        )
    }

    // Stop any SFX preview when the editor goes away.
    DisposableEffect(Unit) { onDispose { SfxPlayer.stop() } }

    // Preview playback loop.
    LaunchedEffect(isPlaying, project.id) {
        while (isPlaying) {
            delay(33)
            val prev = timeMs
            val next = timeMs + 33
            // Play any SFX whose start the playhead just crossed.
            for (clip in currentProject.sfx) {
                if (clip.startMs in (prev + 1)..next) {
                    SfxPlayer.play(context, clip.assetPath, clip.volume)
                }
            }
            if (next >= totalMs && totalMs > 0) {
                timeMs = totalMs
                isPlaying = false
            } else {
                timeMs = next
            }
        }
    }
    // Stop at the end when the timeline shrinks under the playhead.
    LaunchedEffect(totalMs) {
        if (timeMs > totalMs) {
            timeMs = totalMs
            isPlaying = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top bar.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ Projects") }
            Text(
                text = project.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            Button(
                onClick = { onExport(project) },
                enabled = project.lines.isNotEmpty()
            ) { Text("Export") }
        }
        Text(
            text = "Create Kinetic Video",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = project.title,
            onValueChange = { updateProject(project.copy(title = it)) },
            label = { Text("Project title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // 1. Script input.
        OutlinedTextField(
            value = scriptText,
            onValueChange = { scriptText = it },
            label = { Text("Type your script") },
            placeholder = { Text("Type your script — one line per scene…") },
            modifier = Modifier.fillMaxWidth().height(140.dp),
            maxLines = 6
        )
        OutlinedButton(
            onClick = {
                val fresh = linesFromScript(scriptText)
                // Keep the first line's font/animation for the new lines.
                val fontId = project.lines.firstOrNull()?.fontId ?: DEFAULT_FONT_ID
                val presetId = project.lines.firstOrNull()?.presetId ?: DEFAULT_PRESET_ID
                val styled = fresh.map { it.copy(fontId = fontId, presetId = presetId) }
                updateProject(project.copy(lines = styled))
                selectedLineId = styled.firstOrNull()?.id
                timeMs = 0L
                isPlaying = false
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Apply script to timeline") }

        // 2. Preview player.
        PreviewCanvas(
            project = project,
            timeMs = timeMs,
            drawWatermark = project.watermarkEnabled,
            selectedSticker = selectedSticker,
            onStickerMoved = { sticker, xFrac, yFrac ->
                updateSticker(sticker.id) { it.copy(xFrac = xFrac, yFrac = yFrac) }
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = {
                if (isPlaying) {
                    isPlaying = false
                } else {
                    if (timeMs >= totalMs) timeMs = 0L
                    isPlaying = true
                }
            }) {
                Text(if (isPlaying) "❚❚  Pause" else "▶  Play")
            }
            Text(
                text = "${timeMs / 1000}.${(timeMs % 1000) / 100}s / ${totalMs / 1000}.${(totalMs % 1000) / 100}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { timeMs = 0L; isPlaying = false }) {
                Text("Restart")
            }
        }
        Slider(
            value = timeMs.toFloat(),
            onValueChange = { timeMs = it.toLong(); isPlaying = false },
            valueRange = 0f..totalMs.toFloat().coerceAtLeast(1f),
            modifier = Modifier.fillMaxWidth()
        )

        // 2b. Add sounds + stickers at the playhead (Step 3).
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showSfxSheet = true },
                modifier = Modifier.weight(1f)
            ) { Text("♪  Add sound") }
            OutlinedButton(
                onClick = { showStickerSheet = true },
                modifier = Modifier.weight(1f)
            ) { Text("✦  Add sticker") }
        }

        // 2c. Selected sound / sticker controls.
        if (selectedSfx != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Selected sound — ${selectedSfx.displayName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Starts at ${selectedSfx.startMs / 1000.0}s · " +
                    "plays for ${selectedSfx.durationMs / 1000.0}s " +
                    "(drag its timeline block to move it)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Volume: ${(selectedSfx.volume * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedSfx.volume,
                onValueChange = { value ->
                    updateSfx(selectedSfx.id) { it.copy(volume = value) }
                },
                valueRange = 0f..1f,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    updateProject(project.copy(sfx = project.sfx.filter { it.id != selectedSfx.id }))
                    selectedSfxId = null
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Remove sound") }
        }
        if (selectedSticker != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Selected sticker — ${selectedSticker.displayName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Starts at ${selectedSticker.startMs / 1000.0}s · " +
                    "drag it on the canvas to move it, drag its timeline " +
                    "block to move it in time",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            StickerAnimationPicker(
                sticker = selectedSticker,
                onStickerChange = { updated ->
                    val entranceChanged = updated.entrance != selectedSticker.entrance
                    updateSticker(selectedSticker.id) { updated }
                    if (entranceChanged) {
                        // Replay the entrance at once.
                        timeMs = selectedSticker.startMs
                        isPlaying = true
                    }
                }
            )
            Text(
                text = "Size: ${(selectedSticker.sizeFrac * 100).toInt()}% of canvas width",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedSticker.sizeFrac,
                onValueChange = { value ->
                    updateSticker(selectedSticker.id) { it.copy(sizeFrac = value) }
                },
                valueRange = 0.1f..0.9f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "On screen for: ${selectedSticker.durationMs / 1000.0}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedSticker.durationMs.toFloat(),
                onValueChange = { value ->
                    updateSticker(selectedSticker.id) {
                        it.copy(durationMs = value.toLong().coerceIn(1000L, 10_000L))
                    }
                },
                valueRange = 1000f..10_000f,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    updateProject(
                        project.copy(stickers = project.stickers.filter { it.id != selectedSticker.id })
                    )
                    selectedStickerId = null
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Remove sticker") }
        }

        // 3. Per-line list (tap to select).
        if (project.lines.isNotEmpty()) {
            Text(
                text = "Lines — tap one to edit it",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                project.lines.forEach { line ->
                    val fontName = FontRegistry.fontById(line.fontId)?.displayName ?: line.fontId
                    TextButton(
                        onClick = {
                            selectedLineId = line.id
                            timeMs = line.startMs
                            isPlaying = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = (if (line.id == selectedLine?.id) "● " else "○ ") +
                                line.text +
                                "  —  $fontName · ${(line.durationMs / 1000.0)}s",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 4. Selected-line controls: font + animation + timing.
        if (selectedLine != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Selected line",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showFontPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Font: ${selectedFont?.displayName ?: "Default"}")
                }
                OutlinedButton(
                    onClick = {
                        val fontId = selectedLine.fontId
                        updateProject(
                            project.copy(lines = project.lines.map {
                                it.copy(fontId = fontId)
                            })
                        )
                    }
                ) { Text("Font → all") }
            }
            AnimationPicker(
                selectedPresetId = selectedLine.presetId,
                onPresetSelected = { preset ->
                    updateLine(selectedLine.id) { it.copy(presetId = preset.id) }
                    timeMs = selectedLine.startMs
                    isPlaying = true
                },
                onApplyToAll = {
                    updateProject(
                        project.copy(lines = project.lines.map {
                            it.copy(presetId = selectedLine.presetId)
                        })
                    )
                }
            )
            Text(
                text = "Start: ${selectedLine.startMs / 1000.0}s (drag the timeline block to move it)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Duration: ${selectedLine.durationMs / 1000.0}s — about 3.7 words/second",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedLine.durationMs.toFloat(),
                onValueChange = { value ->
                    updateLine(selectedLine.id) {
                        it.copy(durationMs = value.toLong().coerceIn(500L, 10_000L))
                    }
                },
                valueRange = 500f..10_000f,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        updateLine(selectedLine.id) {
                            it.copy(durationMs = defaultDurationMs(it.text))
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Auto duration") }
                OutlinedButton(
                    onClick = {
                        updateProject(
                            project.copy(lines = retimeLines(project.lines))
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Re-time all") }
            }
        }

        // 5. Timeline.
        TimelineView(
            lines = project.lines,
            totalDurationMs = totalMs,
            selectedLineId = selectedLine?.id,
            playheadMs = timeMs,
            onLineSelected = { line ->
                selectedLineId = line.id
                timeMs = line.startMs
                isPlaying = false
            },
            onLineStartChanged = { line, newStartMs ->
                updateLine(line.id) { it.copy(startMs = newStartMs) }
            }
        )
        MediaTimelineRows(
            sfx = project.sfx,
            stickers = project.stickers,
            totalDurationMs = totalMs,
            selectedSfxId = selectedSfx?.id,
            selectedStickerId = selectedSticker?.id,
            onSfxSelected = { clip ->
                selectedSfxId = clip.id
                timeMs = clip.startMs
                isPlaying = false
            },
            onSfxStartChanged = { clip, newStartMs ->
                updateSfx(clip.id) { it.copy(startMs = newStartMs) }
            },
            onStickerSelected = { sticker ->
                selectedStickerId = sticker.id
                timeMs = sticker.startMs
                isPlaying = false
            },
            onStickerStartChanged = { sticker, newStartMs ->
                updateSticker(sticker.id) { it.copy(startMs = newStartMs) }
            }
        )

        // 6. Watermark toggle (Step 3 — default on, it is our brand).
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TypeMotion watermark",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Small corner watermark on the exported video.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = project.watermarkEnabled,
                onCheckedChange = { enabled ->
                    updateProject(project.copy(watermarkEnabled = enabled))
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Export: MP4 1080×1920 @ 30 fps, saved to your gallery. " +
                "Sounds play in the preview; voices arrive in Step 4.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showFontPicker && selectedLine != null) {
        FontPickerSheet(
            typedText = selectedLine.text,
            selectedFontId = selectedLine.fontId,
            onFontSelected = { font ->
                updateLine(selectedLine.id) { it.copy(fontId = font.id) }
            },
            onDismiss = { showFontPicker = false }
        )
    }
    if (showSfxSheet) {
        SfxBrowserSheet(
            playheadMs = timeMs,
            onAddSfx = { item, atMs, volume ->
                val clip = TimelineSfx(
                    assetPath = item.assetPath,
                    displayName = item.displayName,
                    startMs = atMs,
                    durationMs = item.durationMs,
                    volume = volume
                )
                updateProject(project.copy(sfx = project.sfx + clip))
                selectedSfxId = clip.id
            },
            onDismiss = { showSfxSheet = false }
        )
    }
    if (showStickerSheet) {
        StickerBrowserSheet(
            playheadMs = timeMs,
            onAddSticker = { item, atMs ->
                val sticker = TimelineSticker(
                    assetPath = item.assetPath,
                    displayName = item.displayName,
                    startMs = atMs
                )
                updateProject(project.copy(stickers = project.stickers + sticker))
                selectedStickerId = sticker.id
            },
            onDismiss = { showStickerSheet = false }
        )
    }
}
