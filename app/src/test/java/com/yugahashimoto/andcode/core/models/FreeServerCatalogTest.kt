package com.yugahashimoto.andcode.core.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeServerCatalogTest {
    @Test
    fun `contains 61 unique direct servers with no anti-bot bypass entries`() {
        val ids = FreeServerCatalog.all.map { it.id }
        assertEquals(61, ids.size)
        assertEquals(ids.size, ids.distinct().size)
        assertFalse("talkai" in ids)
        assertFalse("ia_espanol" in ids)
        assertFalse("nokeep" in ids)
        assertTrue(FreeServerCatalog.all.all { it.endpointUrl.startsWith("https://") })
    }

    @Test
    fun `openAiCompatible returns base urls without chat completions suffix`() {
        val oai = FreeServerCatalog.openAiCompatible()
        assertTrue(oai.size >= 20)
        assertTrue(oai.all { !it.openAiBaseUrl().endsWith("/chat/completions") })
        assertEquals(1, FreeServerCatalog.search("kilo_gateway").size)
    }
}
