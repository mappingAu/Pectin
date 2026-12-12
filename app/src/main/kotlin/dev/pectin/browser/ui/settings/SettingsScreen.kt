package dev.pectin.browser.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 24.dp,
            ),
        ) {
            item {
                SettingsHomeRow(
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    title = t("Browsing"),
                    subtitle = t("Tune the home page and the floating controls. These preferences persist across restarts."),
                    onClick = { onOpenSection(SettingsSection.Browsing) },
                )
            }
            item { HorizontalDivider() }
            item {
                SettingsHomeRow(
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    title = t("Appearance"),
                    subtitle = t("Force dark"),
                    onClick = { onOpenSection(SettingsSection.Appearance) },
                )
            }
            item { HorizontalDivider() }
            item {
                SettingsHomeRow(
                    icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    title = t("Privacy"),
                    subtitle = t("Block ads and trackers"),
                    onClick = { onOpenSection(SettingsSection.Privacy) },
                )
            }
            item { HorizontalDivider() }
            item {
                SettingsHomeRow(
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    title = t("Advanced"),
                    subtitle = t("User agent"),
                    onClick = { onOpenSection(SettingsSection.Advanced) },
                )
            }
        }
    }
}

@Composable
private fun SettingsHomeRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = {
            Text(
                text = subtitle,
                maxLines = 2,
            )
        },
        leadingContent = icon,
        trailingContent = {
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface,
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
    onQuickDialEnabledChange: (Boolean) -> Unit,
    onFloatingToolbarChange: (Boolean) -> Unit,
    onRestoreLastPageChange: (Boolean) -> Unit,
    onRestoreTabsChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SettingsSubScaffold(title = t("Browsing"), onBack = onBack) {
        SettingsToggleRow(
            title = t("Quick dial"),
            subtitle = t("Show favourite sites on the new tab page. When off, the home page stays quiet."),
            checked = quickDialEnabled,
            onCheckedChange = onQuickDialEnabledChange,
        )
        SettingsToggleRow(
            title = t("Floating toolbar"),
            subtitle = t("Keep the page running beneath the bottom controls. Turn off for the reserved-space layout."),
            checked = floatingToolbar,
            onCheckedChange = onFloatingToolbarChange,
        )
        SettingsToggleRow(
            title = t("Restore last page"),
            subtitle = t("When Pectin reopens, show the page you were viewing. Applies on the next launch."),
            checked = restoreLastPage,
            onCheckedChange = onRestoreLastPageChange,
        )
        SettingsToggleRow(
            title = t("Restore previous tabs"),
            subtitle = t("Bring back every open tab. When off, only the last page is restored if enabled. Applies on the next launch."),
            checked = restoreTabs,
            onCheckedChange = onRestoreTabsChange,
        )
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
        SettingsToggleRow(
            title = t("Force dark"),
            subtitle = t("Apply algorithmic darkening to pages that do not support dark mode."),
            checked = forceDarkEnabled,
            onCheckedChange = onForceDarkEnabledChange,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySettingsScreen(
    adBlockEnabled: Boolean,
    onAdBlockEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SettingsSubScaffold(title = t("Privacy"), onBack = onBack) {
        SettingsToggleRow(
            title = t("Block ads and trackers"),
            subtitle = t("Use bundled EasyList and uBlock Origin rules for network and cosmetic blocking."),
            checked = adBlockEnabled,
            onCheckedChange = onAdBlockEnabledChange,
        )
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
        Text(
            text = t("User agent"),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = t("The default UA is shown. Edit it to override; Reset restores the device default."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = uaDraft,
            onValueChange = { uaDraft = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 6,
            shape = MaterialTheme.shapes.large,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSubScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}
