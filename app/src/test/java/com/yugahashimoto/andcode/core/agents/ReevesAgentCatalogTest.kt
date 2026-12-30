package com.yugahashimoto.andcode.core.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReevesAgentCatalogTest {
    @Test
    fun `includes free-tier and multi-account agent profiles with unique ids`() {
        val ids = ReevesAgentCatalog.profiles.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(ReevesAgentCatalog.freeAgents().size >= 8)
        assertTrue(ReevesAgentCatalog.multiAccountAgents().any { it.id == "antigravity" })
        assertTrue(ReevesAgentCatalog.multiAccountAgents().any { it.id == "opencode" })
    }

    @Test
    fun `buildSpawnCommand formats team roles cleanly`() {
        val cmd = ReevesAgentCatalog.buildSpawnCommand(listOf("opencode", "antigravity", "codex"))
        assertEquals("npx reevesagents spawn opencode:lead antigravity:coder codex:reviewer", cmd)
    }
}
