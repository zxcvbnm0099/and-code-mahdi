package com.yugahashimoto.andcode.core.models

/** Protocol style of a public free inference server in [FreeServerCatalog]. */
enum class FreeServerProtocol(
    val label: String,
) {
    OPENAI_COMPATIBLE("OpenAI-Compatible"),
    GRADIO_SPACE("Gradio Space"),
    DISPATCH_SESSION("Guest Dispatch"),
    GUEST_CHAT("Guest Chat"),
    DIRECT_API("Direct HTTP"),
}

/** One direct public AI server entry without API-key or anti-bot bypass requirements. */
data class FreeServerEntry(
    val id: String,
    val displayName: String,
    val endpointUrl: String,
    val defaultModel: String,
    val protocol: FreeServerProtocol,
    val priority: Int,
    val notes: String = "",
) {
    /** Base URL suitable for OpenAI-compatible provider configuration. */
    fun openAiBaseUrl(): String =
        endpointUrl
            .removeSuffix("/chat/completions")
            .removeSuffix("/")
}

/**
 * Curated catalog of 61 direct, public AI endpoints integrated from the user's server pack.
 *
 * Intentionally excludes endpoints requiring anti-bot or proof-of-work challenge solving
 * (Turnstile, Altcha, custom PoW headers).
 */
