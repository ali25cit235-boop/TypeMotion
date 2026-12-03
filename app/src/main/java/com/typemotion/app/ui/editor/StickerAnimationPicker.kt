package com.typemotion.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.ui.text.STICKER_ANIMATION_DURATION_MAX_SECONDS
import com.typemotion.app.ui.text.STICKER_ANIMATION_DURATION_MIN_SECONDS
import com.typemotion.app.ui.text.StickerEntrance

/**
 * Sticker entry-animation picker (Part B / PLAN.md Step 3).
 *
 * One animation per sticker, chosen in the editor — the 9 options from
 * the spec, plus the duration/speed slider (0.2–1.5 s, default 0.4 s).
 * The animation runs once on entry; the GIF loops underneath. Changing
 * the animation replays the preview from the sticker's start so the
 * user sees it at once (the editor jumps the playhead there).
 */
fun stickerEntranceDisplayName(entrance: StickerEntrance): String = when (entrance) {
    StickerEntrance.SLIDE_FROM_LEFT -> "Slide from left"
    StickerEntrance.SLIDE_FROM_RIGHT -> "Slide from right"
    StickerEntrance.SLIDE_FROM_TOP -> "Slide from top"
    StickerEntrance.SLIDE_FROM_BOTTOM -> "Slide from bottom"
    StickerEntrance.POP_IN -> "Pop in"
    StickerEntrance.FADE_IN -> "Fade in"
    StickerEntrance.BOUNCE -> "Bounce"
    StickerEntrance.ZOOM_IN -> "Zoom in"
    StickerEntrance.SPIN_IN -> "Spin in"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerAnimationPicker(
    sticker: TimelineSticker,
    onStickerChange: (TimelineSticker) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Entry animation",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StickerEntrance.values(), key = { it.name }) { entrance ->
                FilterChip(
                    selected = sticker.entrance == entrance,
                    onClick = { onStickerChange(sticker.copy(entrance = entrance)) },
                    label = { Text(stickerEntranceDisplayName(entrance)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Speed: ${sticker.entranceDurationMs / 1000.0}s " +
                "(0.2s fast — 1.5s slow)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = sticker.entranceDurationMs / 1000f,
            onValueChange = { seconds ->
                val clamped = seconds.coerceIn(
                    STICKER_ANIMATION_DURATION_MIN_SECONDS,
                    STICKER_ANIMATION_DURATION_MAX_SECONDS
                )
                onStickerChange(sticker.copy(entranceDurationMs = (clamped * 1000f).toLong()))
            },
            valueRange = STICKER_ANIMATION_DURATION_MIN_SECONDS..
                STICKER_ANIMATION_DURATION_MAX_SECONDS,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
