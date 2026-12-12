package dev.pectin.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BrowserSettingsTest {

    @Test
    fun quickDialDefaultsOff() {
        assertFalse(BrowserSettings().quickDialEnabled)
        assertEquals(BrowserSettings.CURRENT_SCHEMA, BrowserSettings().schemaVersion)
    }

    @Test
    fun migrationStampsCurrentSchema() {
        val migrated = BrowserSettings(schemaVersion = 0).migrated()
        assertEquals(BrowserSettings.CURRENT_SCHEMA, migrated.schemaVersion)
    }
}
