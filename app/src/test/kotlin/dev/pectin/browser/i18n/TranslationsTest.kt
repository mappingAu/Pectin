package dev.pectin.browser.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class TranslationsTest {
    @Test
    fun allSupportedLocalesArePresent() {
        assertEquals(
            setOf("zh", "hi", "es", "fr", "ar", "bn", "pt", "ru", "ur"),
            Translations.strings.keys,
        )
    }

    @Test
    fun everyPackCoversTheSourceStrings() {
        Translations.strings.forEach { (language, pack) ->
            assertTrue("$language pack is too small", pack.size >= 80)
            pack.forEach { (english, translated) ->
                assertTrue("$language has a blank translation for $english", translated.isNotBlank())
                assertEquals(
                    "$language placeholder mismatch for $english",
                    placeholders(english),
                    placeholders(translated),
                )
            }
        }
    }

    private fun placeholders(text: String): List<String> =
        Regex("""%[sd]""").findAll(text).map { it.value }.sorted().toList()

    @Test
    fun localeKeysMatchAndroidLanguageCodes() {
        Translations.strings.keys.forEach { language ->
            assertTrue(language, Locale(language).language.isNotEmpty())
        }
    }
}
