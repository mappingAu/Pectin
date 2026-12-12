package dev.pectin.browser.ui.newtab

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toPath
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import dev.pectin.browser.ui.components.BrowserToolbar
import dev.pectin.core.designsystem.component.MorphingMark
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
    onQuickDialEnabledChange: (Boolean) -> Unit,
    markExpanded: Boolean,
    onToggleMark: () -> Unit,
    tabCount: Int,
    onNavigate: (String) -> Unit,
    onOpenTabs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val motionLevel = LocalMotionLevel.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    var contentVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { contentVisible = true }

    fun preview(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        DecorativeBackdrop(
            modifier = Modifier.matchParentSize(),
            animate = motionLevel == MotionLevel.Full,
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                PectinTopBar(
                    scrollBehavior = scrollBehavior,
                    markExpanded = markExpanded,
                    onToggleMark = onToggleMark,
                    onSettings = { preview("Settings arrive with the full P0 shell.") },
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
                        onSearch = { searchFocusRequester.requestFocus() },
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
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(durationMillis = 320, delayMillis = 40)) +
                            slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = 360f,
                                ),
                                initialOffsetY = { it / 8 },
                            ),
                    ) {
                        ExpressiveSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSubmit = {
                                val query = searchQuery.trim()
                                if (query.isNotEmpty()) onNavigate(query)
                            },
                            focusRequester = searchFocusRequester,
                        )
                    }
                }

                item {
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(durationMillis = 320, delayMillis = 100)) +
                            slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = 360f,
                                ),
                                initialOffsetY = { it / 8 },
                            ),
                    ) {
                        ShortcutButtonGroup(
                            onBookmarks = onOpenBookmarks,
                            onHistory = onOpenHistory,
                            onDownloads = { preview("Downloads arrive with the download service.") },
                        )
                    }
                }

                item {
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(durationMillis = 320, delayMillis = 180)) +
                            slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = 360f,
                                ),
                                initialOffsetY = { it / 8 },
                            ),
                    ) {
                        AnimatedContent(
                            targetState = quickDialEnabled,
                            transitionSpec = {
                                (
                                    fadeIn(tween(durationMillis = 260)) +
                                        slideInVertically(
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = 420f,
                                            ),
                                            initialOffsetY = { it / 5 },
                                        )
                                    ) togetherWith (
                                    fadeOut(tween(durationMillis = 150)) +
                                        slideOutVertically(
                                            animationSpec = tween(durationMillis = 150),
                                            targetOffsetY = { -it / 8 },
                                        )
                                    )
                            },
                            label = "quick-dial-toggle",
                        ) { enabled ->
                            if (enabled) {
                                QuickDialSection(
                                    onOpen = { site -> onNavigate(site.url) },
                                    animate = motionLevel != MotionLevel.Off,
                                    onDisable = { onQuickDialEnabledChange(false) },
                                )
                            } else {
                                QuickDialOffCard(
                                    onEnable = { onQuickDialEnabledChange(true) },
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsAction(onSettings: () -> Unit) {
    var taps by rememberSaveable { mutableStateOf(0) }
    val rotation by animateFloatAsState(
        targetValue = taps * 360f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 380f),
        label = "settings-rotation",
    )
    IconButton(
        onClick = {
            taps += 1
            onSettings()
        },
    ) {
        Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = "Settings",
            modifier = Modifier.graphicsLayer { rotationZ = rotation },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PectinTopBar(
    scrollBehavior: TopAppBarScrollBehavior,
    markExpanded: Boolean,
    onToggleMark: () -> Unit,
    onSettings: () -> Unit,
) {
    val compact = LocalConfiguration.current.screenHeightDp < 520
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                MorphingMark(
                    expanded = markExpanded,
                    onToggle = onToggleMark,
                    size = 40.dp,
                )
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
                    text = "Where to next?",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        navigationIcon = {
            MorphingMark(
                expanded = markExpanded,
                onToggle = onToggleMark,
                size = 44.dp,
            )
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
private fun DecorativeBackdrop(
    modifier: Modifier = Modifier,
    animate: Boolean,
) {
    val cookie = MaterialShapes.Cookie12Sided.toShape()
    val clover = MaterialShapes.Clover4Leaf.toShape()
    val softBurst = MaterialShapes.SoftBurst.toShape()
    val drift = if (animate) {
        val transition = rememberInfiniteTransition(label = "backdrop-ambient")
        val value by transition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "backdrop-drift",
        )
        value
    } else {
        0f
    }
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
                .graphicsLayer {
                    rotationZ = 18f + drift
                    scaleX = 1.02f
                    scaleY = 1.02f
                }
                .clip(cookie)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)),
        )
        Box(
            Modifier
                .size(210.dp)
                .offset(x = (-80).dp, y = 430.dp)
                .graphicsLayer { rotationZ = -24f + drift * 0.6f }
                .clip(clover)
                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f)),
        )
        Box(
            Modifier
                .size(330.dp)
                .offset(x = 250.dp, y = 640.dp)
                .graphicsLayer { rotationZ = -12f + drift * 0.35f }
                .clip(softBurst)
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.16f)),
        )
    }
}

