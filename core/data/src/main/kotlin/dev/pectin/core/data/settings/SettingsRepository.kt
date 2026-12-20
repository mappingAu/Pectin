package dev.pectin.core.data.settings

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

class SettingsRepository private constructor(
    private val dataStore: DataStore<BrowserSettings>,
) {
    val settings: Flow<BrowserSettings> = dataStore.data

    suspend fun setQuickDialEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(quickDialEnabled = enabled) }
    }

    suspend fun setFloatingToolbar(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(floatingToolbar = enabled) }
    }

    suspend fun setRestoreLastPage(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(restoreLastPage = enabled) }
    }

    suspend fun setRestoreTabs(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(restoreTabs = enabled) }
    }

    suspend fun setGpcEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(gpcEnabled = enabled) }
    }

    suspend fun setDntEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(dntEnabled = enabled) }
    }

    suspend fun setSiteAdBlockEnabled(host: String, enabled: Boolean?) {
        dataStore.updateData { current ->
            current.copy(
                siteSettings = current.siteSettings + (host to (current.siteSettings[host] ?: SiteSettings()).copy(adBlockEnabled = enabled)),
            )
        }
    }

    suspend fun setSiteDesktopMode(host: String, enabled: Boolean) {
        dataStore.updateData { current ->
            current.copy(
                siteSettings = current.siteSettings + (host to SiteSettings(desktopMode = enabled)),
            )
        }
    }

    suspend fun setSwipeTabsEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(swipeTabsEnabled = enabled) }
    }

    suspend fun setTabBarEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(tabBarEnabled = enabled) }
    }

    suspend fun setForceDarkEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(forceDarkEnabled = enabled) }
    }

    suspend fun setSearchEngineId(id: String) {
        dataStore.updateData { current -> current.copy(searchEngineId = id) }
    }

    suspend fun setSuggestionProviderId(id: String) {
        dataStore.updateData { current -> current.copy(suggestionProviderId = id) }
    }

    suspend fun setNewTabMode(mode: String) {
        dataStore.updateData { current -> current.copy(newTabMode = mode) }
    }

    suspend fun setNewTabUrl(url: String) {
        dataStore.updateData { current -> current.copy(newTabUrl = url) }
    }

    suspend fun setNewTabFileUri(uri: String) {
        dataStore.updateData { current -> current.copy(newTabFileUri = uri) }
    }

    suspend fun setSafariLayoutEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(safariLayoutEnabled = enabled) }
    }

    suspend fun setCollapseAddressBar(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(collapseAddressBar = enabled) }
    }

    suspend fun setCollapseBottomBar(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(collapseBottomBar = enabled) }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        dataStore.updateData { current -> current.copy(adBlockEnabled = enabled) }
    }

    suspend fun setCustomUserAgent(value: String) {
        dataStore.updateData { current -> current.copy(customUserAgent = value) }
    }

    suspend fun addQuickDialSite(site: QuickDialSite) {
        dataStore.updateData { current ->
            current.copy(
                quickDialSites = (current.quickDialSites + site)
                    .distinctBy { it.url }
                    .take(24),
            )
        }
    }

    suspend fun removeQuickDialSite(url: String) {
        dataStore.updateData { current ->
            current.copy(quickDialSites = current.quickDialSites.filterNot { it.url == url })
        }
    }

    companion object {
        fun create(context: Context): SettingsRepository {
            val store = DataStoreFactory.create(
                serializer = BrowserSettingsSerializer,
                corruptionHandler = ReplaceFileCorruptionHandler { BrowserSettings() },
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
                produceFile = { context.dataStoreFile("pectin_settings.json") },
            )
            return SettingsRepository(store)
        }
    }
}

private object BrowserSettingsSerializer : Serializer<BrowserSettings> {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: BrowserSettings = BrowserSettings()

    override suspend fun readFrom(input: InputStream): BrowserSettings {
        val text = try {
            input.readBytes().decodeToString()
        } catch (e: Exception) {
            throw CorruptionException("Unable to read settings", e)
        }
        if (text.isBlank()) return defaultValue
        return try {
            json.decodeFromString<BrowserSettings>(text).migrated()
        } catch (e: SerializationException) {
            throw CorruptionException("Invalid settings JSON", e)
        }
    }

    override suspend fun writeTo(t: BrowserSettings, output: OutputStream) {
        output.write(json.encodeToString(BrowserSettings.serializer(), t).encodeToByteArray())
    }
}
