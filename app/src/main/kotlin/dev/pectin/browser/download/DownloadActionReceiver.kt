package dev.pectin.browser.download

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.pectin.browser.PectinApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Notification action receiver; avoids starting the foreground service just to delete/dismiss. */
class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        if (id <= 0) return
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        when (intent.action) {
            ACTION_DELETE -> {
                val pending = goAsync()
                val app = context.applicationContext as PectinApplication
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                scope.launch {
                    try {
                        app.downloadRepository.latest(id)?.destinationUri?.let { raw ->
                            runCatching {
                                context.contentResolver.delete(Uri.parse(raw), null, null)
                            }
                        }
                        app.downloadRepository.delete(id)
                        notificationManager.cancel(DownloadService.completedNotificationId(id))
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_DISMISS -> {
                notificationManager.cancel(DownloadService.completedNotificationId(id))
            }
        }
    }

    companion object {
        const val ACTION_DELETE = "dev.pectin.download.action.DELETE"
        const val ACTION_DISMISS = "dev.pectin.download.action.DISMISS"
        const val EXTRA_ID = "download_id"
    }
}
