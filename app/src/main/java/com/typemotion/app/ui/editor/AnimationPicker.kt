package com.typemotion.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.ui.text.TextEntrance
import com.typemotion.app.ui.text.TextStylePreset
import com.typemotion.app.ui.text.TextStylePresets

/**
 * Text animation picker (Part A / Step 2).
 *
 * The five starter entrances from the spec — pop, bounce, slide, fade,
 * typewriter — taken from [TextStylePresets] (the same data the renderer
 * reads). Tapping one applies it to the selected line and replays the
 * preview from that line's start, so the user sees the entrance at once.
 * "Apply to all lines" mirrors the reference app's font behaviour
 * ("tap a font to put every word in it at once").
 */
val STARTER_ENTRANCES = listOf(
    TextEntrance.POP,
    TextEntrance.BOUNCE,
    TextEntrance.SLIDE,
    TextEntrance.FADE,
    TextEntrance.TYPEWRITER
)

val starterPresets: List<TextStylePreset>
    get() = STARTER_ENTRANCES.mapNotNull { entrance ->
        TextStylePresets.presetsByEntrance(entrance).firstOrNull()
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimationPicker(
    selectedPresetId: String,
    onPresetSelected: (TextStylePreset) -> Unit,
    onApplyToAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Text animation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            TextButton(onClick = onApplyToAll) {
                Text(text = "Apply to all lines")
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(starterPresets, key = { it.id }) { preset ->
                FilterChip(
                    selected = preset.id == selectedPresetId,
                    onClick = { onPresetSelected(preset) },
                    label = { Text(preset.displayName) }
                )
            }
        }
        val selected = TextStylePresets.presetById(selectedPresetId)
        if (selected != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = selected.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
