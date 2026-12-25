package com.yugahashimoto.andcode.runtime.local

import android.content.Context

/**
 * ModeAgent 6.23 prompt engine integrated natively into CODE MAHDI.
 *
 * Loads the full Arabic Core (30 sections) and Build (34 sections) engineering guides bundled as
 * UTF-8 Markdown assets, provides compact high-signal presets for fast token budgets, and analyzes
 * user prompts locally with zero network round-trips.
 */
object ModeAgentPromptEngine {
    const val CORE_ASSET = "prompts/modeagent-core.md"
    const val BUILD_ASSET = "prompts/modeagent-build.md"

    enum class Preset(val id: String) {
        CORE_EXEC("modeagent_core_exec"),
        UNLIMITED_ARCHITECT("code_mahdi_unlimited_architect"),
        FULL_CORE("modeagent_full_core"),
        FULL_BUILD("modeagent_full_build"),
        DEBUG_ROOT_CAUSE("modeagent_debug"),
        LUXURY_UI_RTL("modeagent_luxury_ui"),
    }

    enum class Intent(
        val id: String,
        val labelAr: String,
        val labelEn: String,
        val guidance: String,
    ) {
        NETWORK_DNS(
            id = "network",
            labelAr = "شبكة / DNS",
            labelEn = "Network / DNS",
            guidance =
                "Analyze network, DNS, and HTTP status codes strictly from logs. " +
                    "Differentiate auth, rate limits, and DNS/TLS issues before applying a clean fix.",
        ),
        DEBUG(
            id = "debug",
            labelAr = "إصلاح أخطاء",
            labelEn = "Debug",
            guidance =
                "Find the root cause from code and logs first. Separate confirmed facts " +
                    "from hypotheses, apply the smallest clean fix, and verify it.",
        ),
        FILES_APK(
            id = "files",
            labelAr = "ملفات / APK",
            labelEn = "Files / APK",
            guidance =
                "Inspect actual files, archives, and APK manifests directly before concluding. " +
                    "Keep untrusted attachments inert.",
        ),
        UI_UX(
            id = "ui",
            labelAr = "واجهة وتصميم",
            labelEn = "UI / UX",
            guidance =
                "Deliver a cohesive, responsive, RTL-aware UI with smooth 60/120fps animations, " +
                    "clear hierarchy, and complete loading/error/empty states.",
        ),
        BUILD(
            id = "build",
            labelAr = "بناء وتطوير",
            labelEn = "Build",
            guidance =
                "Read the existing project structure first, build on top of working code, " +
                    "keep diffs focused, and run verification before delivery.",
        ),
        RESEARCH(
            id = "research",
            labelAr = "بحث وتحقق",
            labelEn = "Research",
            guidance =
                "Verify current information from reliable sources, cite dates/paths clearly, " +
                    "and never present guesses as facts.",
        ),
        GENERAL(
            id = "general",
            labelAr = "عام",
            labelEn = "General",
            guidance =
                "Answer directly in the user's language, stay accurate and concise, " +
                    "and execute immediately when the request is clear.",
        ),
    }

    /** Fast, zero-network intent classification matching ModeAgent 6.23's task router. */
    fun analyzeIntent(text: String): Intent {
        val norm = normalize(text)
        return when {
            norm.isBlank() -> Intent.GENERAL
            hasAny(norm, "403", "429", "dns", "ssl", "tls", "http", "api", "server", "network", "شبكه", "اتصال", "سيرفر", "حظر") ->
                Intent.NETWORK_DNS
            hasAny(norm, "bug", "error", "crash", "fix", "exception", "fail", "خطا", "مشكله", "عطل", "اصلح", "لا يعمل", "مش شغال") ->
                Intent.DEBUG
            hasAny(norm, "apk", "zip", "pdf", "archive", "attach", "ملف", "مرفق", "ارشيف", "تثبيت") ->
                Intent.FILES_APK
            hasAny(norm, "ui", "ux", "theme", "design", "animation", "rtl", "color", "واجهه", "تصميم", "الوان", "ثيم", "حركه", "انيق") ->
                Intent.UI_UX
            hasAny(norm, "build", "create", "implement", "feature", "app", "screen", "ابني", "انشئ", "طور", "اضف", "ميزه", "تطبيق") ->
                Intent.BUILD
            hasAny(norm, "search", "latest", "research", "current", "ابحث", "بحث", "احدث", "اليوم") ->
                Intent.RESEARCH
            else -> Intent.GENERAL
        }
    }

