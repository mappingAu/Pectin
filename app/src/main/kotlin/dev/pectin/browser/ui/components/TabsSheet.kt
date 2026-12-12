package dev.pectin.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.pectin.browser.i18n.t
import dev.pectin.core.browser.BrowserTabState
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabsSheet(
    tabs: List<BrowserTabState>,
    activeTabId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onNewTab: () -> Unit,
    onCloseAll: () -> Unit,
    onGroupTabs: (List<String>, String, Int) -> Unit,
    onUngroup: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selecting by rememberSaveable { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var showGroupDialog by rememberSaveable { mutableStateOf(false) }
    var groupName by rememberSaveable { mutableStateOf("") }
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error,
    ).map { it.toArgb() }
    val groups = tabs
        .filter { !it.groupName.isNullOrBlank() }
        .groupBy { it.groupId ?: it.groupName.orEmpty() }
    val ungrouped = tabs.filter { it.groupName.isNullOrBlank() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (selecting) t("Select tabs") else t("Tabs"),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                if (selecting) {
                    TextButton(onClick = {
                        selecting = false
                        selected.clear()
                    }) { Text(t("Cancel")) }
                    FilledTonalButton(
                        onClick = {
                            groupName = ""
                            showGroupDialog = true
                        },
                        enabled = selected.isNotEmpty(),
                    ) { Text(t("Group (%d)", selected.size)) }
                } else {
                    IconButton(
                        onClick = { selecting = true },
                        enabled = tabs.size > 1,
                    ) {
                        Icon(Icons.Outlined.List, contentDescription = t("Group tabs"))
                    }
                    TextButton(onClick = onCloseAll, enabled = tabs.isNotEmpty()) {
                        Text(t("Close all"))
                    }
                    FilledTonalButton(onClick = onNewTab) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(t("New tab"))
                    }
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                groups.forEach { (groupId, groupTabs) ->
                    item(key = "group-header-$groupId") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(
                                        color = Color(groupTabs.first().groupColor),
                                        shape = CircleShape,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = groupTabs.first().groupName.orEmpty(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = groupTabs.size.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(
                                onClick = { onUngroup(groupId) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = t("Ungroup"),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    items(groupTabs, key = { it.id }) { tab ->
                        TabRowItem(
                            tab = tab,
                            selected = tab.id == activeTabId,
                            selecting = selecting,
                            checked = selected.contains(tab.id),
                            onClick = {
                                if (selecting) {
                                    if (!selected.remove(tab.id)) selected.add(tab.id)
                                } else {
                                    onSelect(tab.id)
                                }
                            },
                            onClose = { onClose(tab.id) },
                        )
                    }
                }
                items(ungrouped, key = { it.id }) { tab ->
                    TabRowItem(
                        tab = tab,
                        selected = tab.id == activeTabId,
                        selecting = selecting,
                        checked = selected.contains(tab.id),
                        onClick = {
                            if (selecting) {
                                if (!selected.remove(tab.id)) selected.add(tab.id)
                            } else {
                                onSelect(tab.id)
                            }
                        },
                        onClose = { onClose(tab.id) },
                    )
                }
            }
        }
    }

    if (showGroupDialog) {
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            title = { Text(t("Group tabs")) },
            text = {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text(t("Group name")) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = groupName.trim()
                        if (name.isNotEmpty() && selected.isNotEmpty()) {
                            val color = palette[abs(name.hashCode()) % palette.size]
                            onGroupTabs(selected.toList(), name, color)
                        }
                        selected.clear()
                        selecting = false
                        showGroupDialog = false
                    },
                    enabled = groupName.isNotBlank() && selected.isNotEmpty(),
                ) { Text(t("Group")) }
            },
            dismissButton = {
                TextButton(onClick = { showGroupDialog = false }) { Text(t("Cancel")) }
            },
        )
    }
}

@Composable
private fun TabRowItem(
    tab: BrowserTabState,
    selected: Boolean,
    selecting: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = tab.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tab.url.ifBlank { t("New tab page") },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selecting) {
                Checkbox(checked = checked, onCheckedChange = { onClick() })
            } else {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = t("Close tab"))
                }
            }
        }
    }
}
