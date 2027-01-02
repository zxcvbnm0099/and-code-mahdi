package com.yugahashimoto.andcode.core.failover

import com.yugahashimoto.andcode.core.api.OpenCodeProvider
import com.yugahashimoto.andcode.core.models.ModelRankingEngine

/** One selectable model candidate ordered in the failover cascade. */
data class FailoverCandidate(
    val providerId: String,
    val modelId: String,
    val score: Int,
    val isFree: Boolean,
)

/** One available runtime/agent target that can take over the task when a runtime is exhausted. */
data class RuntimeCandidate(
    val id: String,
    val label: String,
    val priority: Int,
)

/** Outcome returned by [AutoFailoverCascade.nextAction] after a limit/quota/rate error. */
sealed interface FailoverAction {
    data class SwitchModel(
        val providerId: String,
        val modelId: String,
        val score: Int,
        val hop: Int,
        val reason: String,
    ) : FailoverAction

    data class SwitchAgent(
        val runtimeId: String,
        val agentLabel: String,
        val hop: Int,
        val reason: String,
    ) : FailoverAction

    data object Exhausted : FailoverAction
}

/** Live counters surfaced in Project Status / diagnostics. */
data class FailoverSnapshot(
    val totalHops: Int,
    val activeProviderCooldowns: Int,
    val activeModelCooldowns: Int,
    val activeRuntimeCooldowns: Int,
)

/** Input snapshot for one failover step requested by the chat runtime. */
data class FailoverRequest(
    val currentRuntimeId: String?,
    val currentProviderId: String?,
    val currentModelId: String?,
    val errorMessage: String?,
    val providers: List<OpenCodeProvider>,
    val connectedProviderIds: Set<String>,
    val hiddenModelKeys: Set<String> = emptySet(),
    val explicitBackup: Pair<String, String>? = null,
    val availableRuntimes: List<RuntimeCandidate> = emptyList(),
    val allowAgentSwitch: Boolean = true,
    val allowWrapAround: Boolean = false,
)

/**
 * Coordinates automatic, loop-free failover across all connected providers/models (ordered
 * strongest to weakest via [ModelRankingEngine]) and across all available agent runtimes when a
 * quota, rate limit, or usage exhaustion error occurs.
 */
