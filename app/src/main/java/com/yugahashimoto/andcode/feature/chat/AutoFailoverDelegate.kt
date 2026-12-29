package com.yugahashimoto.andcode.feature.chat

/** Outcome passed from [AutoFailoverDelegate] back to [ChatViewModel]. */
internal sealed interface AutoFailoverOutcome {
    data class SwitchModel(
        val providerId: String,
        val modelId: String,
        val score: Int,
        val hop: Int,
        val reason: String,
    ) : AutoFailoverOutcome

    data class SwitchAgent(
        val runtimeId: String,
        val agentLabel: String,
        val hop: Int,
        val reason: String,
    ) : AutoFailoverOutcome

    data object Exhausted : AutoFailoverOutcome
}

/**
 * Decouples multi-provider and multi-agent quota failover from [ChatViewModel]'s constructor so
 * existing call sites and detekt baselines remain unchanged.
 */
internal interface AutoFailoverDelegate {
    fun onFreshUserPrompt()

    fun nextAction(
        currentProviderId: String?,
        currentModelId: String?,
        errorMessage: String?,
    ): AutoFailoverOutcome

    fun onSwitchedModel(
        providerId: String,
        modelId: String,
        hop: Int,
    )

    fun onSwitchAgent(
        runtimeId: String,
        agentLabel: String,
        promptText: String,
        hop: Int,
    )
}