object FreeServerCatalog {
    val all: List<FreeServerEntry> =
        listOf(
            // Tier 1: Direct OpenAI-compatible endpoints (best for failover & Custom Providers)
            oai("kilo_gateway", "Kilo Gateway", "https://ai-gateway.kilo.ai/api/v1/chat/completions", "kilo-auto/free", 98, "Free routes"),
            oai("pollinations", "Pollinations AI", "https://text.pollinations.ai/openai", "openai", 96, "Anonymous OpenAI route"),
            oai(
                "ovhcloud",
                "OVHcloud Kepler",
                "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions",
                "Qwen3.8-27B",
                95,
                "Anonymous; 1200-token cap",
            ),
            oai("tensornet", "TensorNet", "https://api.tensornet.app/v1/chat/completions", "qwen/qwen3-14b", 94, "Anonymous OpenAI API"),
            oai(
                "blockrun",
                "BlockRun",
                "https://blockrun.ai/api/v1/chat/completions",
                "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
                93,
                "No API key",
            ),
            oai(
                "huggingface_space",
                "HF Qwen4-35B",
                "https://apathy-exe-qwen4-35b-a3b.hf.space/v1/chat/completions",
                "qwen4-35b-a3b",
                92,
                "Public HF Space",
            ),
            oai("obscurify", "Obscurify AI", "https://obscurify.ai/anon/chat/completions", "deepseek/deepseek-v4-flash", 91, "Anon route"),
            oai("vireonix", "Vireonix", "https://vireonix.ai/v1/chat/completions", "auto", 89, "No API key"),
            oai("flm", "FLM StoneChat", "https://flm.stonech.at/v1/chat/completions", "auto", 88, "No API key"),
            oai("jarvisclaw", "JarvisClaw", "https://api.jarvisclaw.ai/v1/chat/completions", "auto/free", 87, "No API key"),
            oai("apisfreellm", "APIsFreeLLM", "https://api.apisfreellm.com/v1/chat/completions", "free-ai", 86, "1 req/s per IP"),
            oai("aifreeapikey", "AIFreeApiKey", "https://api.aifreeapikey.com/v1/chat/completions", "free-ai", 85, "Anonymous OpenAI API"),
            oai("free_ai", "Free.ai", "https://api.free.ai/v1/chat/completions", "auto", 84, "No API key"),
            oai("grexlabs", "GrexLabs", "https://www.grexlabs.in/api/v1/chat/completions", "auto:free", 83, "No API key"),
            oai("cehpoint", "Cehpoint AI", "https://ai-api.cehpoint.co.in/v1/chat/completions", "cehpoint-ai", 82, "Anonymous OpenAI API"),
            oai("ai_horde", "AI Horde", "https://oai.aihorde.net/v1/chat/completions", "koboldcpp/Qwen3-0.6B", 81, "Community workers"),
            oai("freeapikeyllm", "FreeApiKeyLLM", "https://api.freeapikeyllm.com/v1/chat/completions", "free-ai", 80),
            oai("freekeyaiapi", "FreeKeyAiApi", "https://api.freekeyaiapi.com/v1/chat/completions", "free-ai", 79),
            oai("freeopenaiapikey", "FreeOpenAiApiKey", "https://api.freeopenaiapikey.com/v1/chat/completions", "free-ai", 78),
            oai("freeapillm", "FreeApiLLM", "https://api.freeapillm.com/v1/chat/completions", "free-ai", 77),
            oai("apiaifree", "ApiAiFree", "https://api.apiaifree.com/v1/chat/completions", "free-ai", 76, "Sequential use"),
            oai("freeaikeyapi", "FreeAiKeyApi", "https://api.freeaikeyapi.com/v1/chat/completions", "free-ai", 75),
            oai("apillmfree", "ApiLLMFree", "https://api.apillmfree.com/v1/chat/completions", "free-ai", 74),
            // Tier 2: Direct HTTP chat APIs
            direct("deepseek", "Deep-Seek.ai", "https://deep-seek.ai", "deepseek/deepseek-v4-flash", 73),
            direct("chatai", "ChatAI.org", "https://chatai.org", "anthropic/claude-haiku-5.5", 72),
            direct("chat3", "Chat3.me", "https://chat3.me/api/chat/", "openai", 71),
            direct("opensatan", "OpenSatan", "https://opensatan.com/api/chat", "gemma-4-26b-a4b-it", 70),
            direct("filebrain", "FileBrain", "https://filebrain.pro/api/chat/v1/", "auto", 69),
            direct("freeanonymousai", "FreeAnonymousAI", "https://freeanonymousai.com/api/generate", "auto", 68),
            direct("kidschatgpt", "KidsChatGPT", "https://kidschatgpt.com/api/chat", "default", 67),
            direct("chatgratis", "ChatGratis", "https://www.chatgratis.com.br", "nvidia/nemotron-3.5-lightning:free", 66),
            direct("chagpt", "ChaGPT.ai", "https://chagpt.ai", "google/gemini-2.5-flash-lite", 65),
            direct("chatgpptfree", "ChatGPPTFree", "https://chatgpptfree.co.uk", "openai/gpt-oss-20b", 64),
            direct("openclaw_freellms", "OpenClaw FreeLLMs", "https://openclaw.freellms.net", "auto", 63),
            direct("chatgot", "ChatGot Preview", "https://api-preview.chatgot.io/api/v1/char-gpt/conversations", "model_id:1", 62),
            direct("arsene", "Arsene Chat", "https://arsene.chat/api/chat", "uc-free", 61),
            direct("carpathian", "Carpathian AI", "https://api.carpathian.ai", "4e069071635c5568", 60),
            direct("nation_ai", "Nation AI", "https://chatbox.botnation.ai", "auto", 59),
            // Tier 3: Public guest chat sessions
            guest("quenzai", "QuenzAI", "https://quenzai.com", "alibaba/qwen3.7-flash", 58),
            guest("chatitaliano", "ChatItaliano", "https://chat-italiano.com", "alibaba/qwen3.7-flash", 57),
            guest("chatportugues", "ChatPortugues", "https://chatportugues.com", "alibaba/qwen3.7-flash", 56),
            guest("holachatai", "HolaChatAI", "https://holachatai.com", "alibaba/qwen3.7-flash", 55),
            guest("nowaskai", "NowAskAI", "https://nowaskai.com", "alibaba/qwen3.7-flash", 54),
            guest("chatfrancais", "ChatFrancais", "https://www.chatfrancais.fr", "alibaba/qwen3.7-flash", 53),
            guest("free_ai_chat", "Free-AI-Chat", "https://free-ai-chat.com", "alibaba/qwen3.7-flash", 52),
            // Tier 4: Guest dispatch sessions
            dispatch("aiwithnorestrictions", "AIWithNoRestrictions", "https://aiwithnorestrictions.com", 51),
            dispatch("bestprivateai", "BestPrivateAI", "https://bestprivateai.com", 50),
            dispatch("iasincensura", "IASinCensura", "https://iasincensura.ai", 49),
            dispatch("notrack", "NoTrack AI", "https://notrack.ai", 48),
            dispatch("ainologin", "AINoLogin", "https://ainologin.com", 47),
            dispatch("nofilterai", "NoFilterAI", "https://nofilterai.ai", 46),
            // Tier 5: Public Hugging Face Gradio / Docker Spaces
            space("ak_chatbot", "AK Chatbot Space", "https://akashkomuravelli-ak-chatbot.hf.space/chat", "openai/gpt-oss-20b", 45),
            space("phi4_engine", "Phi-4 Mini Engine", "https://pagareajinkya04-phi-4-mini-instruct.hf.space/api/chat", "Phi-4-mini", 44),
            space(
                "jamesb040_hermes",
                "Hermes-3 Llama-3.2 3B",
                "https://jamesb040-uncensored-text-hermes-3-llama-3-2-3b.hf.space",
                "Hermes-3",
                43,
            ),
            space("shampi_qwen", "Qwen3.5 2B Space", "https://shampi-qwen-uncensored-chat.hf.space", "Qwen3.5-2B", 42),
            space(
                "qwen_coder_space",
                "Qwen2.5-Coder 1.5B",
                "https://harishkumar12k-qwen2-5-coder-1-5b-q4-k-m-gguf.hf.space",
                "Qwen2.5-Coder-1.5B",
                41,
            ),
            space("phi35_space", "Phi-3.5 Mini ITA", "https://anakin87-phi-3-5-mini-ita.hf.space", "Phi-3.5-mini-ITA", 40),
            space("qwen_chat_space", "Qwen2.5 0.5B", "https://recentechstudio-qwen2-5-0-5b.hf.space", "Qwen2.5-0.5B", 39),
            space("amsavarthan44_gemma", "Gemma 3 270M IT", "https://amsavarthan44-gemma-3-270m.hf.space", "gemma-3-270m-it", 38),
            space("gemma270_space", "Gemma 3 270M Heretic", "https://chmielvu-gemma-3-270m-heretic.hf.space", "gemma-3-270m", 37),
            space("smollm2_space", "SmolLM2 135M", "https://2012hhh2012-smollm2-135m-instruct.hf.space", "SmolLM2-135M", 36),
        ).sortedByDescending { it.priority }

