package dev.pectin.browser.ui.newtab

import java.util.concurrent.ConcurrentHashMap
import java.net.URL
import java.net.HttpURLConnection
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import dev.pectin.core.data.settings.QuickDialSite
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import android.net.Uri
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asAndroidBitmap
import java.io.FileOutputStream
import java.io.File
import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pectin.browser.i18n.t
import dev.pectin.browser.ui.components.BrowserToolbar
import dev.pectin.core.designsystem.component.PectinMark
import dev.pectin.core.designsystem.component.pectinOrbBrush
import dev.pectin.core.designsystem.component.pectinOrbContentColor
import dev.pectin.core.designsystem.theme.GoogleSansDisplay
import dev.pectin.core.designsystem.theme.MotionLevel
import dev.pectin.core.designsystem.theme.LocalMotionLevel
import kotlinx.coroutines.launch

/**
 * Round-2 new tab page.
 *
 * Composition of M3 Expressive primitives:
 * - [LargeFlexibleTopAppBar] with the morphing Pectin mark as navigation icon.
 * - A contained gradient search field.
 * - [ButtonGroup] shortcuts (bookmarks/history/downloads).
 * - Quick dial orbs with a radial primary gradient on an onPrimary halo, and a
 *   Cookie9Sided morph on press.
 * - [HorizontalFloatingToolbar] with a vibrant FAB for tabs.
 * - Decorative MaterialShapes in the backdrop.
 *
 * It renders zero WebView; the browser engine is wired in the next round.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NewTabScreen(
    quickDialEnabled: Boolean,
    quickDialSites: List<QuickDialSite>,
    onAddQuickDialSite: (QuickDialSite) -> Unit,
    onRemoveQuickDialSite: (String) -> Unit,
    tabCount: Int,
    onNavigate: (String) -> Unit,
    onOpenTabs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onMore: () -> Unit,
    suggestionProviderId: String,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }


    fun preview(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        DecorativeBackdrop(modifier = Modifier.matchParentSize())

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                PectinTopBar(
                    scrollBehavior = scrollBehavior,
                    onSettings = onOpenSettings,
                )
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BrowserToolbar(
                        tabCount = tabCount,
                        canGoBack = false,
                        canGoForward = false,
                        onBack = {},
                        onForward = {},
                        onHome = {},
                        onMore = onMore,
                        onTabs = onOpenTabs,
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 760.dp)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                item {
                                            ExpressiveSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSubmit = { value ->
                                val query = value.trim()
                                if (query.isNotEmpty()) onNavigate(query)
                            },
                            focusRequester = searchFocusRequester,
                            suggestionProviderId = suggestionProviderId,
                        )
                    
                }

                item {
                                            ShortcutButtonGroup(
                            onBookmarks = onOpenBookmarks,
                            onHistory = onOpenHistory,
                            onDownloads = onOpenDownloads,
                        )
                    
                }

                if (quickDialEnabled) {
                    item {
                                                    QuickDialSection(
                                sites = quickDialSites,
                                onOpen = { site -> onNavigate(site.url) },
                                onAdd = onAddQuickDialSite,
                                onRemove = onRemoveQuickDialSite,
                            )
                        
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun SettingsAction(onSettings: () -> Unit) {
    IconButton(onClick = onSettings) {
        Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = t("Settings"),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PectinTopBar(
    scrollBehavior: TopAppBarScrollBehavior,
    onSettings: () -> Unit,
) {
    val compact = LocalConfiguration.current.screenHeightDp < 520
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        subtitleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (compact) {
        TopAppBar(
            title = {
                Text(
                    text = "Pectin",
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                )
            },
            navigationIcon = {
                PectinMark(size = 40.dp)
            },
            actions = {
                SettingsAction(onSettings = onSettings)
            },
            colors = colors,
        )
        return
    }
    val collapsed = scrollBehavior.state.collapsedFraction > 0.5f
    LargeFlexibleTopAppBar(
        title = {
            Text(
                text = "Pectin",
                style = if (collapsed) {
                    MaterialTheme.typography.titleLargeEmphasized
                } else {
                    MaterialTheme.typography.headlineLargeEmphasized
                },
            )
        },
        subtitle = {
            if (!collapsed) {
                Text(
                    text = t("Where to next?"),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        navigationIcon = {
            PectinMark(size = 44.dp)
        },
        actions = {
            SettingsAction(onSettings = onSettings)
        },
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DecorativeBackdrop(modifier: Modifier = Modifier) {
    val cookie = MaterialShapes.Cookie12Sided.toShape()
    val clover = MaterialShapes.Clover4Leaf.toShape()
    val softBurst = MaterialShapes.SoftBurst.toShape()
    Box(modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Box(
            Modifier
                .size(300.dp)
                .offset(x = 220.dp, y = (-110).dp)
                .graphicsLayer { rotationZ = 18f }
                .clip(cookie)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)),
        )
        Box(
            Modifier
                .size(210.dp)
                .offset(x = (-80).dp, y = 430.dp)
                .graphicsLayer { rotationZ = -24f }
                .clip(clover)
                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f)),
        )
        Box(
            Modifier
                .size(330.dp)
                .offset(x = 250.dp, y = 640.dp)
                .graphicsLayer { rotationZ = -12f }
                .clip(softBurst)
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.16f)),
        )
    }
}

@Composable
private fun ExpressiveSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    focusRequester: FocusRequester,
    suggestionProviderId: String,
) {
    val shape = RoundedCornerShape(32.dp)
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(query, focused, suggestionProviderId) {
        if (!focused || query.isBlank() || suggestionProviderId == "off") {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(250)
        suggestions = dev.pectin.browser.search.SuggestionFetcher.fetch(suggestionProviderId, query)
    }
    val submit = {
        keyboard?.hide()
        focusManager.clearFocus()
        onSubmit(query)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(5.dp, shape)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    ),
                )
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { focusRequester.requestFocus() },
                )
                Spacer(Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { focusRequester.requestFocus() },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = t("Search or type a URL"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { submit() }),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                ),
                            ),
                        )
                        .clickable(onClick = submit),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = t("Search"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        if (focused && suggestions.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column {
                    suggestions.forEach { suggestion ->
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onQueryChange(suggestion)
                                    keyboard?.hide()
                                    focusManager.clearFocus()
                                    onSubmit(suggestion)
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutButtonGroup(
    onBookmarks: () -> Unit,
    onHistory: () -> Unit,
    onDownloads: () -> Unit,
) {
    val labels = listOf(t("Bookmarks"), t("History"), t("Downloads"))
    val actions = listOf(onBookmarks, onHistory, onDownloads)
    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            LaunchedEffect(pressed) {
                if (pressed) {
                    pressedIndex = index
                } else if (pressedIndex == index) {
                    pressedIndex = null
                }
            }
            val expanded = pressedIndex == index
            val targetWeight = when {
                pressedIndex == null -> 1f
                expanded -> 1.16f
                else -> 0.92f
            }
            val weight by animateFloatAsState(
                targetValue = targetWeight,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
                label = "shortcut-weight",
            )
            val corner by animateDpAsState(
                targetValue = if (expanded) 16.dp else 24.dp,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 480f),
                label = "shortcut-corner",
            )
            Surface(
                modifier = Modifier
                    .weight(weight)
                    .height(48.dp),
                shape = RoundedCornerShape(corner),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(corner))
                        .clickable(
                            interactionSource = source,
                            indication = ripple(),
                            onClick = actions[index],
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun QuickDialSection(
    sites: List<QuickDialSite>,
    onOpen: (QuickDialSite) -> Unit,
    onAdd: (QuickDialSite) -> Unit,
    onRemove: (String) -> Unit,
) {
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<QuickDialSite?>(null) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 600.dp) 8 else 4
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = t("Quick dial"),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showAdd = true }) { Text(t("Add")) }
            }
            Text(
                text = t("Long-press an icon to remove it. Favicons load from the site."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val cells = sites + listOf<QuickDialSite?>(null)
            cells.chunked(columns).forEachIndexed { rowIndex, rowSites ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowSites.forEachIndexed { index, site ->
                        if (site == null) {
                            AddQuickDialOrb(
                                modifier = Modifier.weight(1f),
                                onClick = { showAdd = true },
                            )
                        } else {
                            QuickDialOrb(
                                site = site,
                                index = rowIndex * columns + index,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpen(site) },
                                onLongClick = { pendingRemove = site },
                            )
                        }
                    }
                    repeat(columns - rowSites.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddQuickDialDialog(
            onDismiss = { showAdd = false },
            onAdd = { site ->
                onAdd(site)
                showAdd = false
            },
        )
    }

    pendingRemove?.let { site ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(t("Remove quick dial?")) },
            text = { Text(t("Remove %s from the home page.", site.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemove(site.url)
                        pendingRemove = null
                    },
                ) { Text(t("Remove")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(t("Cancel")) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun QuickDialOrb(
    site: QuickDialSite,
    index: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val favicon = rememberFavicon(site.url)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .shadow(2.dp, CircleShape)
                .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(pectinOrbBrush())
                    .combinedClickable(
                        onClickLabel = t("Open %s", site.title),
                        onLongClickLabel = t("Remove %s", site.title),
                        onClick = onClick,
                        onLongClick = onLongClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (favicon != null) {
                    Image(
                        bitmap = favicon,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    )
                } else {
                    Text(
                        text = site.title.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        ),
                        color = pectinOrbContentColor(),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = site.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddQuickDialOrb(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = t("Add quick dial"),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = t("Add"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AddQuickDialDialog(
    onDismiss: () -> Unit,
    onAdd: (QuickDialSite) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    val normalizedUrl = normalizeQuickDialUrl(url)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Add quick dial")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(t("Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(t("URL")) },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = normalizedUrl ?: return@TextButton
                    onAdd(QuickDialSite(title.trim(), target))
                },
                enabled = title.isNotBlank() && normalizedUrl != null,
            ) { Text(t("Add")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Cancel")) }
        },
    )
}

private fun normalizeQuickDialUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val candidate = if (trimmed.startsWith("http://", true) ||
        trimmed.startsWith("https://", true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
    return candidate.takeIf { Uri.parse(it).host != null }
}

@Composable
private fun rememberFavicon(url: String): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val host = remember(url) { runCatching { Uri.parse(url).host }.getOrNull() }
    val state = produceState<ImageBitmap?>(initialValue = host?.let { faviconCache[it] }, host) {
        if (host == null || faviconCache.containsKey(host) || faviconMisses.contains(host)) {
            return@produceState
        }
        val cached = withContext(Dispatchers.IO) { readFaviconFromDisk(context, host) }
        if (cached != null) {
            faviconCache[host] = cached
            value = cached
            return@produceState
        }
        val bitmap = withContext(Dispatchers.IO) { loadFavicon(context, host) }
        if (bitmap != null) {
            faviconCache[host] = bitmap
            value = bitmap
        } else {
            faviconMisses.add(host)
        }
    }
    return state.value
}

private fun faviconFile(context: Context, host: String): File {
    val safe = host.replace(Regex("[^a-z0-9.-]"), "_")
    return File(File(context.filesDir, "favicons"), "$safe.png")
}

private fun readFaviconFromDisk(context: Context, host: String): ImageBitmap? {
    val file = faviconFile(context, host)
    if (!file.isFile) return null
    return runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
}

private fun writeFaviconToDisk(context: Context, host: String, bitmap: ImageBitmap) {
    val file = faviconFile(context, host)
    val dir = file.parentFile ?: return
    if (!dir.exists() && !dir.mkdirs()) return
    val temp = File(dir, "${file.name}.tmp")
    runCatching {
        FileOutputStream(temp).use { out ->
            bitmap.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        if (file.exists()) file.delete()
        temp.renameTo(file)
    }.onFailure { temp.delete() }
}

private val faviconCache = ConcurrentHashMap<String, ImageBitmap>()
private val faviconMisses = ConcurrentHashMap.newKeySet<String>()

private fun loadFavicon(context: Context, host: String): ImageBitmap? {
    val candidates = listOf(
        "https://$host/favicon.ico",
        "https://www.google.com/s2/favicons?sz=128&domain=$host",
        "https://icons.duckduckgo.com/ip3/$host.ico",
    )
    for (candidate in candidates) {
        val connection = runCatching {
            URL(candidate).openConnection() as HttpURLConnection
        }.getOrNull() ?: continue
        try {
            connection.connectTimeout = 4_000
            connection.readTimeout = 4_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Pectin/1.2.1")
            val bitmap = connection.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
            if (bitmap != null) {
                val image = bitmap.asImageBitmap()
                writeFaviconToDisk(context, host, image)
                return image
            }
        } catch (_: Exception) {
            // Try the next favicon source.
        } finally {
            connection.disconnect()
        }
    }
    return null
}
