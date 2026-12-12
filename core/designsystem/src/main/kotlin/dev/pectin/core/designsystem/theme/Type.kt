package dev.pectin.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.pectin.core.designsystem.R

/**
 * Two optical sizes of Google Sans Flex (SIL OFL 1.1):
 * - [GoogleSansDisplay] is instantiated at opsz 48 for large display/headline text.
 * - [GoogleSansText] is instantiated at opsz 14 for UI/body text.
 *
 * Google Sans Text is not published as a separate OFL file; Google Sans Flex's `opsz`
 * axis is the same design at text optical size. Web page content keeps the site's
 * own fonts — these families are only used by Pectin's Compose UI.
 */
val GoogleSansDisplay: FontFamily = FontFamily(
    Font(R.font.google_sans_display_regular, FontWeight.Normal),
    Font(R.font.google_sans_display_medium, FontWeight.Medium),
    Font(R.font.google_sans_display_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_display_bold, FontWeight.Bold),
)

val GoogleSansText: FontFamily = FontFamily(
    Font(R.font.google_sans_text_regular, FontWeight.Normal),
    Font(R.font.google_sans_text_medium, FontWeight.Medium),
    Font(R.font.google_sans_text_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_text_bold, FontWeight.Bold),
)

private fun TextStyle.display(): TextStyle = copy(fontFamily = GoogleSansDisplay)

private fun TextStyle.text(): TextStyle = copy(fontFamily = GoogleSansText)

internal val PectinTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.display(),
        displayMedium = base.displayMedium.display(),
        displaySmall = base.displaySmall.display(),
        headlineLarge = base.headlineLarge.display(),
        headlineMedium = base.headlineMedium.display(),
        headlineSmall = base.headlineSmall.display(),
        titleLarge = base.titleLarge.text(),
        titleMedium = base.titleMedium.text(),
        titleSmall = base.titleSmall.text(),
        bodyLarge = base.bodyLarge.text(),
        bodyMedium = base.bodyMedium.text(),
        bodySmall = base.bodySmall.text(),
        labelLarge = base.labelLarge.text(),
        labelMedium = base.labelMedium.text(),
        labelSmall = base.labelSmall.text(),
        displayLargeEmphasized = base.displayLargeEmphasized.display(),
        displayMediumEmphasized = base.displayMediumEmphasized.display(),
        displaySmallEmphasized = base.displaySmallEmphasized.display(),
        headlineLargeEmphasized = base.headlineLargeEmphasized.display(),
        headlineMediumEmphasized = base.headlineMediumEmphasized.display(),
        headlineSmallEmphasized = base.headlineSmallEmphasized.display(),
        titleLargeEmphasized = base.titleLargeEmphasized.text(),
        titleMediumEmphasized = base.titleMediumEmphasized.text(),
        titleSmallEmphasized = base.titleSmallEmphasized.text(),
        bodyLargeEmphasized = base.bodyLargeEmphasized.text(),
        bodyMediumEmphasized = base.bodyMediumEmphasized.text(),
        bodySmallEmphasized = base.bodySmallEmphasized.text(),
        labelLargeEmphasized = base.labelLargeEmphasized.text(),
        labelMediumEmphasized = base.labelMediumEmphasized.text(),
        labelSmallEmphasized = base.labelSmallEmphasized.text(),
    )
}
