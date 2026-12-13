package dev.pectin.browser.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import dev.pectin.browser.MainActivity
import dev.pectin.browser.i18n.I18n
import dev.pectin.browser.PectinApplication
import dev.pectin.core.browser.DownloadRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.Base64

class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = mutableMapOf<Long, Job>()
    private lateinit var repository: DownloadRepository
    private lateinit var notificationManager: NotificationManager
    private var foregroundStarted = false
    private var destroyed = false

    override fun onCreate() {
        super.onCreate()
        repository = (application as PectinApplication).downloadRepository
        notificationManager = getSystemService(NotificationManager::class.java)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        android.util.Log.d("PectinDownload", "onStartCommand action=${intent?.action} id=${intent?.getLongExtra(EXTRA_ID, -1L)}")
        ensureForeground()
        when (intent?.action) {
            ACTION_ENQUEUE -> {
                val url = intent.getStringExtra(EXTRA_URL)
                if (url == null) {
                    pump()
                    updateNotification()
                    return START_NOT_STICKY
                }
                val name = DownloadNaming.from(
                    url = url,
                    contentDisposition = intent.getStringExtra(EXTRA_CONTENT_DISPOSITION),
                    mimeType = intent.getStringExtra(EXTRA_MIME_TYPE),
                )
                val length = intent.getLongExtra(EXTRA_CONTENT_LENGTH, -1L)
                scope.launch {
                    repository.create(
                        url = url,
                        fileName = name.fileName,
                        mimeType = name.mimeType,
                        contentLength = length,
                    )
                    pump()
                    updateNotification()
                }
            }

            ACTION_PAUSE -> intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }?.let(::pause)
            ACTION_RESUME -> intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }?.let(::resume)
            ACTION_RETRY -> intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }?.let(::retry)
            ACTION_CANCEL -> intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }?.let(::cancel)
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        destroyed = true
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureForeground() {
        if (!foregroundStarted) {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            foregroundStarted = true
        } else {
            updateNotification()
        }
    }

    private fun finishIfIdle(): Int {
        maybeStop()
        return START_NOT_STICKY
    }

    private fun pump() {
        synchronized(running) {
            if (running.size >= MAX_CONCURRENT) return
            val next = repository.items.value
                .filter { it.status == DownloadStatus.QUEUED }
                .take(MAX_CONCURRENT - running.size)
            for (item in next) {
                if (running.containsKey(item.id)) continue
                val job = scope.launch { execute(item.id) }
                running[item.id] = job
                job.invokeOnCompletion {
                    synchronized(running) { running.remove(item.id) }
                    if (!destroyed) {
                        scope.launch {
                            pump()
                            updateNotification()
                            maybeStop()
                        }
                    }
                }
            }
        }
        updateNotification()
    }

    private fun pause(id: Long) {
        scope.launch {
            repository.update(id) { item ->
                if (item.status == DownloadStatus.RUNNING || item.status == DownloadStatus.QUEUED) {
                    item.copy(
                        status = DownloadStatus.PAUSED,
                        bytesDownloaded = tempFile(item.id).length(),
                        error = null,
                    )
                } else {
                    item
                }
            }
            running[id]?.cancel()
            updateNotification()
            maybeStop()
        }
    }

    private fun resume(id: Long) {
        scope.launch {
            repository.update(id) { item ->
                if (item.status == DownloadStatus.PAUSED || item.status == DownloadStatus.FAILED) {
                    item.copy(status = DownloadStatus.QUEUED, error = null)
                } else {
                    item
                }
            }
            pump()
        }
    }

    private fun retry(id: Long) {
        scope.launch {
            repository.update(id) { item ->
                item.copy(status = DownloadStatus.QUEUED, error = null)
            }
            pump()
        }
    }

    private fun cancel(id: Long) {
        scope.launch {
            repository.update(id) {
                it.copy(status = DownloadStatus.CANCELED, error = null)
            }
            running[id]?.cancel()
            tempFile(id).delete()
            updateNotification()
            maybeStop()
        }
    }

    private suspend fun execute(id: Long) {
        val item = repository.latest(id) ?: return
        if (item.status != DownloadStatus.QUEUED) return
        val temp = tempFile(id)
        temp.parentFile?.mkdirs()
        val startBytes = if (temp.exists()) temp.length() else 0L
        var updated = repository.update(id) {
            it.copy(
                status = DownloadStatus.RUNNING,
                bytesDownloaded = startBytes,
                error = null,
            )
        } ?: return
        updateNotification()

        try {
            val destination = if (item.url.startsWith("data:", ignoreCase = true)) {
                writeDataUrl(updated, temp)
            } else {
                downloadHttp(updated, temp)
            }
            val size = repository.latest(id)?.bytesDownloaded ?: 0L
            repository.update(id) {
                it.copy(
                    status = DownloadStatus.COMPLETED,
                    bytesDownloaded = size,
                    contentLength = if (it.contentLength > 0) it.contentLength else size,
                    destinationUri = destination,
                    error = null,
                )
            }
            notifyCompleted(id)
        } catch (e: CancellationException) {
            val current = repository.latest(id)
            if (current?.status == DownloadStatus.RUNNING) {
                repository.update(id) {
                    it.copy(
                        status = DownloadStatus.PAUSED,
                        bytesDownloaded = temp.length(),
                        error = null,
                    )
                }
            }
        } catch (e: Exception) {
            repository.update(id) {
                it.copy(
                    status = DownloadStatus.FAILED,
                    bytesDownloaded = temp.length(),
                    error = friendlyError(e),
                )
            }
        } finally {
            updateNotification()
        }
    }

    private suspend fun downloadHttp(item: DownloadItem, temp: File): String {
        val existing = if (temp.exists()) temp.length() else 0L
        val connection = (URL(item.url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 30_000
            readTimeout = 30_000
            val app = application as PectinApplication
            setRequestProperty("User-Agent", app.browserEngine.currentUserAgent())
            setRequestProperty("Accept-Encoding", "identity")
            if (existing > 0) setRequestProperty("Range", "bytes=$existing-")
        }
        try {
            val code = connection.responseCode
            if (code == 416) {
                temp.delete()
                throw IOException("Server rejected the resume offset; tap retry.")
            }
            if (code !in 200..299) {
                throw IOException("HTTP $code ${connection.responseMessage.orEmpty()}".trim())
            }
            val append = code == HttpURLConnection.HTTP_PARTIAL && existing > 0
            if (!append && temp.exists()) temp.delete()
            val totalLength = connection.contentLengthLong.takeIf { it > 0 }
                ?: item.contentLength
            var bytes = if (append) existing else 0L
            repository.update(item.id) {
                it.copy(
                    status = DownloadStatus.RUNNING,
                    contentLength = totalLength,
                    bytesDownloaded = bytes,
                )
            }
            FileOutputStream(temp, append).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var lastNotify = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        bytes += read
                        val now = System.currentTimeMillis()
                        if (now - lastNotify >= 350L) {
                            lastNotify = now
                            repository.update(item.id) {
                                it.copy(
                                    status = DownloadStatus.RUNNING,
                                    bytesDownloaded = bytes,
                                )
                            }
                            updateNotification()
                        }
                    }
                    output.fd.sync()
                }
            }
            return finalizeFile(item, temp, bytes)
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun writeDataUrl(item: DownloadItem, temp: File): String {
        val comma = item.url.indexOf(',')
        if (comma < 0) throw IOException("Malformed data URL")
        val meta = item.url.substring(5, comma)
        val payload = item.url.substring(comma + 1)
        val bytes = if (meta.contains(";base64", ignoreCase = true)) {
            Base64.getDecoder().decode(payload)
        } else {
            Uri.decode(payload).toByteArray(Charsets.UTF_8)
        }
        temp.writeBytes(bytes)
        repository.update(item.id) {
            it.copy(bytesDownloaded = bytes.size.toLong(), contentLength = bytes.size.toLong())
        }
        return finalizeFile(item, temp, bytes.size.toLong())
    }

    private suspend fun finalizeFile(item: DownloadItem, temp: File, bytes: Long): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, item.fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create a file in Downloads")
            try {
                val output = contentResolver.openOutputStream(uri)
                    ?: throw IOException("Could not open the Downloads destination")
                output.use { out -> temp.inputStream().use { it.copyTo(out) } }
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                contentResolver.update(uri, done, null, null)
                temp.delete()
                repository.update(item.id) { it.copy(bytesDownloaded = bytes) }
                return uri.toString()
            } catch (e: Exception) {
                contentResolver.delete(uri, null, null)
                throw e
            }
        }

        @Suppress("DEPRECATION")
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloads.exists() && !downloads.mkdirs()) {
            throw IOException("Could not create Downloads")
        }
        val target = uniqueFile(downloads, item.fileName)
        temp.copyTo(target, overwrite = false)
        temp.delete()
        repository.update(item.id) { it.copy(bytesDownloaded = bytes) }
        return target.absolutePath
    }

    private fun uniqueFile(directory: File, name: String): File {
        var candidate = File(directory, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val extension = if (dot > 0) name.substring(dot) else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, "$base ($index)$extension")
            index += 1
        }
        return candidate
    }

    private fun tempFile(id: Long): File = File(File(filesDir, "downloads"), "$id.part")

    private fun maybeStop() {
        if (destroyed) return
        android.util.Log.d("PectinDownload", "maybeStop active=${repository.items.value.count { it.status == DownloadStatus.RUNNING || it.status == DownloadStatus.QUEUED }} running=${running.size}")
        val hasActive = repository.items.value.any {
            it.status == DownloadStatus.RUNNING || it.status == DownloadStatus.QUEUED
        }
        if (!hasActive && running.isEmpty()) {
            if (foregroundStarted) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                foregroundStarted = false
            }
            stopSelf()
        }
    }

    private fun buildNotification(): Notification {
        val active = repository.items.value.filter {
            it.status == DownloadStatus.RUNNING || it.status == DownloadStatus.QUEUED
        }
        val running = active.count { it.status == DownloadStatus.RUNNING }
        val totalBytes = active.sumOf { it.contentLength.coerceAtLeast(0L) }
        val doneBytes = active.sumOf { it.bytesDownloaded.coerceAtLeast(0L) }
        val indeterminate = active.any { it.isIndeterminate || it.contentLength <= 0 }
        val progress = if (totalBytes > 0) {
            ((doneBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = when {
            active.isNotEmpty() -> "Downloading ${active.size} file${if (active.size == 1) "" else "s"}"
            else -> "Pectin downloads"
        }
        val text = if (active.isNotEmpty()) {
            "$running running · ${formatBytes(doneBytes)} / ${formatBytes(totalBytes)}"
        } else {
            "No active downloads"
        }
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setPriority(Notification.PRIORITY_HIGH)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setOnlyAlertOnce(true)
            .setOngoing(active.isNotEmpty())
            .setProgress(100, progress, indeterminate)
        val single = active.singleOrNull()
        if (single != null) {
            if (single.status == DownloadStatus.RUNNING) {
                builder.addAction(
                    Notification.Action.Builder(
                        android.R.drawable.ic_media_pause,
                        I18n.tr(this, "Pause"),
                        progressAction(ACTION_PAUSE, single.id, 10),
                    ).build(),
                )
            }
            builder.addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    I18n.tr(this, "Stop"),
                    progressAction(ACTION_CANCEL, single.id, 11),
                ).build(),
            )
        }
        return builder.build()
    }

    private fun progressAction(action: String, id: Long, requestCode: Int): PendingIntent {
        val intent = Intent(this, DownloadService::class.java)
            .setAction(action)
            .putExtra(EXTRA_ID, id)
        return PendingIntent.getForegroundService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun completionAction(action: String, id: Long, requestCode: Int): PendingIntent {
        val intent = Intent(this, DownloadActionReceiver::class.java)
            .setAction(action)
            .putExtra(DownloadActionReceiver.EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openFileIntent(item: DownloadItem): PendingIntent {
        val raw = item.destinationUri
        val intent = if (raw != null) {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(raw), item.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            this,
            (item.id % 100_000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notifyCompleted(id: Long) {
        val item = repository.latest(id) ?: return
        if (item.status != DownloadStatus.COMPLETED) return
        val openFile = openFileIntent(item)
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setPriority(Notification.PRIORITY_HIGH)
            .setContentTitle(I18n.tr(this, "Download complete"))
            .setContentText(item.fileName)
            .setContentIntent(openFile)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_view,
                    I18n.tr(this, "Open"),
                    openFile,
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_delete,
                    I18n.tr(this, "Delete"),
                    completionAction(DownloadActionReceiver.ACTION_DELETE, item.id, 20),
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    I18n.tr(this, "Cancel"),
                    completionAction(DownloadActionReceiver.ACTION_DISMISS, item.id, 21),
                ).build(),
            )
        notificationManager.notify(completedNotificationId(item.id), builder.build())
    }

    private fun updateNotification() {
        if (!foregroundStarted) return
        notificationManager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun createChannel() {
        // v3: use a high-importance channel so completion notifications pop up
        // (heads-up) instead of only appearing silently in the shade. Remove
        // the previous low/default channels so stale user settings cannot win.
        notificationManager.deleteNotificationChannel("downloads")
        notificationManager.deleteNotificationChannel("downloads_v2")
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Downloads",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Heads-up progress and completion alerts for files downloaded by Pectin"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is UnknownHostException -> "Host not found. Check the address or your connection."
        is SocketTimeoutException -> "The server took too long to respond."
        is IOException -> e.message?.takeIf { it.isNotBlank() } ?: "Download failed."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "Download failed."
    }

    companion object {
        const val ACTION_ENQUEUE = "dev.pectin.download.ENQUEUE"
        const val ACTION_PAUSE = "dev.pectin.download.PAUSE"
        const val ACTION_RESUME = "dev.pectin.download.RESUME"
        const val ACTION_RETRY = "dev.pectin.download.RETRY"
        const val ACTION_CANCEL = "dev.pectin.download.CANCEL"
        private const val EXTRA_URL = "url"
        private const val EXTRA_CONTENT_DISPOSITION = "content_disposition"
        private const val EXTRA_MIME_TYPE = "mime_type"
        private const val EXTRA_CONTENT_LENGTH = "content_length"
        private const val EXTRA_ID = "download_id"
        private const val CHANNEL_ID = "downloads_v3"
        private const val NOTIFICATION_ID = 2101
        internal fun completedNotificationId(id: Long): Int = 2200 + (id % 100_000).toInt()
        private const val MAX_CONCURRENT = 3
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android) Pectin/1.2.2"

        fun enqueue(context: Context, request: DownloadRequest) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_ENQUEUE
                putExtra(EXTRA_URL, request.url)
                putExtra(EXTRA_CONTENT_DISPOSITION, request.contentDisposition)
                putExtra(EXTRA_MIME_TYPE, request.mimeType)
                putExtra(EXTRA_CONTENT_LENGTH, request.contentLength)
            }
            context.startForegroundService(intent)
        }

        fun pause(context: Context, id: Long) = control(context, ACTION_PAUSE, id)
        fun resume(context: Context, id: Long) = control(context, ACTION_RESUME, id)
        fun retry(context: Context, id: Long) = control(context, ACTION_RETRY, id)
        fun cancel(context: Context, id: Long) = control(context, ACTION_CANCEL, id)

        private fun control(context: Context, action: String, id: Long) {
            val intent = Intent(context, DownloadService::class.java).apply {
                this.action = action
                putExtra(EXTRA_ID, id)
            }
            context.startForegroundService(intent)
        }

        private fun formatBytes(bytes: Long): String = when {
            bytes >= 1024 * 1024 * 1024 -> "%.1f GB".format(bytes / 1024.0 / 1024.0 / 1024.0)
            bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
            bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}
