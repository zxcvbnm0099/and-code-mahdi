package com.yugahashimoto.andcode.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class CustomPromptRepositoryTest {
    @Test
    fun `decodes utf8 markdown preserving special shell characters`() {
        val raw = "Use \$HOME and \"quotes\", 'single', `backticks`, and \\backslash.\nLine 2"
        val result = CustomPromptRepository.decodeCustomPromptBytes("rules.md", raw.toByteArray(StandardCharsets.UTF_8))

        assertTrue(result is CustomPromptImportResult.Success)
        val ok = result as CustomPromptImportResult.Success
        assertEquals(raw, ok.content)
        assertEquals("rules.md", ok.fileName)
        assertFalse(ok.truncated)
    }

    @Test
    fun `decodes utf8 with bom`() {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val body = "تعليمات عربية مخصصة".toByteArray(StandardCharsets.UTF_8)
        val result = CustomPromptRepository.decodeCustomPromptBytes("ar.txt", bom + body)

        assertTrue(result is CustomPromptImportResult.Success)
        assertEquals("تعليمات عربية مخصصة", (result as CustomPromptImportResult.Success).content)
    }

    @Test
    fun `decodes utf16le bom without binary false positive`() {
        val bom = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
        val body = "hello".toByteArray(StandardCharsets.UTF_16LE)
        val result = CustomPromptRepository.decodeCustomPromptBytes("u16.txt", bom + body)

        assertTrue(result is CustomPromptImportResult.Success)
        assertEquals("hello", (result as CustomPromptImportResult.Success).content)
    }

    @Test
    fun `rejects binary file containing null bytes`() {
        val binary = byteArrayOf(0x7F, 0x45, 0x4C, 0x46, 0x00, 0x01, 0x02)
        val result = CustomPromptRepository.decodeCustomPromptBytes("app.bin", binary)

        assertTrue(result is CustomPromptImportResult.BinaryFileRejected)
    }

    @Test
    fun `utf8 truncation does not split multibyte characters`() {
        val text = "مرحبا" // 5 Arabic chars, 10 UTF-8 bytes
        val (truncated, didTruncate) = CustomPromptRepository.truncateToMaxUtf8Bytes(text, 5)

        assertTrue(didTruncate)
        assertEquals("مر", truncated)
    }

    @Test
    fun `effective prompt is empty when disabled`() {
        val state = CustomPromptState(content = "Do tests", isEnabled = false)
        assertEquals("", state.effectivePrompt())
        assertEquals(1, state.lineCount)
        assertEquals(8, state.characterCount)
    }
}
