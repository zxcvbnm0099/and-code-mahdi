package com.yugahashimoto.andcode.core.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BloodToolchainCatalogTest {
    @Test
    fun `provides unique commands and recognizes blood files`() {
        val ids = BloodToolchainCatalog.commands.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(BloodToolchainCatalog.isBloodFile("src/main.blood"))
        assertTrue(BloodToolchainCatalog.isBloodFile("package.blood"))
        assertTrue(BloodToolchainCatalog.supportedTargets.contains("wasm32-unknown-unknown"))
        assertTrue(BloodToolchainCatalog.skillPromptBlock.contains("anomalyco/blood"))
    }
}