    fun openAiCompatible(): List<FreeServerEntry> = all.filter { it.protocol == FreeServerProtocol.OPENAI_COMPATIBLE }

    fun byId(id: String): FreeServerEntry? = all.firstOrNull { it.id == id }

    fun search(query: String): List<FreeServerEntry> {
        val norm = query.trim()
        if (norm.isEmpty()) return all
        return all.filter {
            it.displayName.contains(norm, ignoreCase = true) ||
                it.id.contains(norm, ignoreCase = true) ||
                it.defaultModel.contains(norm, ignoreCase = true) ||
                it.endpointUrl.contains(norm, ignoreCase = true)
        }
    }

    private fun oai(
        id: String,
        name: String,
        url: String,
        model: String,
        priority: Int,
        notes: String = "",
    ) = FreeServerEntry(id, name, url, model, FreeServerProtocol.OPENAI_COMPATIBLE, priority, notes)

    private fun direct(
        id: String,
        name: String,
        url: String,
        model: String,
        priority: Int,
    ) = FreeServerEntry(id, name, url, model, FreeServerProtocol.DIRECT_API, priority)

    private fun guest(
        id: String,
        name: String,
        url: String,
        model: String,
        priority: Int,
    ) = FreeServerEntry(id, name, url, model, FreeServerProtocol.GUEST_CHAT, priority, "Guest session")

    private fun dispatch(
        id: String,
        name: String,
        url: String,
        priority: Int,
    ) = FreeServerEntry(id, name, url, "auto", FreeServerProtocol.DISPATCH_SESSION, priority, "Guest dispatch")

    private fun space(
        id: String,
        name: String,
        url: String,
        model: String,
        priority: Int,
    ) = FreeServerEntry(id, name, url, model, FreeServerProtocol.GRADIO_SPACE, priority, "Public HF Space")
}
