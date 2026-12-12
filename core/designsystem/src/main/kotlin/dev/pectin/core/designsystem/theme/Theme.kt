package dev.pectin.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

/**
 * Pectin's theme entry point.
 *
 * Uses [MaterialExpressiveTheme] (not the baseline [MaterialTheme]) so the
 * expressive component set and [MotionScheme.expressive] are active for the
 * whole app. Both dark/light and dynamic colour are orthogonal to the
 * "force dark web pages" feature; that one lives in the browser layer.
 */
@Composable
fun PectinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    motionLevel: MotionLevel = MotionLevel.Full,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> PectinDarkColors
        else -> PectinLightColors
    }

    val motionScheme = when (motionLevel) {
        MotionLevel.Full -> MotionScheme.expressive()
        MotionLevel.Reduced, MotionLevel.Off -> MotionScheme.standard()
    }

    CompositionLocalProvider(LocalMotionLevel provides motionLevel) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            typography = PectinTypography,
            shapes = PectinShapes,
            content = content,
        )
    }
}
