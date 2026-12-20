package dev.pectin.browser.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import kotlinx.coroutines.delay
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlin.math.abs
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.pectin.browser.i18n.t
import dev.pectin.browser.ui.components.BrowserToolbar
import dev.pectin.core.browser.BrowserTabState
import dev.pectin.core.browser.PageError
import dev.pectin.core.browser.PageErrorType
import dev.pectin.core.designsystem.component.pectinOrbBrush
import dev.pectin.core.designsystem.component.pectinOrbContentColor
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout

@Composable
fun BrowserScreen(
    tab: BrowserTabState,
    tabs: List<BrowserTabState>,
    tabCount: Int,
    showTabBar: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    swipeTabsEnabled: Boolean,
    suggestionProviderId: String,
    onPreviousTab: () -> Unit,
    onNextTab: () -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onTabs: () -> Unit,
    onMore: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onRetry: (String) -> Unit,
    isBookmarked: Boolean,
    onBookmarkClick: () -> Unit,
    floatingToolbar: Boolean,
    safariLayoutEnabled: Boolean,
    collapseAddressBar: Boolean,
    collapseBottomBar: Boolean,
    webViewProvider: (String) -> WebView,
) {
    val addressFocusRequester = remember { FocusRequester() }
    val webView = remember(tab.id) { webViewProvider(tab.id) }
    var findVisible by rememberSaveable(tab.id) { mutableStateOf(false) }
    var findQuery by rememberSaveable(tab.id) { mutableStateOf("") }
    var findActive by remember(tab.id) { mutableStateOf(0) }
    var findTotal by remember(tab.id) { mutableStateOf(0) }
    var chromeHidden by rememberSaveable(tab.id) { mutableStateOf(false) }

    DisposableEffect(webView) {
        webView.setFindListener { active, total, done ->
            if (done) {
                findActive = active
                findTotal = total
            }
        }
        webView.setOnScrollChangeListener { _, _, y, _, oldY ->
            val dy = y - oldY
            if (y <= 0) {
                chromeHidden = false
            } else if (dy > 12) {
                chromeHidden = true
            } else if (dy < -12) {
                chromeHidden = false
            }
        }
        onDispose {
            webView.setFindListener(null)
            webView.setOnScrollChangeListener(null as View.OnScrollChangeListener?)
            webView.clearMatches()
        }
    }

    LaunchedEffect(findVisible, findQuery) {
        if (!findVisible || findQuery.isBlank()) {
            webView.clearMatches()
            findActive = 0
            findTotal = 0
            return@LaunchedEffect
        }
        delay(220)
        webView.findAllAsync(findQuery)
    }

    BackHandler(enabled = findVisible) {
        findVisible = false
        webView.clearMatches()
    }

    val pageBackground = MaterialTheme.colorScheme.surface
    // Surface only while a navigation is in flight. Once the page is loaded,
    // WebView's default white canvas is restored so transparent pages keep
    // readable black text instead of inheriting the dark surface.
    val webViewBackground = if (tab.isLoading) pageBackground else Color.White
    Scaffold(
        containerColor = pageBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                if (safariLayoutEnabled) {
                    SafariBrowserBar(
                        tab = tab,
                        focusRequester = addressFocusRequester,
                        onNavigate = onNavigate,
                        onReload = onReload,
                        onStop = onStop,
                        onBack = onBack,
                        onMore = onMore,
                        onTabs = onTabs,
                        tabCount = tabCount,
                        suggestionProviderId = suggestionProviderId,
                    )
                } else {
                    AnimatedVisibility(
                        visible = !(collapseAddressBar && chromeHidden),
                        enter = slideInVertically { -it },
                        exit = slideOutVertically { -it },
                    ) {
                        BrowserAddressBar(
                            tab = tab,
                            focusRequester = addressFocusRequester,
                            onNavigate = onNavigate,
                            onReload = onReload,
                            onStop = onStop,
                            isBookmarked = isBookmarked,
                            onBookmarkClick = onBookmarkClick,
                            onFind = { findVisible = !findVisible },
                            suggestionProviderId = suggestionProviderId,
                        )
                    }
                }
                if (showTabBar && tabs.size > 1) {
                    BrowserTabBar(
                        tabs = tabs,
                        activeTabId = tab.id,
                        onSelect = onSelectTab,
                        onClose = onCloseTab,
                    )
                }
                if (findVisible) {
                    FindInPageBar(
                        query = findQuery,
                        active = findActive,
                        total = findTotal,
                        onQueryChange = { findQuery = it },
                        onPrevious = { webView.findNext(false) },
                        onNext = { webView.findNext(true) },
                        onClose = {
                            findVisible = false
                            webView.clearMatches()
                        },
                    )
                }
            }
        },
        bottomBar = {
            if (!floatingToolbar && !safariLayoutEnabled) {
                BrowserBottomToolbar(
                    tab = tab,
                    tabCount = tabCount,
                    onBack = onBack,
                    onForward = onForward,
                    onHome = onHome,
                    onMore = onMore,
                    onTabs = onTabs,
                    swipeTabsEnabled = swipeTabsEnabled,
                    onPreviousTab = onPreviousTab,
                    onNextTab = onNextTab,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(pageBackground),
        ) {
            androidx.compose.runtime.key(tab.id) {
                AndroidView(
                    factory = { context ->
                        // WebView must be hosted in an Android layout container
                        // inside Compose. Returning the WebView directly from
                        // AndroidView makes CSS viewport units (vh) resolve to
                        // 0 on some pages, breaking `max-height:90vh` dialogs.
                        FrameLayout(context).apply {
                            setBackgroundColor(webViewBackground.toArgb())
                            addView(
                                webView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    update = { container ->
                        if (webView.parent !== container) {
                            (webView.parent as? ViewGroup)?.removeView(webView)
                            container.addView(
                                webView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                        container.setBackgroundColor(webViewBackground.toArgb())
                        webView.setBackgroundColor(webViewBackground.toArgb())
                    },
                )
            }
            AnimatedVisibility(
                visible = tab.error != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                tab.error?.let { error ->
                    BrowserErrorPage(
                        error = error,
                        onRetry = { onRetry(tab.id) },
                        onNewTab = onHome,
                    )
                }
            }
            if (floatingToolbar && !safariLayoutEnabled) {
                AnimatedVisibility(
                    visible = !(collapseBottomBar && chromeHidden),
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    BrowserBottomToolbar(
                        tab = tab,
                        tabCount = tabCount,
                        onBack = onBack,
                        onForward = onForward,
                        onHome = onHome,
                        onMore = onMore,
                        onTabs = onTabs,
                        swipeTabsEnabled = swipeTabsEnabled,
                        onPreviousTab = onPreviousTab,
                        onNextTab = onNextTab,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowserTabBar(
    tabs: List<BrowserTabState>,
    activeTabId: String,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(tabs, key = { it.id }) { item ->
            val selected = item.id == activeTabId
            Surface(
                onClick = { onSelect(item.id) },
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(18.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.displayTitle,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 150.dp),
                    )
                    IconButton(
                        onClick = { onClose(item.id) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = t("Close tab"),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    active: Int,
    total: Int,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text(t("Find in page")) },
                singleLine = true,
            )
            Text(
                text = if (total > 0) "${active.coerceAtLeast(1)}/$total" else t("No matches"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            IconButton(onClick = onPrevious, enabled = total > 0) {
                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = t("Previous match"))
            }
            IconButton(onClick = onNext, enabled = total > 0) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = t("Next match"))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = t("Close"))
            }
        }
    }
}

@Composable
private fun SafariBrowserBar(
    tab: BrowserTabState,
    focusRequester: FocusRequester,
    onNavigate: (String) -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit,
    onMore: () -> Unit,
    onTabs: () -> Unit,
    tabCount: Int,
    suggestionProviderId: String,
) {
    var input by rememberSaveable(tab.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(tab.url))
    }
    var focused by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(tab.url) {
        if (!focused) input = TextFieldValue(tab.url)
    }
    LaunchedEffect(focused) {
        if (focused) {
            withFrameNanos { }
            input = input.copy(selection = TextRange(0, input.text.length))
        }
    }
    LaunchedEffect(input.text, focused, suggestionProviderId) {
        if (!focused || input.text.isBlank() || suggestionProviderId == "off") {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(250)
        suggestions = dev.pectin.browser.search.SuggestionFetcher.fetch(
            suggestionProviderId,
            input.text,
        )
    }
    val submit = {
        val target = input.text.trim()
        if (target.isNotEmpty()) {
            focused = false
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onNavigate(target)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onBack,
                enabled = tab.canGoBack,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = t("Back"),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onMore, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Outlined.Menu,
                            contentDescription = t("More"),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { submit() }),
                    )
                    if (tab.isLoading) {
                        IconButton(onClick = onStop, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = t("Stop loading"),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        IconButton(onClick = onReload, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = t("Reload"),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
            Surface(
                onClick = onTabs,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (tabCount > 99) "99+" else tabCount.coerceAtLeast(1).toString(),
                        style = MaterialTheme.typography.titleMedium,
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
                                    input = TextFieldValue(suggestion)
                                    focused = false
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                    onNavigate(suggestion)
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
private fun BrowserBottomToolbar(
    tab: BrowserTabState,
    tabCount: Int,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onMore: () -> Unit,
    onTabs: () -> Unit,
    swipeTabsEnabled: Boolean,
    onPreviousTab: () -> Unit,
    onNextTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val swipeModifier = if (swipeTabsEnabled) {
        Modifier.pointerInput(tab.id) {
            var total = 0f
            val threshold = with(density) { 72.dp.toPx() }
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onHorizontalDrag = { _, dragAmount -> total += dragAmount },
                onDragEnd = {
                    if (abs(total) > threshold) {
                        if (total > 0) onPreviousTab() else onNextTab()
                    }
                },
            )
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BrowserToolbar(
            modifier = swipeModifier,
            tabCount = tabCount,
            canGoBack = tab.canGoBack,
            canGoForward = tab.canGoForward,
            onBack = onBack,
            onForward = onForward,
            onHome = onHome,
            onMore = onMore,
            onTabs = onTabs,
        )
    }
}

@Composable
private fun BrowserAddressBar(
    tab: BrowserTabState,
    focusRequester: FocusRequester,
    onNavigate: (String) -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    isBookmarked: Boolean,
    onBookmarkClick: () -> Unit,
    onFind: () -> Unit,
    suggestionProviderId: String,
) {
    var input by rememberSaveable(tab.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(tab.url))
    }
    var focused by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(tab.url) {
        if (!focused) input = TextFieldValue(tab.url)
    }
    LaunchedEffect(focused) {
        if (focused) {
            // The tap that focused the field positions the cursor after this
            // frame; select all on the next frame so typing replaces the URL.
            withFrameNanos { }
            input = input.copy(selection = TextRange(0, input.text.length))
        }
    }

    LaunchedEffect(input.text, focused, suggestionProviderId) {
        if (!focused || input.text.isBlank() || suggestionProviderId == "off") {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(250)
        suggestions = dev.pectin.browser.search.SuggestionFetcher.fetch(
            suggestionProviderId,
            input.text,
        )
    }

    val submit = {
        val target = input.text.trim()
        if (target.isNotEmpty()) {
            focused = false
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onNavigate(target)
        }
    }
    val secure = tab.url.startsWith("https://", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Box(Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
            Box(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                Icon(
                    imageVector = if (secure) Icons.Outlined.Lock else Icons.Outlined.Search,
                    contentDescription = if (secure) t("Secure connection") else t("Address"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (input.text.isEmpty()) {
                        Text(
                            text = t("Search or type a URL"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { state ->
                                focused = state.isFocused
                            },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { submit() }),
                    )
                }
                if (!focused) {
                    IconButton(
                        onClick = onFind,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = t("Find in page"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onBookmarkClick,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = if (isBookmarked) {
                                t("Remove bookmark")
                            } else {
                                t("Bookmark this page")
                            },
                            tint = if (isBookmarked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                if (focused && input.text.isNotBlank()) {
                    IconButton(onClick = submit, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = t("Go"),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else if (tab.isLoading) {
                    IconButton(onClick = onStop, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = t("Stop loading"))
                    }
                } else {
                    IconButton(onClick = onReload, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = t("Reload"))
                    }
                }
                }
            }
        }
            if (tab.isLoading) {
                LinearProgressIndicator(
                    progress = { tab.progress.coerceIn(0, 100) / 100f },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 1.dp)
                        .padding(horizontal = 26.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(percent = 50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f),
                )
            }
        }
        if (focused && suggestions.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    suggestions.forEach { suggestion ->
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    input = TextFieldValue(suggestion)
                                    focused = false
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                    onNavigate(suggestion)
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BrowserErrorPage(
    error: PageError,
    onRetry: () -> Unit,
    onNewTab: () -> Unit,
) {
    val (title, message) = when (error.type) {
        PageErrorType.Offline -> t("You're offline") to
            t("Check your connection, then try loading this page again.")
        PageErrorType.Dns -> t("Can't find that site") to
            t("The address couldn't be resolved. Check the URL or your network.")
        PageErrorType.Timeout -> t("This site took too long") to
            t("The server didn't respond in time. Try again in a moment.")
        PageErrorType.Ssl -> t("This connection isn't private") to
            t("Pectin blocked a certificate that failed validation. Your data was not sent.")
        PageErrorType.Http -> t("The page returned an error") to
            t("The server responded with HTTP %d. Try again or open another page.", error.code)
        PageErrorType.Renderer -> t("The page renderer stopped") to
            t("The page can be recovered. Reload it, or open a new tab.")
        PageErrorType.Unknown -> t("This page couldn't be loaded") to
            if (error.code != 0) t("Error %d: %s", error.code, error.description) else t("Unknown error.")
    }
    val errorCode = when {
        error.type == PageErrorType.Http && error.code > 0 -> "HTTP ${error.code}"
        error.description.startsWith("net::") -> error.description.removePrefix("net::")
        error.code != 0 -> "ERR_${error.code}"
        else -> "ERR_UNKNOWN"
    }
    val shape = MaterialShapes.Cookie9Sided.toShape()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
                    .padding(7.dp)
                    .background(pectinOrbBrush(), shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (error.type == PageErrorType.Ssl) {
                        Icons.Outlined.Lock
                    } else {
                        Icons.Outlined.Warning
                    },
                    contentDescription = null,
                    tint = pectinOrbContentColor(),
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = errorCode,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (error.url.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = error.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = onRetry) {
                Icon(Icons.Outlined.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(t("Try again"))
            }
            TextButton(onClick = onNewTab) {
                Text(t("Open a new tab"))
            }
        }
    }
}