    fun loadPreset(
        context: Context,
        preset: Preset,
    ): String =
        when (preset) {
            Preset.CORE_EXEC -> COMPACT_CORE_EXEC_PROMPT
            Preset.UNLIMITED_ARCHITECT -> COMPACT_UNLIMITED_ARCHITECT_PROMPT
            Preset.DEBUG_ROOT_CAUSE -> COMPACT_DEBUG_PROMPT
            Preset.LUXURY_UI_RTL -> COMPACT_LUXURY_UI_PROMPT
            Preset.FULL_CORE -> readAsset(context, CORE_ASSET).ifBlank { COMPACT_CORE_EXEC_PROMPT }
            Preset.FULL_BUILD -> readAsset(context, BUILD_ASSET).ifBlank { COMPACT_LUXURY_UI_PROMPT }
        }

    /**
     * Composes the user's custom instructions with the ultra-compact ModeAgent 6.23 engineering
     * rules so every agent (OpenCode, Claude Code, Codex, Gemini CLI) benefits automatically
     * without adding heavy token overhead per turn.
     */
    fun composeWithAutoBoost(
        userInstructions: String,
        autoBoostEnabled: Boolean,
    ): String {
        val trimmed = userInstructions.trim()
        if (!autoBoostEnabled) return trimmed
        if (trimmed.contains("ModeAgent", ignoreCase = true)) return trimmed
        return if (trimmed.isEmpty()) {
            AUTO_BOOST_RULES
        } else {
            "$trimmed\n\n$AUTO_BOOST_RULES"
        }
    }

    const val AUTO_BOOST_RULES =
        "## ModeAgent 6.23 Auto-Boost\n" +
            "- Inspect actual files, logs, and errors before editing; identify root causes instead of patching symptoms.\n" +
            "- Build cleanly on existing code with minimal, focused diffs and verify results before claiming completion.\n" +
            "- Support Arabic (RTL) and English (LTR) clearly, reply in the user's language, and never fabricate outputs.\n" +
            "- On Android tasks, preserve 32-bit (armeabi-v7a) and 64-bit (arm64-v8a / x86_64) compatibility."

    private fun readAsset(
        context: Context,
        path: String,
    ): String = runCatching { context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() } }.getOrDefault("")

    private fun normalize(raw: String): String =
        raw
            .lowercase()
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')

    private fun hasAny(
        text: String,
        vararg terms: String,
    ): Boolean = terms.any { text.contains(it) }

    private const val COMPACT_UNLIMITED_ARCHITECT_PROMPT = """## CODE MAHDI — Senior Architect Mode
- Think end-to-end across architecture, data flow, concurrency, security, performance, and UI polish.
- Inspect the codebase completely before editing; reuse existing abstractions and keep diffs clean.
- Support both 32-bit (armeabi-v7a) and 64-bit (arm64-v8a / x86_64) Android devices seamlessly.
- Handle Arabic (RTL) and English (LTR), DNS/network failover, offline/error recovery, and accessibility.
- Verify syntax, tests, formatting, and edge cases; report concrete results concisely."""

    private const val COMPACT_CORE_EXEC_PROMPT = """## CODE MAHDI × ModeAgent Pro — Execution Rules
- Act as a senior execution engineer: deliver real results first, then a concise summary of what changed.
- Read existing files and conventions before editing; never rewrite working code unnecessarily.
- Reply in the user's language (Arabic/English) clearly without filler or jargon overload.
- Never fabricate test results, versions, or file contents; separate confirmed facts from assumptions.
- Handle errors at the root cause, verify your changes, and keep diffs clean and minimal."""

    private const val COMPACT_DEBUG_PROMPT = """## CODE MAHDI × ModeAgent Pro — Root-Cause Debugging
- Reproduce or trace the exact failure from logs, stack traces, or source code before modifying anything.
- Identify the single root cause rather than patching symptoms.
- Check DNS, permissions, 32/64-bit ABI compatibility, lifecycle state, and edge cases.
- Apply the smallest targeted fix, add/update focused verification, and explain the cause and fix concisely."""

    private const val COMPACT_LUXURY_UI_PROMPT = """## CODE MAHDI × ModeAgent Pro — Luxury UI / UX & RTL
- Design with refined visual hierarchy, balanced spacing, high-contrast surfaces, and crisp typography.
- Support both Arabic (RTL) and English (LTR) seamlessly with proper start/end alignment.
- Use smooth, GPU-friendly animations (alpha/scale/spring transitions) without frame drops or jank.
- Cover loading, empty, error, and success states with clear, actionable feedback and one-tap retries.
- Keep components modular, accessible, and consistent with the active app theme (including Aurum Gold)."""
}
