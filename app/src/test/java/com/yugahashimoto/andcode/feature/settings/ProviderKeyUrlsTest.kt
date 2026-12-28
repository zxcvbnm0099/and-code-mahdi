package com.yugahashimoto.andcode.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderKeyUrlsTest {
    @Test
    fun `returns direct key console URLs for known providers`() {
        assertEquals("https://platform.openai.com/api-keys", ProviderKeyUrls.forProvider("openai"))
        assertEquals("https://console.anthropic.com/settings/keys", ProviderKeyUrls.forProvider("anthropic"))
        assertEquals("https://openrouter.ai/settings/keys", ProviderKeyUrls.forProvider("openrouter"))
        assertEquals("https://openrouter.ai/settings/keys", ProviderKeyUrls.forProvider("freellm"))
        assertEquals("https://aistudio.google.com/app/apikey", ProviderKeyUrls.forProvider("google"))
        assertEquals("https://console.groq.com/keys", ProviderKeyUrls.forProvider("groq"))
        assertEquals("https://302.ai/apis/markets", ProviderKeyUrls.forProvider("ai302"))
        assertEquals("https://abacus.ai/app/route-llm-apis", ProviderKeyUrls.forProvider("abacus"))
        assertEquals("https://dashboard.cohere.com/api-keys", ProviderKeyUrls.forProvider("cohere"))
        assertEquals("https://www.perplexity.ai/settings/api", ProviderKeyUrls.forProvider("perplexity"))
        assertNotNull(ProviderKeyUrls.forProvider("custom-openrouter-proxy"))
        assertNotNull(ProviderKeyUrls.forProvider("abliteration.ai"))
    }

    @Test
    fun `returns null for unknown provider ids and falls back to search portal url`() {
        assertNull(ProviderKeyUrls.forProvider("my-private-local-server"))
        val fallback = ProviderKeyUrls.portalOrSearchUrl("my-private-local-server", "My Local AI")
        assertTrue(fallback.startsWith("https://www.google.com/search?q="))
        assertTrue(fallback.contains("My+Local+AI"))
    }
}
