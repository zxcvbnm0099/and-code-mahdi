package com.yugahashimoto.andcode.runtime.local

import com.yugahashimoto.andcode.core.util.ModeAgentFileClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class ModeAgentIntegrationTest {
    @Test
    fun `analyzeIntent classifies Arabic and English requests accurately`() {
        assertEquals(ModeAgentPromptEngine.Intent.NETWORK_DNS, ModeAgentPromptEngine.analyzeIntent("DNS transient error 429"))
        assertEquals(ModeAgentPromptEngine.Intent.DEBUG, ModeAgentPromptEngine.analyzeIntent("اصلح هذا الخطأ في التطبيق"))
        assertEquals(ModeAgentPromptEngine.Intent.FILES_APK, ModeAgentPromptEngine.analyzeIntent("افحص ملف apk المرفق"))
        assertEquals(ModeAgentPromptEngine.Intent.UI_UX, ModeAgentPromptEngine.analyzeIntent("طور تصميم الواجهة والألوان"))
        assertEquals(ModeAgentPromptEngine.Intent.BUILD, ModeAgentPromptEngine.analyzeIntent("ابني ميزة جديدة للتطبيق"))
        assertEquals(ModeAgentPromptEngine.Intent.RESEARCH, ModeAgentPromptEngine.analyzeIntent("search latest release"))
    }

    @Test
    fun `file classifier categorizes files and detects zip magic bytes`() {
        assertEquals(ModeAgentFileClassifier.Kind.APK, ModeAgentFileClassifier.classify("code-mahdi.apk"))
        assertEquals(ModeAgentFileClassifier.Kind.HTML, ModeAgentFileClassifier.classify("index.html"))
        assertEquals(ModeAgentFileClassifier.Kind.TEXT, ModeAgentFileClassifier.classify("Main.kt"))
        assertEquals(ModeAgentFileClassifier.Kind.PDF, ModeAgentFileClassifier.classify("guide.pdf"))
        assertEquals(ModeAgentFileClassifier.Kind.IMAGE, ModeAgentFileClassifier.classify("shot.webp"))
        assertEquals("application/vnd.android.package-archive", ModeAgentFileClassifier.mimeType("app.apk"))

        val zipFile = Files.createTempFile("modeagent-zip-test", ".bin").toFile()
        val textFile = Files.createTempFile("modeagent-txt-test", ".txt").toFile()
        try {
            zipFile.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            textFile.writeText("hello")
            assertTrue(ModeAgentFileClassifier.looksLikeZip(zipFile))
            assertFalse(ModeAgentFileClassifier.looksLikeZip(textFile))
        } finally {
            zipFile.delete()
            textFile.delete()
        }
    }
}
