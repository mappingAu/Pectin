package dev.pectin.core.adblock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterManifestCodecTest {

    private val sample = """
        {
          "schemaVersion": 1,
          "generatedAt": "2026-12-12T04:00:00Z",
          "lists": [
            {
              "id": "easylist",
              "title": "EasyList",
              "category": "ads",
              "sourceUrls": ["https://example.test/easylist.txt"],
              "assetPath": "filters/easylist.txt",
              "sha256": "0123456789abcdef",
              "bytes": 2048,
              "license": "GPL-3.0",
              "enabledByDefault": true
            }
          ]
        }
    """.trimIndent()

    @Test
    fun decodesManifest() {
        val manifest = FilterManifestCodec.decode(sample)
        assertEquals(1, manifest.schemaVersion)
        assertEquals(1, manifest.lists.size)
        val list = manifest.lists.single()
        assertEquals("easylist", list.id)
        assertEquals(2048, list.bytes)
        assertTrue(list.enabledByDefault)
    }

    @Test
    fun roundTripsManifest() {
        val original = FilterManifestCodec.decode(sample)
        val decoded = FilterManifestCodec.decode(FilterManifestCodec.encode(original))
        assertEquals(original, decoded)
    }

    @Test(expected = FilterManifestException::class)
    fun rejectsMalformedJson() {
        FilterManifestCodec.decode("""{"schemaVersion": 1}""")
    }
}
