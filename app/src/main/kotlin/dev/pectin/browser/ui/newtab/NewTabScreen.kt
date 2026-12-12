package dev.pectin.browser.ui.newtab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.pectin.core.designsystem.component.MorphingMark
import dev.pectin.core.designsystem.component.PectinWordmark
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewTabScreen(
    adBlockEnabled: Boolean,
    onAdBlockChange: (Boolean) -> Unit,
    markExpanded: Boolean,
    onToggleMark: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun preview(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            NewTabTopBar(
                adBlockEnabled = adBlockEnabled,
                onAdBlockChange = onAdBlockChange,
                onSettings = { preview("Settings arrive with the full P0 shell.") },
            )
        },
        bottomBar = {
            BrowserDock(
                onBack = { preview("No history yet — browse first.") },
                onForward = { preview("No forward history yet.") },
                onTabs = { preview("Tab management is the next milestone.") },
                onMenu = { preview("Menu is the next milestone.") },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item {
                NewTabHero(
                    expanded = markExpanded,
                    onToggle = onToggleMark,
                )
            }
            item {
                SearchLauncher(onClick = { preview("Search and URL entry arrive next.") })
            }
            item {
                QuickDialSection(
                    onOpen = { site ->
                        preview("${site.label} opens in the next build.")
                    },
                )
            }
            item {
                JumpBackInSection(
                    onOpen = { title -> preview("$title opens in the next build.") },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NewTabTopBar(
    adBlockEnabled: Boolean,
    onAdBlockChange: (Boolean) -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PectinWordmark()
        Spacer(Modifier.weight(1f))
        ToggleButton(
            checked = adBlockEnabled,
            onCheckedChange = onAdBlockChange,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = if (adBlockEnabled) "Shield on" else "Shield off",
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = "Settings")
        }
    }
}

@Composable
private fun NewTabHero(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MorphingMark(
            expanded = expanded,
            onToggle = onToggle,
            size = 88.dp,
        )
        Spacer(Modifier.width(20.dp))
        Column {
            Text(
                text = "Browse a little fresher.",
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Private by default. Yours by design.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchLauncher(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null)
            Spacer(Modifier.width(14.dp))
            Text(
                text = "Search or type a URL",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Search is private",
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private data class QuickSite(
    val label: String,
    val url: String,
    val mark: String,
)

private val quickSites = listOf(
    QuickSite("Google", "https://www.google.com", "G"),
    QuickSite("Wikipedia", "https://www.wikipedia.org", "W"),
    QuickSite("GitHub", "https://github.com", "GH"),
    QuickSite("Hacker", "https://news.ycombinator.com", "HN"),
    QuickSite("YouTube", "https://m.youtube.com", "YT"),
    QuickSite("Reddit", "https://www.reddit.com", "R"),
    QuickSite("MDN", "https://developer.mozilla.org", "MDN"),
    QuickSite("Bilibili", "https://www.bilibili.com", "B"),
)

@Composable
private fun QuickDialSection(onOpen: (QuickSite) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "Quick dial",
            action = "Edit",
            onAction = { /* P1: reordering */ },
        )
        quickSites.chunked(4).forEach { rowSites ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowSites.forEachIndexed { index, site ->
                    QuickDialTile(
                        site = site,
                        index = index,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpen(site) },
                    )
                }
                repeat(4 - rowSites.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickDialTile(
    site: QuickSite,
    index: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
        MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface,
    )
    val (container, content) = palette[index % palette.size]

    Surface(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = site.mark,
                style = MaterialTheme.typography.titleLargeEmphasized,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = site.label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun JumpBackInSection(onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title = "Jump back in", action = null, onAction = {})
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            JumpBackCard(
                title = "Wikipedia",
                subtitle = "The free encyclopedia",
                modifier = Modifier.weight(1f),
                onClick = { onOpen("Wikipedia") },
            )
            JumpBackCard(
                title = "GitHub",
                subtitle = "Where the world builds software",
                modifier = Modifier.weight(1f),
                onClick = { onOpen("GitHub") },
            )
        }
    }
}

@Composable
private fun JumpBackCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(132.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Star,
                    contentDescription = null,
                    modifier = Modifier.padding(6.dp).size(16.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String?,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.weight(1f))
        if (action != null) {
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun BrowserDock(
    onBack: () -> Unit,
    onForward: () -> Unit,
    onTabs: () -> Unit,
    onMenu: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                label = "Back",
                enabled = false,
                onClick = onBack,
            )
            DockButton(
                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                label = "Forward",
                enabled = false,
                onClick = onForward,
            )
            DockButton(
                icon = Icons.AutoMirrored.Outlined.List,
                label = "Tabs",
                badge = "1",
                onClick = onTabs,
            )
            DockButton(
                icon = Icons.Outlined.MoreVert,
                label = "Menu",
                onClick = onMenu,
            )
        }
    }
}

@Composable
private fun RowScope.DockButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            if (badge != null) {
                BadgedBox(badge = { Badge { Text(badge) } }) {
                    Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
                }
            } else {
                Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
        )
    }
}
