package dev.pectin.browser.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * Tiny runtime translation layer for the hand-written UI strings. Android
 * resources would be the usual choice, but this keeps all ten language packs
 * in one auditable table without threading a string resource id through every
 * composable.
 */
object I18n {
    @Composable
    fun t(english: String, vararg args: Any): String {
        val language = LocalConfiguration.current.locales[0].language
        return translate(language, english, *args)
    }

    fun tr(context: Context, english: String, vararg args: Any): String {
        val language = context.resources.configuration.locales[0].language
        return translate(language, english, *args)
    }

    private fun translate(language: String, english: String, vararg args: Any): String {
        val translated = Translations.strings[language]?.get(english) ?: english
        return if (args.isEmpty()) {
            translated
        } else {
            runCatching { String.format(Locale.getDefault(), translated, *args) }
                .getOrDefault(translated)
        }
    }
}


/** Convenience import for composables: `import dev.pectin.browser.i18n.t`. */
@Composable
fun t(english: String, vararg args: Any): String = I18n.t(english, *args)
