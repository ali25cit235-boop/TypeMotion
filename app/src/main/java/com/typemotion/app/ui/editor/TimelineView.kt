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
import com.typemotion.app.model.TimelineLine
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
