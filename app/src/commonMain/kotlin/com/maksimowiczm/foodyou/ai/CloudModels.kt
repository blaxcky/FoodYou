package com.maksimowiczm.foodyou.ai

import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import kotlin.time.Duration.Companion.hours
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*

/**
 * A model setting is either a fixed model ID or "auto:<line>", e.g. "auto:opus". The latter stands for the newest
 * model of that line and is looked up in the provider's own model list whenever a request is made.
 */
private const val AUTO_PREFIX = "auto:"

internal fun autoModel(line: String): String = AUTO_PREFIX + line
internal fun autoModelLine(model: String): String? =
    if (model.startsWith(AUTO_PREFIX)) model.removePrefix(AUTO_PREFIX) else null

/** A model offered by a provider. [efforts] is null when the provider does not report the supported levels. */
data class CloudModel(
    val id: String,
    val line: String? = null,
    val efforts: List<String>? = null,
    val images: Boolean = true,
    val webSearch: Boolean = true,
)

/** Used only while the provider's model list cannot be loaded, e.g. with a key that may not list models. */
private val fallbackModels = mapOf(
    AiProvider.Claude to mapOf(
        "haiku" to "claude-haiku-5-5", "sonnet" to "claude-sonnet-5-6", "opus" to "claude-opus-5-6",
    ),
    AiProvider.OpenAI to mapOf(
        "luna" to "gpt-6-luna", "terra" to "gpt-6.1-terra", "sol" to "gpt-6.2-sol", "astra" to "gpt-6.3-astra",
    ),
    AiProvider.Gemini to mapOf("flash" to GEMINI_FLASH_LATEST),
)

/** The IDs that earlier versions offered as fixed choices, with the line that now follows new releases. */
internal val formerFixedModels = mapOf(
    "claude-haiku-5-5" to autoModel("haiku"),
    "claude-sonnet-5-5" to autoModel("sonnet"),
    "claude-opus-5-5" to autoModel("opus"),
    "gpt-6-luna" to autoModel("luna"),
    "gpt-6.1-terra" to autoModel("terra"),
    "gpt-6.1-sol" to autoModel("sol"),
    "gpt-6-astra" to autoModel("astra"),
    "gemini-3.8-flash" to autoModel("flash"),
)

/** Newest model of an "auto:" line that supports the task; [models] is sorted newest first. */
internal fun newestModel(model: String, models: List<CloudModel>, web: Boolean): CloudModel? {
    val line = autoModelLine(model) ?: return null
    return models.firstOrNull { it.line == line && if (web) it.webSearch else it.images }
}

internal fun cloudModelLabel(model: String, models: List<CloudModel>?, web: Boolean = false): String {
    val line = autoModelLine(model) ?: return model
    return newestModel(model, models.orEmpty(), web)?.id
        ?: "${line.replaceFirstChar(Char::uppercase)} (neuestes)"
}

