package com.yugahashimoto.andcode.runtime.local

import com.yugahashimoto.andcode.feature.onboarding.formatDeviceArchBadge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.SocketTimeoutException
import java.nio.file.Files

class RuntimeEnhancementsTest {
    @Test
    fun `classifyInstallError labels timeouts, network, extraction, and arch errors`() {
        assertTrue(LocalRuntimeManager.classifyInstallError(SocketTimeoutException("read timed out")).startsWith("Timed out:"))
        assertTrue(LocalRuntimeManager.classifyInstallError(RuntimeException("HTTP 503 Service Unavailable")).startsWith("Network error:"))
        assertTrue(LocalRuntimeManager.classifyInstallError(RuntimeException("Failed to extract tar.gz")).startsWith("Extraction error:"))
        assertTrue(
            LocalRuntimeManager
                .classifyInstallError(RuntimeException("Unsupported ABI mips"))
                .startsWith("Unsupported architecture:"),
        )
    }

    @Test
    fun `formatDeviceArchBadge renders friendly 32-bit and 64-bit labels`() {
        assertEquals("64-bit (arm64-v8a)", formatDeviceArchBadge("arm64-v8a"))
        assertEquals("32-bit (armv7 / armeabi-v7a)", formatDeviceArchBadge("armeabi-v7a"))
        assertEquals("64-bit (x86_64)", formatDeviceArchBadge("x86_64"))
    }

    @Test
    fun `syncCustomPromptToGuestRootfs writes and clears both mirror files`() {
        val rootfs = Files.createTempDirectory("andcode-custom-prompt-test").toFile()
        try {
            syncCustomPromptToGuestRootfs(rootfs, "Prefer minimal diffs\nRun tests")
            val promptFile = File(rootfs, CUSTOM_PROMPT_RELATIVE_PATH)
            val agentsFile = File(rootfs, CUSTOM_AGENTS_MD_RELATIVE_PATH)
            assertTrue(promptFile.isFile)
            assertTrue(agentsFile.isFile)
            assertEquals("Prefer minimal diffs\nRun tests\n", promptFile.readText())
            assertEquals("Prefer minimal diffs\nRun tests\n", agentsFile.readText())

            syncCustomPromptToGuestRootfs(rootfs, "")
            assertTrue(!promptFile.exists())
            assertTrue(!agentsFile.exists())
        } finally {
            rootfs.deleteRecursively()
        }
    }

    @Test
    fun `localRuntimeEnvironment exports custom prompt env vars only when non-blank`() {
        val tmp = Files.createTempDirectory("andcode-env-test").toFile()
        try {
            val emptyEnv = localRuntimeEnvironment(emptyMap(), tmp, customPrompt = "   ")
            assertTrue("AND_CODE_CUSTOM_PROMPT_FILE" !in emptyEnv)
            assertTrue("AND_CODE_CUSTOM_PROMPT" !in emptyEnv)

            val populatedEnv = localRuntimeEnvironment(emptyMap(), tmp, customPrompt = "Always explain briefly")
            assertEquals(CUSTOM_PROMPT_GUEST_PATH, populatedEnv["AND_CODE_CUSTOM_PROMPT_FILE"])
            assertEquals("Always explain briefly", populatedEnv["AND_CODE_CUSTOM_PROMPT"])
        } finally {
            tmp.deleteRecursively()
        }
    }
}
