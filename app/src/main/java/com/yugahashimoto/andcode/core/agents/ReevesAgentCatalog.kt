package com.yugahashimoto.andcode.core.agents

/** Role an agent plays inside a ReevesAgents-style multi-agent team run. */
enum class AgentTeamRole(
    val id: String,
    val labelEn: String,
    val labelAr: String,
) {
    LEAD("lead", "Lead", "قائد الفريق"),
    CODER("coder", "Coder", "مبرمج"),
    REVIEWER("reviewer", "Reviewer", "مراجع"),
    TESTER("tester", "Tester", "مختبر"),
    ARCHITECT("architect", "Architect", "معماري"),
    RESEARCHER("researcher", "Researcher", "باحث"),
    ;

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

/** One coding CLI / agent profile integrated from the ReevesAgents ecosystem. */
data class ReevesAgentProfile(
    val id: String,
    val displayName: String,
    val providerHint: String,
    val role: AgentTeamRole,
    val hasFreeTier: Boolean,
    val supportsMultiAccount: Boolean,
    val quickStartCommand: String,
    val descriptionEn: String,
    val descriptionAr: String,
) {
    fun description(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionEn
}

/**
 * Curated catalog of coding CLIs and team presets inspired by `yuga-hashimoto/reevesagents`,
 * enabling mixed multi-agent workflows and one-tap failover awareness inside MAHDI CODE.
 */
object ReevesAgentCatalog {
    const val SOURCE_REPO_URL = "https://github.com/yuga-hashimoto/reevesagents"
    const val QUICK_START_COMMAND = "npx reevesagents spawn opencode:lead claude:coder codex:reviewer"

    val profiles: List<ReevesAgentProfile> =
        listOf(
            ReevesAgentProfile(
                id = "opencode",
                displayName = "OpenCode",
                providerHint = "Free Zen / OpenRouter / 60+ BYO keys",
                role = AgentTeamRole.LEAD,
                hasFreeTier = true,
                supportsMultiAccount = true,
                quickStartCommand = "opencode",
                descriptionEn = "Flexible open-source coding agent supporting 60+ providers and custom OpenAI endpoints.",
                descriptionAr = "وكيل برمجة مفتوح المصدر يدعم أكثر من 60 موفراً والروابط المخصصة.",
            ),
            ReevesAgentProfile(
                id = "antigravity",
                displayName = "Antigravity CLI",
                providerHint = "Google Account (multi-account slot ready)",
                role = AgentTeamRole.CODER,
                hasFreeTier = true,
                supportsMultiAccount = true,
                quickStartCommand = "agy",
                descriptionEn = "Google Antigravity agent with multi-account snapshot switching on quota exhaustion.",
                descriptionAr = "وكيل Google Antigravity مع دعم تعدد الحسابات والتبديل عند انتهاء الحصة.",
            ),
            ReevesAgentProfile(
                id = "claude",
                displayName = "Claude Code",
                providerHint = "Anthropic / Custom API",
                role = AgentTeamRole.ARCHITECT,
                hasFreeTier = false,
                supportsMultiAccount = true,
                quickStartCommand = "claude",
                descriptionEn = "Deep refactoring, architecture, and multi-file editing with multi-account switching.",
                descriptionAr = "هيكلة معمارية عميقة وتعديل متعدد الملفات مع دعم تعدد الحسابات.",
            ),
            ReevesAgentProfile(
                id = "codex",
                displayName = "Codex CLI",
                providerHint = "OpenAI / ChatGPT",
                role = AgentTeamRole.REVIEWER,
                hasFreeTier = false,
                supportsMultiAccount = true,
                quickStartCommand = "codex",
                descriptionEn = "Fast code generation, patch review, and test automation with saved account slots.",
                descriptionAr = "توليد كود سريع ومراجعة التغييرات وأتمتة الاختبارات مع حفظ الحسابات.",
            ),
            ReevesAgentProfile(
                id = "gemini-cli",
                displayName = "Gemini CLI",
                providerHint = "Google AI Studio Free Tier",
                role = AgentTeamRole.RESEARCHER,
                hasFreeTier = true,
                supportsMultiAccount = false,
                quickStartCommand = "gemini",
                descriptionEn = "Long-context repository analysis and research using Google's free API quota.",
                descriptionAr = "تحليل مستودعات بسياق طويل وبحث ذكي عبر الحصة المجانية.",
            ),
            ReevesAgentProfile(
                id = "qwen-code",
                displayName = "Qwen Code",
                providerHint = "Alibaba / OpenRouter Free",
                role = AgentTeamRole.CODER,
                hasFreeTier = true,
                supportsMultiAccount = false,
                quickStartCommand = "qwen",
                descriptionEn = "Strong open-weights coding CLI great for refactoring and unit tests.",
                descriptionAr = "وكيل برمجة مفتوح الأوزان قوي لإعادة الهيكلة والاختبارات.",
            ),
            ReevesAgentProfile(
                id = "kilo-code",
                displayName = "Kilo Code",
                providerHint = "OpenRouter / Free Models",
                role = AgentTeamRole.CODER,
                hasFreeTier = true,
                supportsMultiAccount = false,
                quickStartCommand = "kilocode",
                descriptionEn = "Multi-model coding workflow suited for parallel worker panes.",
                descriptionAr = "وكيل متعدد النماذج مناسب لتشغيل المهام المتوازية.",
            ),
            ReevesAgentProfile(
                id = "kimi-code",
                displayName = "Kimi Code",
                providerHint = "Moonshot / OpenRouter",
                role = AgentTeamRole.RESEARCHER,
                hasFreeTier = true,
                supportsMultiAccount = false,
                quickStartCommand = "kimi",
                descriptionEn = "Long-context reasoning and documentation synthesis agent.",
                descriptionAr = "وكيل استدلال بسياق طويل وتلخيص التوثيق البرمجي.",
            ),
            ReevesAgentProfile(
                id = "aider",
                displayName = "Aider",
                providerHint = "BYO Key / Ollama / Groq Free",
                role = AgentTeamRole.CODER,
                hasFreeTier = true,
                supportsMultiAccount = false,
                quickStartCommand = "aider",
                descriptionEn = "Git-native pair programmer with clean atomic commits and local model support.",
                descriptionAr = "مبرمج زوجي مدمج مع Git وينشئ التزامات نظيفة ويدعم النماذج المحلية.",
            ),
            ReevesAgentProfile(
                id = "goose",
                displayName = "Goose",
                providerHint = "OpenRouter / Groq / Ollama",
                role = AgentTeamRole.TESTER,
                hasFreeTier = true,
                supportsMultiAccount = false,
                quickStartCommand = "goose",
                descriptionEn = "Extensible MCP-native agent for automated checks and tooling workflows.",
                descriptionAr = "وكيل يدعم MCP لتشغيل الفحوصات الآلية وسير العمل.",
            ),
            ReevesAgentProfile(
                id = "grok-build",
                displayName = "Grok Build",
                providerHint = "xAI / OpenRouter",
                role = AgentTeamRole.REVIEWER,
                hasFreeTier = false,
                supportsMultiAccount = false,
                quickStartCommand = "grok",
                descriptionEn = "Fast engineering assistant for debugging and rapid code reviews.",
                descriptionAr = "مساعد هندسي سريع لتشخيص الأخطاء ومراجعة الكود.",
            ),
            ReevesAgentProfile(
                id = "hermes",
                displayName = "Hermes",
                providerHint = "Nous / OpenRouter Free",
                role = AgentTeamRole.RESEARCHER,
                hasFreeTier = true,
                supportsMultiAccount = false,
                quickStartCommand = "hermes",
                descriptionEn = "Instruction-following open agent for analysis, planning, and docs.",
                descriptionAr = "وكيل مفتوح دقيق في اتباع التعليمات والتخطيط والتوثيق.",
            ),
        )

    fun freeAgents(): List<ReevesAgentProfile> = profiles.filter { it.hasFreeTier }

    fun multiAccountAgents(): List<ReevesAgentProfile> = profiles.filter { it.supportsMultiAccount }

    fun buildSpawnCommand(selectedIds: List<String>): String {
        val chosen =
            selectedIds
                .mapNotNull { id -> profiles.firstOrNull { it.id == id } }
                .ifEmpty { profiles.take(3) }
        val args = chosen.joinToString(" ") { "${it.id}:${it.role.id}" }
        return "npx reevesagents spawn $args"
    }
}