@Composable
private fun ExpressiveSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateFloatAsState(
        targetValue = if (pressed) 24f else 32f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "search-corner",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 600f),
        label = "search-scale",
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (pressed) 10f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "search-arrow-rotation",
    )
    val shape = RoundedCornerShape(corner.dp)
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val submit = {
        keyboard?.hide()
        focusManager.clearFocus()
        onSubmit()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                    ) { focusRequester.requestFocus() },
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search or type a URL",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    interactionSource = interactionSource,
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
                    .graphicsLayer { rotationZ = arrowRotation }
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
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ShortcutButtonGroup(
    onBookmarks: () -> Unit,
    onHistory: () -> Unit,
    onDownloads: () -> Unit,
) {
    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        clickableItem(
            onClick = onBookmarks,
            label = "Bookmarks",
            weight = 1f,
        )
        clickableItem(
            onClick = onHistory,
            label = "History",
            weight = 1f,
        )
        clickableItem(
            onClick = onDownloads,
            label = "Downloads",
            weight = 1f,
        )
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickDialOffCard(onEnable: () -> Unit) {
    val shape = MaterialShapes.Cookie9Sided.toShape()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .shadow(3.dp, CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
                        .padding(5.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(shape)
                            .background(pectinOrbBrush()),
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Quick dial is off",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Keep your home page quiet. Turn it on when you want your favourite sites one tap away.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FilledTonalButton(onClick = onEnable) {
                Text("Turn on quick dial")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickDialSection(
    onOpen: (QuickSite) -> Unit,
    animate: Boolean,
    onDisable: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 600.dp) 8 else 4
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Quick dial",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDisable) {
                    Text("Turn off")
                }
            }
            quickSites.chunked(columns).forEachIndexed { rowIndex, rowSites ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowSites.forEachIndexed { index, site ->
                        QuickDialOrb(
                            site = site,
                            index = rowIndex * columns + index,
                            animate = animate,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpen(site) },
                        )
                    }
                    repeat(columns - rowSites.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickDialOrb(
    site: QuickSite,
    index: Int,
    animate: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "quick-dial-morph-${site.label}",
    )
    val shape = remember(morph, progress) { MorphPathShape(morph, progress) }
    val indication = LocalIndication.current
    var appeared by rememberSaveable { mutableStateOf(!animate) }
    LaunchedEffect(site.label) {
        if (animate) {
            kotlinx.coroutines.delay(index * 28L)
            appeared = true
        }
    }
    val appear by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 320f),
        label = "quick-dial-appear-${site.label}",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = appear
                translationY = (1f - appear) * 24f
                val scale = 0.85f + 0.15f * appear
                scaleX = scale
                scaleY = scale
            },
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
                    .clip(shape)
                    .background(pectinOrbBrush())
                    .clickable(
                        interactionSource = interactionSource,
                        indication = indication,
                        onClickLabel = "Open ${site.label}",
                        onClick = onClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = site.mark,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = GoogleSansDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (site.mark.length > 2) 14.sp else 18.sp,
                    ),
                    color = pectinOrbContentColor(),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = site.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class MorphPathShape(
    private val morph: Morph,
    private val progress: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        morph.toPath(progress = progress, path = path)
        val bounds = path.getBounds()
        if (bounds.width > 0f && bounds.height > 0f) {
            val scale = minOf(size.width / bounds.width, size.height / bounds.height)
            val dx = (size.width - bounds.width * scale) / 2f - bounds.left * scale
            val dy = (size.height - bounds.height * scale) / 2f - bounds.top * scale
            path.transform(
                Matrix().apply {
                    translate(dx, dy)
                    scale(scale, scale)
                },
            )
        }
        return Outline.Generic(path)
    }
}
