package com.yugahashimoto.andcode.core.util

/**
 * Clean Markdown-to-plain-text formatter and token estimator inspired by ModeAgent 6.23's `Md.java`.
 *
 * Removes raw Markdown symbols (`**`, `~~`, `#`, `` ` ``, fences, horizontal rules) while keeping
 * structure readable (bullet glyphs `• `, intact line breaks) — ideal for TTS voice output,
 * clean text sharing, and PDF/plain-text conversation exports.
 */
object ModeAgentMarkdownCleaner {
    private val FENCE_REGEX = Regex("```[a-zA-Z0-9_+.-]*\\r?\\n?([\\s\\S]*?)```")
    private val HEADING_REGEX = Regex("(?m)^\\s{0,3}#{1,6}\\s+(.*)$")
    private val BULLET_REGEX = Regex("(?m)^\\s*[-*•]\\s+")
    private val HR_REGEX = Regex("(?m)^\\s*([-*_])\\1{2,}\\s*$")
    private val BOLD_REGEX = Regex("\\*\\*(.+?)\\*\\*", RegexOption.DOT_MATCHES_ALL)
    private val STRIKE_REGEX = Regex("~~(.+?)~~", RegexOption.DOT_MATCHES_ALL)
    private val INLINE_CODE_REGEX = Regex("`([^`\\n]+)`")
    private val ITALIC_STAR_REGEX = Regex("(?<!\\*)\\*([^*\\n]+?)\\*(?!\\*)")
    private val ITALIC_UNDER_REGEX = Regex("(?<!_)_([^_\\n]+?)_(?!_)")
    private val LINK_REGEX = Regex("\\[([^]]+)]\\(([^)]+)\\)")
    private val EXTRA_BLANK_LINES = Regex("\\n{3,}")

    fun toPlainText(raw: String?): String {
        if (raw.isNullOrEmpty()) return ""
        var text = raw.replace("\r\n", "\n")
        text = FENCE_REGEX.replace(text) { it.groupValues[1].trimEnd() }
        text = LINK_REGEX.replace(text) { "${it.groupValues[1]} (${it.groupValues[2]})" }
        text = HEADING_REGEX.replace(text) { it.groupValues[1].trim() }
        text = BULLET_REGEX.replace(text, "• ")
        text = HR_REGEX.replace(text, "")
        text = INLINE_CODE_REGEX.replace(text) { it.groupValues[1] }
        text = BOLD_REGEX.replace(text) { it.groupValues[1] }
        text = STRIKE_REGEX.replace(text) { it.groupValues[1] }
        text = ITALIC_STAR_REGEX.replace(text) { it.groupValues[1] }
        text = ITALIC_UNDER_REGEX.replace(text) { it.groupValues[1] }
        text = text.replace("**", "").replace("~~", "")
        text = EXTRA_BLANK_LINES.replace(text, "\n\n")
        return text.trim()
    }

    /** Fast local estimate for LLM tokens (handles both ASCII code and multi-byte Arabic text). */
    fun estimateTokens(text: String?): Int {
        if (text.isNullOrBlank()) return 0
        var asciiChars = 0
        var nonAsciiChars = 0
        for (ch in text) {
            if (ch.code < 128) asciiChars++ else nonAsciiChars++
        }
        val asciiTokens = (asciiChars + 3) / 4
        val unicodeTokens = (nonAsciiChars + 1) / 2
        return (asciiTokens + unicodeTokens).coerceAtLeast(1)
    }
}
