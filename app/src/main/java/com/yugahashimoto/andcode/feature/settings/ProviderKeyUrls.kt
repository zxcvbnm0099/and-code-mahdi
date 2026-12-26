package com.yugahashimoto.andcode.feature.settings

/**
 * Direct API key console URLs for popular LLM providers so users can open the key creation page
 * in one tap from [ProviderAuthDialog] or [CustomProviderDialog].
 */
internal object ProviderKeyUrls {
    private val KEY_URLS =
        mapOf(
            "openai" to "https://platform.openai.com/api-keys",
            "anthropic" to "https://console.anthropic.com/settings/keys",
            "google" to "https://aistudio.google.com/app/apikey",
            "gemini" to "https://aistudio.google.com/app/apikey",
            "openrouter" to "https://openrouter.ai/settings/keys",
            "deepseek" to "https://platform.deepseek.com/api_keys",
            "groq" to "https://console.groq.com/keys",
            "xai" to "https://console.x.ai/",
            "mistral" to "https://console.mistral.ai/api-keys/",
            "together" to "https://api.together.ai/settings/api-keys",
            "togetherai" to "https://api.together.ai/settings/api-keys",
            "fireworks" to "https://fireworks.ai/account/api-keys",
            "cerebras" to "https://cloud.cerebras.ai/",
            "deepinfra" to "https://deepinfra.com/dash/api_keys",
            "huggingface" to "https://huggingface.co/settings/tokens",
            "github" to "https://github.com/settings/tokens",
            "github-copilot" to "https://github.com/settings/copilot",
            "nvidia" to "https://build.nvidia.com/explore/discover",
            "opencode" to "https://opencode.ai/zen",
            "freellm" to "https://openrouter.ai/settings/keys",
        )

    fun forProvider(providerId: String): String? {
        val id = providerId.trim().lowercase()
        return KEY_URLS[id] ?: KEY_URLS.entries.firstOrNull { (key, _) -> id.contains(key) }?.value
    }
}
