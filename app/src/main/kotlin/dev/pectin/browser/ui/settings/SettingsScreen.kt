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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                SectionHeader(t("Browser"))
            }
            item {
                SettingsGroup {
                    SettingsNavRow(
                        icon = Icons.Outlined.Home,
                        iconContainer = MaterialTheme.colorScheme.primaryContainer,
                        iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = t("Browsing"),
                        summary = t("Home page and tabs"),
                        onClick = { onOpenSection(SettingsSection.Browsing) },
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Settings,
                        iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        iconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        title = t("Appearance"),
                        summary = t("Force dark"),
                        onClick = { onOpenSection(SettingsSection.Appearance) },
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Lock,
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = t("Privacy"),
                        summary = t("Ad blocking"),
                        onClick = { onOpenSection(SettingsSection.Privacy) },
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Settings,
                        iconContainer = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = t("Advanced"),
                        summary = t("User agent"),
                        onClick = { onOpenSection(SettingsSection.Advanced) },
                    )
                }
            }
        }
    }
}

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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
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
    onAdBlockEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SettingsSubScaffold(title = t("Privacy"), onBack = onBack) {
        SettingsGroup {
            SettingsToggleRow(
                title = t("Block ads and trackers"),
                subtitle = t("EasyList + uBlock"),
                checked = adBlockEnabled,
                onCheckedChange = onAdBlockEnabledChange,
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
private fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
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
}
