package com.maksimowiczm.foodyou.ai

import com.maksimowiczm.foodyou.app.ui.food.quickcapture.host
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.http.content.TextContent
import kotlin.test.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*

class GeminiClientTest {
    private val redirect = "https://vertexaisearch.cloud.google.com/grounding-api-redirect/abc"
    private fun answer(text: String, extra: String = "", reason: String = "STOP") =
        """{"candidates":[{"finishReason":"$reason","content":{"parts":[{"text":"thinking","thought":true},{"text":"$text"}]}$extra}],"modelVersion":"gemini-3.8-flash"}"""
    private val grounded = ""","groundingMetadata":{"webSearchQueries":["apple"],"groundingChunks":[{"web":{"uri":"$redirect","title":"usda.gov"}},{"web":{"uri":"javascript:x","title":"bad"}}]}"""

    @Test fun searchesTheWebAndReturnsCsvWithSources() = runTest {
        val http = HttpClient(MockEngine { request ->
            assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent", request.url.toString())
            assertEquals("secret", request.headers["x-goog-api-key"])
            val body = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
            assertNotNull(body["tools"]!!.jsonArray.single().jsonObject["google_search"])
            assertTrue(body["toolConfig"]!!.jsonObject["includeServerSideToolInvocations"]!!.jsonPrimitive.boolean)
            assertEquals("MEDIUM", body["generationConfig"]!!.jsonObject["thinkingConfig"]!!.jsonObject["thinkingLevel"]!!.jsonPrimitive.content)
            respond(answer("```csv\\na,b\\n1,2\\n```", grounded))
        })
        try {
            val result = GeminiClient(http, "secret").searchNutrition("gemini-flash-latest", "foods", "medium")
            assertEquals("a,b\n1,2", result.csv)
            assertEquals(listOf(AiSource("usda.gov", redirect)), result.sources)
            assertEquals("usda.gov", result.sources.single().host)
            assertTrue(result.searchConfirmed)
            // The alias is resolved to the model that answered.
            assertEquals(UsedModel("gemini-3.8-flash", "medium"), result.model)
        } finally { http.close() }
    }

    @Test fun incompleteAnswersAreRejected() {
        assertFailsWith<IllegalStateException> { parseGeminiNutrition(answer("csv", grounded, "MAX_TOKENS")) }
        assertFailsWith<IllegalStateException> { parseGeminiNutrition(answer("", grounded)) }
        assertFailsWith<IllegalStateException> { parseGeminiNutrition("""{"promptFeedback":{"blockReason":"SAFETY"}}""") }
    }

    @Test fun uncitedSearchIsRecognizedAndMissingSearchIsOnlyMarked() {
        val searched = parseGeminiNutrition("""{"candidates":[{"finishReason":"STOP","content":{"parts":[{"text":"I will search."},
            {"toolCall":{"toolType":"GOOGLE_SEARCH_WEB","args":{"queries":["apple"]},"id":"1"}},
            {"toolResponse":{"toolType":"GOOGLE_SEARCH_WEB","response":{},"id":"1"}},{"text":"a,b"}]}}]}""")
        assertEquals(NutritionEstimate("a,b", emptyList(), searchConfirmed = true), searched)
        assertEquals(NutritionEstimate("csv", emptyList(), searchConfirmed = false), parseGeminiNutrition(answer("csv")))
    }

    @Test fun modelsThatRejectTheSearchReportAreAskedWithoutIt() = runTest {
        val reported = mutableListOf<Boolean>()
        val http = HttpClient(MockEngine { request ->
            val body = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
            reported += "toolConfig" in body
            assertFalse("thinkingConfig" in body["generationConfig"]!!.jsonObject)
            if (reported.size == 1) respond("", HttpStatusCode.BadRequest) else respond(answer("csv", grounded))
        })
        try {
            assertEquals("csv", GeminiClient(http, "secret").searchNutrition("gemini-2.5-flash-lite", "foods").csv)
            assertEquals(listOf(true, false), reported)
        } finally { http.close() }
    }

    @Test fun effortChoicesFollowTheModel() {
        assertEquals(listOf("low", "medium", "high"), geminiSupportedEfforts("auto:flash"))
        assertEquals(listOf("low", "medium", "high"), geminiSupportedEfforts("gemini-3.8-flash"))
        assertEquals("xhigh", geminiSupportedEfforts("gemini-4-neon")?.last())
        assertEquals("minimal", geminiSupportedEfforts("gemini-helium")?.first())
        assertEquals(geminiSupportedEfforts("gemini-helium"), geminiSupportedEfforts("gemini-4-helium"))
        assertEquals(emptyList(), geminiSupportedEfforts("gemini-2.5-flash-lite"))
        assertNull(geminiSupportedEfforts("my-model"))
    }

    @Test fun httpErrorsDoNotExposeTheResponse() = runTest {
        val http = HttpClient(MockEngine { respond("sensitive", HttpStatusCode.TooManyRequests) })
        try {
            val error = assertFailsWith<IllegalStateException> { GeminiClient(http, "secret").searchNutrition("gemini-helium", "foods") }
            assertTrue(error.message!!.contains("Kontingent"))
        } finally { http.close() }
    }
}
