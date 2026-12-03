package com.typemotion.app.ui.effects

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.media.BackgroundRemover
import com.typemotion.app.media.BackgroundStore
import com.typemotion.app.model.BackgroundMode
import com.typemotion.app.model.EMOJI_ACCENTS
import com.typemotion.app.model.Project
import com.typemotion.app.model.ProjectEffect
import com.typemotion.app.model.TimelineBackground
import com.typemotion.app.model.TimelineEmoji
import com.typemotion.app.model.TimelineFlightMap
import com.typemotion.app.model.VideoEffect
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Effects screens (Part D / PLAN.md Step 5).
 *
 * The bottom-nav "Effects" tab opens [EffectsScreen] (browse + explain;
 * applying an effect happens inside a project editor). The editor's
 * "Effects" button opens [EffectsBrowserSheet] over the editor, with
 * four tabs mirroring the reference app's bottom-sheet pickers:
 * Effects (colour presets + sliders), Background (photo background
 * remover), Flight map, Emoji.
 *
 * Everything applied here is stored on the project and rendered by
 * [com.typemotion.app.export.FrameRenderer] — preview and export use
 * the same render path, so what is picked here is what the video gets.
 */

/** Standalone Effects screen — the bottom-nav tab. */
@Composable
fun EffectsScreen(
    onBackToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp)
    ) {
        TextButton(onClick = onBackToProjects) { Text("‹ Projects") }
        Text(
            text = "Effects",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Colour effects, background remover, Flight Map and emoji " +
                "accents. Open a project and tap “Effects” in the editor to " +
                "apply them to a video.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Colour effects",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            for (effect in VideoEffect.values()) {
                Column {
                    Text(
                        text = effect.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = effect.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "Background remover",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pick a photo from the gallery in the editor. On-device " +
                    "segmentation cuts the person out of the photo, and the " +
                    "background behind them becomes a solid colour or a blur. " +
                    "Works on still photos — it does not remove the background " +
                    "from video. If the phone cannot run the segmentation " +
                    "(no Play services, or the model cannot download), the " +
                    "photo is used as-is and the app says so.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Flight Map",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "An animated map overlay: a route line draws itself " +
                    "across a stylised map while a plane flies along it. " +
                    "Set the from / to places in the editor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Emoji accents",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${EMOJI_ACCENTS.size} system emoji, placeable on the " +
                    "canvas like a sticker. They are drawn with the phone's " +
                    "own emoji font — no emoji image files are bundled.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Solid-colour choices for the background replacement. */
private val BACKGROUND_COLORS = listOf(
    0xFF1E3A5F.toInt() to "Navy",
    0xFF0C0A09.toInt() to "Black",
    0xFFFFFFFF.toInt() to "White",
    0xFF7B2D26.toInt() to "Maroon",
    0xFF2D5A3D.toInt() to "Green",
    0xFF5B3A8E.toInt() to "Purple"
)

/** Editor bottom sheet: effects / background / flight map / emoji. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EffectsBrowserSheet(
    project: Project,
    playheadMs: Long,
    onProjectChange: (Project) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) } // 0 effects, 1 bg, 2 flight, 3 emoji
    var fromLabel by remember { mutableStateOf("Home") }
    var toLabel by remember { mutableStateOf("Destination") }
    var bgWorking by remember { mutableStateOf(false) }
    var bgNote by remember { mutableStateOf<String?>(null) }

    fun updateEffect(transform: (ProjectEffect) -> ProjectEffect) {
        onProjectChange(project.copy(effect = transform(project.effect)))
    }

    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        bgWorking = true
        bgNote = "Removing the background… (on-device, first use downloads the model)"
        scope.launch {
            val savedName = BackgroundStore.saveImage(
                context, uri, "Background photo"
            )
            if (savedName == null) {
                bgWorking = false
                bgNote = "Could not read that photo — try another one."
                return@launch
            }
            val bitmap = BackgroundStore.decodeSampled(context, savedName)
            var cutoutName: String? = null
            var blurredName: String? = null
            var segmented = false
            if (bitmap != null) {
                val cutout = BackgroundRemover.segment(bitmap)
                if (cutout != null) {
                    cutoutName = BackgroundStore.savePng(
                        context, cutout, "bg_cutout_${UUID.randomUUID()}.png"
                    )
                    val blurred = BackgroundStore.blurredCopy(bitmap)
                    blurredName = BackgroundStore.saveJpg(
                        context, blurred, "bg_blur_${UUID.randomUUID()}.jpg"
                    )
                    segmented = cutoutName != null
                    cutout.recycle()
                    blurred.recycle()
                }
                bitmap.recycle()
            }
            val old = project.background
            if (old != null) {
                BackgroundStore.deleteFiles(
                    context,
                    listOf(old.originalFileName, old.cutoutFileName, old.blurredFileName)
                )
            }
            val layer = TimelineBackground(
                originalFileName = savedName,
                displayName = "Background photo",
                segmented = segmented,
                cutoutFileName = cutoutName,
                blurredFileName = blurredName,
                mode = if (segmented) BackgroundMode.SOLID else BackgroundMode.ORIGINAL
            )
            onProjectChange(project.copy(background = layer))
            bgWorking = false
            bgNote = if (segmented) {
                "Background removed ✓ — pick a solid colour or blur below."
            } else {
                "Background removal is not available on this phone " +
                    "(Play services / model download), or no person was " +
                    "found in the photo — the photo is used as-is behind " +
                    "the text. Pick another photo to try again."
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Effects",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Colour effects apply to the whole video; background, " +
                    "flight map and emoji are placed on the timeline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Colour") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Background") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Flight map") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Emoji") })
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth().height(520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (tab) {
                    0 -> ColourTab(project = project, updateEffect = ::updateEffect)
                    1 -> BackgroundTab(
                        project = project,
                        working = bgWorking,
                        note = bgNote,
                        onPickPhoto = { pickPhoto.launch("image/*") },
                        onModeChange = { mode ->
                            val bg = project.background ?: return@BackgroundTab
                            onProjectChange(project.copy(background = bg.copy(mode = mode)))
                        },
                        onColorChange = { argb ->
                            val bg = project.background ?: return@BackgroundTab
                            onProjectChange(project.copy(background = bg.copy(colorArgb = argb)))
                        },
                        onRemove = {
                            val bg = project.background ?: return@BackgroundTab
                            BackgroundStore.deleteFiles(
                                context,
                                listOf(bg.originalFileName, bg.cutoutFileName, bg.blurredFileName)
                            )
                            onProjectChange(project.copy(background = null))
                            bgNote = null
                        }
                    )
                    2 -> FlightMapTab(
                        fromLabel = fromLabel,
                        toLabel = toLabel,
                        onFromChange = { fromLabel = it },
                        onToChange = { toLabel = it },
                        onAdd = {
                            val map = TimelineFlightMap(
                                fromLabel = fromLabel.ifBlank { "Home" },
                                toLabel = toLabel.ifBlank { "Destination" },
                                startMs = playheadMs
                            )
                            onProjectChange(project.copy(flightMaps = project.flightMaps + map))
                        }
                    )
                    3 -> EmojiTab(
                        playheadMs = playheadMs,
                        onAdd = { item ->
                            val emoji = TimelineEmoji(
                                emoji = item.emoji,
                                displayName = item.label,
                                startMs = playheadMs
                            )
                            onProjectChange(project.copy(emojis = project.emojis + emoji))
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ColourTab(
    project: Project,
    updateEffect: ((ProjectEffect) -> ProjectEffect) -> Unit
) {
    val effect = project.effect
    Text(
        text = "Preset",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    for (preset in VideoEffect.values()) {
        FilterChip(
            selected = effect.effectId == preset.id,
            onClick = { updateEffect { it.copy(effectId = preset.id) } },
            label = { Text("${preset.label} — ${preset.description}") }
        )
    }
    SliderRow(
        label = "Brightness: ${"%.2f".format(effect.brightness)}",
        value = effect.brightness,
        range = -0.5f..0.5f,
        onChange = { v -> updateEffect { eff -> eff.copy(brightness = v) } }
    )
    SliderRow(
        label = "Contrast: ${"%.2f".format(effect.contrast)}",
        value = effect.contrast,
        range = 0.5f..1.5f,
        onChange = { v -> updateEffect { eff -> eff.copy(contrast = v) } }
    )
    SliderRow(
        label = "Colour: ${"%.2f".format(effect.saturation)}",
        value = effect.saturation,
        range = 0f..2f,
        onChange = { v -> updateEffect { eff -> eff.copy(saturation = v) } }
    )
    SliderRow(
        label = "Vignette: ${(effect.vignette * 100).toInt()}%",
        value = effect.vignette,
        range = 0f..1f,
        onChange = { v -> updateEffect { eff -> eff.copy(vignette = v) } }
    )
    OutlinedButton(
        onClick = { updateEffect { ProjectEffect() } },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Clear effect") }
    Text(
        text = "The effect covers the whole video — text, stickers, " +
            "flight map, emoji and background — in the preview and in " +
            "the export.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun BackgroundTab(
    project: Project,
    working: Boolean,
    note: String?,
    onPickPhoto: () -> Unit,
    onModeChange: (BackgroundMode) -> Unit,
    onColorChange: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val bg = project.background
    if (bg == null) {
        Text(
            text = "Pick a photo from the gallery. The person in the photo " +
                "is cut out on this phone (ML Kit selfie segmentation) " +
                "and the background behind them is replaced. Video " +
                "background removal is not supported — this works on " +
                "still photos only.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Text(
            text = if (bg.segmented) "Background photo — person cut out ✓"
            else "Background photo — used as-is (not segmented)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
        if (bg.segmented) {
            Text(
                text = "Replace the background with:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (mode in BackgroundMode.values()) {
                    if (mode == BackgroundMode.ORIGINAL) continue
                    FilterChip(
                        selected = bg.mode == mode,
                        onClick = { onModeChange(mode) },
                        label = { Text(if (mode == BackgroundMode.SOLID) "Solid colour" else "Blur") }
                    )
                }
            }
            if (bg.mode == BackgroundMode.SOLID) {
                Text(
                    text = "Solid colour:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for ((argb, name) in BACKGROUND_COLORS) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(argb))
                                .clickable { onColorChange(argb) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (bg.colorArgb == argb) {
                                Text(text = "✓", color = Color.White)
                            }
                        }
                    }
                }
                Text(
                    text = "Tap a colour to change it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
            Text("Remove background photo")
        }
    }
    Button(
        onClick = onPickPhoto,
        enabled = !working,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (working) "Working…" else if (bg == null) "Pick a photo" else "Pick a different photo")
    }
    note?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun FlightMapTab(
    fromLabel: String,
    toLabel: String,
    onFromChange: (String) -> Unit,
    onToChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    Text(
        text = "An animated map overlay: the route draws itself and a " +
            "plane flies along it. It plays for 5 seconds from the " +
            "playhead — drag its timeline block to move it in time, " +
            "drag it on the canvas to move it.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedTextField(
        value = fromLabel,
        onValueChange = onFromChange,
        label = { Text("From") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = toLabel,
        onValueChange = onToChange,
        label = { Text("To") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
        Text("Add flight map at playhead")
    }
}

@Composable
private fun EmojiTab(
    playheadMs: Long,
    onAdd: (com.typemotion.app.model.EmojiItem) -> Unit
) {
    Text(
        text = "Tap an emoji to place it at the playhead (centre of the " +
            "canvas). Drag it on the canvas to move it, drag its " +
            "timeline block to move it in time.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        modifier = Modifier.fillMaxWidth().height(420.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(EMOJI_ACCENTS, key = { it.emoji }) { item ->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onAdd(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(text = item.emoji, style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
