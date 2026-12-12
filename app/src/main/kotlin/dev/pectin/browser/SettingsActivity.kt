package dev.pectin.browser

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.pectin.browser.ui.settings.SettingsHomeScreen
import dev.pectin.core.designsystem.theme.PectinTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PectinTheme {
                SettingsHomeScreen(
                    onOpenSection = { section ->
                        startActivity(
                            Intent(this, SettingsSubActivity::class.java)
                                .putExtra(SettingsSubActivity.EXTRA_SECTION, section.name),
                        )
                    },
                    onBack = { finish() },
                )
            }
        }
    }
}
