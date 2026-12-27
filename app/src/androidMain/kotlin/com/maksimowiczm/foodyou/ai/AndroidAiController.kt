package com.maksimowiczm.foodyou.ai

import android.content.Context
import com.maksimowiczm.foodyou.app.infrastructure.room.FoodYouDatabase
import com.maksimowiczm.foodyou.common.crypto.MasterCrypto
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val AUTO_MODELS_MARKER = "models.auto"
private const val SEARCH_TEST_PROMPT = "Search the web for nutrition values of an apple, then reply OK."
private fun isGeminiModel(model: String) = Regex("(auto:)?[A-Za-z0-9._-]+").matches(model)

/** Private no-backup state keeps keys and large downloaded models out of full app backups too. */
internal class AndroidAiController(
    private val context: Context,
    database: FoodYouDatabase,
    private val crypto: MasterCrypto,
    private val recognizerFactory: (suspend (AiSettings, String) -> ScaleWeightRecognizer)? = null,
) : AiController, com.maksimowiczm.foodyou.food.domain.usecase.QuickCapturePhotoAnalysisScheduler {
    private val directory = File(context.noBackupFilesDir, "ai").apply { mkdirs() }
    private val preferences = File(directory, "settings.properties")
    private val claudeKeyFile = File(directory, "claude.key")
    private val openAiKeyFile = File(directory, "openai.key")
    private val keyFile = File(directory, "gemini.key")
    private val photoDirectory = File(context.filesDir, "food-snap-photos")
    private val cacheDirectory = File(context.cacheDir, "gemma")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate +
        CoroutineExceptionHandler { _, e -> android.util.Log.w("FoodYou", "AI controller task failed", e) })
    private val dao = database.quickCaptureDao
    private val configMutex = Mutex()
    private val stores = GemmaModel.entries.associateWith { GemmaModelStore(File(directory, "models"), it) }
    private val diagnostics = AiDiagnostics(context)
    private val coordinator = ScaleAnalysisCoordinator()
    private val mutableSettings = MutableStateFlow(readSettings())
    override val settings: StateFlow<AiSettings> = mutableSettings
    override val downloads: StateFlow<Map<AiProvider, ModelDownloadState>> = combine(
        requireNotNull(stores[GemmaModel.E4B]).state,
        requireNotNull(stores[GemmaModel.E2B]).state,
    ) { e4b, e2b -> mapOf(AiProvider.Local to e4b, AiProvider.LocalE2B to e2b) }
        .stateIn(scope, SharingStarted.Eagerly, mapOf(
            AiProvider.Local to requireNotNull(stores[GemmaModel.E4B]).state.value,
            AiProvider.LocalE2B to requireNotNull(stores[GemmaModel.E2B]).state.value,
        ))
    private val executionMutex = Mutex()
    private val cloudQueue by lazy { CloudPhotoQueue(context) }
    private val mutableAnalysis = MutableStateFlow(AnalysisProgress())
    override val analysis: StateFlow<AnalysisProgress> = mutableAnalysis
    @Volatile private var observingCloud = false

    @Synchronized private fun observeCloud() {
        if (observingCloud) return
        observingCloud = true
        scope.launch {
            combine(coordinator.progress, cloudQueue.work, settings) { progress, work, config ->
                val active = work.filter {
                    !it.state.isFinished && (it.state == androidx.work.WorkInfo.State.RUNNING ||
                        config.backgroundPhotoAnalysisEnabled || "mode:${CloudPhotoQueue.AUTO}" !in it.tags)
                }
                progress.copy(queued = active.isNotEmpty())
            }.collect { mutableAnalysis.value = it }
        }
    }

    init {
        scope.launch { coordinator.progress.collect { if (!observingCloud) mutableAnalysis.value = it } }
    }
    private var analysisJob: Job? = null
    private var downloadJob: Job? = null
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) { requestTimeoutMillis = 60_000; connectTimeoutMillis = 15_000; socketTimeoutMillis = 60_000 }
        // Dedicated client deliberately has no request/body logging or shared authentication.
    }
    private val catalog = CloudModelCatalog(client)
    override val cloudModels: StateFlow<Map<AiProvider, List<CloudModel>>> = catalog.models

    /**
     * Earlier versions could only store the fixed models they shipped with, so those choices follow their line once.
     * The marker keeps a version the user picks afterwards.
     */
    private fun loadPreferences(): java.util.Properties {
        val props = java.util.Properties()
        if (preferences.isFile) preferences.inputStream().use(props::load)
        if (props.getProperty(AUTO_MODELS_MARKER) == null) {
            for (name in listOf("model", "claude.photo.model", "claude.nutrition.model", "openai.photo.model", "openai.nutrition.model")) {
                formerFixedModels[props.getProperty(name)]?.let { props.setProperty(name, it) }
            }
            props.setProperty(AUTO_MODELS_MARKER, "true")
        }
        return props
    }

    private fun storePreferences(props: java.util.Properties) {
        atomicWrite(preferences, java.io.ByteArrayOutputStream().use { props.store(it, null); it.toByteArray() })
        mutableSettings.value = readSettings()
    }

    private fun readSettings(): AiSettings {
        val props = try { loadPreferences() } catch (_: java.io.IOException) { java.util.Properties() }
        val defaults = AiSettings()
        // The default effort only applies to models that are known to accept it.
        fun geminiEffort(name: String, model: String, default: String?): String? = when (val saved = props.getProperty(name)) {
            null -> default?.takeIf { geminiSupportedEfforts(model)?.contains(it) == true }
            else -> saved.takeIf { it.isNotEmpty() }
        }
        val geminiModel = props.getProperty("model", defaults.model)
        val geminiNutritionModel = props.getProperty("gemini.nutrition.model", defaults.geminiNutritionModel)
        return AiSettings(
            provider = runCatching { AiProvider.valueOf(props.getProperty("provider", "Local")) }.getOrDefault(AiProvider.Local),
            model = geminiModel,
            geminiNutritionModel = geminiNutritionModel,
            geminiEffort = geminiEffort("gemini.photo.effort", geminiModel, defaults.geminiEffort),
            geminiNutritionEffort = geminiEffort("gemini.nutrition.effort", geminiNutritionModel, defaults.geminiNutritionEffort),
            hasApiKey = keyFile.isFile,
            visionOnCpu = props.getProperty("vision_backend") == "cpu",
            backgroundPhotoAnalysisEnabled = props.getProperty("background_photo_analysis") == "true",
            nutritionProvider = runCatching { NutritionProvider.valueOf(props.getProperty("nutrition.provider", "")) }
                .getOrElse { when {
                    openAiKeyFile.isFile -> NutritionProvider.OpenAI
                    claudeKeyFile.isFile -> NutritionProvider.Claude
                    keyFile.isFile -> NutritionProvider.Gemini
                    else -> NutritionProvider.OpenAI
                } },
            promptShareTarget = runCatching { PromptShareTarget.valueOf(props.getProperty("prompt_share.target", "")) }
                .getOrDefault(PromptShareTarget.ChatGpt),
            claude = ClaudeSettings(
                ClaudeTask(props.getProperty("claude.photo.model", defaults.claude.photo.model), props.getProperty("claude.photo.effort", "low").takeIf { it.isNotEmpty() }),
                ClaudeTask(props.getProperty("claude.nutrition.model", defaults.claude.nutrition.model), props.getProperty("claude.nutrition.effort", "medium").takeIf { it.isNotEmpty() }),
                claudeKeyFile.isFile,
                props.getProperty("claude.photo.parallelism")?.toIntOrNull()?.takeIf { it in 1..5 } ?: 4,
            ),
            openAi = OpenAiSettings(
                OpenAiTask(props.getProperty("openai.photo.model", defaults.openAi.photo.model), props.getProperty("openai.photo.effort", "low").takeIf { it.isNotEmpty() }),
                OpenAiTask(props.getProperty("openai.nutrition.model", defaults.openAi.nutrition.model), props.getProperty("openai.nutrition.effort", "medium").takeIf { it.isNotEmpty() }),
                openAiKeyFile.isFile,
                props.getProperty("openai.photo.parallelism")?.toIntOrNull()?.takeIf { it in 1..5 } ?: 4,
            ),
        )
    }

    override suspend fun saveSettings(
        provider: AiProvider,
        model: String,
        visionOnCpu: Boolean,
        newKey: String?,
        deleteKey: Boolean,
    ) {
        val previousProvider = settings.value.provider
        require(isGeminiModel(model.trim())) { "Bitte einen gültigen Modellnamen eingeben." }
        withContext(Dispatchers.IO) {
            configMutex.withLock {
                if (deleteKey) check(!keyFile.exists() || keyFile.delete())
                else if (newKey != null) {
                    require(newKey.isNotBlank())
                    atomicWrite(keyFile, crypto.encrypt(newKey.trim().encodeToByteArray()))
                }
                val props = loadPreferences().apply {
                    setProperty("provider", provider.name)
                    setProperty("model", model.trim())
                    setProperty("vision_backend", if (visionOnCpu) "cpu" else "gpu")
                }
                storePreferences(props)
            }
        }
        if (previousProvider != provider && observingCloud) cloudQueue.cancel()
    }

    override suspend fun saveOpenAi(settings: OpenAiSettings, newKey: String?, deleteKey: Boolean) {
        require(settings.photoParallelism in 1..5)
        listOf(settings.photo, settings.nutrition).forEach {
            require(it.model.matches(Regex("[A-Za-z0-9._:/-]+")))
            require(it.effort == null || it.effort.matches(Regex("[a-z]+")))
            require(it.effort == null || supportedEfforts(it.model)?.contains(it.effort) != false)
        }
        withContext(Dispatchers.IO) { configMutex.withLock {
            if (deleteKey) check(!openAiKeyFile.exists() || openAiKeyFile.delete())
            else if (newKey != null) {
                require(newKey.isNotBlank())
                atomicWrite(openAiKeyFile, crypto.encrypt(newKey.trim().encodeToByteArray()))
            }
            val props = loadPreferences()
            props.setProperty("openai.photo.parallelism", settings.photoParallelism.toString())
            for ((name, task) in listOf("photo" to settings.photo, "nutrition" to settings.nutrition)) {
                props.setProperty("openai.$name.model", task.model)
                props.setProperty("openai.$name.effort", task.effort.orEmpty())
            }
            storePreferences(props)
        } }
    }

    private suspend fun readKey(file: File): String = withContext(Dispatchers.IO) {
        configMutex.withLock { if (file.isFile) crypto.decrypt(file.readBytes()).decodeToString() else "" }
    }

    override suspend fun refreshCloudModels() = coroutineScope {
        for ((provider, file) in listOf(
            AiProvider.Gemini to keyFile, AiProvider.OpenAI to openAiKeyFile, AiProvider.Claude to claudeKeyFile,
        )) launch {
            val key = try { readKey(file) } catch (e: CancellationException) { throw e } catch (_: Exception) { "" }
            catalog.load(provider, key)
        }
    }

    /** Replaces an automatic choice with the newest model and drops an effort that this model does not support. */
    private suspend fun OpenAiTask.resolve(key: String, web: Boolean): OpenAiTask {
        if (autoModelLine(model) == null) return this
        val found = catalog.resolve(AiProvider.OpenAI, key, model, web)
        return OpenAiTask(found.id, effort?.takeIf { found.efforts?.contains(it) != false })
    }

    private suspend fun ClaudeTask.resolve(key: String, web: Boolean): ClaudeTask {
        if (autoModelLine(model) == null) return this
        val found = catalog.resolve(AiProvider.Claude, key, model, web)
        return ClaudeTask(found.id, effort?.takeIf { found.efforts?.contains(it) != false })
    }

    private suspend fun AiSettings.resolvePhotoModel(key: String): AiSettings = when (provider) {
        AiProvider.OpenAI -> copy(openAi = openAi.copy(photo = openAi.photo.resolve(key, web = false)))
        AiProvider.Claude -> copy(claude = claude.copy(photo = claude.photo.resolve(key, web = false)))
        AiProvider.Gemini -> copy(model = catalog.resolve(provider, key, model, web = false).id)
        AiProvider.Local, AiProvider.LocalE2B -> this
    }

    private suspend fun requestOpenAi(prompt: String, nutrition: Boolean): NutritionEstimate {
        val key = readKey(openAiKeyFile)
        val task = settings.value.openAi.let { if (nutrition) it.nutrition else it.photo }.resolve(key, nutrition)
        return OpenAiClient(client, key).request(task, prompt, web = nutrition).copy(model = UsedModel(task.model, task.effort))
    }

    private suspend fun requestClaude(prompt: String, nutrition: Boolean): NutritionEstimate {
        val key = readKey(claudeKeyFile)
        val task = settings.value.claude.let { if (nutrition) it.nutrition else it.photo }.resolve(key, nutrition)
        return ClaudeClient(client, key).request(task, prompt, web = nutrition).copy(model = UsedModel(task.model, task.effort))
    }

    private suspend fun searchWithGemini(prompt: String): NutritionEstimate {
        val key = readKey(keyFile)
        val config = settings.value
        val model = catalog.resolve(AiProvider.Gemini, key, config.geminiNutritionModel, web = true).id
        return GeminiClient(client, key).searchNutrition(model, prompt, config.geminiNutritionEffort)
    }

    override suspend fun saveGeminiOptions(nutritionModel: String, photoEffort: String?, nutritionEffort: String?) {
        require(isGeminiModel(nutritionModel.trim())) { "Bitte einen gültigen Modellnamen eingeben." }
        listOf(photoEffort, nutritionEffort).forEach { require(it == null || it.matches(Regex("[a-z]+"))) }
        withContext(Dispatchers.IO) { configMutex.withLock {
            val props = loadPreferences()
            props.setProperty("gemini.nutrition.model", nutritionModel.trim())
            props.setProperty("gemini.photo.effort", photoEffort.orEmpty())
            props.setProperty("gemini.nutrition.effort", nutritionEffort.orEmpty())
            storePreferences(props)
        } }
    }

    override suspend fun testGeminiNutrition(): String = try {
        val result = searchWithGemini(SEARCH_TEST_PROMPT)
        val model = result.model?.id
        if (result.searchConfirmed) "Gemini: OK ($model)"
        else "Gemini: Antwort erhalten, aber keine Websuche gemeldet / no web search reported ($model)"
    } catch (e: CancellationException) { throw e
    } catch (e: Exception) { e.message ?: "Gemini: Fehler / error" }

    override suspend fun testOpenAi(nutrition: Boolean): String = try {
        "OpenAI: OK (${requestOpenAi("Reply OK.", nutrition).model?.id})"
    } catch (e: CancellationException) { throw e
    } catch (e: Exception) { e.message ?: "OpenAI: Fehler / error" }

    override suspend fun saveClaude(settings: ClaudeSettings, newKey: String?, deleteKey: Boolean) {
        require(settings.photoParallelism in 1..5)
        listOf(settings.photo, settings.nutrition).forEach {
            require(it.model.matches(Regex("[A-Za-z0-9._:/-]+")))
            require(it.effort == null || it.effort.matches(Regex("[a-z]+")))
            require(it.effort == null || claudeSupportedEfforts(it.model)?.contains(it.effort) != false)
        }
        withContext(Dispatchers.IO) { configMutex.withLock {
            if (deleteKey) check(!claudeKeyFile.exists() || claudeKeyFile.delete())
            else if (newKey != null) {
                require(newKey.isNotBlank())
                atomicWrite(claudeKeyFile, crypto.encrypt(newKey.trim().encodeToByteArray()))
            }
            val props = loadPreferences()
            props.setProperty("claude.photo.parallelism", settings.photoParallelism.toString())
            for ((name, task) in listOf("photo" to settings.photo, "nutrition" to settings.nutrition)) {
                props.setProperty("claude.$name.model", task.model)
                props.setProperty("claude.$name.effort", task.effort.orEmpty())
            }
            storePreferences(props)
        } }
    }

    override suspend fun testClaude(nutrition: Boolean): String = try {
        "Claude: OK (${requestClaude(if (nutrition) SEARCH_TEST_PROMPT else "Reply OK.", nutrition).model?.id})"
    } catch (e: CancellationException) { throw e
    } catch (e: Exception) { e.message ?: "Claude: Fehler / error" }

    override suspend fun saveNutritionProvider(provider: NutritionProvider) {
        withContext(Dispatchers.IO) { configMutex.withLock {
            val props = loadPreferences()
            props.setProperty("nutrition.provider", provider.name)
            storePreferences(props)
        } }
    }

    override suspend fun savePromptShareTarget(target: PromptShareTarget) {
        withContext(Dispatchers.IO) { configMutex.withLock {
            val props = loadPreferences()
            props.setProperty("prompt_share.target", target.name)
            storePreferences(props)
        } }
    }

    override suspend fun estimateNutrition(prompt: String, provider: NutritionProvider): NutritionEstimate = when (provider) {
        NutritionProvider.OpenAI -> requestOpenAi(prompt, nutrition = true)
        NutritionProvider.Claude -> requestClaude(prompt, nutrition = true)
        NutritionProvider.Gemini -> searchWithGemini(prompt)
    }

    private fun atomicWrite(file: File, bytes: ByteArray) {
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeBytes(bytes)
        check(temp.renameTo(file))
    }

    private suspend fun configuration(): Pair<AiSettings, String> = withContext(Dispatchers.IO) {
        configMutex.withLock {
            val settings = mutableSettings.value
            val selectedKey = when (settings.provider) {
                AiProvider.Claude -> claudeKeyFile
                AiProvider.OpenAI -> openAiKeyFile
                AiProvider.Gemini -> keyFile
                else -> null
            }
            val key = if (selectedKey?.isFile == true) crypto.decrypt(selectedKey.readBytes()).decodeToString() else ""
            settings to key
        }
    }

    override suspend fun testConnection(): String {
        return try {
            val (settings, key) = configuration()
            if (settings.provider == AiProvider.Claude) testClaude(false)
            else if (settings.provider == AiProvider.OpenAI) testOpenAi(false)
            else GeminiScaleWeightRecognizer(client, key, settings.resolvePhotoModel(key).model, photoDirectory,
                settings.geminiEffort).testConnection()
        } catch (e: CancellationException) { throw e
        } catch (_: Exception) { "API-Key konnte nicht gelesen werden. Bitte erneut speichern." }
    }

    override suspend fun saveBackgroundPhotoAnalysis(enabled: Boolean) {
        withContext(Dispatchers.IO) { configMutex.withLock {
            val props = loadPreferences()
            props.setProperty("background_photo_analysis", enabled.toString())
            storePreferences(props)
        } }
        reconcileBackgroundAnalysis()
    }

    override suspend fun schedule(photoId: Long) {
        val config = settings.value
        if (!config.backgroundPhotoAnalysisEnabled || config.provider.localModel != null) return
        val entry = dao.getEntry(photoId) ?: return
        if (!entry.isOpenPhoto() || entry.aiAnalysisStatus != null) return
        observeCloud()
        cloudQueue.enqueue(listOf(entry), config, CloudPhotoQueue.AUTO)
    }

    override suspend fun reconcileBackgroundAnalysis() {
        val config = settings.value
        if (config.provider.localModel != null) return
        observeCloud()
        if (!config.backgroundPhotoAnalysisEnabled) return
        cloudQueue.enqueue(dao.observeEntries().first().filter {
            it.isOpenPhoto() && it.aiAnalysisStatus == null
        }.sortedBy { it.createdAt }, config, CloudPhotoQueue.AUTO)
    }

    override fun startAnalysis(reanalyze: Boolean) {
        if (analysisJob?.isActive == true || downloadJob?.isActive == true || analysis.value.queued || analysis.value.running) return
        analysisJob = scope.launch {
            val config = settings.value
            val entries = dao.observeEntries().first().filter {
                it.isOpenPhoto() && (reanalyze || it.suggestedWeightInGrams == null)
            }.sortedBy { it.createdAt }
            if (config.provider.localModel == null) {
                observeCloud()
                cloudQueue.enqueue(entries, config, if (reanalyze) CloudPhotoQueue.REANALYZE else CloudPhotoQueue.MANUAL)
            } else executionMutex.withLock {
                runPhotos(entries.map { AnalysisPhoto(it.id, requireNotNull(it.photoPath)) })
            }
        }
    }

    internal suspend fun runCloudBatch(provider: AiProvider, mode: String, snapshots: List<QueuedScalePhoto>): Boolean =
        executionMutex.withLock {
            observeCloud()
            if (settings.value.provider != provider || provider.localModel != null ||
                (mode == CloudPhotoQueue.AUTO && !settings.value.backgroundPhotoAnalysisEnabled)) return@withLock true
            val pending = snapshots.filter { snapshot -> dao.getEntry(snapshot.id)?.let(snapshot::matches) == true }
            runPhotos(pending.map { AnalysisPhoto(it.id, it.path) }, snapshots, mode, provider)
        }

    private suspend fun runPhotos(
        photos: List<AnalysisPhoto>, snapshots: List<QueuedScalePhoto>? = null,
        mode: String? = null, expectedProvider: AiProvider? = null,
    ): Boolean {
        var selected = settings.value
        var fatal = false
        withContext(Dispatchers.IO) {
            coordinator.run(photos,
                open = {
                    val (saved, key) = configuration()
                    check(expectedProvider == null || saved.provider == expectedProvider)
                    val config = saved.resolvePhotoModel(key)
                    selected = config
                    recognizerFactory?.invoke(config, key) ?: when (config.provider) {
                        AiProvider.Local, AiProvider.LocalE2B -> LocalScaleWeightRecognizer.open(
                            context, photoDirectory, diagnostics, requireNotNull(config.provider.localModel),
                            visionOnCpu = config.visionOnCpu,
                        )
                        AiProvider.Claude -> {
                            ClaudeScaleWeightRecognizer(ClaudeClient(client, key), config.claude) { path ->
                                android.util.Base64.encodeToString(decodeScalePhoto(photoDirectory, path), android.util.Base64.NO_WRAP)
                            }
                        }
                        AiProvider.OpenAI -> {
                            OpenAiScaleWeightRecognizer(OpenAiClient(client, key), config.openAi) { path ->
                                android.util.Base64.encodeToString(decodeScalePhoto(photoDirectory, path), android.util.Base64.NO_WRAP)
                            }
                        }
                        AiProvider.Gemini -> GeminiScaleWeightRecognizer(client, key, config.model, photoDirectory,
                            config.geminiEffort)
                    }
                },
                isPending = { id -> dao.getEntry(id)?.let { entry ->
                    entry.isOpenPhoto() && (expectedProvider == null || settings.value.provider == expectedProvider) && (snapshots == null || snapshots.any { it.id == id && it.matches(entry) }) &&
                        (mode != CloudPhotoQueue.AUTO || settings.value.backgroundPhotoAnalysisEnabled)
                } == true },
                save = { photo, result ->
                    if (result is ScaleRecognitionResult.Error && result.fatal) fatal = true
                    dao.saveAiResult(photo.id, photo.path,
                        (result as? ScaleRecognitionResult.Recognized)?.grams,
                        when (result) {
                            is ScaleRecognitionResult.Recognized -> "recognized"
                            ScaleRecognitionResult.Unreadable -> "unreadable"
                            is ScaleRecognitionResult.Error -> when (result.kind) {
                                ScaleErrorKind.ResponseFormat -> "error_format"
                                ScaleErrorKind.NonWholeGrams -> "error_whole_grams"
                                ScaleErrorKind.Truncated -> "error_truncated"
                                else -> "error"
                            }
                        }, selected.provider.name,
                        selected.provider.localModel?.artifactName ?: selected.photoModelLabel().substringBefore(" · "),
                        System.currentTimeMillis())
                })
        }
        return !fatal
    }

    internal fun close() { scope.cancel(); client.close() }

    override suspend fun diagnosticReport(): String = diagnostics.report()

    override fun cancelAnalysis() {
        analysisJob?.cancel()
        if (observingCloud) scope.launch { cloudQueue.cancel() }
    }
    override fun startDownload(provider: AiProvider) {
        if (downloadJob?.isActive == true || analysisJob?.isActive == true) return
        val store = provider.localModel?.let(stores::get) ?: return
        downloadJob = scope.launch { store.download() }
    }
    override fun pauseDownload() { downloadJob?.cancel() }
    override fun deleteModel(provider: AiProvider) {
        if (downloadJob?.isActive == true || analysisJob?.isActive == true) return
        val model = provider.localModel ?: return
        stores[model]?.delete()
        File(cacheDirectory, model.name).deleteRecursively()
    }
    override fun onBackground() {
        if (settings.value.provider.localModel != null) analysisJob?.cancel()
        pauseDownload()
    }
}
