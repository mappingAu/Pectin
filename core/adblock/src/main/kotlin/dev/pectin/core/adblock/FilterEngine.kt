package dev.pectin.core.adblock

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * A deliberately compact EasyList/uBlock network+cosmetic evaluator.
 *
 * Supported network rules:
 *  - `||host^` blocks the host and its subdomains
 *  - `@@||host^` whitelists the host and its subdomains
 *  - `||host/path` blocks a path only on that host/subdomains
 *  - hosts-file lines (`0.0.0.0 host`, `127.0.0.1 host`)
 *
 * Supported cosmetic rules:
 *  - `example.com##selector` domain-scoped element hiding
 *
 * Deliberately skipped: unscoped path rules, generic `##selector`, `$` options,
 * procedural cosmetics, scriptlets and HTML filters. These broad rules are a
 * major source of false positives; the embedded subset runs offline.
 */
class FilterRules internal constructor(
    private val blockedHosts: Set<String>,
    private val exceptionHosts: Set<String>,
    private val blockedHostPaths: Map<String, List<String>>,
    private val exceptionHostPaths: Map<String, List<String>>,
    private val domainSelectors: Map<String, List<String>>,
    val networkRuleCount: Int,
    val cosmeticRuleCount: Int,
) {
    fun shouldBlock(url: String): Boolean {
        val host = hostOf(url) ?: return false
        if (matches(exceptionHosts, host)) return false
        if (matches(blockedHosts, host)) return true
        val lower = url.lowercase()
        if (matchesHostPaths(exceptionHostPaths, host, lower)) return false
        return matchesHostPaths(blockedHostPaths, host, lower)
    }

    private fun matchesHostPaths(
        rules: Map<String, List<String>>,
        host: String,
        url: String,
    ): Boolean {
        var candidate = host
        while (true) {
            val paths = rules[candidate]
            if (paths != null && paths.any { url.contains(it) }) return true
            val dot = candidate.indexOf('.')
            if (dot < 0) return false
            candidate = candidate.substring(dot + 1)
        }
    }

    fun cosmeticCss(url: String): String {
        val host = hostOf(url) ?: return ""
        val out = StringBuilder(2048)
        // Generic cosmetic selectors are intentionally not applied: EasyList's
        // global selectors can hide legitimate app UI (dialogs/overlays) on
        // unrelated sites. Only domain-scoped selectors are safe to apply.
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
            emptyMap(),
            emptyMap(),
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
    private val blockedHostPaths = HashMap<String, MutableList<String>>(512)
    private val exceptionHostPaths = HashMap<String, MutableList<String>>(128)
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
            addHostedPathRule(rule, exceptionHostPaths)
            return
        }
        if (line.startsWith("||")) {
            addHostRule(line, blockedHosts)
            addHostedPathRule(line, blockedHostPaths)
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

    private fun addHostedPathRule(
        rule: String,
        target: MutableMap<String, MutableList<String>>,
    ) {
        if (rule.contains('$') || rule.contains('*')) return
        val match = PATH_RULE.matchEntire(rule) ?: return
        val host = match.groupValues[1].lowercase()
        val path = match.groupValues[2].lowercase()
        if (host.isBlank() || !host.contains('.') || path.length !in 8..96) return
        if (path.contains('|') || path.contains('^') || path.contains('#') ||
            path.contains(' ')
        ) return
        val paths = target.getOrPut(host) { ArrayList(8) }
        if (paths.size < MAX_HOST_PATHS) {
            paths.add(path)
            networkRules++
        }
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
        // Generic cosmetic rules are skipped; applying 4k global selectors
        // breaks legitimate site UI. Domain-scoped hiding is retained.
        if (domainPart.isEmpty()) return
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
        blockedHostPaths = blockedHostPaths,
        exceptionHostPaths = exceptionHostPaths,
        domainSelectors = domainSelectors,
        networkRuleCount = networkRules,
        cosmeticRuleCount = cosmeticRules,
    )

    private companion object {
        val HOST_RULE = Regex("""^\|\|([a-z0-9](?:[a-z0-9.-]*[a-z0-9])?)\^\s*$""", RegexOption.IGNORE_CASE)
        val PATH_RULE = Regex("""^\|\|([a-z0-9.-]+)(/[^\s]+)$""", RegexOption.IGNORE_CASE)
        const val MAX_HOST_PATHS = 40
        const val MAX_DOMAIN_SELECTORS = 80
    }
}
