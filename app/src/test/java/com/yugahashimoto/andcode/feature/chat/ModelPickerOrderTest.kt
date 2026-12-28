package com.yugahashimoto.andcode.feature.chat

import com.yugahashimoto.andcode.core.api.OpenCodeModel
import com.yugahashimoto.andcode.core.models.ModelSortOrder
import com.yugahashimoto.andcode.runtime.LocalAgent
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelPickerOrderTest {
    private val first = OpenCodeModel(id = "a", name = "Zeta")
    private val second = OpenCodeModel(id = "b", name = "alpha")
    private val catalog = listOf(first, second)

    @Test
    fun `Codex keeps catalog order when NAME sort preserves its curated order`() {
        assertEquals(listOf(first, second), catalog.inPickerOrder(LocalAgent.CODEX.targetId, ModelSortOrder.NAME))
    }

    @Test
    fun `OpenCode and an unset runtime sort strongest first with name tie-break`() {
        val alphabetical = listOf(second, first)
        assertEquals(alphabetical, catalog.inPickerOrder(LocalAgent.OPEN_CODE.targetId))
        assertEquals(alphabetical, catalog.inPickerOrder(null))
    }

    @Test
    fun `default picker order places stronger models ahead of weaker ones`() {
        val weak = OpenCodeModel(id = "llama-3-8b-instant", name = "Llama 3 8B Instant")
        val flagship = OpenCodeModel(id = "anthropic/claude-opus-4", name = "Claude Opus 4")
        val mid = OpenCodeModel(id = "openai/gpt-4o", name = "GPT-4o")
        assertEquals(
            listOf(flagship, mid, weak),
            listOf(weak, mid, flagship).inPickerOrder(LocalAgent.OPEN_CODE.targetId),
        )
    }
}
