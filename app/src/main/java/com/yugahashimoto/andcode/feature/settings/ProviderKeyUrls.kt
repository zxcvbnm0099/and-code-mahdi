package com.yugahashimoto.andcode.feature.settings

import java.net.URLEncoder

/**
 * Direct API key console URLs for 60+ LLM providers so users can jump straight to key creation
 * from Provider Settings, [ProviderAuthDialog], or [CustomProviderDialog].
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
            "github" to "https://github.com/settings/tokens/new?scopes=repo,read:user,read:org,workflow,gist,notifications",
            "github-copilot" to "https://github.com/settings/copilot",
            "nvidia" to "https://build.nvidia.com/explore/discover",
            "opencode" to "https://opencode.ai/zen",
            "freellm" to "https://openrouter.ai/settings/keys",
            "302" to "https://302.ai/apis/markets",
            "302ai" to "https://302.ai/apis/markets",
            "ai302" to "https://302.ai/apis/markets",
            "abacus" to "https://abacus.ai/app/route-llm-apis",
            "abliteration" to "https://abliteration.ai/",
            "abliterated" to "https://openrouter.ai/settings/keys",
            "cohere" to "https://dashboard.cohere.com/api-keys",
            "perplexity" to "https://www.perplexity.ai/settings/api",
            "siliconflow" to "https://cloud.siliconflow.cn/account/ak",
            "novita" to "https://novita.ai/settings/key-management",
            "sambanova" to "https://cloud.sambanova.ai/apis",
            "hyperbolic" to "https://app.hyperbolic.xyz/settings",
            "chutes" to "https://chutes.ai/app/api",
            "venice" to "https://venice.ai/settings/api",
            "moonshot" to "https://platform.moonshot.ai/console/api-keys",
            "kimi" to "https://platform.moonshot.ai/console/api-keys",
            "zhipu" to "https://open.bigmodel.cn/usercenter/apikeys",
            "zai" to "https://z.ai/manage-apikey/apikey-list",
            "z-ai" to "https://z.ai/manage-apikey/apikey-list",
            "minimax" to "https://platform.minimaxi.com/user-center/basic-information/interface-key",
            "dashscope" to "https://dashscope.console.aliyun.com/apiKey",
            "alibaba" to "https://bailian.console.aliyun.com/",
            "qwen" to "https://dashscope.console.aliyun.com/apiKey",
            "volcengine" to "https://console.volcengine.com/ark",
            "bedrock" to "https://console.aws.amazon.com/bedrock/",
            "amazon" to "https://console.aws.amazon.com/bedrock/",
            "azure" to "https://ai.azure.com/",
            "vertex" to "https://console.cloud.google.com/vertex-ai",
            "cloudflare" to "https://dash.cloudflare.com/profile/api-tokens",
            "replicate" to "https://replicate.com/account/api-tokens",
            "baseten" to "https://app.baseten.co/settings/api_keys",
            "modal" to "https://modal.com/settings/tokens",
            "nebius" to "https://studio.nebius.ai/settings/api-keys",
            "lambda" to "https://cloud.lambdalabs.com/api-keys",
            "inception" to "https://platform.inceptionlabs.ai/dashboard/api-keys",
            "synthetic" to "https://synthetic.new/settings",
            "nano-gpt" to "https://nano-gpt.com/api",
            "nanogpt" to "https://nano-gpt.com/api",
            "requesty" to "https://app.requesty.ai/api-keys",
            "helicone" to "https://www.helicone.ai/developer/api-keys",
            "portkey" to "https://app.portkey.ai/api-keys",
            "upstage" to "https://console.upstage.ai/api-keys",
            "stepfun" to "https://platform.stepfun.com/interface-key",
            "baichuan" to "https://platform.baichuan-ai.com/console/apikey",
            "yi" to "https://platform.lingyiwanwu.com/apikeys",
            "01" to "https://platform.01.ai/apikeys",
            "ollama" to "https://ollama.com/settings/keys",
            "lmstudio" to "https://lmstudio.ai/docs/app/api",
            "poe" to "https://poe.com/api_key",
            "kilo" to "https://kilocode.ai/",
            "pollinations" to "https://enter.pollinations.ai/",
            "featherless" to "https://featherless.ai/account/api-keys",
            "ai21" to "https://studio.ai21.com/account/api-key",
            "reka" to "https://platform.reka.ai/",
            "writer" to "https://app.writer.com/api-keys",
            "aleph" to "https://app.aleph-alpha.com/profile",
            "cortecs" to "https://cortecs.ai/",
            "glhf" to "https://glhf.chat/users/settings/api",
            "kluster" to "https://platform.kluster.ai/apikeys",
            "chutesai" to "https://chutes.ai/app/api",
        )

    fun forProvider(
        providerId: String,
        providerName: String = "",
    ): String? {
        val id = providerId.trim().lowercase()
        val name = providerName.trim().lowercase()
        return KEY_URLS[id]
            ?: KEY_URLS.entries.firstOrNull { (key, _) -> key.length >= 3 && (id.contains(key) || name.contains(key)) }?.value
            ?: if (id.contains('.') && !id.contains(' ')) "https://$id" else null
    }

    /** Returns a clean fallback web URL so every provider row can always open key instructions. */
    fun portalOrSearchUrl(
        providerId: String,
        providerName: String = providerId,
    ): String =
        forProvider(providerId, providerName)
            ?: "https://www.google.com/search?q=${URLEncoder.encode("$providerName API key", Charsets.UTF_8.name())}"
}
