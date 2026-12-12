package dev.pectin.browser.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.pectin.browser.i18n.t
import dev.pectin.core.designsystem.theme.GoogleSansDisplay

/**
 * Shared bottom navigation pill for both the new-tab page and the browser.
 * The vibrant FAB is the tab-count entry point.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BrowserToolbar(
    tabCount: Int,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    onTabs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = colors,
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = onTabs) {
                Text(
                    text = if (tabCount > 99) "99+" else tabCount.coerceAtLeast(1).toString(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = GoogleSansDisplay,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.fabContentColor,
                )
            }
        },
    ) {
        BrowserToolbarAction(
            Icons.AutoMirrored.Outlined.ArrowBack,
            t("Back"),
            colors.toolbarContentColor,
            enabled = canGoBack,
            onClick = onBack,
        )
        BrowserToolbarAction(
            Icons.AutoMirrored.Outlined.ArrowForward,
            t("Forward"),
            colors.toolbarContentColor,
            enabled = canGoForward,
            onClick = onForward,
        )
        BrowserToolbarAction(
            Icons.Outlined.Home,
            t("Home"),
            colors.toolbarContentColor,
            onClick = onHome,
        )
        BrowserToolbarAction(
            Icons.Outlined.Search,
            t("Search"),
            colors.toolbarContentColor,
            onClick = onSearch,
        )
    }
}

@Composable
private fun BrowserToolbarAction(
    icon: ImageVector,
    label: String,
    contentColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
            modifier = Modifier.size(24.dp),
        )
    }
}
