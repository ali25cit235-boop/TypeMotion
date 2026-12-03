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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.model.DEFAULT_FONT_ID
import com.typemotion.app.model.DEFAULT_PRESET_ID
import com.typemotion.app.model.Project
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.defaultDurationMs
import com.typemotion.app.model.linesFromScript
import com.typemotion.app.model.retimeLines
import com.typemotion.app.ui.fonts.FontRegistry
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
    var showFontPicker by remember { mutableStateOf(false) }
    var timeMs by remember(project.id) { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }

    val totalMs = project.totalDurationMs
    val selectedLine = project.lines.firstOrNull { it.id == selectedLineId }
        ?: project.lines.firstOrNull()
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

    // Preview playback loop.
    LaunchedEffect(isPlaying, project.id) {
        while (isPlaying) {
            delay(33)
            val next = timeMs + 33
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
        PreviewCanvas(project = project, timeMs = timeMs)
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

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Export: MP4 1080×1920 @ 30 fps, saved to your gallery. " +
                "Sounds, stickers and voices arrive in Steps 3–4.",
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
}
