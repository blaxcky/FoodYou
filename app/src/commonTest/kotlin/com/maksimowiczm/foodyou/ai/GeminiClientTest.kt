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
        """{"candidates":[{"finishReason":"$reason","content":{"parts":[{"text":"thinking","thought":true},{"text":"$text"}]}$extra}]}"""
    private val grounded = ""","groundingMetadata":{"webSearchQueries":["apple"],"groundingChunks":[{"web":{"uri":"$redirect","title":"usda.gov"}},{"web":{"uri":"javascript:x","title":"bad"}}]}"""

    @Test fun searchesTheWebAndReturnsCsvWithSources() = runTest {
        val http = HttpClient(MockEngine { request ->
            assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent", request.url.toString())
            assertEquals("secret", request.headers["x-goog-api-key"])
            val body = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
            assertNotNull(body["tools"]!!.jsonArray.single().jsonObject["google_search"])
            respond(answer("```csv\\na,b\\n1,2\\n```", grounded))
        })
        try {
            val result = GeminiClient(http, "secret").searchNutrition("gemini-flash-latest", "foods")
            assertEquals("a,b\n1,2", result.csv)
            assertEquals(listOf(AiSource("usda.gov", redirect)), result.sources)
            assertEquals("usda.gov", result.sources.single().host)
        } finally { http.close() }
    }

    @Test fun answersWithoutSearchOrEndAreRejected() {
        assertFailsWith<IllegalStateException> { parseGeminiNutrition(answer("csv")) }
        assertFailsWith<IllegalStateException> { parseGeminiNutrition(answer("csv", grounded, "MAX_TOKENS")) }
        assertFailsWith<IllegalStateException> { parseGeminiNutrition(answer("", grounded)) }
        assertFailsWith<IllegalStateException> { parseGeminiNutrition("""{"promptFeedback":{"blockReason":"SAFETY"}}""") }
    }

    @Test fun httpErrorsDoNotExposeTheResponse() = runTest {
        val http = HttpClient(MockEngine { respond("sensitive", HttpStatusCode.TooManyRequests) })
        try {
            val error = assertFailsWith<IllegalStateException> { GeminiClient(http, "secret").searchNutrition("gemini-helium", "foods") }
            assertTrue(error.message!!.contains("Kontingent"))
        } finally { http.close() }
    }
}
