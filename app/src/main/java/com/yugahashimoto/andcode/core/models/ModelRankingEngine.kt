package com.yugahashimoto.andcode.core.models

import com.yugahashimoto.andcode.core.api.OpenCodeModel

enum class ModelTier(
    val label: String,
    val minScore: Int,
) {
    S_PLUS("S+", 93),
    S("S", 85),
    A("A", 74),
    B("B", 60),
    C("C", 0),
    ;

    companion object {
        fun fromScore(score: Int): ModelTier = entries.firstOrNull { score >= it.minScore } ?: C
    }
}

enum class ModelSpecialty(
    val id: String,
    val labelEn: String,
    val labelAr: String,
) {
    CODING("coding", "Code", "برمجة"),
    REASONING("reasoning", "Reasoning", "استدلال"),
    IMAGE_GEN("image_gen", "Image Gen", "تصميم الصور"),
    VISION("vision", "Vision", "تحليل الصور"),
    WRITING("writing", "Writing", "كتابة ومحتوى"),
    AUDIO("audio", "Audio", "صوت ومحادثة"),
    AGENTIC("agentic", "Agents", "وكلاء وأدوات"),
    FAST("fast", "Fast", "سريع وخفيف"),
    LONG_CONTEXT("long_ctx", "Long Context", "سياق طويل"),
    ;

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

enum class ModelSortOrder(
    val id: String,
    val labelEn: String,
    val labelAr: String,
) {
    STRONGEST("strongest", "Strongest", "الأقوى"),
    FASTEST("fastest", "Fastest", "الأسرع"),
    FREE_FIRST("free", "Free first", "المجاني أولاً"),
    NAME("name", "A–Z", "الاسم"),
    ;

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

data class ModelRanking(
    val score: Int,
    val tier: ModelTier,
    val specialties: List<ModelSpecialty>,
    val isFree: Boolean,
    val isFast: Boolean,
)

/**
 * Classifies and ranks AI models by capability strength and specialization using deterministic
 * name, id, capability flags, and context-window heuristics.
 */
object ModelRankingEngine {
    fun rank(model: OpenCodeModel): ModelRanking = rank(model.id, model.name, model.limit?.context ?: 0L, model.variants.isNotEmpty())

    fun rank(
        id: String,
        name: String = id,
        contextTokens: Long = 0L,
        hasReasoningVariants: Boolean = false,
    ): ModelRanking {
        val norm = "$id $name".lowercase()
        val isFree = hasAny(norm, ":free", "/free", "-free", " free")
        val isFast = hasAny(norm, "flash", "mini", "nano", "haiku", "lite", "instant", "turbo", "small", "tiny", "8b", "7b", "3b", "fast")
        val score = computeScore(norm, contextTokens, hasReasoningVariants, isFast).coerceIn(30, 100)
        val specialties = detectSpecialties(norm, contextTokens, hasReasoningVariants, isFast)
        return ModelRanking(
            score = score,
            tier = ModelTier.fromScore(score),
            specialties = specialties,
            isFree = isFree,
            isFast = isFast,
        )
    }

    fun sortModels(
        models: List<OpenCodeModel>,
        order: ModelSortOrder,
    ): List<OpenCodeModel> =
        when (order) {
            ModelSortOrder.STRONGEST ->
                models.sortedWith(
                    compareByDescending<OpenCodeModel> { rank(it).score }
                        .thenBy { it.name.lowercase() },
                )
            ModelSortOrder.FASTEST ->
                models.sortedWith(
                    compareByDescending<OpenCodeModel> { rank(it).isFast }
                        .thenByDescending { rank(it).score }
                        .thenBy { it.name.lowercase() },
                )
            ModelSortOrder.FREE_FIRST ->
                models.sortedWith(
                    compareByDescending<OpenCodeModel> { rank(it).isFree }
                        .thenByDescending { rank(it).score }
                        .thenBy { it.name.lowercase() },
                )
            ModelSortOrder.NAME -> models.sortedBy { it.name.lowercase() }
        }

    fun sortModelIds(
        ids: List<String>,
        order: ModelSortOrder = ModelSortOrder.STRONGEST,
    ): List<String> =
        when (order) {
            ModelSortOrder.STRONGEST ->
                ids.sortedWith(compareByDescending<String> { rank(it).score }.thenBy { it.lowercase() })
            ModelSortOrder.FASTEST ->
                ids.sortedWith(
                    compareByDescending<String> { rank(it).isFast }
                        .thenByDescending { rank(it).score }
                        .thenBy { it.lowercase() },
                )
            ModelSortOrder.FREE_FIRST ->
                ids.sortedWith(
                    compareByDescending<String> { rank(it).isFree }
                        .thenByDescending { rank(it).score }
                        .thenBy { it.lowercase() },
                )
            ModelSortOrder.NAME -> ids.sortedBy { it.lowercase() }
        }

    private fun computeScore(
        norm: String,
        contextTokens: Long,
        hasReasoningVariants: Boolean,
        isFast: Boolean,
    ): Int {
        var score = baseFamilyScore(norm)
        if (contextTokens >= 500_000L) {
            score += 4
        } else if (contextTokens >= 128_000L) {
            score += 2
        }
        if (hasReasoningVariants) score += 3
        if (hasAny(norm, "thinking", "reasoner", "reasoning", "pro", "max", "ultra", "opus")) score += 2
        if (isFast && !hasAny(norm, "flash-thinking", "2.5-flash", "o3-mini", "o4-mini")) score -= 6
        return score
    }

    @Suppress("CyclomaticComplexMethod")
    private fun baseFamilyScore(norm: String): Int =
        when {
            hasAny(norm, "claude-opus-4", "claude-4-opus", "opus-4") -> 98
            hasAny(norm, "gpt-5", "o3-pro", "o3-high") -> 96
            hasAny(norm, "claude-sonnet-4", "claude-4-sonnet", "sonnet-4", "gemini-2.5-pro", "o3", "o4-mini") -> 94
            hasAny(norm, "claude-3.7", "claude-3-7", "deepseek-r1", "deepseek-reasoner", "grok-4", "grok-3") -> 91
            hasAny(norm, "claude-3.5-sonnet", "claude-3-5-sonnet", "gpt-4.1", "o1", "qwen3-coder", "qwen-2.5-max") -> 89
            hasAny(norm, "deepseek-v3", "deepseek-chat", "gpt-4o", "gemini-2.0-pro", "codestral", "qwen3", "qwen-max") -> 86
            hasAny(norm, "gemini-2.5-flash", "llama-4", "mistral-large", "command-a", "glm-4.5", "kimi-k2") -> 83
            hasAny(norm, "llama-3.3-70b", "qwen-2.5-coder", "qwen2.5-coder", "claude-3.5-haiku", "claude-3-5-haiku") -> 79
            hasAny(norm, "gemini-2.0-flash", "gpt-4o-mini", "gpt-4.1-mini", "deepseek-coder", "devstral", "mixtral") -> 75
            hasAny(norm, "llama-3.1-70b", "gemini-1.5-pro", "mistral-medium", "gemma-3-27b", "phi-4") -> 72
            hasAny(norm, "flux", "imagen", "midjourney", "dall-e", "stable-diffusion", "sdxl", "gpt-image") -> 82
            hasAny(norm, "llama-3", "gemini-1.5-flash", "mistral-small", "qwen", "gemma", "whisper") -> 65
            else -> 58
        }

    @Suppress("CyclomaticComplexMethod")
    private fun detectSpecialties(
        norm: String,
        contextTokens: Long,
        hasReasoningVariants: Boolean,
        isFast: Boolean,
    ): List<ModelSpecialty> =
        buildList {
            if (hasAny(norm, "imagen", "flux", "dall-e", "stable-diffusion", "sdxl", "midjourney", "gpt-image", "image-gen")) {
                add(ModelSpecialty.IMAGE_GEN)
            }
            if (hasAny(norm, "whisper", "tts", "audio", "speech", "realtime", "voice", "transcribe")) {
                add(ModelSpecialty.AUDIO)
            }
            if (hasAny(norm, "coder", "code", "codestral", "devstral", "claude", "gpt-5", "gpt-4.1", "deepseek", "qwen3")) {
                add(ModelSpecialty.CODING)
            }
            if (
                hasReasoningVariants ||
                hasAny(norm, "o1", "o3", "o4", "r1", "reason", "thinking", "opus", "sonnet-4", "gemini-2.5-pro", "grok-3", "grok-4")
            ) {
                add(ModelSpecialty.REASONING)
            }
            if (hasAny(norm, "vision", "gpt-4o", "gpt-4.1", "gpt-5", "gemini", "claude-3", "claude-4", "vl", "multimodal")) {
                add(ModelSpecialty.VISION)
            }
            if (hasAny(norm, "claude", "gpt-4o", "gpt-5", "sonnet", "opus", "gemini-2.5", "kimi", "glm-4", "qwen3")) {
                add(ModelSpecialty.AGENTIC)
            }
            if (hasAny(norm, "gpt-4", "claude", "gemini", "mistral", "llama-3.3", "llama-4", "command")) {
                add(ModelSpecialty.WRITING)
            }
            if (isFast) add(ModelSpecialty.FAST)
            if (contextTokens >= 128_000L || hasAny(norm, "1m", "200k", "128k", "gemini", "claude")) {
                add(ModelSpecialty.LONG_CONTEXT)
            }
            if (isEmpty()) add(ModelSpecialty.WRITING)
        }.distinct().take(4)

    private fun hasAny(
        text: String,
        vararg terms: String,
    ): Boolean = terms.any(text::contains)
}
