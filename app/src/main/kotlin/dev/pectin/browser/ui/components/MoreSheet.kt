package dev.pectin.browser.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.pectin.browser.i18n.t

private data class MoreAction(
    val icon: ImageVector,
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: () -> Unit,
)

/**
 * M3 Expressive quick-action grid used by the bottom More sheet. Two columns
 * of large tonal cards keep labels readable and make the sheet feel like a
 * launched surface rather than a settings list.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoreSheetContent(
    desktopMode: Boolean,
    desktopSiteAvailable: Boolean,
    adBlockOnSite: Boolean,
    onAdBlockOnSiteChange: (Boolean) -> Unit,
    onDesktopModeChange: (Boolean) -> Unit,
    onNewTab: () -> Unit,
    onTabs: () -> Unit,
    onBookmarks: () -> Unit,
    onHistory: () -> Unit,
    onDownloads: () -> Unit,
    onSettings: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onReader: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val actions = listOf(
        MoreAction(Icons.Outlined.Add, t("New tab"), colors.tertiaryContainer, colors.onTertiaryContainer, onNewTab),
        MoreAction(Icons.Outlined.Menu, t("Tabs"), colors.secondaryContainer, colors.onSecondaryContainer, onTabs),
        MoreAction(Icons.Outlined.Star, t("Bookmarks"), colors.primaryContainer, colors.onPrimaryContainer, onBookmarks),
        MoreAction(Icons.Outlined.DateRange, t("History"), colors.secondaryContainer, colors.onSecondaryContainer, onHistory),
        MoreAction(Icons.Outlined.KeyboardArrowDown, t("Downloads"), colors.primaryContainer, colors.onPrimaryContainer, onDownloads),
        MoreAction(Icons.Outlined.Settings, t("Settings"), colors.surfaceContainerHigh, colors.onSurface, onSettings),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
    ) {
        Text(
            text = t("More"),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = colors.onSurface,
            modifier = Modifier.padding(start = 4.dp, bottom = 16.dp),
        )
        val rowCount = actions.chunked(2).size
        actions.chunked(2).forEachIndexed { index, rowActions ->
            var pressedInRow by remember { mutableStateOf<Int?>(null) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowActions.forEachIndexed { cardIndex, action ->
                    val source = remember { MutableInteractionSource() }
                    val pressed by source.collectIsPressedAsState()
                    LaunchedEffect(pressed) {
                        if (pressed) {
                            pressedInRow = cardIndex
                        } else if (pressedInRow == cardIndex) {
                            pressedInRow = null
                        }
                    }
                    val expanded = pressedInRow == cardIndex
                    val targetWeight = when {
                        pressedInRow == null -> 1f
                        expanded -> 1.18f
                        else -> 0.91f
                    }
                    val weight by animateFloatAsState(
                        targetValue = targetWeight,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
                        label = "more-weight",
                    )
                    val corner by animateDpAsState(
                        targetValue = if (expanded) 16.dp else 24.dp,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 480f),
                        label = "more-corner",
                    )
                    MoreActionCard(
                        action = action,
                        corner = corner,
                        interactionSource = source,
                        modifier = Modifier
                            .weight(weight)
                            .height(104.dp),
                    )
                }
                if (rowActions.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
            if (index != rowCount - 1) {
                Spacer(Modifier.height(12.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("Desktop site"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                    )
                    Text(
                        text = t("For this site"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = desktopMode,
                    onCheckedChange = onDesktopModeChange,
                    enabled = desktopSiteAvailable,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("Block ads on this site"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                    )
                    Text(
                        text = t("For this site"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = adBlockOnSite,
                    onCheckedChange = onAdBlockOnSiteChange,
                    enabled = desktopSiteAvailable,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerHigh,
        ) {
            Column {
                MoreUtilityRow(label = t("Share link"), onClick = onShare)
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    color = colors.outlineVariant,
                )
                MoreUtilityRow(label = t("Print / Save as PDF"), onClick = onPrint)
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    color = colors.outlineVariant,
                )
                MoreUtilityRow(label = t("Reader mode"), onClick = onReader)
            }
        }
    }
}

@Composable
private fun MoreUtilityRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun MoreActionCard(
    action: MoreAction,
    corner: androidx.compose.ui.unit.Dp,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(corner),
        color = action.containerColor,
        contentColor = action.contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(corner))
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = action.onClick,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(action.contentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = action.contentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = action.label,
                style = MaterialTheme.typography.titleSmall,
                color = action.contentColor,
                maxLines = 1,
            )
        }
    }
}
