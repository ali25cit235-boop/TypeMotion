package com.typemotion.app.ui.export

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.export.ExportService
import com.typemotion.app.export.ExportState
import com.typemotion.app.export.ExportStateHolder
import com.typemotion.app.model.Project

/**
 * Export screen (Part A / Step 2).
 *
 * Mirrors the reference app's export flow: "Export video" → foreground
 * export with a progress bar → "Export Complete!" with Done / Share.
 * The video is saved to the gallery (Movies/TypeMotion) at 1080×1920,
 * 30 fps. Share opens the system share sheet with the saved video.
 */
@Composable
fun ExportScreen(
    project: Project,
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by ExportStateHolder.state.collectAsState()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹ Back to editor") }
        Text(
            text = "Export video",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = project.title,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "1080 × 1920 (9:16) · 30 fps · MP4 · saved to your gallery",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val seconds = project.totalDurationMs / 1000
        Text(
            text = "${project.lines.size} lines · ${seconds}s video",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        when (val s = state) {
            is ExportState.Idle -> {
                Button(
                    onClick = {
                        ExportStateHolder.update(ExportState.Running(0))
                        ExportService.start(context, project.id)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Export MP4") }
                Text(
                    text = "Export runs in the background — you can leave the app open or switch away; a notification shows the progress.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            is ExportState.Running -> {
                Text(
                    text = "Exporting your video… ${s.progress}%",
                    style = MaterialTheme.typography.titleMedium
                )
                LinearProgressIndicator(
                    progress = { s.progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Keep the app open while the video renders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            is ExportState.Done -> {
                Text(
                    text = "Export Complete!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your video is saved in your gallery (Movies/TypeMotion).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, s.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(share, "Share video")
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Share") }
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Done") }
            }
            is ExportState.Failed -> {
                Text(
                    text = "Export Failed",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = s.message,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        ExportStateHolder.update(ExportState.Running(0))
                        ExportService.start(context, project.id)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Try again") }
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Back to projects") }
            }
        }
    }
}
