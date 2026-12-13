package dev.pectin.core.adblock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FilterEngineTest {
    private fun rules(vararg lines: String): FilterRules {
        val acc = FilterAccumulator()
        lines.forEach(acc::add)
        return acc.build()
    }

    @Test
    fun hostRuleBlocksDomainAndSubdomains() {
        val r = rules("||ads.example.com^", "||tracker.example.net^")
        assertTrue(r.shouldBlock("https://ads.example.com/banner.png"))
        assertTrue(r.shouldBlock("https://sub.ads.example.com/banner.png"))
        assertFalse(r.shouldBlock("https://example.com/"))
        assertTrue(r.shouldBlock("https://tracker.example.net/pixel"))
    }

    @Test
    fun exceptionWinsOverBlock() {
        val r = rules("||example.com^", "@@||safe.example.com^")
        assertTrue(r.shouldBlock("https://ads.example.com/x"))
        assertFalse(r.shouldBlock("https://safe.example.com/x"))
        assertFalse(r.shouldBlock("https://sub.safe.example.com/x"))
    }

    @Test
    fun cosmeticRulesAreDomainScopedOnly() {
        val r = rules("##.generic-ad", "news.example##.promo", "##+js(nowebrtc)")
        val css = r.cosmeticCss("https://news.example/story")
        assertFalse(css.contains(".generic-ad"))
        assertTrue(css.contains(".promo"))
        assertFalse(css.contains("+js"))
        assertFalse(r.cosmeticCss("https://other.example").contains(".promo"))
    }

    @Test
    fun bundledFiltersParseIntoRealRules() {
        val dir = listOf(
            File("src/main/assets/filters"),
            File("core/adblock/src/main/assets/filters"),
        ).firstOrNull { it.isDirectory } ?: error("filter assets not found")
        val acc = FilterAccumulator()
        listOf(
            "easylist.txt",
            "easyprivacy.txt",
            "ublock-filters.txt",
            "ublock-badware.txt",
        ).forEach { name ->
            File(dir, name).bufferedReader().useLines { lines ->
                lines.forEach(acc::add)
            }
        }
        val rules = acc.build()
        assertTrue("network rules", rules.networkRuleCount > 5_000)
        assertTrue("cosmetic rules", rules.cosmeticRuleCount > 500)
        assertTrue(rules.shouldBlock("https://doubleclick.com/pixel"))
        assertFalse(rules.shouldBlock("https://example.com/"))
    }

    @Test
    fun pathRulesAreHostScopedAndExceptionsWin() {
        val r = rules(
            "/ads/banner",
            "||example.com/tracker/",
            "@@||example.com/safe/tracker/",
        )
        assertFalse(r.shouldBlock("https://cdn.example.net/ads/banner.js"))
        assertTrue(r.shouldBlock("https://example.com/tracker/pixel"))
        assertFalse(r.shouldBlock("https://other.example/tracker/pixel"))
        assertFalse(r.shouldBlock("https://example.com/safe/tracker/pixel"))
        assertFalse(r.shouldBlock("https://example.com/content"))
    }

    @Test
    fun ignoresCommentsAndHostsFileEntries() {
        val r = rules("! comment", "[Adblock Plus 2.0]", "0.0.0.0 bad.example")
        assertTrue(r.shouldBlock("https://bad.example/x"))
        assertFalse(r.shouldBlock("https://good.example/x"))
    }
}
