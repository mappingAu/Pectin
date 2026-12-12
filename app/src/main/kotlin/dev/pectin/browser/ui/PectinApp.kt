package dev.pectin.browser.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.pectin.browser.ui.newtab.NewTabScreen

@Composable
fun PectinApp() {
    var markExpanded by rememberSaveable { mutableStateOf(false) }

    NewTabScreen(
        markExpanded = markExpanded,
        onToggleMark = { markExpanded = !markExpanded },
    )
}
