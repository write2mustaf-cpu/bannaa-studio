package ai.m3ecanvas

import ai.m3ecanvas.data.AiClient
import ai.m3ecanvas.data.AiConfig
import ai.m3ecanvas.data.AiSettings
import ai.m3ecanvas.ui.components.ProviderBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The twenty providers, their addresses, and the one that fails on a phone: LM Studio on the local
 * network. These are the rules the screens rely on, tested without a screen.
 */
class ProviderSettingsTest {

    @Test
    fun everyProviderNamedInTheRequestIsThere() {
        val wanted = listOf(
            "openai", "claude", "gemini", "deepseek", "xai", "mistral", "groq", "openrouter",
            "together", "fireworks", "cohere", "perplexity", "qwen", "moonshot", "zhipu",
            "nvidia", "azure", "ollama", "lmstudio", "openhands", "intelligence", "custom",
        )
        val keys = AiClient.PROVIDERS.map { it.key }
        assertEquals(22, keys.size)
        wanted.forEach { assertTrue("missing provider $it", it in keys) }
    }

    @Test
    fun theLocalRuntimesNeedNoKeyAndTheRestDo() {
        assertFalse(AiClient.PROVIDERS.first { it.key == "ollama" }.needsKey)
        assertFalse(AiClient.PROVIDERS.first { it.key == "lmstudio" }.needsKey)
        assertTrue(AiClient.PROVIDERS.first { it.key == "openai" }.needsKey)
        assertTrue(AiClient.PROVIDERS.first { it.key == "azure" }.needsKey)
        /* the proxy answers only with a key: the LLM key, not the cloud key */
        assertTrue(AiClient.PROVIDERS.first { it.key == "openhands" }.needsKey)
    }

    @Test
    fun aPrivateAddressIsLocalAndTheOpenInternetIsNot() {
        listOf(
            "http://192.168.1.20:1234/v1",
            "http://10.0.0.7:11434/v1",
            "http://172.20.5.4:1234/v1",
            "http://localhost:1234/v1",
            "http://127.0.0.1:1234/v1",
            "http://mac-mini.local:1234/v1",
        ).forEach { assertTrue("$it should be local", AiClient.isLocal(it)) }
        listOf(
            "https://api.openai.com/v1",
            "http://8.8.8.8/v1",
            "http://172.32.0.1/v1",
            "https://example.com",
        ).forEach { assertFalse("$it should not be local", AiClient.isLocal(it)) }
    }

    @Test
    fun localhostOnAPhoneIsRecognisedAsTheWrongAddress() {
        assertTrue(AiClient.isLoopback("http://localhost:1234/v1"))
        assertTrue(AiClient.isLoopback("http://127.0.0.1:11434/v1"))
        assertFalse(AiClient.isLoopback("http://192.168.1.20:1234/v1"))
        assertFalse(AiClient.isLoopback("https://api.openai.com/v1"))
    }

    @Test
    fun azureCarriesItsApiVersionAndTheOthersDoNot() {
        val azure = AiSettings(
            provider = "azure",
            baseUrl = "https://res.openai.azure.com/openai/v1",
            model = "my-deployment",
            apiVersion = "2024-12-01-preview",
        )
        val url = AiClient().endpoint(azure)
        assertTrue(url, url.endsWith("/chat/completions?api-version=2024-12-01-preview"))

        val default = AiClient().endpoint(azure.copy(apiVersion = ""))
        assertTrue(default, default.endsWith("?api-version=2024-10-21"))

        val openai = AiClient().endpoint(AiSettings(provider = "openai", baseUrl = "https://api.openai.com/v1"))
        assertFalse(openai, openai.contains("api-version"))

        val anthropic = AiClient().endpoint(
            AiSettings(provider = "claude", baseUrl = "https://api.anthropic.com"),
        )
        assertTrue(anthropic, anthropic.endsWith("/v1/messages"))
    }

    @Test
    fun eachProvidersSettingsAreKeptApart() {
        val base = AiSettings()
        val withAzure = base.copy(
            provider = "azure",
            baseUrl = "https://res.openai.azure.com/openai/v1",
            model = "deploy",
            key = "azure-key",
            apiVersion = "2024-10-21",
        ).remember()
        val switched = withAzure.forProvider("openai", "https://api.openai.com/v1", "gpt-4.1")
        assertEquals("https://api.openai.com/v1", switched.baseUrl)
        assertEquals("", switched.key)
        assertEquals("", switched.apiVersion)
        val back = switched.forProvider("azure", "https://YOUR-RESOURCE.openai.azure.com/openai/v1", "")
        assertEquals("https://res.openai.azure.com/openai/v1", back.baseUrl)
        assertEquals("azure-key", back.key)
        assertEquals("2024-10-21", back.apiVersion)
        assertEquals("deploy", back.model)
    }

    @Test
    fun everyProviderHasAColourAndASeenMark() {
        AiClient.PROVIDERS.forEach { p ->
            assertNotNull("no colour for ${p.key}", ProviderBrand.colour(p.key))
            val mark = ProviderBrand.mark(p.key)
            if (mark != null) assertTrue("mark for ${p.key} is not a drawable", mark != 0)
        }
        /* the three without a faithful mark keep a monogram rather than a wrong logo */
        assertNull(ProviderBrand.mark("ollama"))
        assertNull(ProviderBrand.mark("lmstudio"))
        assertNull(ProviderBrand.mark("custom"))
        assertEquals("LM", ProviderBrand.monogram("lmstudio", "LM Studio"))
        assertEquals("O", ProviderBrand.monogram("ollama", "Ollama"))
        assertEquals(17, AiClient.PROVIDERS.count { ProviderBrand.mark(it.key) != null })
    }

    @Test
    fun theSavedSlotOfAProviderIsWhatTheChatSendsTo() {
        val saved = AiSettings(saved = mapOf("lmstudio" to AiConfig("http://192.168.1.20:1234/v1", "qwen2.5-7b", "", "")))
        val live = saved.forProvider("lmstudio", "http://localhost:1234/v1", "local-model")
        assertEquals("http://192.168.1.20:1234/v1", live.baseUrl)
        assertEquals("qwen2.5-7b", live.model)
        /* no key needed, so it counts as ready to send */
        assertTrue(AiClient().hasKey(live))
    }
}
