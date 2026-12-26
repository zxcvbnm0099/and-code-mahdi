package com.yugahashimoto.andcode.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        assertNotNull(ProviderKeyUrls.forProvider("custom-openrouter-proxy"))
    }

    @Test
    fun `returns null for unknown provider ids`() {
        assertNull(ProviderKeyUrls.forProvider("my-private-local-server"))
    }
}
