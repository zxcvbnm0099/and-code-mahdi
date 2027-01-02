package com.yugahashimoto.andcode.core.failover

import com.yugahashimoto.andcode.core.api.OpenCodeModel
import com.yugahashimoto.andcode.core.api.OpenCodeProvider
import com.yugahashimoto.andcode.feature.chat.ChatErrorKind
import com.yugahashimoto.andcode.feature.chat.classifyChatError
import com.yugahashimoto.andcode.feature.chat.isLimitOrQuotaError
import com.yugahashimoto.andcode.feature.chat.isSafeToAutoResume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoFailoverCascadeTest {
    private val providers =
        listOf(
            OpenCodeProvider(
                id = "anthropic",
                name = "Anthropic",
                models =
                    mapOf(
                        "claude-opus-4" to OpenCodeModel("claude-opus-4", "Claude Opus 4"),
                        "claude-3-5-haiku" to OpenCodeModel("claude-3-5-haiku", "Claude 3.5 Haiku"),
                    ),
            ),
            OpenCodeProvider(
                id = "openai",
                name = "OpenAI",
                models =
                    mapOf(
                        "gpt-5" to OpenCodeModel("gpt-5", "GPT-5"),
                        "gpt-4o-mini" to OpenCodeModel("gpt-4o-mini", "GPT-4o Mini"),
                    ),
            ),
            OpenCodeProvider(
                id = "groq",
                name = "Groq",
                models =
                    mapOf(
                        "llama-3.3-70b" to OpenCodeModel("llama-3.3-70b", "Llama 3.3 70B"),
                    ),
            ),
        )

    @Test
    fun `cascades strongest-first across distinct providers then switches agents`() {
        var now = 1_000L
        val cascade = AutoFailoverCascade(maxHops = 10, cooldownMs = 60_000L, nowMs = { now })
        val connected = setOf("anthropic", "openai", "groq")
        val agents =
            listOf(
                RuntimeCandidate("local", "OpenCode", 100),
                RuntimeCandidate("claude-local", "Claude Code", 90),
                RuntimeCandidate("codex-local", "Codex", 85),
            )

        val hop1 =
            cascade.nextAction(
                FailoverRequest(
                    "local",
                    "anthropic",
                    "claude-opus-4",
                    "Free usage limit reached",
                    providers,
                    connected,
                    availableRuntimes = agents,
                ),
            )
        assertEquals(FailoverAction.SwitchModel("openai", "gpt-5", 96, 1, "provider-quota"), hop1)

        val hop2 =
            cascade.nextAction(
                FailoverRequest("local", "openai", "gpt-5", "insufficient_quota", providers, connected, availableRuntimes = agents),
            )
        assertEquals(FailoverAction.SwitchModel("groq", "llama-3.3-70b", 79, 2, "provider-quota"), hop2)

        val hop3 =
            cascade.nextAction(
                FailoverRequest(
                    "local",
                    "groq",
                    "llama-3.3-70b",
                    "HTTP 402 Payment Required",
                    providers,
                    connected,
                    availableRuntimes = agents,
                ),
            )
        assertEquals(FailoverAction.SwitchAgent("claude-local", "Claude Code", 3, "runtime-exhausted"), hop3)

        val hop4 =
            cascade.nextAction(
                FailoverRequest("claude-local", null, null, "usage limit reached", emptyList(), emptySet(), availableRuntimes = agents),
            )
        assertEquals(FailoverAction.SwitchAgent("codex-local", "Codex", 4, "runtime-exhausted"), hop4)

        val hop5 =
            cascade.nextAction(
                FailoverRequest("codex-local", null, null, "usage limit reached", emptyList(), emptySet(), availableRuntimes = agents),
            )
        assertEquals(FailoverAction.Exhausted, hop5)

        now += 61_000L
        assertEquals(0, cascade.snapshot().activeProviderCooldowns)
        assertEquals(0, cascade.snapshot().activeRuntimeCooldowns)
    }

    @Test
    fun `explicit backup model runs first when usable`() {
        val cascade = AutoFailoverCascade()
        val action =
            cascade.nextAction(
                FailoverRequest(
                    currentRuntimeId = "local",
                    currentProviderId = "anthropic",
                    currentModelId = "claude-opus-4",
                    errorMessage = "HTTP 429 rate limit",
                    providers = providers,
                    connectedProviderIds = setOf("anthropic", "openai", "groq"),
                    explicitBackup = "groq" to "llama-3.3-70b",
                ),
            )
        assertTrue(action is FailoverAction.SwitchModel)
        val switch = action as FailoverAction.SwitchModel
        assertEquals("groq", switch.providerId)
        assertEquals("llama-3.3-70b", switch.modelId)
    }

    @Test
    fun `respects maxHops loop guard and resetAll clears cooldowns`() {
        val cascade = AutoFailoverCascade(maxHops = 1)
        val first =
            cascade.nextAction(
                FailoverRequest("local", "anthropic", "claude-opus-4", "429", providers, setOf("anthropic", "openai")),
            )
        assertTrue(first is FailoverAction.SwitchModel)
        val second =
            cascade.nextAction(
                FailoverRequest("local", "openai", "gpt-5", "429", providers, setOf("anthropic", "openai")),
            )
        assertEquals(FailoverAction.Exhausted, second)

        cascade.resetAll()
        assertEquals(0, cascade.snapshot().totalHops)
        assertEquals(0, cascade.snapshot().activeModelCooldowns)
    }

    @Test
    fun `wraps around across agents when allowWrapAround is enabled`() {
        val cascade = AutoFailoverCascade(maxHops = 6)
        val runtimes =
            listOf(
                RuntimeCandidate("opencode", "OpenCode", 90),
                RuntimeCandidate("claude", "Claude Code", 80),
                RuntimeCandidate("codex", "Codex", 70),
            )
        val hop1 = cascade.nextAction(wrapReq("opencode", runtimes))
        val hop2 = cascade.nextAction(wrapReq("claude", runtimes))
        val hop3 = cascade.nextAction(wrapReq("codex", runtimes))
        assertEquals(FailoverAction.SwitchAgent("claude", "Claude Code", 1, "runtime-exhausted"), hop1)
        assertEquals(FailoverAction.SwitchAgent("codex", "Codex", 2, "runtime-exhausted"), hop2)
        assertEquals(FailoverAction.SwitchAgent("opencode", "OpenCode", 3, "runtime-round-robin"), hop3)
    }

    private fun wrapReq(
        runtimeId: String,
        runtimes: List<RuntimeCandidate>,
    ) = FailoverRequest(
        currentRuntimeId = runtimeId,
        currentProviderId = null,
        currentModelId = null,
        errorMessage = "quota exceeded",
        providers = emptyList(),
        connectedProviderIds = emptySet(),
        availableRuntimes = runtimes,
        allowAgentSwitch = true,
        allowWrapAround = true,
    )

    @Test
    fun `classifies 402, resource_exhausted, and region-locked errors as failover eligible`() {
        assertEquals(ChatErrorKind.USAGE_LIMIT_REACHED, classifyChatError("HTTP 402 Payment Required"))
        assertEquals(ChatErrorKind.USAGE_LIMIT_REACHED, classifyChatError("RESOURCE_EXHAUSTED: quota exceeded"))
        assertTrue(isLimitOrQuotaError(classifyChatError("HTTP 402 Payment Required")))
        assertTrue(isLimitOrQuotaError(ChatErrorKind.MODEL_REGION_LOCKED))
        assertFalse(isSafeToAutoResume("HTTP 402 Payment Required"))
        assertFalse(isSafeToAutoResume("not available in your country"))
    }
}
