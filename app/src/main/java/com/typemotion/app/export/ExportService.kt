package com.typemotion.app.export

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import com.typemotion.app.model.ProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream

/**
 * Export state + foreground service (Part A / Step 2).
 *
 * Mirrors the reference app: export runs in a foreground service with a
 * progress notification ("Exporting your video" / "Export Complete!" /
 * "Export Failed" — the reference app's own strings). The finished MP4
 * is saved to the gallery via MediaStore and the [ExportState.Done]
 * carries its content Uri for Share.
 *
 * [ExportState] is a process-wide StateFlow so the Export screen can
 * observe progress without binding to the service.
 */
sealed class ExportState {
    object Idle : ExportState()
    data class Running(val progress: Int) : ExportState()
    data class Done(val uri: Uri, val fileName: String) : ExportState()
    data class Failed(val message: String) : ExportState()
}

object ExportStateHolder {
    private val _state = MutableStateFlow<ExportState>(ExportState.Idle)
    val state: StateFlow<ExportState> = _state.asStateFlow()

    fun update(state: ExportState) { _state.value = state }
    fun reset() { _state.value = ExportState.Idle }
}

class ExportService : Service() {

    companion object {
        const val EXTRA_PROJECT_ID = "project_id"
        const val CHANNEL_ID = "typemotion_export"
        const val NOTIFICATION_ID = 1001

        fun start(context: Context, projectId: String) {
            val intent = Intent(context, ExportService::class.java).apply {
                putExtra(EXTRA_PROJECT_ID, projectId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val projectId = intent?.getStringExtra(EXTRA_PROJECT_ID) ?: return START_NOT_STICKY
        startForeground(NOTIFICATION_ID, progressNotification(0))
        // Plain worker thread on purpose: no coroutines dependency for one
        // background export; the UI observes ExportStateHolder's StateFlow.
        worker = Thread {
            try {
                val project = ProjectRepository.load(applicationContext, projectId)
                    ?: error("Project not found")
                val fileName = "TypeMotion_${project.title.filter { it.isLetterOrDigit() }.take(24).ifEmpty { "video" }}_${System.currentTimeMillis()}.mp4"
                val tmpFile = File(cacheDir, fileName)
                ExportStateHolder.update(ExportState.Running(0))
                var audioWarning: String? = null
                VideoExporter.export(
                    applicationContext, project, tmpFile,
                    onProgress = { progress ->
                        ExportStateHolder.update(ExportState.Running(progress))
                        updateNotification(progress)
                    },
                    onAudioSkipped = { reason -> audioWarning = reason }
                )
                val uri = saveToGallery(tmpFile, fileName)
                tmpFile.delete()
                ExportStateHolder.update(ExportState.Done(uri, fileName))
                // If the audio mix was skipped, say so plainly — the
                // video is fine, but it has no sound in it.
                val doneText = if (audioWarning != null) {
                    "Your video is saved in your gallery — without sound " +
                        "(audio mix failed: $audioWarning)."
                } else {
                    "Your video is saved in your gallery."
                }
                showNotification("Export Complete!", doneText)
            } catch (e: Exception) {
                ExportStateHolder.update(
                    ExportState.Failed(e.message ?: "Export failed")
                )
                showNotification("Export Failed", e.message ?: "Export failed. Try again.")
            } finally {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.also { it.start() }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        worker?.interrupt()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Video export",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Shows video export progress" }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun progressNotification(progress: Int): Notification {
        val builder = notificationBuilder("Exporting your video", "Exporting… $progress%")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setProgress(100, progress, false)
        }
        return builder.build()
    }

    private fun updateNotification(progress: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, progressNotification(progress))
    }

    private fun showNotification(title: String, text: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            NOTIFICATION_ID + 1,
            notificationBuilder(title, text).build()
        )
    }

    private fun notificationBuilder(title: String, text: String): Notification.Builder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(applicationContext, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(applicationContext)
        }.setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_media_play)
    }

    /** Copy the finished MP4 into the gallery (MediaStore, Movies/TypeMotion). */
    private fun saveToGallery(file: File, fileName: String): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/TypeMotion")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val resolver = contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not save video to gallery")
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(file).use { input -> input.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(uri, done, null, null)
        }
        return uri
    }
}