class AutoFailoverCascade(
    private val maxHops: Int = DEFAULT_MAX_HOPS,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private val exhaustedModels = LinkedHashMap<String, Long>()
    private val exhaustedProviders = LinkedHashMap<String, Long>()
    private val exhaustedRuntimes = LinkedHashMap<String, Long>()
    private var hopCount = 0

    @Synchronized
    fun resetAll() {
        exhaustedModels.clear()
        exhaustedProviders.clear()
        exhaustedRuntimes.clear()
        hopCount = 0
    }

    /** Clears per-turn hop limit while keeping active cooldowns until they expire. */
    @Synchronized
    fun startNewPromptCycle() {
        pruneExpired(nowMs())
        hopCount = 0
    }

    @Synchronized
    fun snapshot(): FailoverSnapshot {
        pruneExpired(nowMs())
        return FailoverSnapshot(
            totalHops = hopCount,
            activeProviderCooldowns = exhaustedProviders.size,
            activeModelCooldowns = exhaustedModels.size,
            activeRuntimeCooldowns = exhaustedRuntimes.size,
        )
    }

    @Synchronized
    fun nextAction(request: FailoverRequest): FailoverAction {
        val now = nowMs()
        pruneExpired(now)
        if (hopCount >= maxHops) return FailoverAction.Exhausted

        val providerWide = isProviderWideLimit(request.errorMessage)
        markCurrentExhausted(request.currentProviderId, request.currentModelId, providerWide, now)

        val nextModel = pickNextModel(request, preferOtherProvider = true)
        return if (nextModel != null) {
            hopCount++
            val reason = if (providerWide) "provider-quota" else "model-limit"
            FailoverAction.SwitchModel(nextModel.providerId, nextModel.modelId, nextModel.score, hopCount, reason)
        } else {
            switchToNextAgent(request, now)
        }
    }

    private fun switchToNextAgent(
        request: FailoverRequest,
        now: Long,
    ): FailoverAction {
        if (!request.allowAgentSwitch) return FailoverAction.Exhausted
        request.currentRuntimeId?.let { exhaustedRuntimes[it] = now + cooldownMs }
        val sortedRuntimes =
            request.availableRuntimes
                .sortedWith(compareByDescending<RuntimeCandidate> { it.priority }.thenBy { it.label.lowercase() })
        var nextRuntime = sortedRuntimes.firstOrNull { it.id != request.currentRuntimeId && it.id !in exhaustedRuntimes }
        var reason = "runtime-exhausted"
        if (nextRuntime == null && request.allowWrapAround && sortedRuntimes.size > 1) {
            // Wrap around smoothly: Agent 1 -> Agent 2 -> Agent 3 -> Agent 1 (bounded by maxHops).
            exhaustedRuntimes.clear()
            exhaustedModels.clear()
            exhaustedProviders.clear()
            val currentIdx = sortedRuntimes.indexOfFirst { it.id == request.currentRuntimeId }
            val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % sortedRuntimes.size else 0
            nextRuntime = sortedRuntimes[nextIdx]
            reason = "runtime-round-robin"
        }
        nextRuntime ?: return FailoverAction.Exhausted
        hopCount++
        return FailoverAction.SwitchAgent(
            runtimeId = nextRuntime.id,
            agentLabel = nextRuntime.label,
            hop = hopCount,
            reason = reason,
        )
    }

    /** Returns the display-ordered continuous agent rotation chain (1 -> 2 -> 3 -> ...). */
    fun orderedRotationChain(runtimes: List<RuntimeCandidate>): List<RuntimeCandidate> =
        runtimes.sortedWith(compareByDescending<RuntimeCandidate> { it.priority }.thenBy { it.label.lowercase() })

    private fun markCurrentExhausted(
        providerId: String?,
        modelId: String?,
        providerWide: Boolean,
        now: Long,
    ) {
        val expiresAt = now + cooldownMs
        if (!providerId.isNullOrBlank() && !modelId.isNullOrBlank()) {
            exhaustedModels[modelKey(providerId, modelId)] = expiresAt
        }
        if (providerWide && !providerId.isNullOrBlank()) {
            exhaustedProviders[providerId] = expiresAt
        }
    }

    private fun pickNextModel(
        request: FailoverRequest,
        preferOtherProvider: Boolean,
    ): FailoverCandidate? {
        val currentProviderId = request.currentProviderId
        val currentModelId = request.currentModelId
        val hiddenModelKeys = request.hiddenModelKeys
        val backupCandidate =
            request.explicitBackup
                ?.takeIf { (p, m) -> isBackupUsable(p, m, currentProviderId, currentModelId, hiddenModelKeys) }
                ?.let { (p, m) -> FailoverCandidate(p, m, ModelRankingEngine.rank(m).score, ModelRankingEngine.rank(m).isFree) }
        if (backupCandidate != null) return backupCandidate

        val activeConnected =
            if (request.connectedProviderIds.isEmpty()) {
                request.providers
            } else {
                request.providers.filter { it.id in request.connectedProviderIds }
            }
        val ranked =
            activeConnected
                .filter { it.id !in exhaustedProviders }
                .flatMap { provider ->
                    provider.models.values
                        .filter { it.status != "deprecated" }
                        .filter { model ->
                            val key = modelKey(provider.id, model.id)
                            key !in hiddenModelKeys &&
                                key !in exhaustedModels &&
                                (provider.id != currentProviderId || model.id != currentModelId)
                        }.map { model ->
                            val ranking = ModelRankingEngine.rank(model)
                            FailoverCandidate(provider.id, model.id, ranking.score, ranking.isFree)
                        }
                }
        if (ranked.isEmpty()) return null
        val sorted =
            if (preferOtherProvider && !currentProviderId.isNullOrBlank()) {
                ranked.sortedWith(
                    compareByDescending<FailoverCandidate> { it.providerId != currentProviderId }
                        .thenByDescending { it.score }
                        .thenByDescending { it.isFree }
                        .thenBy { it.providerId.lowercase() }
                        .thenBy { it.modelId.lowercase() },
                )
            } else {
                ranked.sortedWith(
                    compareByDescending<FailoverCandidate> { it.score }
                        .thenByDescending { it.isFree }
                        .thenBy { it.providerId.lowercase() }
                        .thenBy { it.modelId.lowercase() },
                )
            }
        return sorted.firstOrNull()
    }

    private fun isBackupUsable(
        providerId: String,
        modelId: String,
        currentProviderId: String?,
        currentModelId: String?,
        hiddenModelKeys: Set<String>,
    ): Boolean {
        if (providerId.isBlank() || modelId.isBlank()) return false
        if (providerId == currentProviderId && modelId == currentModelId) return false
        val key = modelKey(providerId, modelId)
        return providerId !in exhaustedProviders && key !in exhaustedModels && key !in hiddenModelKeys
    }

    private fun pruneExpired(now: Long) {
        exhaustedModels.entries.removeAll { it.value <= now }
        exhaustedProviders.entries.removeAll { it.value <= now }
        exhaustedRuntimes.entries.removeAll { it.value <= now }
    }

    companion object {
        const val DEFAULT_MAX_HOPS = 12
        const val DEFAULT_COOLDOWN_MS = 10L * 60L * 1000L

        private val PROVIDER_WIDE_SIGNALS =
            listOf(
                "free usage limit",
                "insufficient_quota",
                "credit balance",
                "out of credits",
                "credits exhausted",
                "billing limit",
                "monthly limit",
                "daily limit",
                "daily quota",
                "spending limit",
                "hard limit",
                "payment required",
                "http 402",
                "account limit",
                "five-hour limit",
                "weekly limit",
                "subscribe to opencode go",
                "exceeded your current quota",
            )

        fun modelKey(
            providerId: String,
            modelId: String,
        ): String = "$providerId/$modelId"

        fun isProviderWideLimit(errorMessage: String?): Boolean {
            val norm = errorMessage?.lowercase() ?: return false
            return PROVIDER_WIDE_SIGNALS.any(norm::contains)
        }
    }
}
