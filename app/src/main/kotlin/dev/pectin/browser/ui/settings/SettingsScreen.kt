package dev.pectin.browser.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
fun SettingsScreen(
    quickDialEnabled: Boolean,
    floatingToolbar: Boolean,
    restoreLastPage: Boolean,
    restoreTabs: Boolean,
    customUserAgent: String,
    adBlockEnabled: Boolean,
    onQuickDialEnabledChange: (Boolean) -> Unit,
    onFloatingToolbarChange: (Boolean) -> Unit,
    onRestoreLastPageChange: (Boolean) -> Unit,
    onRestoreTabsChange: (Boolean) -> Unit,
    onCustomUserAgentChange: (String) -> Unit,
    onAdBlockEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var uaDraft by rememberSaveable(customUserAgent) { mutableStateOf(customUserAgent) }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = t("Browsing"),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
            Text(
                text = t("Tune the home page and the floating controls. These preferences persist across restarts."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            SettingsToggleRow(
                title = t("Block ads and trackers"),
                subtitle = t("Use bundled EasyList and uBlock Origin rules for network and cosmetic blocking."),
                checked = adBlockEnabled,
                onCheckedChange = onAdBlockEnabledChange,
            )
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
            Spacer(Modifier.height(8.dp))
            Text(
                text = t("User agent"),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = t("Edit the UA string directly. Leave it empty to use Pectin's real-device default. Applied to subsequent requests; reload a page to update it."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = uaDraft,
                onValueChange = { uaDraft = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Mozilla/5.0 …") },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.large,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = {
                        uaDraft = ""
                        onCustomUserAgentChange("")
                    },
                    enabled = customUserAgent.isNotEmpty(),
                ) { Text(t("Reset")) }
                TextButton(
                    onClick = { onCustomUserAgentChange(uaDraft.trim()) },
                    enabled = uaDraft.trim() != customUserAgent,
                ) { Text(t("Apply")) }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = t("More settings — search, privacy, downloads and appearance — arrive with the full P0 shell."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
