package com.yugahashimoto.andcode.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {
    @Test
    fun `extractVersion parses titles and tags cleanly`() {
        assertEquals("1.2.93", AppUpdateChecker.extractVersion("MAHDI CODE — Latest Build (v1.2.93)"))
        assertEquals("2.0.1", AppUpdateChecker.extractVersion("v2.0.1"))
    }

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(AppUpdateChecker.isNewerVersion("1.2.93", "1.2.92"))
        assertTrue(AppUpdateChecker.isNewerVersion("1.3.0", "1.2.99"))
        assertTrue(AppUpdateChecker.isNewerVersion("2.0.0", "1.99.99"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.2.92", "1.2.92"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.2.91", "1.2.92"))
    }

    @Test
    fun `parseReleaseJson reads version, size, notes, and apk url`() {
        val json =
            """
            {
              "tag_name": "latest",
              "name": "MAHDI CODE — Latest Build (v1.2.93)",
              "body": "Added auto-update dialog and floating M indicator.",
              "assets": [
                {
                  "name": "code-mahdi.apk",
                  "size": 18650000,
                  "browser_download_url": "https://example.com/code-mahdi.apk"
                }
              ]
            }
            """.trimIndent()
        val parsed = AppUpdateChecker.parseReleaseJson(json)
        assertNotNull(parsed)
        assertEquals("1.2.93", parsed?.versionName)
        assertEquals(18650000L, parsed?.sizeBytes)
        assertEquals("https://example.com/code-mahdi.apk", parsed?.downloadUrl)
        assertTrue(parsed?.notes?.contains("floating M") == true)
    }
}
