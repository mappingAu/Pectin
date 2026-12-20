package dev.pectin.browser.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.pectin.core.data.settings.SearchEngines
import dev.pectin.browser.i18n.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHomeScreen(
    onOpenSection: (SettingsSection) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(t("Settings")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        var query by rememberSaveable { mutableStateOf("") }
        val colors = MaterialTheme.colorScheme
        val entries = listOf(
            SettingsHomeEntry(
                icon = Icons.Outlined.Home,
                iconContainer = colors.primaryContainer,
                iconColor = colors.onPrimaryContainer,
                title = t("Browsing"),
                summary = t("Home page and tabs"),
                section = SettingsSection.Browsing,
            ),
            SettingsHomeEntry(
                icon = Icons.Outlined.Settings,
                iconContainer = colors.tertiaryContainer,
                iconColor = colors.onTertiaryContainer,
                title = t("Appearance"),
                summary = t("Force dark"),
                section = SettingsSection.Appearance,
            ),
            SettingsHomeEntry(
                icon = Icons.Outlined.Lock,
                iconContainer = colors.secondaryContainer,
                iconColor = colors.onSecondaryContainer,
                title = t("Privacy"),
                summary = t("Ad blocking"),
                section = SettingsSection.Privacy,
            ),
            SettingsHomeEntry(
                icon = Icons.Outlined.Settings,
                iconContainer = colors.surfaceContainerHighest,
                iconColor = colors.onSurfaceVariant,
                title = t("Advanced"),
                summary = t("User agent"),
                section = SettingsSection.Advanced,
            ),
            SettingsHomeEntry(
                icon = Icons.Outlined.Refresh,
                iconContainer = colors.secondaryContainer,
                iconColor = colors.onSecondaryContainer,
                title = t("Sync"),
                summary = t("Not configured"),
                section = SettingsSection.Sync,
            ),
        )
        val needle = query.trim()
        val visible = if (needle.isEmpty()) {
            entries
        } else {
            entries.filter {
                it.title.contains(needle, ignoreCase = true) ||
                    it.summary.contains(needle, ignoreCase = true)
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(t("Search settings")) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                )
            }
            if (visible.isNotEmpty()) {
                item {
                    SectionHeader(t("Browser"))
                }
                item {
                    SettingsGroup {
                        visible.forEachIndexed { index, entry ->
                            SettingsNavRow(
                                icon = entry.icon,
                                iconContainer = entry.iconContainer,
                                iconColor = entry.iconColor,
                                title = entry.title,
                                summary = entry.summary,
                                onClick = { onOpenSection(entry.section) },
                            )
                            if (index != visible.lastIndex) {
                                SettingsDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SettingsHomeEntry(
    val icon: ImageVector,
    val iconContainer: Color,
    val iconColor: Color,
    val title: String,
    val summary: String,
    val section: SettingsSection,
)

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconContainer: Color,
    iconColor: Color,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        supportingContent = {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
        ),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowsingSettingsScreen(
    quickDialEnabled: Boolean,
    floatingToolbar: Boolean,
    restoreLastPage: Boolean,
    restoreTabs: Boolean,
    tabBarEnabled: Boolean,
    swipeTabsEnabled: Boolean,
    searchEngineId: String,
    suggestionProviderId: String,
    newTabMode: String,
    newTabUrl: String,
    newTabFileUri: String,
    safariLayoutEnabled: Boolean,
    collapseAddressBar: Boolean,
    collapseBottomBar: Boolean,
    onQuickDialEnabledChange: (Boolean) -> Unit,
    onFloatingToolbarChange: (Boolean) -> Unit,
    onRestoreLastPageChange: (Boolean) -> Unit,
    onRestoreTabsChange: (Boolean) -> Unit,
    onTabBarEnabledChange: (Boolean) -> Unit,
    onSwipeTabsEnabledChange: (Boolean) -> Unit,
    onSearchEngineChange: (String) -> Unit,
    onSuggestionProviderChange: (String) -> Unit,
    onNewTabModeChange: (String) -> Unit,
    onNewTabUrlChange: (String) -> Unit,
    onNewTabFileChange: (String) -> Unit,
    onSafariLayoutChange: (Boolean) -> Unit,
    onCollapseAddressBarChange: (Boolean) -> Unit,
    onCollapseBottomBarChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val engine = SearchEngines.byId(searchEngineId)
    val suggestion = SearchEngines.suggestionSource(suggestionProviderId)
    val modeLabel = when (newTabMode) {
        "web" -> t("Web page")
        "file" -> t("Local file")
        else -> t("Built-in")
    }
    var engineDialog by rememberSaveable { mutableStateOf(false) }
    var suggestionDialog by rememberSaveable { mutableStateOf(false) }
    var modeDialog by rememberSaveable { mutableStateOf(false) }
    var urlDialog by rememberSaveable { mutableStateOf(false) }
    var urlDraft by rememberSaveable(newTabUrl) { mutableStateOf(newTabUrl) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onNewTabFileChange(uri.toString())
        }
    }
    if (engineDialog) {
        AlertDialog(
            onDismissRequest = { engineDialog = false },
            title = { Text(t("Search engine")) },
            text = {
                Column {
                    SearchEngines.all.forEach { item ->
                        ListItem(
                            headlineContent = { Text(item.name) },
                            modifier = Modifier.clickable {
                                onSearchEngineChange(item.id)
                                engineDialog = false
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { engineDialog = false }) { Text(t("Cancel")) } },
        )
    }
    if (suggestionDialog) {
        AlertDialog(
            onDismissRequest = { suggestionDialog = false },
            title = { Text(t("Suggestions")) },
            text = {
                Column {
                    (listOf("off" to t("Off")) + SearchEngines.all.map { it.id to it.name }).forEach { (id, label) ->
                        ListItem(
                            headlineContent = { Text(label) },
                            modifier = Modifier.clickable {
                                onSuggestionProviderChange(id)
                                suggestionDialog = false
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { suggestionDialog = false }) { Text(t("Cancel")) } },
        )
    }
    if (modeDialog) {
        AlertDialog(
            onDismissRequest = { modeDialog = false },
            title = { Text(t("New tab page")) },
            text = {
                Column {
                    listOf("builtin" to t("Built-in"), "web" to t("Web page"), "file" to t("Local file")).forEach { (id, label) ->
                        ListItem(
                            headlineContent = { Text(label) },
                            modifier = Modifier.clickable {
                                onNewTabModeChange(id)
                                modeDialog = false
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { modeDialog = false }) { Text(t("Cancel")) } },
        )
    }
    if (urlDialog) {
        AlertDialog(
            onDismissRequest = { urlDialog = false },
            title = { Text(t("New tab URL")) },
            text = {
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    singleLine = true,
                    label = { Text(t("https://example.com")) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onNewTabUrlChange(urlDraft.trim())
                        urlDialog = false
                    },
                ) { Text(t("Save")) }
            },
            dismissButton = { TextButton(onClick = { urlDialog = false }) { Text(t("Cancel")) } },
        )
    }
    SettingsSubScaffold(title = t("Browsing"), onBack = onBack) {
        SettingsGroup {
            SettingsActionRow(
                title = t("Search engine"),
                subtitle = engine.name,
                onClick = { engineDialog = true },
            )
            SettingsDivider()
            SettingsActionRow(
                title = t("Suggestions"),
                subtitle = suggestion?.name ?: t("Off"),
                onClick = { suggestionDialog = true },
            )
            SettingsDivider()
            SettingsActionRow(
                title = t("New tab page"),
                subtitle = modeLabel,
                onClick = { modeDialog = true },
            )
            if (newTabMode == "web") {
                SettingsDivider()
                SettingsActionRow(
                    title = t("New tab URL"),
                    subtitle = newTabUrl.ifBlank { t("Not set") },
                    onClick = {
                        urlDraft = newTabUrl
                        urlDialog = true
                    },
                )
            }
            if (newTabMode == "file") {
                SettingsDivider()
                SettingsActionRow(
                    title = t("Local file"),
                    subtitle = newTabFileUri.substringAfterLast('/').ifBlank { t("Not set") },
                    onClick = {
                        filePicker.launch(arrayOf("*/*"))
                    },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SettingsGroup {
            SettingsToggleRow(
                title = t("Quick dial"),
                subtitle = t("Home page shortcuts"),
                checked = quickDialEnabled,
                onCheckedChange = onQuickDialEnabledChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Floating toolbar"),
                subtitle = t("Overlay the page"),
                checked = floatingToolbar,
                onCheckedChange = onFloatingToolbarChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Tab bar"),
                subtitle = t("Show open tabs below the address bar"),
                checked = tabBarEnabled,
                onCheckedChange = onTabBarEnabledChange,
            )
            SettingsToggleRow(
                title = t("Swipe to switch tabs"),
                subtitle = t("Swipe the bottom toolbar left or right"),
                checked = swipeTabsEnabled,
                onCheckedChange = onSwipeTabsEnabledChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Safari-like layout"),
                subtitle = t("Separate back, address and tabs"),
                checked = safariLayoutEnabled,
                onCheckedChange = onSafariLayoutChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Collapse address bar"),
                subtitle = t("Hide while scrolling down"),
                checked = collapseAddressBar,
                onCheckedChange = onCollapseAddressBarChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Collapse bottom toolbar"),
                subtitle = t("Hide while scrolling down"),
                checked = collapseBottomBar,
                onCheckedChange = onCollapseBottomBarChange,
            )
            SettingsToggleRow(
                title = t("Restore last page"),
                subtitle = t("On next launch"),
                checked = restoreLastPage,
                onCheckedChange = onRestoreLastPageChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Restore previous tabs"),
                subtitle = t("On next launch"),
                checked = restoreTabs,
                onCheckedChange = onRestoreTabsChange,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsScreen(
    forceDarkEnabled: Boolean,
    onForceDarkEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SettingsSubScaffold(title = t("Appearance"), onBack = onBack) {
        SettingsGroup {
            SettingsToggleRow(
                title = t("Force dark"),
                subtitle = t("For light-only pages"),
                checked = forceDarkEnabled,
                onCheckedChange = onForceDarkEnabledChange,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySettingsScreen(
    adBlockEnabled: Boolean,
    gpcEnabled: Boolean,
    dntEnabled: Boolean,
    onAdBlockEnabledChange: (Boolean) -> Unit,
    onGpcEnabledChange: (Boolean) -> Unit,
    onDntEnabledChange: (Boolean) -> Unit,
    onClearSiteData: () -> Unit,
    onBack: () -> Unit,
) {
    var showClearDataDialog by rememberSaveable { mutableStateOf(false) }
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text(t("Clear cookies and site data?")) },
            text = { Text(t("Sign out of sites and reset local storage.")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearSiteData()
                        showClearDataDialog = false
                    },
                ) { Text(t("Clear")) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) { Text(t("Cancel")) }
            },
        )
    }
    SettingsSubScaffold(title = t("Privacy"), onBack = onBack) {
        SettingsGroup {
            SettingsToggleRow(
                title = t("Block ads and trackers"),
                subtitle = t("EasyList + uBlock"),
                checked = adBlockEnabled,
                onCheckedChange = onAdBlockEnabledChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Global Privacy Control (GPC)"),
                subtitle = t("Send GPC privacy signal"),
                checked = gpcEnabled,
                onCheckedChange = onGpcEnabledChange,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = t("Do Not Track (DNT)"),
                subtitle = t("Send DNT privacy signal"),
                checked = dntEnabled,
                onCheckedChange = onDntEnabledChange,
            )
            SettingsDivider()
            SettingsActionRow(
                title = t("Clear cookies and site data"),
                subtitle = t("Sign out of sites and reset local storage."),
                onClick = { showClearDataDialog = true },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedSettingsScreen(
    customUserAgent: String,
    defaultUserAgent: String,
    onCustomUserAgentChange: (String) -> Unit,
    onBack: () -> Unit,
) {
    var uaDraft by rememberSaveable(customUserAgent, defaultUserAgent) {
        mutableStateOf(customUserAgent.ifBlank { defaultUserAgent })
    }
    SettingsSubScaffold(title = t("Advanced"), onBack = onBack) {
        SettingsGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = t("User agent"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = uaDraft,
                    onValueChange = { uaDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(18.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            uaDraft = defaultUserAgent
                            onCustomUserAgentChange("")
                        },
                        enabled = customUserAgent.isNotEmpty() || uaDraft != defaultUserAgent,
                    ) { Text(t("Reset")) }
                    TextButton(
                        onClick = {
                            val trimmed = uaDraft.trim()
                            val value = if (trimmed.isEmpty() || trimmed == defaultUserAgent) "" else trimmed
                            onCustomUserAgentChange(value)
                        },
                        enabled = if (customUserAgent.isBlank()) {
                            uaDraft.trim() != defaultUserAgent
                        } else {
                            uaDraft.trim() != customUserAgent
                        },
                    ) { Text(t("Apply")) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncSettingsScreen(onBack: () -> Unit) {
    SettingsSubScaffold(title = t("Sync"), onBack = onBack) {
        SettingsGroup {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = t("Sync is not configured in this build."),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = t("Not configured"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSubScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Back"))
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
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        },
        trailingContent = {
            Icon(
                Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        supportingContent = subtitle?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VerticalDivider(
                    modifier = Modifier.height(32.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
                Spacer(Modifier.width(14.dp))
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    thumbContent = {
                        Icon(
                            imageVector = if (checked) Icons.Outlined.Check else Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                        )
                    },
                )
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
        ),
    )
}
