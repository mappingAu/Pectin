package dev.pectin.browser.ui.downloads

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.pectin.browser.download.DownloadItem
import dev.pectin.browser.i18n.t
import dev.pectin.browser.download.DownloadRepository
import dev.pectin.browser.download.DownloadService
import dev.pectin.browser.download.DownloadStatus
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    repository: DownloadRepository,
    items: List<DownloadItem>,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun open(item: DownloadItem) {
        val destination = item.destinationUri ?: return
        val uri = Uri.parse(destination)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, item.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(t("Downloads")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Back"))
                    }
                },
                actions = {
                    TextButton(onClick = { scope.launch { repository.clearCompleted() } }) {
                        Text(t("Clear"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = t("No downloads yet"),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = t("Files you download from the web appear here, in Download."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    DownloadRow(
                        item = item,
                        onOpen = { open(item) },
                        onPause = { DownloadService.pause(context, item.id) },
                        onResume = { DownloadService.resume(context, item.id) },
                        onRetry = { DownloadService.retry(context, item.id) },
                        onCancel = { DownloadService.cancel(context, item.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: DownloadItem,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    val status = when (item.status) {
        DownloadStatus.QUEUED -> t("Queued")
        DownloadStatus.RUNNING -> t("Downloading")
        DownloadStatus.PAUSED -> t("Paused")
        DownloadStatus.COMPLETED -> t("Completed")
        DownloadStatus.FAILED -> item.error ?: t("Failed")
        DownloadStatus.CANCELED -> t("Canceled")
    }
    var previousBytes by remember(item.id) { mutableStateOf(item.bytesDownloaded) }
    var previousTime by remember(item.id) { mutableStateOf(item.updatedAt) }
    var speedBytesPerSecond by remember(item.id) { mutableStateOf(0L) }
    LaunchedEffect(item.bytesDownloaded, item.updatedAt, item.status) {
        if (item.status == DownloadStatus.RUNNING) {
            val deltaBytes = item.bytesDownloaded - previousBytes
            val deltaTime = item.updatedAt - previousTime
            speedBytesPerSecond = if (deltaBytes > 0 && deltaTime > 0) {
                (deltaBytes * 1000L) / deltaTime
            } else {
                0L
            }
        } else {
            speedBytesPerSecond = 0L
        }
        previousBytes = item.bytesDownloaded
        previousTime = item.updatedAt
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text(
                text = item.fileName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = if (item.status == DownloadStatus.FAILED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.status == DownloadStatus.RUNNING || item.status == DownloadStatus.PAUSED) {
                Spacer(Modifier.height(8.dp))
                if (item.contentLength > 0L) {
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                    )
                }
            }
            if (item.status == DownloadStatus.RUNNING) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = buildString {
                        append(formatBytes(item.bytesDownloaded))
                        if (item.contentLength > 0L) {
                            append(" / ")
                            append(formatBytes(item.contentLength))
                        }
                        append(" · ")
                        append(formatSpeed(speedBytesPerSecond))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.status == DownloadStatus.COMPLETED) {
                    TextButton(onClick = onOpen) { Text(t("Open")) }
                }
                if (item.status == DownloadStatus.RUNNING) {
                    TextButton(onClick = onPause) { Text(t("Pause")) }
                }
                if (item.status == DownloadStatus.PAUSED) {
                    TextButton(onClick = onResume) { Text(t("Resume")) }
                }
                if (item.status == DownloadStatus.FAILED) {
                    TextButton(onClick = onRetry) { Text(t("Retry")) }
                }
                if (item.status == DownloadStatus.RUNNING ||
                    item.status == DownloadStatus.QUEUED ||
                    item.status == DownloadStatus.PAUSED ||
                    item.status == DownloadStatus.FAILED
                ) {
                    TextButton(onClick = onCancel) { Text(t("Cancel")) }
                }
                if (item.status == DownloadStatus.COMPLETED) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatBytes(item.bytesDownloaded),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun formatSpeed(bytesPerSecond: Long): String {
    val speed = if (bytesPerSecond > 0) bytesPerSecond else 0L
    return "${when {
        speed >= 1024L * 1024L -> "%.1f MB/s".format(speed / 1024.0 / 1024.0)
        speed >= 1024L -> "%.0f KB/s".format(speed / 1024.0)
        else -> "$speed B/s"
    }}"
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> "%.1f GB".format(bytes / 1024.0 / 1024.0 / 1024.0)
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
