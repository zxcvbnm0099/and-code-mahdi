package com.yugahashimoto.andcode.feature.chat

import com.yugahashimoto.andcode.core.diagnostics.AppErrorLog
import com.yugahashimoto.andcode.runtime.local.AgentAccountStore
import com.yugahashimoto.andcode.runtime.local.AgentSignInFiles
import com.yugahashimoto.andcode.runtime.local.ModeAgentPromptEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class QuotaFailoverAndModeAgentTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `classifies OpenCode free usage limit message as USAGE_LIMIT_REACHED`() {
        val message =
            "Internal error: Free usage limit reached. " +
                "Connect a provider or subscribe to OpenCode Go to keep going, or switch models."
        val kind = classifyChatError(message)

        assertEquals(ChatErrorKind.USAGE_LIMIT_REACHED, kind)
        assertTrue(isLimitOrQuotaError(kind))
        assertFalse(isSafeToAutoResume(message))
    }

    @Test
    fun `composeWithAutoBoost appends ModeAgent rules idempotently and respects toggle`() {
        val base = "Always respond in concise Arabic."
        val boosted = ModeAgentPromptEngine.composeWithAutoBoost(base, autoBoostEnabled = true)
        assertTrue(boosted.contains(base))
        assertTrue(boosted.contains("ModeAgent 6.23 Auto-Boost"))

        val boostedTwice = ModeAgentPromptEngine.composeWithAutoBoost(boosted, autoBoostEnabled = true)
        assertEquals(boosted, boostedTwice)

        val disabled = ModeAgentPromptEngine.composeWithAutoBoost(base, autoBoostEnabled = false)
        assertEquals(base, disabled)

        val emptyBoosted = ModeAgentPromptEngine.composeWithAutoBoost("   ", autoBoostEnabled = true)
        assertEquals(ModeAgentPromptEngine.AUTO_BOOST_RULES, emptyBoosted)
    }

    @Test
    fun `AppErrorLog records reads counts and clears cleanly`() {
        val logFile = temporaryFolder.newFile("errors.log").apply { delete() }
        AppErrorLog.initForFile(logFile)

        assertEquals(0, AppErrorLog.count())
        AppErrorLog.record("ChatSession", "Free usage limit reached")
        AppErrorLog.record("BackupFailover", IllegalStateException("rate limited"))

        assertEquals(2, AppErrorLog.count())
        val recent = AppErrorLog.readRecent()
        assertTrue(recent.contains("Free usage limit reached"))
        assertTrue(recent.contains("IllegalStateException: rate limited"))

        AppErrorLog.clear()
        assertEquals(0, AppErrorLog.count())
        assertEquals("", AppErrorLog.readRecent())
    }

    @Test
    fun `AgentAccountStore switchToNext rotates across saved accounts and wraps around`() {
        val dir = temporaryFolder.newFolder("accounts")
        val fake = FakeSignInFiles()
        val store = AgentAccountStore(dir, fake)

        fake.setAccount("alpha@example.com", "token-a")
        assertTrue(store.setAsideCurrent())
        fake.setAccount("beta@example.com", "token-b")
        assertTrue(store.saveCurrent(addNew = true))

        assertEquals("beta@example.com", fake.currentLabel())
        assertTrue(store.switchToNext())
        assertEquals("alpha@example.com", fake.currentLabel())
        assertTrue(store.switchToNext())
        assertEquals("beta@example.com", fake.currentLabel())
    }

    private class FakeSignInFiles : AgentSignInFiles {
        private var label: String? = null
        private var token: ByteArray? = null

        fun setAccount(
            email: String,
            secret: String,
        ) {
            label = email
            token = secret.toByteArray(Charsets.UTF_8)
        }

        override fun currentLabel(): String? = label

        override fun snapshot(): Map<String, ByteArray>? = token?.let { mapOf("auth.json" to it) }

        override fun restore(parts: Map<String, ByteArray>) {
            val raw = parts["auth.json"] ?: return
            token = raw
            label =
                when (raw.toString(Charsets.UTF_8)) {
                    "token-a" -> "alpha@example.com"
                    "token-b" -> "beta@example.com"
                    else -> null
                }
        }

        override fun clear() {
            label = null
            token = null
        }
    }
}
