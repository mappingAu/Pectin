package dev.pectin.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserSettingsTest {

    @Test
    fun quickDialDefaultsOff() {
        assertFalse(BrowserSettings().quickDialEnabled)
        assertTrue(BrowserSettings().floatingToolbar)
        assertTrue(BrowserSettings().restoreLastPage)
        assertTrue(BrowserSettings().restoreTabs)
        assertEquals("", BrowserSettings().customUserAgent)
        assertEquals(DefaultQuickDialSites.size, BrowserSettings().quickDialSites.size)
        assertTrue(BrowserSettings().adBlockEnabled)
        assertFalse(BrowserSettings().forceDarkEnabled)
        assertFalse(BrowserSettings().tabBarEnabled)
        assertTrue(BrowserSettings().swipeTabsEnabled)
        assertTrue(BrowserSettings().siteSettings.isEmpty())
        assertTrue(BrowserSettings().gpcEnabled)
        assertTrue(BrowserSettings().dntEnabled)
        assertEquals(BrowserSettings.CURRENT_SCHEMA, BrowserSettings().schemaVersion)
    }

    @Test
    fun migrationStampsCurrentSchema() {
        val migrated = BrowserSettings(schemaVersion = 0).migrated()
        assertEquals(BrowserSettings.CURRENT_SCHEMA, migrated.schemaVersion)
    }

    @Test
    fun migrationFromV1KeepsTogglesAndAddsFloatingToolbar() {
        val migrated = BrowserSettings(
            schemaVersion = 1,
            quickDialEnabled = true,
        ).migrated()
        assertEquals(14, migrated.schemaVersion)
        assertTrue(migrated.quickDialEnabled)
        assertTrue(migrated.floatingToolbar)
        assertTrue(migrated.restoreLastPage)
        assertTrue(migrated.restoreTabs)
    }
}
