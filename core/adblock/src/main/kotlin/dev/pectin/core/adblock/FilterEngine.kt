package dev.pectin.core.adblock

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * A deliberately compact EasyList/uBlock network+cosmetic evaluator.
 *
 * Supported network rules:
 *  - `||host^` (and with `$` options) blocks the host and its subdomains
 *  - `@@||host^` whitelists the host and its subdomains
 *  - hosts-file lines (`0.0.0.0 host`, `127.0.0.1 host`)
 *
 * Supported cosmetic rules:
 *  - `##selector` generic element hiding
 *  - `example.com##selector` domain-scoped element hiding
 *
 * Deliberately not evaluated yet: path regexes, `$type`/`$third-party` options,
 * procedural cosmetic filters, scriptlets and HTML filters. This is the
 * embedded network/cosmetic subset; it runs entirely offline and never
 * downloads rules at runtime.
 */
class FilterRules internal constructor(
    private val blockedHosts: Set<String>,
    private val exceptionHosts: Set<String>,
    private val blockedSubstrings: Set<String>,
    private val exceptionSubstrings: Set<String>,
    private val genericSelectors: List<String>,
    private val domainSelectors: Map<String, List<String>>,
    val networkRuleCount: Int,
    val cosmeticRuleCount: Int,
) {
    fun shouldBlock(url: String): Boolean {
        val host = hostOf(url)
        if (host != null && matches(exceptionHosts, host)) return false
        val lower = url.lowercase()
        if (exceptionSubstrings.any { lower.contains(it) }) return false
        if (host != null && matches(blockedHosts, host)) return true
        return blockedSubstrings.any { lower.contains(it) }
    }

    fun cosmeticCss(url: String): String {
        val host = hostOf(url) ?: return ""
        val out = StringBuilder(2048)
        for (selector in genericSelectors) {
            out.append(selector).append("{display:none!important}\n")
            if (out.length >= MAX_CSS_CHARS) break
        }
        var candidate = host
        while (true) {
            val selectors = domainSelectors[candidate]
            if (selectors != null) {
                for (selector in selectors) {
                    out.append(selector).append("{display:none!important}\n")
                    if (out.length >= MAX_CSS_CHARS) break
                }
            }
            val dot = candidate.indexOf('.')
            if (dot < 0) break
            candidate = candidate.substring(dot + 1)
        }
        return out.toString()
    }

    private fun matches(hosts: Set<String>, host: String): Boolean {
        var candidate = host
        while (true) {
            if (hosts.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0) return false
            candidate = candidate.substring(dot + 1)
        }
    }

    private fun hostOf(url: String): String? {
        if (!url.startsWith("http://", ignoreCase = true) &&
            !url.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        val authority = url.substringAfter("://", "").substringBefore('/')
        val host = authority.substringBefore(':').lowercase()
        return host.takeIf { it.isNotBlank() && it.contains('.') }
    }

    internal companion object {
        const val MAX_CSS_CHARS = 180_000
        val EMPTY = FilterRules(
            emptySet(),
            emptySet(),
            emptySet(),
            emptySet(),
            emptyList(),
            emptyMap(),
            0,
            0,
        )
    }
}

class FilterEngine {
    @Volatile
    private var rules: FilterRules = FilterRules.EMPTY
    private val loaded = AtomicBoolean(false)

    val isReady: Boolean get() = loaded.get()
    val networkRuleCount: Int get() = rules.networkRuleCount
    val cosmeticRuleCount: Int get() = rules.cosmeticRuleCount

    /** Loads enabled lists from the bundled manifest. Safe to call on IO. */
    suspend fun load(context: Context): FilterRules = withContext(Dispatchers.IO) {
        val manifest = BundledFilters.load(context)
        val accumulator = FilterAccumulator()
        manifest.lists.filter { it.enabledByDefault }.forEach { list ->
            context.assets.open(list.assetPath).bufferedReader().useLines { lines ->
                lines.forEach(accumulator::add)
            }
        }
        val parsed = accumulator.build()
        rules = parsed
        loaded.set(true)
        parsed
    }

    fun shouldBlock(url: String): Boolean = rules.shouldBlock(url)

    fun cosmeticCss(url: String): String = rules.cosmeticCss(url)
}

internal class FilterAccumulator {
    private val blockedHosts = HashSet<String>(32_768)
    private val exceptionHosts = HashSet<String>(2_048)
    private val blockedSubstrings = HashSet<String>(8_192)
    private val exceptionSubstrings = HashSet<String>(512)
    private val genericSelectors = ArrayList<String>(1_024)
    private val domainSelectors = HashMap<String, MutableList<String>>(1_024)
    private var networkRules = 0
    private var cosmeticRules = 0

    fun add(rawLine: String) {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith('!') || line.startsWith('[')) return
        if (line.contains("#@#") || line.contains("#?#") ||
            line.contains("#%#") || line.contains("#$#")
        ) {
            return
        }
        if (line.contains("##")) {
            addCosmetic(line)
            return
        }
        if (line.startsWith("@@")) {
            val rule = line.removePrefix("@@")
            addHostRule(rule, exceptionHosts)
            addPathRule(rule, exceptionSubstrings)
            return
        }
        if (line.startsWith("||")) {
            addHostRule(line, blockedHosts)
            addHostedPathRule(line)
            return
        }
        if (line.startsWith("/")) {
            addPathRule(line, blockedSubstrings)
            return
        }
        // Common hosts-file form shipped by badware lists.
        if (line.startsWith("0.0.0.0 ") || line.startsWith("127.0.0.1 ")) {
            val host = line.substringAfter(' ').trim().lowercase()
            if (host.contains('.')) {
                blockedHosts.add(host)
                networkRules++
            }
        }
    }

    private fun addPathRule(rule: String, target: MutableSet<String>) {
        if (rule.length !in 8..96) return
        if (rule.contains('$') || rule.contains('*') || rule.contains('|') ||
            rule.contains('^') || rule.contains('#') || rule.contains(' ')
        ) return
        if (!rule.startsWith('/')) return
        if (target.size < 8_000) target.add(rule.lowercase())
    }

    private fun addHostedPathRule(rule: String) {
        if (rule.contains('$') || rule.contains('*')) return
        val match = PATH_RULE.matchEntire(rule) ?: return
        addPathRule(match.groupValues[1], blockedSubstrings)
    }

    private fun addHostRule(rule: String, target: MutableSet<String>) {
        // Options ($third-party, $domain=, $popup, ...) are not evaluated yet.
        // Applying a scoped rule as a global host rule can over-block a whole
        // site, so skip option-bearing rules rather than mis-scope them.
        if (rule.contains('$')) return
        val network = rule

        val match = HOST_RULE.matchEntire(network) ?: return
        val host = match.groupValues[1].lowercase()
        if (host.isBlank() || !host.contains('.')) return
        if (target.add(host)) networkRules++
    }

    private fun addCosmetic(line: String) {
        val marker = line.indexOf("##")
        val domainPart = line.substring(0, marker).trim()
        val selector = line.substring(marker + 2).trim()
        if (selector.isEmpty() || selector.contains('{') || selector.contains('}')) return
        if (selector.startsWith("+js") || selector.startsWith("^") ||
            selector.contains(":has-text") || selector.contains(":contains") ||
            selector.contains(":style") || selector.contains(":remove")
        ) {
            return
        }
        if (domainPart.isEmpty()) {
            if (genericSelectors.size < MAX_GENERIC_SELECTORS) {
                genericSelectors.add(selector)
                cosmeticRules++
            }
            return
        }
        domainPart.split(',').forEach { domain ->
            val clean = domain.trim().lowercase().removePrefix("~")
            if (clean.isBlank() || clean.contains('*') || domain.startsWith('~')) return@forEach
            val list = domainSelectors.getOrPut(clean) { ArrayList(8) }
            if (list.size < MAX_DOMAIN_SELECTORS) {
                list.add(selector)
                cosmeticRules++
            }
        }
    }

    fun build(): FilterRules = FilterRules(
        blockedHosts = blockedHosts,
        exceptionHosts = exceptionHosts,
        blockedSubstrings = blockedSubstrings,
        exceptionSubstrings = exceptionSubstrings,
        genericSelectors = genericSelectors,
        domainSelectors = domainSelectors,
        networkRuleCount = networkRules,
        cosmeticRuleCount = cosmeticRules,
    )

    private companion object {
        val HOST_RULE = Regex("""^\|\|([a-z0-9](?:[a-z0-9.-]*[a-z0-9])?)\^\s*$""", RegexOption.IGNORE_CASE)
        val PATH_RULE = Regex("""^\|\|[^/]+(/[^\s]+)$""", RegexOption.IGNORE_CASE)
        const val MAX_GENERIC_SELECTORS = 4_000
        const val MAX_DOMAIN_SELECTORS = 80
    }
}
