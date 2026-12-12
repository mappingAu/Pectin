package dev.pectin.browser.adblock

import android.content.Context
import android.util.Log
import dev.pectin.core.adblock.FilterEngine
import dev.pectin.core.browser.RequestFilter

/**
 * App-level bridge between the bundled EasyList/uBlock parser and BrowserEngine.
 * Loading happens on IO; WebView request interception is safe after [load].
 */
class AdBlocker(private val context: Context) : RequestFilter {
    private val engine = FilterEngine()

    val isReady: Boolean get() = engine.isReady
    val networkRuleCount: Int get() = engine.networkRuleCount
    val cosmeticRuleCount: Int get() = engine.cosmeticRuleCount

    suspend fun load() {
        val rules = engine.load(context)
        Log.i(
            "PectinAdblock",
            "loaded ${rules.networkRuleCount} host rules, ${rules.cosmeticRuleCount} cosmetic rules",
        )
    }

    override fun shouldBlock(url: String): Boolean =
        engine.isReady && engine.shouldBlock(url)

    override fun cosmeticCss(url: String): String =
        if (engine.isReady) engine.cosmeticCss(url) else ""
}
