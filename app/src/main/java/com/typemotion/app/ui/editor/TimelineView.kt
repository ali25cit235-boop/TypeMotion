package com.typemotion.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typemotion.app.model.TimelineEmoji
import com.typemotion.app.model.TimelineFlightMap
import com.typemotion.app.model.TimelineLine
import com.typemotion.app.model.TimelineSfx
import com.typemotion.app.model.TimelineSticker
import com.typemotion.app.model.TimelineVoice
import kotlin.math.roundToLong

/**
 * Per-line timeline (Part A / Step 2).
 *
 * Each script line is a block whose width is its duration; blocks sit on
 * a seconds ruler so the user can see the whole video at a glance. Tapping
 * a block selects that line in the editor. DRAGGING a block left/right
 * moves its start time (clamped to 0 and to the end of the previous line,
 * so lines can never overlap or go backwards). Duration is adjusted with
 * the slider in the editor's selected-line controls — dragging the block
 * itself only ever moves it, never resizes it by accident.
 */
@Composable
fun TimelineView(
    lines: List<TimelineLine>,
    totalDurationMs: Long,
    selectedLineId: String?,
    playheadMs: Long,
    onLineSelected: (TimelineLine) -> Unit,
    onLineStartChanged: (TimelineLine, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Timeline",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (lines.isEmpty()) {
            Text(
                text = "Type a script above to build the timeline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }
        val density = LocalDensity.current
        // 0.12 dp per millisecond ≈ 120 dp per second of video.
        val pxPerMs = with(density) { 0.12.dp.toPx() / 1f }
        val scrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            lines.forEachIndexed { index, line ->
                val prevEnd = if (index == 0) 0L
                else lines[index - 1].endMs
                val gapMs = (line.startMs - prevEnd).coerceAtLeast(0L)
                if (gapMs > 0) {
                    Spacer(modifier = Modifier.width(with(density) { (gapMs * pxPerMs).toDp() }))
                }
                key(line.id) {
                    var dragStartMs by remember(line.id) { mutableStateOf(line.startMs) }
                    val blockWidthDp = with(density) {
                        (line.durationMs * pxPerMs).toDp().coerceAtLeast(48.dp)
                    }
                    val selected = line.id == selectedLineId
                    val isActive = playheadMs in line.startMs until line.endMs
                    Box(
                        modifier = Modifier
                            .width(blockWidthDp)
                            .height(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    selected -> MaterialTheme.colorScheme.tertiary
                                    isActive -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .clickable { onLineSelected(line) }
                            .pointerInput(line.id, prevEnd) {
                                detectDragGestures(
                                    onDragStart = { dragStartMs = line.startMs },
                                    onDragEnd = { onLineStartChanged(line, dragStartMs) },
                                    onDragCancel = { dragStartMs = line.startMs }
                                ) { _, dragAmount ->
                                    val deltaMs = (dragAmount.x / pxPerMs).roundToLong()
                                    dragStartMs = (dragStartMs + deltaMs)
                                        .coerceIn(prevEnd, totalDurationMs - line.durationMs)
                                        .coerceAtLeast(0L)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected || isActive)
                                MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        // Seconds ruler (shares the blocks' scroll state).
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState)
        ) {
            val totalSeconds = (totalDurationMs / 1000L).coerceAtLeast(1L)
            for (second in 0..totalSeconds) {
                Text(
                    text = "${second}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(120.dp)
                )
            }
        }
    }
}

/**
 * Timeline rows for placed SFX clips, stickers and voices (Part B /
 * Step 3 + Part C / Step 4) and flight maps + emoji (Part D / Step 5).
 *
 * Same ruler as [TimelineView] (0.12 dp per ms) so the blocks line up
 * with the script lines above them. Blocks are draggable left/right to
 * move the clip's start time; tapping one selects it in the editor.
 * SFX blocks are short (their real clip length); sticker blocks span
 * their on-screen duration; voice blocks span the clip length.
 */
@Composable
fun MediaTimelineRows(
    sfx: List<TimelineSfx>,
    stickers: List<TimelineSticker>,
    totalDurationMs: Long,
    selectedSfxId: String?,
    selectedStickerId: String?,
    onSfxSelected: (TimelineSfx) -> Unit,
    onSfxStartChanged: (TimelineSfx, Long) -> Unit,
    onStickerSelected: (TimelineSticker) -> Unit,
    onStickerStartChanged: (TimelineSticker, Long) -> Unit,
    voices: List<TimelineVoice> = emptyList(),
    selectedVoiceId: String? = null,
    onVoiceSelected: (TimelineVoice) -> Unit = {},
    onVoiceStartChanged: (TimelineVoice, Long) -> Unit = { _, _ -> },
    flightMaps: List<TimelineFlightMap> = emptyList(),
    selectedFlightMapId: String? = null,
    onFlightMapSelected: (TimelineFlightMap) -> Unit = {},
    onFlightMapStartChanged: (TimelineFlightMap, Long) -> Unit = { _, _ -> },
    emojis: List<TimelineEmoji> = emptyList(),
    selectedEmojiId: String? = null,
    onEmojiSelected: (TimelineEmoji) -> Unit = {},
    onEmojiStartChanged: (TimelineEmoji, Long) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (sfx.isEmpty() && stickers.isEmpty() && voices.isEmpty() &&
        flightMaps.isEmpty() && emojis.isEmpty()
    ) return
    val density = LocalDensity.current
    val pxPerMs = with(density) { 0.12.dp.toPx() / 1f }
    val scrollState = rememberScrollState()
    Column(modifier = modifier.fillMaxWidth()) {
        if (sfx.isNotEmpty()) {
            Text(
                text = "Sounds",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading spacer so blocks start at their startMs.
                val sorted = sfx.sortedBy { it.startMs }
                var cursorMs = 0L
                for (clip in sorted) {
                    val gapMs = (clip.startMs - cursorMs).coerceAtLeast(0L)
                    if (gapMs > 0) {
                        Spacer(modifier = Modifier.width(with(density) { (gapMs * pxPerMs).toDp() }))
                    }
                    key(clip.id) {
                        var dragStartMs by remember(clip.id) { mutableStateOf(clip.startMs) }
                        val blockWidthDp = with(density) {
                            (clip.durationMs * pxPerMs).toDp().coerceAtLeast(48.dp)
                        }
                        val selected = clip.id == selectedSfxId
                        Box(
                            modifier = Modifier
                                .width(blockWidthDp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.secondaryContainer
                                )
                                .clickable { onSfxSelected(clip) }
                                .pointerInput(clip.id) {
                                    detectDragGestures(
                                        onDragStart = { dragStartMs = clip.startMs },
                                        onDragEnd = { onSfxStartChanged(clip, dragStartMs) },
                                        onDragCancel = { dragStartMs = clip.startMs }
                                    ) { _, dragAmount ->
                                        val deltaMs = (dragAmount.x / pxPerMs).roundToLong()
                                        dragStartMs = (dragStartMs + deltaMs)
                                            .coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "♪ " + clip.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    cursorMs = clip.endMs
                }
            }
        }
        if (stickers.isNotEmpty()) {
            Text(
                text = "Stickers",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sorted = stickers.sortedBy { it.startMs }
                var cursorMs = 0L
                for (sticker in sorted) {
                    val gapMs = (sticker.startMs - cursorMs).coerceAtLeast(0L)
                    if (gapMs > 0) {
                        Spacer(modifier = Modifier.width(with(density) { (gapMs * pxPerMs).toDp() }))
                    }
                    key(sticker.id) {
                        var dragStartMs by remember(sticker.id) { mutableStateOf(sticker.startMs) }
                        val blockWidthDp = with(density) {
                            (sticker.durationMs * pxPerMs).toDp().coerceAtLeast(48.dp)
                        }
                        val selected = sticker.id == selectedStickerId
                        Box(
                            modifier = Modifier
                                .width(blockWidthDp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.tertiaryContainer
                                )
                                .clickable { onStickerSelected(sticker) }
                                .pointerInput(sticker.id) {
                                    detectDragGestures(
                                        onDragStart = { dragStartMs = sticker.startMs },
                                        onDragEnd = { onStickerStartChanged(sticker, dragStartMs) },
                                        onDragCancel = { dragStartMs = sticker.startMs }
                                    ) { _, dragAmount ->
                                        val deltaMs = (dragAmount.x / pxPerMs).roundToLong()
                                        dragStartMs = (dragStartMs + deltaMs)
                                            .coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "✦ " + sticker.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    cursorMs = sticker.endMs
                }
            }
        }
        if (voices.isNotEmpty()) {
            Text(
                text = "Voices",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sorted = voices.sortedBy { it.startMs }
                var cursorMs = 0L
                for (voice in sorted) {
                    val gapMs = (voice.startMs - cursorMs).coerceAtLeast(0L)
                    if (gapMs > 0) {
                        Spacer(modifier = Modifier.width(with(density) { (gapMs * pxPerMs).toDp() }))
                    }
                    key(voice.id) {
                        var dragStartMs by remember(voice.id) { mutableStateOf(voice.startMs) }
                        val blockWidthDp = with(density) {
                            (voice.durationMs * pxPerMs).toDp().coerceAtLeast(48.dp)
                        }
                        val selected = voice.id == selectedVoiceId
                        Box(
                            modifier = Modifier
                                .width(blockWidthDp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.primaryContainer
                                )
                                .clickable { onVoiceSelected(voice) }
                                .pointerInput(voice.id) {
                                    detectDragGestures(
                                        onDragStart = { dragStartMs = voice.startMs },
                                        onDragEnd = { onVoiceStartChanged(voice, dragStartMs) },
                                        onDragCancel = { dragStartMs = voice.startMs }
                                    ) { _, dragAmount ->
                                        val deltaMs = (dragAmount.x / pxPerMs).roundToLong()
                                        dragStartMs = (dragStartMs + deltaMs)
                                            .coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "🎙 " + voice.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    cursorMs = voice.endMs
                }
            }
        }
        if (flightMaps.isNotEmpty()) {
            Text(
                text = "Flight maps",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sorted = flightMaps.sortedBy { it.startMs }
                var cursorMs = 0L
                for (map in sorted) {
                    val gapMs = (map.startMs - cursorMs).coerceAtLeast(0L)
                    if (gapMs > 0) {
                        Spacer(modifier = Modifier.width(with(density) { (gapMs * pxPerMs).toDp() }))
                    }
                    key(map.id) {
                        var dragStartMs by remember(map.id) { mutableStateOf(map.startMs) }
                        val blockWidthDp = with(density) {
                            (map.durationMs * pxPerMs).toDp().coerceAtLeast(48.dp)
                        }
                        val selected = map.id == selectedFlightMapId
                        Box(
                            modifier = Modifier
                                .width(blockWidthDp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.secondaryContainer
                                )
                                .clickable { onFlightMapSelected(map) }
                                .pointerInput(map.id) {
                                    detectDragGestures(
                                        onDragStart = { dragStartMs = map.startMs },
                                        onDragEnd = { onFlightMapStartChanged(map, dragStartMs) },
                                        onDragCancel = { dragStartMs = map.startMs }
                                    ) { _, dragAmount ->
                                        val deltaMs = (dragAmount.x / pxPerMs).roundToLong()
                                        dragStartMs = (dragStartMs + deltaMs)
                                            .coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "✈ ${map.fromLabel} → ${map.toLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    cursorMs = map.endMs
                }
            }
        }
        if (emojis.isNotEmpty()) {
            Text(
                text = "Emoji",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sorted = emojis.sortedBy { it.startMs }
                var cursorMs = 0L
                for (emoji in sorted) {
                    val gapMs = (emoji.startMs - cursorMs).coerceAtLeast(0L)
                    if (gapMs > 0) {
                        Spacer(modifier = Modifier.width(with(density) { (gapMs * pxPerMs).toDp() }))
                    }
                    key(emoji.id) {
                        var dragStartMs by remember(emoji.id) { mutableStateOf(emoji.startMs) }
                        val blockWidthDp = with(density) {
                            (emoji.durationMs * pxPerMs).toDp().coerceAtLeast(48.dp)
                        }
                        val selected = emoji.id == selectedEmojiId
                        Box(
                            modifier = Modifier
                                .width(blockWidthDp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.tertiaryContainer
                                )
                                .clickable { onEmojiSelected(emoji) }
                                .pointerInput(emoji.id) {
                                    detectDragGestures(
                                        onDragStart = { dragStartMs = emoji.startMs },
                                        onDragEnd = { onEmojiStartChanged(emoji, dragStartMs) },
                                        onDragCancel = { dragStartMs = emoji.startMs }
                                    ) { _, dragAmount ->
                                        val deltaMs = (dragAmount.x / pxPerMs).roundToLong()
                                        dragStartMs = (dragStartMs + deltaMs)
                                            .coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "${emoji.emoji} ${emoji.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    cursorMs = emoji.endMs
                }
            }
        }
    }
}
