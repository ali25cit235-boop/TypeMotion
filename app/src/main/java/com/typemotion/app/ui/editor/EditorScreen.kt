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
import com.typemotion.app.media.VoicePlayer
import com.typemotion.app.media.VoiceStore
import com.typemotion.app.model.DEFAULT_FONT_ID
import com.typemotion.app.model.DEFAULT_PRESET_ID
import com.typemotion.app.model.MAX_VOICE_SPEED
import com.typemotion.app.model.MIN_VOICE_SPEED
import com.typemotion.app.model.Project
import com.typemotion.app.model.TimelineEmoji
import com.typemotion.app.model.TimelineFlightMap
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.TimelineSfx
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.model.TimelineVoice
import com.typemotion.app.model.defaultDurationMs
import com.typemotion.app.model.linesFromScript
import com.typemotion.app.model.retimeLines
import com.typemotion.app.ui.effects.EffectsBrowserSheet
import com.typemotion.app.ui.fonts.FontRegistry
import com.typemotion.app.ui.sounds.SfxBrowserSheet
import com.typemotion.app.ui.sounds.StickerBrowserSheet
import com.typemotion.app.ui.voices.VoiceBrowserSheet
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
 * Step 4 adds: voices (Gemini TTS with the user's own key, or offline
 * on-device voices) generated from a script and placed at the playhead
 * like a sound clip — volume + preview speed per clip, drag its
 * timeline block to move it in time. Placed voices play during preview
 * playback and are mixed into the exported MP4 (AudioMixer).
 *
 * Step 5 adds: effects — a colour effect for the whole video
 * (preset + brightness / contrast / colour / vignette sliders), a
 * background photo layer with on-device background removal, Flight
 * Map overlays and emoji accents, all placed at the playhead from the
 * Effects sheet and rendered in preview and export by the same
 * FrameRenderer path.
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
    var selectedVoiceId by remember(project.id) { mutableStateOf<String?>(null) }
    var selectedFlightMapId by remember(project.id) { mutableStateOf<String?>(null) }
    var selectedEmojiId by remember(project.id) { mutableStateOf<String?>(null) }
    var showFontPicker by remember { mutableStateOf(false) }
    var showSfxSheet by remember { mutableStateOf(false) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showEffectsSheet by remember { mutableStateOf(false) }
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
    val selectedVoice = project.voices.firstOrNull { it.id == selectedVoiceId }
    val selectedFlightMap = project.flightMaps.firstOrNull { it.id == selectedFlightMapId }
    val selectedEmoji = project.emojis.firstOrNull { it.id == selectedEmojiId }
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

    fun updateVoice(voiceId: String, transform: (TimelineVoice) -> TimelineVoice) {
        updateProject(
            project.copy(voices = project.voices.map {
                if (it.id == voiceId) transform(it) else it
            })
        )
    }

    fun updateFlightMap(mapId: String, transform: (TimelineFlightMap) -> TimelineFlightMap) {
        updateProject(
            project.copy(flightMaps = project.flightMaps.map {
                if (it.id == mapId) transform(it) else it
            })
        )
    }

    fun updateEmoji(emojiId: String, transform: (TimelineEmoji) -> TimelineEmoji) {
        updateProject(
            project.copy(emojis = project.emojis.map {
                if (it.id == emojiId) transform(it) else it
            })
        )
    }

    // Stop any SFX/voice preview when the editor goes away.
    DisposableEffect(Unit) {
        onDispose {
            SfxPlayer.stop()
            VoicePlayer.stop()
        }
    }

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
            // Play any voice clip whose start the playhead just crossed.
            for (voice in currentProject.voices) {
                if (voice.startMs in (prev + 1)..next) {
                    val file = VoiceStore.fileForName(context, voice.fileName)
                    if (file != null) {
                        VoicePlayer.play(file, voice.volume, voice.speed)
                    }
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
            },
            selectedFlightMap = selectedFlightMap,
            onFlightMapMoved = { map, xFrac, yFrac ->
                updateFlightMap(map.id) { it.copy(xFrac = xFrac, yFrac = yFrac) }
            },
            selectedEmoji = selectedEmoji,
            onEmojiMoved = { emoji, xFrac, yFrac ->
                updateEmoji(emoji.id) { it.copy(xFrac = xFrac, yFrac = yFrac) }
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

        // 2b. Add sounds + stickers + voices at the playhead (Steps 3–4).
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
            OutlinedButton(
                onClick = { showVoiceSheet = true },
                modifier = Modifier.weight(1f)
            ) { Text("🎙  Add voice") }
        }

        // 2c. Effects (Step 5): colour effect, background remover,
        // flight map, emoji — one sheet, four tabs.
        OutlinedButton(
            onClick = { showEffectsSheet = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "🎬  Effects" +
                    (if (!project.effect.isIdentity) " — ${project.effect.effect.label}" else "") +
                    (if (project.background != null) " · background ✓" else "") +
                    (if (project.flightMaps.isNotEmpty()) " · ✈ ${project.flightMaps.size}" else "") +
                    (if (project.emojis.isNotEmpty()) " · ${project.emojis.size} emoji" else "")
            )
        }

        // 2c. Selected sound / sticker / voice controls.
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
        if (selectedVoice != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Selected voice — ${selectedVoice.displayName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${selectedVoice.voiceName} · ${selectedVoice.languageCode} · " +
                    (if (selectedVoice.source == "gemini") "Gemini" else "Offline") +
                    " · starts at ${selectedVoice.startMs / 1000.0}s, " +
                    "plays for ${selectedVoice.durationMs / 1000.0}s " +
                    "(drag its timeline block to move it)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Volume: ${(selectedVoice.volume * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedVoice.volume,
                onValueChange = { value ->
                    updateVoice(selectedVoice.id) { it.copy(volume = value) }
                },
                valueRange = 0f..1f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Preview speed: ${"%.1f".format(selectedVoice.speed)}x " +
                    "(preview only — the export always mixes at 1.0x)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedVoice.speed,
                onValueChange = { value ->
                    updateVoice(selectedVoice.id) { it.copy(speed = value) }
                },
                valueRange = MIN_VOICE_SPEED..MAX_VOICE_SPEED,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val file = VoiceStore.fileForName(context, selectedVoice.fileName)
                        if (file != null) {
                            VoicePlayer.play(file, selectedVoice.volume, selectedVoice.speed)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("▶  Play voice") }
                OutlinedButton(
                    onClick = {
                        updateProject(
                            project.copy(voices = project.voices.filter { it.id != selectedVoice.id })
                        )
                        selectedVoiceId = null
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Remove voice") }
            }
        }

        if (selectedFlightMap != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Selected flight map — ${selectedFlightMap.fromLabel} → ${selectedFlightMap.toLabel}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Starts at ${selectedFlightMap.startMs / 1000.0}s · " +
                    "drag it on the canvas to move it, drag its timeline " +
                    "block to move it in time",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Size: ${(selectedFlightMap.sizeFrac * 100).toInt()}% of canvas width",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedFlightMap.sizeFrac,
                onValueChange = { value ->
                    updateFlightMap(selectedFlightMap.id) { it.copy(sizeFrac = value) }
                },
                valueRange = 0.3f..0.95f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "On screen for: ${selectedFlightMap.durationMs / 1000.0}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedFlightMap.durationMs.toFloat(),
                onValueChange = { value ->
                    updateFlightMap(selectedFlightMap.id) {
                        it.copy(durationMs = value.toLong().coerceIn(1000L, 10_000L))
                    }
                },
                valueRange = 1000f..10_000f,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    updateProject(
                        project.copy(flightMaps = project.flightMaps.filter { it.id != selectedFlightMap.id })
                    )
                    selectedFlightMapId = null
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Remove flight map") }
        }
        if (selectedEmoji != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Selected emoji — ${selectedEmoji.emoji} ${selectedEmoji.displayName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Starts at ${selectedEmoji.startMs / 1000.0}s · " +
                    "drag it on the canvas to move it, drag its timeline " +
                    "block to move it in time",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Size: ${(selectedEmoji.sizeFrac * 100).toInt()}% of canvas width",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedEmoji.sizeFrac,
                onValueChange = { value ->
                    updateEmoji(selectedEmoji.id) { it.copy(sizeFrac = value) }
                },
                valueRange = 0.1f..0.9f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "On screen for: ${selectedEmoji.durationMs / 1000.0}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = selectedEmoji.durationMs.toFloat(),
                onValueChange = { value ->
                    updateEmoji(selectedEmoji.id) {
                        it.copy(durationMs = value.toLong().coerceIn(1000L, 10_000L))
                    }
                },
                valueRange = 1000f..10_000f,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    updateProject(
                        project.copy(emojis = project.emojis.filter { it.id != selectedEmoji.id })
                    )
                    selectedEmojiId = null
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Remove emoji") }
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
            },
            voices = project.voices,
            selectedVoiceId = selectedVoice?.id,
            onVoiceSelected = { voice ->
                selectedVoiceId = voice.id
                timeMs = voice.startMs
                isPlaying = false
            },
            onVoiceStartChanged = { voice, newStartMs ->
                updateVoice(voice.id) { it.copy(startMs = newStartMs) }
            },
            flightMaps = project.flightMaps,
            selectedFlightMapId = selectedFlightMap?.id,
            onFlightMapSelected = { map ->
                selectedFlightMapId = map.id
                timeMs = map.startMs
                isPlaying = false
            },
            onFlightMapStartChanged = { map, newStartMs ->
                updateFlightMap(map.id) { it.copy(startMs = newStartMs) }
            },
            emojis = project.emojis,
            selectedEmojiId = selectedEmoji?.id,
            onEmojiSelected = { emoji ->
                selectedEmojiId = emoji.id
                timeMs = emoji.startMs
                isPlaying = false
            },
            onEmojiStartChanged = { emoji, newStartMs ->
                updateEmoji(emoji.id) { it.copy(startMs = newStartMs) }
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
                "Sounds and voices play in the preview and are mixed into " +
                "the exported video. Colour effects, the background photo, " +
                "flight maps and emoji are baked into the exported video " +
                "exactly as the preview shows them.",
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
    if (showEffectsSheet) {
        EffectsBrowserSheet(
            project = project,
            playheadMs = timeMs,
            onProjectChange = { updated ->
                updateProject(updated)
                // Select anything just added so its controls appear.
                val newMap = updated.flightMaps.firstOrNull {
                    it.id !in project.flightMaps.map { old -> old.id }
                }
                if (newMap != null) selectedFlightMapId = newMap.id
                val newEmoji = updated.emojis.firstOrNull {
                    it.id !in project.emojis.map { old -> old.id }
                }
                if (newEmoji != null) selectedEmojiId = newEmoji.id
            },
            onDismiss = { showEffectsSheet = false }
        )
    }
    if (showVoiceSheet) {
        VoiceBrowserSheet(
            initialScript = scriptText,
            playheadMs = timeMs,
            onAddVoice = { saved, atMs, volume ->
                val voice = TimelineVoice(
                    fileName = saved.fileName,
                    displayName = saved.displayName,
                    voiceName = saved.voiceName,
                    languageCode = saved.languageCode,
                    source = saved.source.name.lowercase(),
                    startMs = atMs,
                    durationMs = saved.durationMs,
                    volume = volume
                )
                updateProject(project.copy(voices = project.voices + voice))
                selectedVoiceId = voice.id
            },
            onDismiss = { showVoiceSheet = false }
        )
    }
}
