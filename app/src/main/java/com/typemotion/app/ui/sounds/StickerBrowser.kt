package com.typemotion.app.ui.sounds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.media.GifMovie
import com.typemotion.app.model.StickerCategory
import com.typemotion.app.model.StickerItem
import com.typemotion.app.model.StickerLibrary
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image

/**
 * Stickers browser (Part B / PLAN.md Step 3).
 *
 * 114 generic animated GIFs in 7 categories (Impact, Effect, Reaction,
 * Celebration, Pointer, Text, Money). The grid shows a static first
 * frame per sticker (cheap); tapping one shows it ANIMATED in the
 * preview pane above the grid ([StickerGifView], driven by
 * [android.graphics.Movie] — no new dependency).
 *
 * When [onAddSticker] is given (editor bottom sheet), the preview pane
 * adds the sticker at [playheadMs] (canvas centre, default size). When
 * it is null (standalone Sounds tab), the browser is preview-only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerBrowserContent(
    playheadMs: Long,
    onAddSticker: ((StickerItem, Long) -> Unit)?,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf<StickerCategory?>(null) }
    var selected by remember { mutableStateOf<StickerItem?>(null) }

    val filtered = remember(category) {
        if (category == null) StickerLibrary.stickers
        else StickerLibrary.stickersByCategory(category!!)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = category == null,
                    onClick = { category = null },
                    label = { Text("All (${StickerLibrary.stickers.size})") }
                )
            }
            items(StickerCategory.values(), key = { it.name }) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = {
                        Text("${cat.label} (${StickerLibrary.stickersByCategory(cat).size})")
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        val sel = selected
        if (sel != null) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    StickerGifView(
                        assetPath = sel.assetPath,
                        modifier = Modifier.size(112.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sel.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = sel.category.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (onAddSticker != null) {
                        Button(onClick = { onAddSticker(sel, playheadMs) }) {
                            Text("Add at ${playheadMs / 1000.0}s")
                        }
                    } else {
                        Text(
                            text = "Open a project to add stickers to a video.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { selected = item },
                    contentAlignment = Alignment.Center
                ) {
                    StickerThumb(assetPath = item.assetPath)
                }
            }
        }
    }
}

/** Static first-frame thumbnail for the grid (cheap; grid shows many). */
@Composable
private fun StickerThumb(assetPath: String) {
    val context = LocalContext.current
    val bitmap: ImageBitmap? = remember(assetPath) {
        GifMovie.firstFrameBitmap(context, assetPath)?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(4.dp)
        )
    } else {
        Text(text = "✦", style = MaterialTheme.typography.headlineMedium)
    }
}

/**
 * Animated GIF preview — [android.graphics.Movie] advanced on a 50 ms
 * ticker. Same decoder the canvas and the export renderer use, so the
 * preview shows the real looping GIF.
 */
@Composable
fun StickerGifView(
    assetPath: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val movie = remember(assetPath) { GifMovie.movieFor(context, assetPath) }
    var frameTime by remember(assetPath) { mutableStateOf(0L) }
    LaunchedEffect(movie) {
        while (true) {
            delay(50)
            frameTime += 50
        }
    }
    Canvas(modifier = modifier) {
        val m = movie ?: return@Canvas
        if (m.width() <= 0 || m.height() <= 0) return@Canvas
        val duration = m.duration().takeIf { it > 0 } ?: 1000
        @Suppress("DEPRECATION")
        m.setTime((frameTime % duration).toInt())
        val scale = minOf(size.width / m.width(), size.height / m.height())
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.translate(
                (size.width - m.width() * scale) / 2f,
                (size.height - m.height() * scale) / 2f
            )
            native.scale(scale, scale)
            @Suppress("DEPRECATION")
            m.draw(native, 0f, 0f)
            native.restore()
        }
    }
}

/** Editor bottom sheet wrapping [StickerBrowserContent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerBrowserSheet(
    playheadMs: Long,
    onAddSticker: (StickerItem, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Add sticker",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap to preview it animated, then add it at the playhead. " +
                    "Drag it on the canvas to move it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            StickerBrowserContent(
                playheadMs = playheadMs,
                onAddSticker = onAddSticker,
                modifier = Modifier.height(520.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
