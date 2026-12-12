package dev.pectin.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * User-facing motion preference. [Full] maps to M3's expressive motion scheme,
 * [Reduced] to the standard (utilitarian) scheme, [Off] additionally disables
 * app-authored animations that are not driven by the theme.
 */
enum class MotionLevel {
    Full,
    Reduced,
    Off,
}

/** Current motion preference, provided by [PectinTheme]. */
val LocalMotionLevel = staticCompositionLocalOf { MotionLevel.Full }
