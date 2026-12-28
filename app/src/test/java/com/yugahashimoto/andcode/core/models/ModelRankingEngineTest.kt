package com.yugahashimoto.andcode.core.models

import com.yugahashimoto.andcode.core.api.OpenCodeModel
import com.yugahashimoto.andcode.core.api.OpenCodeModelLimit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelRankingEngineTest {
    @Test
    fun `ranks flagship models above mid-tier and lightweight models`() {
        val opus = OpenCodeModel(id = "anthropic/claude-opus-4", name = "Claude Opus 4", limit = OpenCodeModelLimit(context = 200_000L))
        val gpt4o = OpenCodeModel(id = "openai/gpt-4o", name = "GPT-4o")
        val mini = OpenCodeModel(id = "openai/gpt-4o-mini", name = "GPT-4o Mini")
        val unknown = OpenCodeModel(id = "custom/tiny-chat", name = "Tiny Chat")

        val sorted = ModelRankingEngine.sortModels(listOf(unknown, mini, gpt4o, opus), ModelSortOrder.STRONGEST)
        assertEquals(listOf(opus, gpt4o, mini, unknown), sorted)
        assertEquals(ModelTier.S_PLUS, ModelRankingEngine.rank(opus).tier)
        assertTrue(ModelRankingEngine.rank(opus).score > ModelRankingEngine.rank(gpt4o).score)
        assertTrue(ModelRankingEngine.rank(gpt4o).score > ModelRankingEngine.rank(mini).score)
    }

    @Test
    fun `detects capability specialties accurately`() {
        val coder = ModelRankingEngine.rank("qwen3-coder-480b", contextTokens = 256_000L)
        assertTrue(ModelSpecialty.CODING in coder.specialties)
        assertTrue(ModelSpecialty.LONG_CONTEXT in coder.specialties)

        val imageModel = ModelRankingEngine.rank("black-forest-labs/flux-1-schnell")
        assertTrue(ModelSpecialty.IMAGE_GEN in imageModel.specialties)

        val reasoner = ModelRankingEngine.rank("deepseek/deepseek-r1", hasReasoningVariants = true)
        assertTrue(ModelSpecialty.REASONING in reasoner.specialties)

        val fast = ModelRankingEngine.rank("google/gemini-2.0-flash")
        assertTrue(ModelSpecialty.FAST in fast.specialties)
        assertTrue(fast.isFast)
    }

    @Test
    fun `free-first sort lifts free models ahead of paid models`() {
        val paid = "anthropic/claude-opus-4"
        val freeStrong = "deepseek/deepseek-r1:free"
        val freeWeak = "meta-llama/llama-3-8b:free"

        val sorted = ModelRankingEngine.sortModelIds(listOf(paid, freeWeak, freeStrong), ModelSortOrder.FREE_FIRST)
        assertEquals(listOf(freeStrong, freeWeak, paid), sorted)
        assertTrue(ModelRankingEngine.rank(freeStrong).isFree)
    }

    @Test
    fun `fastest sort prioritizes fast models ahead of slower flagships`() {
        val slow = OpenCodeModel(id = "anthropic/claude-opus-4", name = "Claude Opus 4")
        val fast = OpenCodeModel(id = "google/gemini-2.5-flash", name = "Gemini 2.5 Flash")

        val sorted = ModelRankingEngine.sortModels(listOf(slow, fast), ModelSortOrder.FASTEST)
        assertEquals(listOf(fast, slow), sorted)
    }
}
