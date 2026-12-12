package dev.pectin.browser

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.pectin.browser.ui.PectinApp
import dev.pectin.core.designsystem.theme.PectinTheme

class MainActivity : ComponentActivity() {
    private var launchUrl by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val darkMode = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        enableEdgeToEdge(
            statusBarStyle = if (darkMode) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
            navigationBarStyle = if (darkMode) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            launchUrl = intent?.urlFromViewIntent()
        }
        setContent {
            PectinTheme {
                PectinApp(
                    initialUrl = launchUrl,
                    onInitialUrlConsumed = { launchUrl = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.urlFromViewIntent()?.let { launchUrl = it }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        (application as PectinApplication).browserEngine.onTrimMemory(level)
    }

    override fun onPause() {
        super.onPause()
        (application as PectinApplication).browserEngine.pauseAll()
    }

    override fun onResume() {
        super.onResume()
        (application as PectinApplication).browserEngine.resumeAll()
    }

    override fun onDestroy() {
        if (isFinishing) {
            (application as PectinApplication).browserEngine.destroyAll()
        }
        super.onDestroy()
    }

    private fun Intent.urlFromViewIntent(): String? {
        if (action != Intent.ACTION_VIEW) return null
        val uri = data ?: return null
        return uri.toString().takeIf { it.isNotBlank() }
    }
}
