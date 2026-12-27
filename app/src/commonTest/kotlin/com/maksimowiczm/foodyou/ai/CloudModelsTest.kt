package com.maksimowiczm.foodyou.ai

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlin.test.*
import kotlin.time.Duration.Companion.hours
import kotlin.time.TestTimeSource
import kotlinx.coroutines.test.runTest

class CloudModelsTest {
    private fun claude(id: String, line: String?, created: String, extra: String = "") =
        """{"id":"$id","line":${line?.let { "\"$it\"" }},"created_at":"$created","lifecycle":"active"$extra}"""

    @Test fun newestClaudeModelOfTheLineWinsByReleaseDate() {
        val models = parseClaudeModels("""{"data":[
            ${claude("claude-opus-5-5", "opus", "2026-09-21T00:00:00Z")},
            ${claude("claude-opus-5-6", "opus", "2026-12-21T00:00:00Z", ""","capabilities":{"image_input":{"supported":true},"server_tools":{"web_search":{"supported":false}},"effort":{"supported":true,"low":{"supported":true},"high":{"supported":true},"max":{"supported":false}}}""")},
            ${claude("claude-sonnet-5-6", "sonnet", "2026-12-21T00:00:00Z")},
            ${claude("claude-opus-lab", null, "2027-01-01T00:00:00Z")},
            {"id":"claude-opus-9","line":"opus","created_at":"2028-01-01T00:00:00Z","lifecycle":"retired"}]}""")
        assertEquals("claude-opus-5-6", newestModel("auto:opus", models, web = false)?.id)
        assertEquals(listOf("low", "high"), newestModel("auto:opus", models, web = false)?.efforts)
        // A model without web search is skipped for nutrition values only.
        assertEquals("claude-opus-5-5", newestModel("auto:opus", models, web = true)?.id)
        assertNull(newestModel("claude-opus-5-5", models, web = false))
    }

    @Test fun openAiVersionsCompareNumericallyAndIgnoreOtherModels() {
        val models = parseOpenAiModels("""{"data":[{"id":"gpt-6.2-sol"},{"id":"gpt-6.10-sol"},{"id":"gpt-6-sol"},
            {"id":"gpt-7-sol","shutdown_date":"2026-12-01"},{"id":"gpt-6-luna","shutdown_date":null},
            {"id":"gpt-8-sol-audio"},{"id":"text-embedding-3-large"}]}""", today = "2026-12-27")
        assertEquals("gpt-6.10-sol", newestModel("auto:sol", models, web = true)?.id)
        assertEquals("gpt-6-luna", newestModel("auto:luna", models, web = false)?.id)
        assertEquals(4, models.size)
    }

    @Test fun geminiPrefersGooglesAliasAndFallsBackToTheHighestFlashVersion() {
        fun body(vararg ids: String) = ids.joinToString(",", """{"models":[""", "]}") {
            """{"name":"models/$it","supportedGenerationMethods":["generateContent"]}"""
        }
        val versions = arrayOf("gemini-3.6-flash", "gemini-3.8-flash", "gemini-3.9-flash-lite", "gemini-4-flash-image", "gemma-4")
        assertEquals("gemini-3.8-flash", newestModel("auto:flash", parseGeminiModels(body(*versions)), web = true)?.id)
        assertEquals("gemini-flash-latest",
            newestModel("auto:flash", parseGeminiModels(body(*versions, "gemini-flash-latest")), web = true)?.id)
        assertEquals(emptyList(), parseGeminiModels("""{"models":[{"name":"models/gemini-9-flash","supportedGenerationMethods":["embedContent"]}]}"""))
    }

    @Test fun geminiListKeepsOnlyModelsThatReadPhotosAndAnswerWithText() {
        val unsuitable = listOf("gemini-nano-banana-3", "gemini-3-pro-image", "gemini-omni-1.2-flash", "gemini-3.5-transcribe",
            "gemini-transcribe-1", "gemini-3.8-flash-tts", "gemini-robotics-er-2-preview", "gemini-3.1-pro-preview-customtools",
            "gemini-2.5-computer-use-preview-10-2025")
        val suitable = listOf("gemini-flash-latest", "gemini-4-neon", "gemini-4-helium", "gemini-3.8-flash", "gemini-helium")
        val models = parseGeminiModels((unsuitable + suitable).joinToString(",", """{"models":[""", "]}") {
            """{"name":"models/$it","supportedGenerationMethods":["generateContent"]}"""
        })
        assertEquals(suitable, models.map { it.id })
    }

    @Test fun catalogCachesPerKeyAndSurvivesOutages() = runTest {
        var newest = "claude-opus-5-5"
        var online = true
        var calls = 0
        val time = TestTimeSource()
        val http = HttpClient(MockEngine { request ->
            calls++
            assertEquals("api.anthropic.com", request.url.host)
            if (online) respond("""{"data":[${claude(newest, "opus", "2026-09-21T00:00:00Z")}]}""")
            else respond("", HttpStatusCode.Forbidden)
        })
        try {
            val catalog = CloudModelCatalog(http, time)
            suspend fun opus(key: String = "a") = catalog.resolve(AiProvider.Claude, key, "auto:opus", web = false).id
            assertEquals("claude-opus-5-5", opus())
            newest = "claude-opus-5-6"
            assertEquals("claude-opus-5-5", opus())
            assertEquals(1, calls)
            time += 7.hours
            assertEquals("claude-opus-5-6", opus())
            online = false
            time += 7.hours
            assertEquals("claude-opus-5-6", opus())
            // Another key must not see the first key's models; the built-in ID still allows a request.
            assertEquals("claude-opus-5-6", opus("b"))
            assertNull(catalog.models.value[AiProvider.Claude])
            assertEquals(4, calls)
            assertEquals("my-model", catalog.resolve(AiProvider.Claude, "a", "my-model", web = false).id)
            assertEquals("claude-opus-5-6", opus(""))
            assertEquals(4, calls)
        } finally { http.close() }
    }
}
