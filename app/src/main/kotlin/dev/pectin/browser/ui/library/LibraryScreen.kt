package dev.pectin.browser.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.pectin.browser.i18n.I18n
import dev.pectin.browser.i18n.t
import dev.pectin.core.data.library.Bookmark
import dev.pectin.core.data.library.BookmarkHtmlCodec
import dev.pectin.core.data.library.BookmarkHtmlEntry
import dev.pectin.core.data.library.HistoryEntry
import dev.pectin.core.data.library.LibraryRepository
import dev.pectin.core.data.library.groupHistoryByDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

enum class LibraryRoute {
    Bookmarks,
    History,
    Downloads,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    repository: LibraryRepository,
    bookmarks: List<Bookmark>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val folders by repository.folders.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFolderId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFolderDialog by rememberSaveable { mutableStateOf(false) }
    var folderName by rememberSaveable { mutableStateOf("") }
    var movingBookmark by remember { mutableStateOf<Bookmark?>(null) }
    var showDeleteFolderDialog by rememberSaveable { mutableStateOf(false) }
    val filtered = remember(bookmarks, query, selectedFolderId) {
        val needle = query.trim()
        bookmarks.filter { bookmark ->
            val folderMatch = when (selectedFolderId) {
                null -> true
                -1L -> bookmark.folderId == null
                else -> bookmark.folderId == selectedFolderId
            }
            val textMatch = needle.isEmpty() ||
                bookmark.title.contains(needle, ignoreCase = true) ||
                bookmark.url.contains(needle, ignoreCase = true)
            folderMatch && textMatch
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val html = BookmarkHtmlCodec.encode(
                bookmarks.map {
                    BookmarkHtmlEntry(it.url, it.title, it.createdAt / 1000)
                },
            )
            val ok = withContext(Dispatchers.IO) {
                try {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: return@withContext false
                    stream.use { it.write(html.toByteArray(Charsets.UTF_8)) }
                    true
                } catch (e: Exception) {
                    false
                }
            }
            snackbar.showSnackbar(if (ok) I18n.tr(context, "Bookmarks exported") else I18n.tr(context, "Export failed"))
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val html = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()
                        ?.use { it.readText() }
                }.getOrNull()
            }
            if (html == null) {
                snackbar.showSnackbar(I18n.tr(context, "Import failed"))
                return@launch
            }
            val entries = BookmarkHtmlCodec.decode(html)
            val count = repository.importBookmarks(entries)
            snackbar.showSnackbar(I18n.tr(context, "Imported %d bookmarks", count))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(t("Bookmarks")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Back"))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        folderName = ""
                        showFolderDialog = true
                    }) {
                        Icon(Icons.Outlined.Create, contentDescription = t("New folder"))
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("text/html", "text/plain", "*/*")) }) {
                        Icon(Icons.Outlined.Add, contentDescription = t("Import bookmarks"))
                    }
                    IconButton(onClick = { exportLauncher.launch("pectin-bookmarks.html") }) {
                        Icon(Icons.Outlined.Share, contentDescription = t("Export bookmarks"))
                    }
                    if (selectedFolderId != null && selectedFolderId != -1L) {
                        IconButton(onClick = { showDeleteFolderDialog = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = t("Delete folder"))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                placeholder = { Text(t("Search bookmarks")) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedFolderId == null,
                        onClick = { selectedFolderId = null },
                        label = { Text(t("All")) },
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFolderId == -1L,
                        onClick = { selectedFolderId = -1L },
                        label = { Text(t("Unfiled")) },
                    )
                }
                items(folders, key = { it.id }) { folder ->
                    FilterChip(
                        selected = selectedFolderId == folder.id,
                        onClick = { selectedFolderId = folder.id },
                        label = { Text(folder.name) },
                    )
                }
            }
            if (filtered.isEmpty()) {
                LibraryEmptyState(
                    title = if (query.isBlank()) t("No bookmarks yet") else t("No matches"),
                    message = if (query.isBlank()) {
                        t("Tap the star in the address bar to save a page here.")
                    } else {
                        t("Try a different title or URL.")
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { bookmark ->
                        LibraryRow(
                            title = bookmark.title,
                            subtitle = bookmark.url,
                            onClick = { onOpen(bookmark.url) },
                            onDelete = {
                                scope.launch { repository.removeBookmark(bookmark.id) }
                            },
                            onMove = { movingBookmark = bookmark },
                        )
                    }
                }
            }
        }
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text(t("New folder")) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text(t("Folder name")) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = folderName.trim()
                        if (name.isNotEmpty()) {
                            scope.launch { repository.createFolder(name) }
                        }
                        showFolderDialog = false
                    },
                    enabled = folderName.isNotBlank(),
                ) { Text(t("Create")) }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text(t("Cancel")) }
            },
        )
    }

    movingBookmark?.let { bookmark ->
        AlertDialog(
            onDismissRequest = { movingBookmark = null },
            title = { Text(t("Move to folder")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TextButton(
                        onClick = {
                            scope.launch { repository.moveBookmark(bookmark.id, null) }
                            movingBookmark = null
                        },
                    ) { Text(t("No folder")) }
                    folders.forEach { folder ->
                        TextButton(
                            onClick = {
                                scope.launch { repository.moveBookmark(bookmark.id, folder.id) }
                                movingBookmark = null
                            },
                        ) { Text(folder.name) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { movingBookmark = null }) { Text(t("Cancel")) }
            },
        )
    }

    if (showDeleteFolderDialog) {
        val folderId = selectedFolderId
        AlertDialog(
            onDismissRequest = { showDeleteFolderDialog = false },
            title = { Text(t("Delete folder?")) },
            text = { Text(t("This folder's bookmarks will become unfiled.")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (folderId != null) {
                            scope.launch { repository.deleteFolder(folderId) }
                        }
                        selectedFolderId = null
                        showDeleteFolderDialog = false
                    },
                ) { Text(t("Delete")) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFolderDialog = false }) { Text(t("Cancel")) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    repository: LibraryRepository,
    history: List<HistoryEntry>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var query by rememberSaveable { mutableStateOf("") }
    var showRangePicker by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    val filtered = remember(history, query) {
        val needle = query.trim()
        if (needle.isEmpty()) history else history.filter {
            it.title.contains(needle, ignoreCase = true) ||
                it.url.contains(needle, ignoreCase = true)
        }
    }
    val groups = remember(filtered) { groupHistoryByDay(filtered) }
    val dateFormatter = remember {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(t("History")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Back"))
                    }
                },
                actions = {
                    TextButton(onClick = { showRangePicker = true }) { Text(t("Range")) }
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = t("Clear history"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                placeholder = { Text(t("Search history")) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
            )
            if (groups.isEmpty()) {
                LibraryEmptyState(
                    title = if (query.isBlank()) t("No history yet") else t("No matches"),
                    message = t("Pages you visit appear here, grouped by day."),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 24.dp,
                    ),
                ) {
                    groups.forEach { day ->
                        item(key = "header-${day.date}") {
                            Text(
                                text = day.date.format(dateFormatter),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                            )
                        }
                        items(day.entries, key = { it.id }) { entry ->
                            LibraryRow(
                                title = entry.title,
                                subtitle = entry.url,
                                onClick = { onOpen(entry.url) },
                                onDelete = {
                                    scope.launch { repository.deleteHistory(entry.id) }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRangePicker) {
        val rangeState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startMs = rangeState.selectedStartDateMillis
                        val endMs = rangeState.selectedEndDateMillis ?: startMs
                        if (startMs != null && endMs != null) {
                            val zone = ZoneId.systemDefault()
                            val start = Instant.ofEpochMilli(startMs).atZone(zone)
                                .toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
                            val end = Instant.ofEpochMilli(endMs).atZone(zone)
                                .toLocalDate().plusDays(1).atStartOfDay(zone)
                                .toInstant().toEpochMilli()
                            scope.launch {
                                repository.deleteHistoryRange(start, end)
                                snackbar.showSnackbar(I18n.tr(context, "History range deleted"))
                            }
                        }
                        showRangePicker = false
                    },
                ) { Text(t("Delete")) }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) { Text(t("Cancel")) }
            },
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.heightIn(max = 520.dp),
                showModeToggle = false,
            )
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(t("Clear all history?")) },
            text = { Text(t("This removes every visit from Pectin. Bookmarks are not affected.")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.clearHistory()
                            snackbar.showSnackbar(I18n.tr(context, "History cleared"))
                        }
                        showClearDialog = false
                    },
                ) { Text(t("Clear")) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(t("Cancel")) }
            },
        )
    }
}

@Composable
private fun LibraryRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onMove: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onMove != null) {
                IconButton(onClick = onMove) {
                    Icon(Icons.Outlined.List, contentDescription = t("Move to folder"))
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = t("Delete"))
            }
        }
    }
}

@Composable
private fun LibraryEmptyState(title: String, message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
