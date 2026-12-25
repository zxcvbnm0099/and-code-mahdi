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
    fun `classifyInstallError labels dns, timeouts, network, extraction, and arch errors`() {
        assertTrue(
            LocalRuntimeManager
                .classifyInstallError(RuntimeException("DNS: transient error (try again later)"))
                .startsWith("Network/DNS error:"),
        )
        assertTrue(
            LocalRuntimeManager
                .classifyInstallError(SocketTimeoutException("read timed out"))
                .startsWith("Timed out:"),
        )
        assertTrue(
            LocalRuntimeManager
                .classifyInstallError(RuntimeException("HTTP 503 Service Unavailable"))
                .startsWith("Network/DNS error:"),
        )
        assertTrue(
            LocalRuntimeManager
                .classifyInstallError(RuntimeException("Failed to extract tar.gz"))
                .startsWith("Extraction error:"),
        )
        assertTrue(
            LocalRuntimeManager
                .classifyInstallError(RuntimeException("Unsupported ABI mips"))
                .startsWith("Unsupported architecture:"),
        )
    }

    @Test
    fun `choosePreferredAbi automatically selects fastest matching 32-bit or 64-bit abi`() {
        assertEquals(
            "arm64-v8a",
            RuntimeAbiResolver.choosePreferredAbi(
                isProcess64Bit = true,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                supported64BitAbis = listOf("arm64-v8a"),
                supported32BitAbis = listOf("armeabi-v7a"),
            ),
        )
        assertEquals(
            "armeabi-v7a",
            RuntimeAbiResolver.choosePreferredAbi(
                isProcess64Bit = false,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                supported64BitAbis = listOf("arm64-v8a"),
                supported32BitAbis = listOf("armeabi-v7a"),
            ),
        )
        assertEquals(
            "armeabi-v7a",
            RuntimeAbiResolver.choosePreferredAbi(
                isProcess64Bit = false,
                supportedAbis = listOf("armeabi-v7a", "armeabi"),
                supported64BitAbis = emptyList(),
                supported32BitAbis = listOf("armeabi-v7a", "armeabi"),
            ),
        )
        assertEquals(
            "x86_64",
            RuntimeAbiResolver.choosePreferredAbi(
                isProcess64Bit = true,
                supportedAbis = listOf("x86_64", "x86"),
                supported64BitAbis = listOf("x86_64"),
                supported32BitAbis = listOf("x86"),
            ),
        )
    }

    @Test
    fun `updateManagedHosts pre-resolves hosts idempotently without losing base entries`() {
        val rootfs = Files.createTempDirectory("andcode-dns-test").toFile()
        try {
            GuestNetworkConfig.writeGuestResolvConf(rootfs, listOf("192.168.1.1"))
            GuestNetworkConfig.writeGuestNsswitchConf(rootfs)
            val resolv = File(rootfs, "etc/resolv.conf").readText()
            assertTrue(resolv.startsWith("nameserver 192.168.1.1\n"))
            assertTrue(resolv.contains("options timeout:3 attempts:3 ndots:0"))
            assertEquals("hosts: files dns\n", File(rootfs, "etc/nsswitch.conf").readText())

            GuestNetworkConfig.updateManagedHosts(
                rootfs = rootfs,
                hostnames = listOf("dl-cdn.alpinelinux.org"),
                resolver = { listOf("151.101.2.133") },
            )
            GuestNetworkConfig.updateManagedHosts(
                rootfs = rootfs,
                hostnames = listOf("dl-cdn.alpinelinux.org"),
                resolver = { listOf("151.101.2.133") },
            )
            val hosts = File(rootfs, "etc/hosts").readText()
            assertTrue(hosts.contains("127.0.0.1 localhost"))
            assertEquals(1, hosts.split("151.101.2.133 dl-cdn.alpinelinux.org").size - 1)
            assertEquals(
                "https://alpine.global.ssl.fastly.net/alpine/v3.24/main\n" +
                    "https://alpine.global.ssl.fastly.net/alpine/v3.24/community\n",
                GuestNetworkConfig.alpineRepositoriesContent("3.24.1", "https://alpine.global.ssl.fastly.net/alpine"),
            )
            assertEquals(
                "deb https://deb.debian.org/debian bookworm main contrib non-free non-free-firmware\n" +
                    "deb https://deb.debian.org/debian bookworm-updates main contrib non-free non-free-firmware\n" +
                    "deb https://security.debian.org/debian-security bookworm-security main contrib non-free non-free-firmware\n",
                GuestNetworkConfig.debianSourcesContent(
                    "https://deb.debian.org/debian",
                    "https://security.debian.org/debian-security",
                ),
            )
            assertTrue("downloads.claude.ai" in GuestNetworkConfig.DEFAULT_PRE_RESOLVE_HOSTS)
            assertTrue("deb.debian.org" in GuestNetworkConfig.DEFAULT_PRE_RESOLVE_HOSTS)
            assertTrue("security.debian.org" in GuestNetworkConfig.DEFAULT_PRE_RESOLVE_HOSTS)
            assertTrue("registry.npmjs.org" in GuestNetworkConfig.DEFAULT_PRE_RESOLVE_HOSTS)
        } finally {
            rootfs.deleteRecursively()
        }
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
