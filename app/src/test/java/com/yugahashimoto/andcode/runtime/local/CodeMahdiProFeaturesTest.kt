package com.yugahashimoto.andcode.runtime.local

import com.yugahashimoto.andcode.core.util.ConversationReportExporter
import com.yugahashimoto.andcode.core.util.ModeAgentMarkdownCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeMahdiProFeaturesTest {
    @Test
    fun `markdown cleaner strips raw syntax while preserving readable structure`() {
        val raw = "## Title\n\nHello **world** with `code` and ~~old~~.\n- Item 1\n* Item 2\n[Docs](https://example.com)"
        val cleaned = ModeAgentMarkdownCleaner.toPlainText(raw)

        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("~~"))
        assertFalse(cleaned.contains("## "))
        assertTrue(cleaned.contains("Title"))
        assertTrue(cleaned.contains("• Item 1"))
        assertTrue(cleaned.contains("• Item 2"))
        assertTrue(cleaned.contains("Docs (https://example.com)"))
    }

    @Test
    fun `token estimator handles blank, ascii, and arabic text`() {
        assertEquals(0, ModeAgentMarkdownCleaner.estimateTokens(""))
        assertEquals(0, ModeAgentMarkdownCleaner.estimateTokens("   "))
        assertTrue(ModeAgentMarkdownCleaner.estimateTokens("Hello world from CODE MAHDI") > 0)
        assertTrue(ModeAgentMarkdownCleaner.estimateTokens("مرحبا بك في تطبيق كود مهدي") > 0)
    }

    @Test
    fun `network health probe classifies latency tiers accurately`() {
        assertEquals(NetworkHealthProbe.HealthTier.FAST, NetworkHealthProbe.classifyTier(true, 120L))
        assertEquals(NetworkHealthProbe.HealthTier.MODERATE, NetworkHealthProbe.classifyTier(true, 450L))
        assertEquals(NetworkHealthProbe.HealthTier.SLOW, NetworkHealthProbe.classifyTier(true, 1_500L))
        assertEquals(NetworkHealthProbe.HealthTier.FAILED, NetworkHealthProbe.classifyTier(false, null))
    }

    @Test
    fun `conversation report exporter produces structured markdown and wraps long lines`() {
        val md =
            ConversationReportExporter.formatMarkdownReport(
                title = "Build Check",
                entries =
                    listOf(
                        ConversationReportExporter.Entry("User", "Fix DNS", 1_700_000_000_000L),
                        ConversationReportExporter.Entry("Assistant", "Synced resolv.conf and hosts."),
                    ),
                generatedAtMillis = 1_700_000_000_000L,
            )
        assertTrue(md.startsWith("# Build Check"))
        assertTrue(md.contains("Messages: 2"))
        assertTrue(md.contains("## 1. User"))
        assertTrue(md.contains("## 2. Assistant"))

        val wrapped = ConversationReportExporter.wrapLine("word ".repeat(30).trim(), 40)
        assertTrue(wrapped.size >= 3)
        assertTrue(wrapped.all { it.length <= 40 })
    }
}
