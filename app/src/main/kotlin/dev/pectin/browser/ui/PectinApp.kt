package dev.pectin.browser.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.pectin.browser.ui.newtab.NewTabScreen

@Composable
fun PectinApp() {
    var adBlockEnabled by rememberSaveable { mutableStateOf(true) }
    var markExpanded by rememberSaveable { mutableStateOf(false) }

    NewTabScreen(
        adBlockEnabled = adBlockEnabled,
        onAdBlockChange = { adBlockEnabled = it },
        markExpanded = markExpanded,
        onToggleMark = { markExpanded = !markExpanded },
    )
}