/** Model lists per provider, kept in memory for a few hours. Keys and responses are never logged. */
internal class CloudModelCatalog(
    private val client: HttpClient,
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val today: () -> String = { kotlin.time.Clock.System.now().toString().take(10) },
) {
    private class Entry(val key: String, val models: List<CloudModel>, val loadedAt: TimeMark)

    private val locks = AiProvider.entries.associateWith { Mutex() }
    private val entries = MutableStateFlow<Map<AiProvider, Entry>>(emptyMap())
    private val mutableModels = MutableStateFlow<Map<AiProvider, List<CloudModel>>>(emptyMap())
    val models: StateFlow<Map<AiProvider, List<CloudModel>>> = mutableModels

    /** Returns the last known list if the provider cannot be reached, or an empty one. */
    suspend fun load(provider: AiProvider, key: String): List<CloudModel> = locks.getValue(provider).withLock {
        val known = entries.value[provider]?.takeIf { it.key == key }
        if (known != null && known.loadedAt.elapsedNow() < 6.hours) return@withLock known.models
        val loaded = if (key.isBlank()) null else try { fetch(provider, key).takeIf { it.isNotEmpty() } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { null }
        val entry = loaded?.let { Entry(key, it, timeSource.markNow()) } ?: known
        entries.update { if (entry == null) it - provider else it + (provider to entry) }
        mutableModels.update { if (entry == null) it - provider else it + (provider to entry.models) }
        entry?.models.orEmpty()
    }

    /** Fixed model IDs are returned as they are, without a request. */
    suspend fun resolve(provider: AiProvider, key: String, model: String, web: Boolean): CloudModel {
        val line = autoModelLine(model) ?: return CloudModel(model)
        return newestModel(model, load(provider, key), web)
            ?: CloudModel(fallbackModels[provider]?.get(line) ?: line)
    }

    private suspend fun fetch(provider: AiProvider, key: String): List<CloudModel> {
        val response = client.get(when (provider) {
            AiProvider.Claude -> "https://api.anthropic.com/v1/models?limit=1000"
            AiProvider.OpenAI -> "https://api.openai.com/v1/models"
            AiProvider.Gemini -> "https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000"
            AiProvider.Local, AiProvider.LocalE2B -> return emptyList()
        }) {
            when (provider) {
                AiProvider.Claude -> { header("x-api-key", key); header("anthropic-version", "2023-06-01") }
                AiProvider.OpenAI -> bearerAuth(key)
                else -> header("x-goog-api-key", key)
            }
            timeout { requestTimeoutMillis = 15_000; socketTimeoutMillis = 15_000 }
        }
        check(response.status.value in 200..299)
        val body = response.bodyAsText()
        return when (provider) {
            AiProvider.Claude -> parseClaudeModels(body)
            AiProvider.OpenAI -> parseOpenAiModels(body, today())
            else -> parseGeminiModels(body)
        }
    }
}

private fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull
private fun JsonObject.child(name: String): JsonObject? = this[name] as? JsonObject
private fun JsonObject.supports(name: String): Boolean? =
    (child(name)?.get("supported") as? JsonPrimitive)?.booleanOrNull

/** Anthropic reports line, release date and capabilities, so nothing is derived from the model ID. */
internal fun parseClaudeModels(body: String): List<CloudModel> =
    Json.parseToJsonElement(body).jsonObject["data"]!!.jsonArray.map { it.jsonObject }
        .filter { (it.text("lifecycle") ?: "active") == "active" }
        .sortedByDescending { it.text("created_at").orEmpty() }
        .mapNotNull { model ->
            val capabilities = model.child("capabilities")
            CloudModel(
                id = model.text("id") ?: return@mapNotNull null,
                line = model.text("line"),
                efforts = capabilities?.child("effort")?.let { effort ->
                    claudeEfforts.filter { effort.supports("supported") != false && effort.supports(it) == true }
                },
                images = capabilities?.supports("image_input") ?: true,
                webSearch = capabilities?.child("server_tools")?.supports("web_search") ?: true,
            )
        }

private val openAiModelId = Regex("gpt-(\\d+)(?:\\.(\\d+))?-(luna|terra|sol|astra)")
internal fun openAiModelLine(model: String): String? = openAiModelId.matchEntire(model)?.groupValues?.get(3)

/** OpenAI lists every kind of model without capabilities; line and version are only part of the ID. */
internal fun parseOpenAiModels(body: String, today: String): List<CloudModel> =
    Json.parseToJsonElement(body).jsonObject["data"]!!.jsonArray.map { it.jsonObject }
        .filter { model -> model.text("shutdown_date")?.let { it > today } != false }
        .mapNotNull { model -> model.text("id")?.let(openAiModelId::matchEntire) }
        .sortedByDescending { versionOf(it) }
        .map { CloudModel(it.value, line = it.groupValues[3], efforts = supportedEfforts(it.value)) }

private fun versionOf(match: MatchResult): Int =
    (match.groupValues[1].toIntOrNull() ?: 0) * 1_000 + (match.groupValues[2].toIntOrNull() ?: 0)

/** Google's own alias; it moves to each new Flash release. */
internal const val GEMINI_FLASH_LATEST = "gemini-flash-latest"
private val geminiVersion = Regex("gemini-(\\d+)(?:\\.(\\d+))?-.+")
private val geminiFlash = Regex("gemini-\\d+(?:\\.\\d+)?-flash")
private val geminiOtherUses = setOf(
    "image", "banana", "omni", "tts", "live", "audio", "transcribe", "translate", "embedding", "robotics", "computer", "customtools",
)

internal fun parseGeminiModels(body: String): List<CloudModel> =
    Json.parseToJsonElement(body).jsonObject["models"]!!.jsonArray.map { it.jsonObject }
        .filter { model ->
            (model["supportedGenerationMethods"] as? JsonArray).orEmpty()
                .any { (it as? JsonPrimitive)?.contentOrNull == "generateContent" }
        }
        .mapNotNull { it.text("name")?.removePrefix("models/") }
        .filter { id -> id.startsWith("gemini-") && id.split('-').none(geminiOtherUses::contains) }
        .distinct()
        .sortedWith(compareByDescending<String> { it == GEMINI_FLASH_LATEST }
            .thenByDescending { id -> geminiVersion.matchEntire(id)?.let(::versionOf) ?: 0 })
        .map { CloudModel(it, line = if (it == GEMINI_FLASH_LATEST || geminiFlash.matches(it)) "flash" else null) }
