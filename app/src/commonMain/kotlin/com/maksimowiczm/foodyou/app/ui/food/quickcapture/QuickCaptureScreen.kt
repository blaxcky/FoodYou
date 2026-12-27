package com.maksimowiczm.foodyou.app.ui.food.quickcapture

import com.maksimowiczm.foodyou.ai.PhotoAnalysisSummary
import com.maksimowiczm.foodyou.ai.photoModelLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalUriHandler
import com.maksimowiczm.foodyou.ai.PromptShareTarget
import com.maksimowiczm.foodyou.ai.NutritionProvider
import com.maksimowiczm.foodyou.ai.NutritionEstimate
import com.maksimowiczm.foodyou.ai.AiSource
import com.maksimowiczm.foodyou.ai.UsedModel
import com.maksimowiczm.foodyou.ai.aiEffortLabel
import kotlinx.coroutines.Job
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maksimowiczm.foodyou.app.ui.common.component.ArrowBackIconButton
import com.maksimowiczm.foodyou.app.ui.food.diary.quickadd.QuickAddCsvError
import com.maksimowiczm.foodyou.app.ui.food.diary.quickadd.QuickAddCsvTableParseResult
import com.maksimowiczm.foodyou.app.ui.food.diary.quickadd.QuickAddCsvTableParser
import com.maksimowiczm.foodyou.app.ui.food.diary.quickadd.stringResource
import com.maksimowiczm.foodyou.app.ui.food.pending.PendingProductPhoto
import com.maksimowiczm.foodyou.app.ui.food.pending.PendingProductPhotoCapture
import com.maksimowiczm.foodyou.common.compose.extension.LaunchedCollectWithLifecycle
import com.maksimowiczm.foodyou.common.compose.utility.LocalClipboardManager
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.food.domain.entity.QuickCaptureFoodName
import com.maksimowiczm.foodyou.food.domain.entity.QuickCaptureLogEntry
import com.maksimowiczm.foodyou.food.domain.entity.QuickCaptureLogGroup
import com.maksimowiczm.foodyou.food.domain.entity.QuickCaptureWeightMode
import com.maksimowiczm.foodyou.food.domain.entity.formatQuickCaptureWeight
import com.maksimowiczm.foodyou.food.domain.entity.quickCaptureGroups
import com.maksimowiczm.foodyou.food.domain.entity.quickCapturePrompt
import com.maksimowiczm.foodyou.food.domain.usecase.CaptureQuickCapturePhotoUseCase
import com.maksimowiczm.foodyou.food.domain.usecase.CompleteQuickCaptureAfterUseCase
import com.maksimowiczm.foodyou.food.domain.usecase.DeleteQuickCaptureEntriesUseCase
import com.maksimowiczm.foodyou.food.domain.usecase.ObserveQuickCaptureUseCase
import com.maksimowiczm.foodyou.food.domain.usecase.SaveQuickCaptureEntryResult
import com.maksimowiczm.foodyou.food.domain.usecase.SaveQuickCaptureEntryUseCase
import com.maksimowiczm.foodyou.food.domain.usecase.SetQuickCaptureAiSuggestionRejectedUseCase
import com.maksimowiczm.foodyou.food.domain.usecase.UpdateQuickCaptureLibraryUseCase
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontFamily
import com.maksimowiczm.foodyou.app.ui.common.theme.LocalNutrientsPalette
import com.maksimowiczm.foodyou.app.ui.food.diary.quickadd.QuickAddCsvData
import com.maksimowiczm.foodyou.common.compose.utility.formatLocalized
import org.jetbrains.compose.resources.StringResource
import foodyou.app.generated.resources.Res
import foodyou.app.generated.resources.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource

data class QuickCaptureTransferRequest(
    val entryIds: List<Long>,
    val foodName: String,
    val weightInGrams: Double,
)

internal enum class QuickCaptureTab { Log, Photos, Library }

internal enum class QuickCaptureFormError { Name, Weight }

@Composable
fun QuickCaptureScreen(
    onBack: () -> Unit,
    onPhoto: (Long) -> Unit,
    onTransfer: (QuickCaptureTransferRequest) -> Unit,
    onAiSettings: () -> Unit,
    modifier: Modifier = Modifier,
    showPhotos: Boolean = false,
) {
    val ai: com.maksimowiczm.foodyou.ai.AiController = org.koin.compose.koinInject()
    val aiSettings by ai.settings.collectAsStateWithLifecycle()
    val aiDownloads by ai.downloads.collectAsStateWithLifecycle()
    val aiProgress by ai.analysis.collectAsStateWithLifecycle()
    val aiCloudModels by ai.cloudModels.collectAsStateWithLifecycle()
    val aiCanStart =
        aiDownloads.values.none { it.running } &&
            if (aiSettings.provider.localModel != null) aiDownloads[aiSettings.provider]?.ready == true
            else if (aiSettings.provider == com.maksimowiczm.foodyou.ai.AiProvider.Claude) aiSettings.claude.hasApiKey
            else if (aiSettings.provider == com.maksimowiczm.foodyou.ai.AiProvider.OpenAI) aiSettings.openAi.hasApiKey else aiSettings.hasApiKey
    val viewModel: QuickCaptureViewModel = koinViewModel()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val names by viewModel.names.collectAsStateWithLifecycle()
    val aggregate by viewModel.aggregateSameFoods.collectAsStateWithLifecycle()
    val formError by viewModel.formError.collectAsStateWithLifecycle()
    val cameraOpen by viewModel.cameraOpen.collectAsStateWithLifecycle()
    val copiedEntryIds by viewModel.copiedEntryIds.collectAsStateWithLifecycle()
    val csvImportState by viewModel.csvImportState.collectAsStateWithLifecycle()
    val csvPreview by viewModel.csvPreview.collectAsStateWithLifecycle()
    val nutritionRunning by viewModel.nutritionRunning.collectAsStateWithLifecycle()
    val nutritionRequestProvider by viewModel.nutritionRequestProvider.collectAsStateWithLifecycle()
    val nutritionDraft by viewModel.nutritionDraft.collectAsStateWithLifecycle()
    val nutritionError by viewModel.nutritionError.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable {
        mutableStateOf(if (showPhotos) QuickCaptureTab.Photos else QuickCaptureTab.Log)
    }
    var showEntryForm by rememberSaveable { mutableStateOf(false) }
    var showCsvImport by rememberSaveable { mutableStateOf(false) }
    var csvText by rememberSaveable { mutableStateOf("") }
    var csvFromApi by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val shareTarget = aiSettings.promptShareTarget
    val sharePrompt = rememberShareQuickCapturePromptAction(shareTarget)
    val fallbackMessage = stringResource(Res.string.neutral_quick_capture_chatgpt_copy_fallback, shareTarget.label)
    val openedOnlyMessage = stringResource(Res.string.neutral_quick_capture_share_opened_only, shareTarget.label)
    val importedMessage = stringResource(Res.string.neutral_quick_capture_csv_imported)

    LaunchedCollectWithLifecycle(viewModel.events) { event ->
        when (event) {
            QuickCaptureUiEvent.EntrySaved -> showEntryForm = false
            QuickCaptureUiEvent.CsvImported -> {
                showCsvImport = false
                csvText = ""
                coroutineScope.launch { snackbar.showSnackbar(importedMessage) }
            }
        }
    }

    DisposableEffect(viewModel) { onDispose { viewModel.cancelNutrition() } }
    LaunchedEffect(nutritionDraft) {
        if (nutritionDraft != null && !csvFromApi) {
            csvText = requireNotNull(nutritionDraft).result.csv
            csvFromApi = true
            showCsvImport = true
        } else if (nutritionDraft == null && csvFromApi) {
            // A restored UI must never attach an API response to an older manually shared batch.
            csvText = ""
            showCsvImport = false
            csvFromApi = false
        }
    }

    if (showEntryForm) {
        QuickCaptureEntrySheet(
            names = names,
            error = formError,
            onDismiss = {
                viewModel.resetFormError()
                showEntryForm = false
            },
            onSave = viewModel::save,
        )
    }
    LaunchedEffect(showCsvImport, csvText) { viewModel.previewCsv(if (showCsvImport) csvText else "") }
    if (showCsvImport) {
        QuickCaptureCsvImportDialog(
            csv = csvText,
            preview = csvPreview,
            shareAppLabel = shareTarget.label,
            sources = nutritionDraft?.result?.sources.orEmpty(),
            searchConfirmed = nutritionDraft?.result?.searchConfirmed ?: true,
            model = nutritionDraft?.result?.model,
            state = csvImportState,
            onCsvChange = {
                csvText = it
                viewModel.resetCsvImportError()
            },
            onDismiss = {
                viewModel.resetCsvImportError()
                showCsvImport = false
                csvText = ""
                viewModel.dismissNutritionDraft()
            },
            onImport = { if (!csvFromApi || nutritionDraft != null) viewModel.importCsv(csvText) },
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.headline_quick_capture)) },
                navigationIcon = {
                    ArrowBackIconButton(
                        if (cameraOpen) viewModel::closeCamera else onBack
                    )
                },
                actions = {
                    if (!cameraOpen && selectedTab == QuickCaptureTab.Log) {
                        QuickCaptureLogMenu(
                            aggregate = aggregate,
                            onAggregateChange = viewModel::setAggregateSameFoods,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            QuickCaptureFloatingActionButton(
                selectedTab = selectedTab,
                cameraOpen = cameraOpen,
                onAddEntry = {
                    viewModel.resetFormError()
                    showEntryForm = true
                },
                onOpenCamera = viewModel::openCamera,
                aiAction = {
                    com.maksimowiczm.foodyou.ai.AiAnalysisActionButton(
                        progress = aiProgress,
                        canStart = aiCanStart,
                        hasPhotos = entries.any { it.isPendingPhoto },
                        onStart = { ai.startAnalysis() },
                        onCancel = ai::cancelAnalysis,
                    )
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (!cameraOpen) {
                PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                    QuickCaptureTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = {
                                Text(
                                    stringResource(
                                        when (tab) {
                                            QuickCaptureTab.Log -> Res.string.headline_quick_capture_log
                                            QuickCaptureTab.Photos -> Res.string.headline_quick_capture_photos
                                            QuickCaptureTab.Library -> Res.string.headline_quick_capture_library
                                        }
                                    )
                                )
                            },
                        )
                    }
                }
            }

            when {
                cameraOpen ->
                    PendingProductPhotoCapture(
                        photoCount = entries.count { it.isPendingPhoto },
                        photoDirectory = QUICK_CAPTURE_PHOTO_DIRECTORY,
                        showCapturePreview = true,
                        onPhotoTaken = viewModel::capturePhoto,
                        onClose = viewModel::closeCamera,
                        modifier = Modifier.fillMaxSize(),
                    )
                selectedTab == QuickCaptureTab.Log ->
                    QuickCaptureLog(
                        entries = entries,
                        aggregate = aggregate,
                        onCompleteAfter = viewModel::completeAfter,
                        onDelete = { viewModel.delete(listOf(it)) },
                        onClearCompleted = { viewModel.delete(entries.filter { it.isCompleted }) },
                        onSharePrompt = {
                            val groups = entries.quickCaptureGroups(aggregate)
                            if (
                                groups.isNotEmpty() &&
                                    csvImportState != QuickCaptureCsvImportState.Submitting && !nutritionRunning && nutritionDraft == null
                            ) {
                                val result = copyAndShareQuickCapturePrompt(
                                    prompt = groups.quickCapturePrompt(),
                                    share = sharePrompt,
                                    copy = { clipboard.copy("FoodYou quick capture prompt", it) },
                                )
                                viewModel.rememberCopiedBatch(
                                    groups.flatMap { group -> group.entries.map { it.id } },
                                    expectedRowCount = groups.size,
                                )
                                val message = when (result) {
                                    QuickCapturePromptShareResult.Sent -> null
                                    QuickCapturePromptShareResult.OpenedOnly -> openedOnlyMessage
                                    QuickCapturePromptShareResult.Failed -> fallbackMessage
                                }
                                if (message != null) {
                                    coroutineScope.launch { snackbar.showSnackbar(message) }
                                }
                            }
                        },
                        hasCopiedBatch = copiedEntryIds.isNotEmpty(),
                        shareAppLabel = shareTarget.label,
                        onQuickAdd = {
                            if (nutritionRunning || nutritionDraft != null) return@QuickCaptureLog
                            viewModel.resetCsvImportError()
                            showCsvImport = true
                        },
                        openAi = QuickCaptureCloudState(
                            configured = when (aiSettings.nutritionProvider) {
                                NutritionProvider.OpenAI -> aiSettings.openAi.hasApiKey
                                NutritionProvider.Claude -> aiSettings.claude.hasApiKey
                                NutritionProvider.Gemini -> aiSettings.hasApiKey
                            },
                            provider = if (nutritionRunning) nutritionRequestProvider ?: aiSettings.nutritionProvider else aiSettings.nutritionProvider,
                            onSelectProvider = { provider ->
                                if (!nutritionRunning && nutritionDraft == null) coroutineScope.launch {
                                    try {
                                        ai.saveNutritionProvider(provider)
                                        viewModel.clearNutritionError()
                                    } catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { snackbar.showSnackbar("${provider.label}: Speichern fehlgeschlagen / saving failed") }
                                }
                            },
                            running = nutritionRunning,
                            error = nutritionError,
                            onCalculate = {
                                if (nutritionDraft == null) viewModel.calculateNutrition(entries.quickCaptureGroups(aggregate), aiSettings.nutritionProvider)
                            },
                            onCancel = viewModel::cancelNutrition,
                            onSetup = onAiSettings,
                        ),
                        onTransfer = { group ->
                            onTransfer(
                                QuickCaptureTransferRequest(
                                    entryIds = group.entries.map { it.id },
                                    foodName = group.foodName,
                                    weightInGrams = group.weightInGrams,
                                )
                            )
                        },
                    )
                selectedTab == QuickCaptureTab.Photos ->
                    Column(Modifier.fillMaxSize()) {
                        com.maksimowiczm.foodyou.ai.AiAnalysisControls(
                            provider = aiSettings.provider, progress = aiProgress,
                            canStart = aiCanStart,
                            photos = entries.photoAnalysisSummary(),
                            onReanalyze = { ai.startAnalysis(true) },
                            onSettings = onAiSettings,
                            onResume = { ai.startAnalysis() },
                            modelLabel = aiSettings.photoModelLabel(aiCloudModels),
                        )
                        QuickCapturePhotos(
                            entries = entries.filter { it.isPendingPhoto },
                            onPhoto = onPhoto,
                            onSuggestionRejectedChange = viewModel::setSuggestionRejected,
                            onDelete = { viewModel.delete(listOf(it)) },
                        )
                    }
                else ->
                    QuickCaptureLibrary(
                        names = names,
                        onRename = viewModel::renameName,
                        onDelete = viewModel::deleteName,
                    )
            }
        }
    }
}

@Composable
internal fun QuickCaptureLogMenu(aggregate: Boolean, onAggregateChange: (Boolean) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.action_show_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.headline_quick_capture_aggregate)) },
                onClick = { onAggregateChange(!aggregate) },
                trailingIcon = { Checkbox(checked = aggregate, onCheckedChange = null) },
            )
        }
    }
}

@Composable
internal fun QuickCaptureFloatingActionButton(
    selectedTab: QuickCaptureTab,
    cameraOpen: Boolean,
    onAddEntry: () -> Unit,
    onOpenCamera: () -> Unit,
    aiAction: @Composable () -> Unit = {},
) {
    if (cameraOpen) return

    when (selectedTab) {
        QuickCaptureTab.Log ->
            ExtendedFloatingActionButton(
                onClick = onAddEntry,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.headline_quick_capture_new_entry)) },
            )
        QuickCaptureTab.Photos ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                aiAction()
                FloatingActionButton(onClick = onOpenCamera) {
                    Icon(
                        Icons.Outlined.PhotoCamera,
                        contentDescription =
                            stringResource(Res.string.action_quick_capture_take_photo),
                    )
                }
            }
        QuickCaptureTab.Library -> Unit
    }
}

@Composable
internal fun QuickCaptureLog(
    entries: List<QuickCaptureLogEntry>,
    aggregate: Boolean,
    onCompleteAfter: (Long, Double) -> Unit,
    onDelete: (QuickCaptureLogEntry) -> Unit,
    onClearCompleted: () -> Unit,
    onSharePrompt: () -> Unit,
    hasCopiedBatch: Boolean,
    onQuickAdd: () -> Unit,
    onTransfer: (QuickCaptureLogGroup) -> Unit,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    openAi: QuickCaptureCloudState? = null,
    shareAppLabel: String = PromptShareTarget.ChatGpt.label,
) {
    var completed by rememberSaveable { mutableStateOf(false) }
    var afterEntry by remember { mutableStateOf<QuickCaptureLogEntry?>(null) }
    var deleteEntry by remember { mutableStateOf<QuickCaptureLogEntry?>(null) }
    var confirmClearCompleted by remember { mutableStateOf(false) }
    val expandedGroups = remember { mutableStateListOf<String>() }
    val logEntries = entries.filter { !it.isPendingPhoto }
    val openCount = logEntries.count { !it.isCompleted }
    val completedCount = logEntries.count { it.isCompleted }
    val visibleEntries = logEntries.filter { it.isCompleted == completed }
    val groups = if (completed) emptyList() else entries.quickCaptureGroups(aggregate)

    afterEntry?.let { entry ->
        AfterWeightDialog(
            entry = entry,
            onDismiss = { afterEntry = null },
            onSave = {
                onCompleteAfter(entry.id, it)
                afterEntry = null
            },
        )
    }
    deleteEntry?.let { entry ->
        QuickCaptureDeleteConfirmationDialog(
            target = QuickCaptureDeleteTarget.Entry,
            onDismiss = { deleteEntry = null },
            onConfirm = {
                deleteEntry = null
                onDelete(entry)
            },
        )
    }
    if (confirmClearCompleted) {
        QuickCaptureDeleteConfirmationDialog(
            target = QuickCaptureDeleteTarget.CompletedEntries(visibleEntries.size),
            onDismiss = { confirmClearCompleted = false },
            onConfirm = {
                confirmClearCompleted = false
                onClearCompleted()
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SegmentedButton(
                    selected = !completed,
                    onClick = { completed = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {},
                ) {
                    Text("${stringResource(Res.string.headline_quick_capture_open)} · $openCount")
                }
                SegmentedButton(
                    selected = completed,
                    onClick = { completed = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {},
                ) {
                    Text("${stringResource(Res.string.headline_quick_capture_completed)} · $completedCount")
                }
            }
        }
        if (!completed) {
            if (groups.isNotEmpty() || hasCopiedBatch) {
                item {
                    QuickCaptureReadyRow(
                        groups = groups,
                        hasCopiedBatch = hasCopiedBatch,
                        onSharePrompt = onSharePrompt,
                        onQuickAdd = onQuickAdd,
                        openAi = openAi,
                        shareAppLabel = shareAppLabel,
                    )
                }
            }
        } else if (visibleEntries.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { confirmClearCompleted = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = null)
                        Text(stringResource(Res.string.action_quick_capture_clear_completed))
                    }
                }
            }
        }

        if (visibleEntries.isEmpty()) {
            item {
                EmptyQuickCaptureState(
                    text = stringResource(Res.string.neutral_quick_capture_empty_log),
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                )
            }
        } else if (completed) {
            items(visibleEntries, key = { it.id }) { entry ->
                QuickCaptureCompletedRow(entry = entry, onDelete = { deleteEntry = entry })
            }
        } else {
            items(groups, key = { it.key }) { group ->
                val expanded = group.key in expandedGroups
                QuickCaptureGroupRow(
                    group = group,
                    expanded = expanded,
                    timeZone = timeZone,
                    onToggleExpanded = {
                        if (expanded) expandedGroups.remove(group.key) else expandedGroups.add(group.key)
                    },
                    onTransfer = { onTransfer(group) },
                    onDelete = { deleteEntry = it },
                )
            }
            val pending = visibleEntries.filter { !it.isReady }
            items(pending, key = { "pending-${it.id}" }) { entry ->
                QuickCapturePendingRow(
                    entry = entry,
                    onCompleteAfter = { afterEntry = entry },
                    onDelete = { deleteEntry = entry },
                )
            }
        }
    }
}

/** Cloud nutrition path offered by [QuickCaptureReadyRow]; null hides it entirely. */
internal class QuickCaptureCloudState(
    val configured: Boolean,
    val running: Boolean = false,
    val error: String? = null,
    val onCalculate: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onSetup: () -> Unit = {},
    val provider: NutritionProvider = NutritionProvider.OpenAI,
    val onSelectProvider: (NutritionProvider) -> Unit = {},
)

/**
 * Slim row above the open entries. It offers exactly one tonal action for the next step; the
 * alternative routes (sharing the prompt, calculating instead) stay icon buttons.
 */
@Composable
private fun QuickCaptureReadyRow(
    groups: List<QuickCaptureLogGroup>,
    hasCopiedBatch: Boolean,
    onSharePrompt: () -> Unit,
    onQuickAdd: () -> Unit,
    openAi: QuickCaptureCloudState?,
    shareAppLabel: String,
    modifier: Modifier = Modifier,
) {
    var providerMenu by remember { mutableStateOf(false) }
    val provider = openAi?.provider ?: NutritionProvider.OpenAI
    val providerLabel = stringResource(Res.string.cloud_nutrition_provider, provider.label)
    val running = openAi?.running == true
    val configured = openAi?.configured == true
    val error = openAi?.error.takeIf { !running }
    val shareLabel = stringResource(Res.string.action_quick_capture_share_prompt, shareAppLabel)
    val text: @Composable () -> Unit = {
        Text(
            text =
                stringResource(
                    Res.string.headline_quick_capture_ready_weight,
                    groups.sumOf { it.weightInGrams }.formatQuickCaptureWeight(),
                ),
            style = MaterialTheme.typography.titleMedium,
        )
        if (openAi != null) Box {
            TextButton(onClick = { providerMenu = true }, enabled = !running,
                contentPadding = PaddingValues(0.dp), modifier = Modifier.heightIn(min = 32.dp).semantics { contentDescription = providerLabel }) {
                Text("${provider.label} ▾", style = MaterialTheme.typography.labelLarge)
            }
            androidx.compose.material3.DropdownMenu(expanded = providerMenu && !running, onDismissRequest = { providerMenu = false }) {
                NutritionProvider.entries.forEach { value ->
                    DropdownMenuItem(text = { Text(value.label) }, onClick = {
                        providerMenu = false
                        openAi.onSelectProvider(value)
                    })
                }
            }
        }
        val entryCount =
            pluralStringResource(Res.plurals.description_quick_capture_ready_entries, groups.size, groups.size)
        when {
            running -> QuickCaptureReadyRowSupport(stringResource(Res.string.cloud_nutrition_running, provider.label))
            error != null -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
                QuickCaptureReadyRowSupport(error, MaterialTheme.colorScheme.error)
            }
            hasCopiedBatch -> QuickCaptureReadyRowSupport(stringResource(Res.string.headline_quick_capture_prompt_shared))
            openAi != null && !configured -> TextButton(
                onClick = openAi.onSetup,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.heightIn(min = 32.dp),
            ) {
                Text(stringResource(Res.string.cloud_nutrition_setup, provider.label), style = MaterialTheme.typography.labelLarge)
            }
            configured -> QuickCaptureReadyRowSupport(stringResource(Res.string.cloud_nutrition_via, entryCount, provider.label))
            else -> QuickCaptureReadyRowSupport(entryCount)
        }
    }
    val actions: @Composable () -> Unit = {
        when {
            running -> TextButton(onClick = openAi.onCancel) { Text(stringResource(Res.string.action_cancel)) }
            hasCopiedBatch -> {
                IconButton(onClick = onSharePrompt, enabled = groups.isNotEmpty()) {
                    Icon(Icons.Outlined.Share, contentDescription = shareLabel)
                }
                if (configured) {
                    IconButton(onClick = openAi.onCalculate, enabled = groups.isNotEmpty()) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = stringResource(Res.string.cloud_nutrition_calculate, provider.label))
                    }
                }
                QuickCaptureReadyRowAction(
                    Icons.Outlined.ContentPaste,
                    stringResource(Res.string.action_quick_capture_paste_csv),
                    onQuickAdd,
                )
            }
            configured -> {
                IconButton(onClick = onSharePrompt) { Icon(Icons.Outlined.Share, contentDescription = shareLabel) }
                if (error != null) {
                    QuickCaptureReadyRowAction(Icons.Outlined.Refresh, stringResource(Res.string.openai_retry), openAi.onCalculate)
                } else {
                    QuickCaptureReadyRowAction(
                        Icons.Outlined.AutoAwesome,
                        stringResource(Res.string.openai_calculate_short),
                        openAi.onCalculate,
                    )
                }
            }
            else -> QuickCaptureReadyRowAction(
                Icons.Outlined.Share,
                stringResource(Res.string.action_quick_capture_share_short, shareAppLabel),
                onSharePrompt,
            )
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Narrow screens and large fonts put the actions below the text so neither gets squeezed.
        val compact = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.3f
        Column(Modifier.fillMaxWidth()) {
            if (compact) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)) {
                    text()
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) { actions() }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(Modifier.weight(1f)) { text() }
                    actions()
                }
            }
            // A thick band, unlike the hairlines between entries, closes the summary; while running the
            // progress indicator takes its place.
            if (running) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp))
            } else {
                HorizontalDivider(thickness = 6.dp, color = MaterialTheme.colorScheme.surfaceContainerHighest)
            }
        }
    }
}

@Composable
private fun QuickCaptureReadyRowSupport(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun QuickCaptureReadyRowAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(label, maxLines = 1)
    }
}

@Composable
internal fun QuickCaptureCsvImportDialog(
    csv: String,
    state: QuickCaptureCsvImportState,
    onCsvChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onImport: () -> Unit,
    preview: QuickCaptureCsvPreview? = null,
    sources: List<AiSource> = emptyList(),
    searchConfirmed: Boolean = true,
    model: UsedModel? = null,
    shareAppLabel: String = PromptShareTarget.ChatGpt.label,
) {
    val isSubmitting = state == QuickCaptureCsvImportState.Submitting

    BasicAlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
    ) {
        QuickCaptureCsvImportDialogCard(
            csv = csv,
            state = state,
            onCsvChange = onCsvChange,
            onDismiss = onDismiss,
            onImport = onImport,
            preview = preview,
            sources = sources,
            searchConfirmed = searchConfirmed,
            model = model,
            shareAppLabel = shareAppLabel,
        )
    }
}

/**
 * Shows the CSV as a readable list of rows with calories and macros. The raw CSV stays editable
 * behind a toggle and opens by itself when the text cannot be read.
 */
@Composable
internal fun QuickCaptureCsvImportDialogCard(
    csv: String,
    state: QuickCaptureCsvImportState,
    onCsvChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onImport: () -> Unit,
    preview: QuickCaptureCsvPreview? = null,
    sources: List<AiSource> = emptyList(),
    searchConfirmed: Boolean = true,
    model: UsedModel? = null,
    shareAppLabel: String = PromptShareTarget.ChatGpt.label,
    initiallyShowCsv: Boolean = false,
) {
    val isSubmitting = state == QuickCaptureCsvImportState.Submitting
    val current = preview?.takeIf { it.csv == csv }
    val rows = current?.rows?.takeIf { it.isNotEmpty() }
    val parseError = current?.parseError?.takeIf { csv.isNotBlank() }
    val rowCountMismatch = current?.takeIf { it.hasRowCountMismatch }
    val canImport = !isSubmitting && csv.isNotBlank() && parseError == null && rowCountMismatch == null

    var showCsv by rememberSaveable { mutableStateOf(initiallyShowCsv) }
    var focusCsv by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(parseError) { if (parseError != null) showCsv = true }
    LaunchedEffect(showCsv, focusCsv) {
        if (showCsv && focusCsv) {
            delay(100)
            val _ = runCatching { focusRequester.requestFocus() }
            focusCsv = false
        }
    }

    val error =
        when (state) {
            is QuickCaptureCsvImportState.InvalidCsv -> state.error.quickCaptureCsvErrorText()
            is QuickCaptureCsvImportState.RowCountMismatch ->
                stringResource(
                    Res.string.error_quick_capture_csv_row_count, state.expected, state.actual,
                )
            QuickCaptureCsvImportState.StaleBatch -> stringResource(Res.string.openai_stale)
            QuickCaptureCsvImportState.ShareAgain ->
                stringResource(Res.string.error_quick_capture_csv_share_again, shareAppLabel)
            QuickCaptureCsvImportState.NoMeal ->
                stringResource(Res.string.error_quick_capture_csv_no_meal)
            QuickCaptureCsvImportState.SavingFailed ->
                stringResource(Res.string.error_quick_capture_csv_save)
            QuickCaptureCsvImportState.Idle,
            QuickCaptureCsvImportState.Submitting ->
                when {
                    parseError != null -> parseError.quickCaptureCsvErrorText()
                    rowCountMismatch != null ->
                        stringResource(
                            Res.string.error_quick_capture_csv_row_count,
                            rowCountMismatch.expectedRowCount ?: 0,
                            rowCountMismatch.rows?.size ?: 0,
                        )
                    else -> null
                }
        }

    val subtitle =
        when {
            rows != null ->
                if (current?.mealName != null) {
                    pluralStringResource(
                        Res.plurals.description_quick_capture_csv_preview, rows.size, rows.size, current.mealName,
                    )
                } else {
                    pluralStringResource(
                        Res.plurals.description_quick_capture_csv_preview_no_meal, rows.size, rows.size,
                    )
                }
            csv.isBlank() -> stringResource(Res.string.description_quick_capture_csv_paste, shareAppLabel)
            else -> null
        }

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(min = 280.dp, max = 560.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(Res.string.headline_quick_capture_csv_import),
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (model != null) {
                    Text(
                        stringResource(Res.string.cloud_nutrition_used_model, model.id, aiEffortLabel(model.effort)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (error != null) {
                QuickCaptureCsvImportError(error, Modifier.padding(horizontal = 16.dp))
            }

            if (rows != null) {
                QuickCaptureCsvPreviewTable(
                    rows = rows,
                    missingRowCount = current?.missingRowCount ?: 0,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (csv.isBlank() && !showCsv) {
                Column(
                    modifier =
                        Modifier.padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                MaterialTheme.shapes.large,
                            )
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            val pasted = clipboard.paste()
                            if (pasted.isNullOrBlank()) {
                                showCsv = true
                                focusCsv = true
                            } else {
                                onCsvChange(pasted)
                            }
                        },
                        enabled = !isSubmitting,
                    ) {
                        Icon(
                            Icons.Outlined.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(Res.string.action_quick_capture_csv_paste_clipboard))
                    }
                    TextButton(
                        onClick = {
                            showCsv = true
                            focusCsv = true
                        },
                        enabled = !isSubmitting,
                    ) {
                        Text(stringResource(Res.string.action_quick_capture_csv_type))
                    }
                }
            }

            if (showCsv) {
                OutlinedTextField(
                    value = csv,
                    onValueChange = onCsvChange,
                    modifier =
                        Modifier.padding(horizontal = 24.dp)
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    label = { Text(stringResource(Res.string.headline_quick_add_csv)) },
                    textStyle =
                        MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    isError = parseError != null,
                    enabled = !isSubmitting,
                    minLines = 3,
                    maxLines = 8,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (canImport) onImport() }),
                )
            }

            if (!searchConfirmed) {
                Text(
                    stringResource(Res.string.cloud_nutrition_search_unconfirmed),
                    modifier = Modifier.padding(horizontal = 24.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (sources.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        stringResource(Res.string.openai_sources),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sources.distinctBy { it.host }.forEach { source ->
                            AssistChip(
                                onClick = { uriHandler.openUri(source.url) },
                                label = {
                                    Text(
                                        source.host,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            Column(Modifier.padding(horizontal = 12.dp)) {
                if (csv.isNotBlank()) {
                    TextButton(onClick = { showCsv = !showCsv }) {
                        Icon(
                            if (showCsv) Icons.Outlined.KeyboardArrowUp
                            else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(
                            stringResource(
                                if (showCsv) Res.string.action_quick_capture_csv_hide
                                else Res.string.action_quick_capture_csv_show
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                    Button(onClick = onImport, enabled = canImport) {
                        Text(stringResource(Res.string.action_quick_capture_import_csv_confirm))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddCsvError.quickCaptureCsvErrorText(): String =
    if (this == QuickAddCsvError.InvalidDataRowCount) {
        stringResource(Res.string.error_quick_capture_csv_columns)
    } else {
        stringResource()
    }

@Composable
private fun QuickCaptureCsvImportError(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun QuickCaptureCsvPreviewTable(
    rows: List<QuickAddCsvData>,
    missingRowCount: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                val name = row.name.toQuickCaptureCsvRowName()
                QuickCaptureCsvPreviewRow(
                    name = name.name,
                    weightInGrams = name.weightInGrams,
                    energyKcal = row.energyKcal,
                    proteins = row.proteins,
                    carbohydrates = row.carbohydrates,
                    fats = row.fats,
                )
            }
            if (missingRowCount > 0) {
                Text(
                    pluralStringResource(
                        Res.plurals.error_quick_capture_csv_missing_rows, missingRowCount, missingRowCount,
                    ),
                    modifier =
                        Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.error, MaterialTheme.shapes.medium)
                            .padding(12.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (rows.size > 1) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    QuickCaptureCsvPreviewRow(
                        name = stringResource(Res.string.headline_quick_capture_csv_total),
                        weightInGrams = null,
                        energyKcal = rows.sumOf { it.energyKcal },
                        proteins = rows.sumOf { it.proteins },
                        carbohydrates = rows.sumOf { it.carbohydrates },
                        fats = rows.sumOf { it.fats },
                        total = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCaptureCsvPreviewRow(
    name: String,
    weightInGrams: Double?,
    energyKcal: Double,
    proteins: Double,
    carbohydrates: Double,
    fats: Double,
    total: Boolean = false,
) {
    val palette = LocalNutrientsPalette.current
    val gram = stringResource(Res.string.unit_gram_short)
    val kcal = stringResource(Res.string.unit_kcal)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    name,
                    modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
                    style =
                        if (total) MaterialTheme.typography.labelLarge
                        else MaterialTheme.typography.titleMedium,
                    color =
                        if (total) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                )
                if (weightInGrams != null) {
                    Text(
                        "${weightInGrams.formatLocalized()} $gram",
                        modifier = Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                "${energyKcal.formatLocalized(maxFractionDigits = 0)} $kcal",
                style =
                    if (total) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    else MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCaptureCsvMacro(Res.string.nutriment_proteins_short, proteins, gram, palette.proteinsOnSurfaceContainer)
            QuickCaptureCsvMacro(Res.string.nutriment_carbohydrates_short, carbohydrates, gram, palette.carbohydratesOnSurfaceContainer)
            QuickCaptureCsvMacro(Res.string.nutriment_fats_short, fats, gram, palette.fatsOnSurfaceContainer)
        }
    }
}

@Composable
private fun QuickCaptureCsvMacro(label: StringResource, value: Double, unit: String, color: Color) {
    Text(
        "${stringResource(label)} ${value.formatLocalized()} $unit",
        style = MaterialTheme.typography.bodySmall,
        color = color.takeOrElse { MaterialTheme.colorScheme.onSurfaceVariant },
    )
}

@Composable
internal fun QuickCaptureEntrySheet(
    names: List<QuickCaptureFoodName>,
    error: QuickCaptureFormError?,
    onDismiss: () -> Unit,
    onSave: (String, QuickCaptureWeightMode, Double?, Double?, Double?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var requestInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue }.first { it == SheetValue.Expanded }
        requestInitialFocus = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier.fillMaxHeight(),
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.headline_quick_capture_new_entry),
                style = MaterialTheme.typography.titleLarge,
            )
            QuickCaptureEntryForm(
                names = names,
                error = error,
                onSave = onSave,
                requestInitialFocus = requestInitialFocus,
            )
        }
    }
}

@Composable
internal fun QuickCaptureEntryForm(
    names: List<QuickCaptureFoodName>,
    error: QuickCaptureFormError?,
    onSave: (String, QuickCaptureWeightMode, Double?, Double?, Double?) -> Unit,
    modifier: Modifier = Modifier,
    requestInitialFocus: Boolean = false,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(QuickCaptureWeightMode.Direct) }
    var direct by rememberSaveable { mutableStateOf("") }
    var before by rememberSaveable { mutableStateOf("") }
    var after by rememberSaveable { mutableStateOf("") }
    val nameFocus = remember { FocusRequester() }
    val weightFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    fun submit() {
        onSave(
            name,
            mode,
            direct.toLocalizedDouble(),
            before.toLocalizedDouble(),
            after.toLocalizedDouble(),
        )
    }

    LaunchedEffect(requestInitialFocus) {
        if (requestInitialFocus) {
            nameFocus.requestFocus()
            keyboardController?.show()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuickCaptureNameField(
            value = name,
            onValueChange = { name = it },
            names = names,
            onNameConfirmed = { selected ->
                name = selected
                weightFocus.requestFocus()
            },
            isError = error == QuickCaptureFormError.Name,
            textFieldModifier = Modifier.focusRequester(nameFocus),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == QuickCaptureWeightMode.Direct,
                onClick = { mode = QuickCaptureWeightMode.Direct },
                label = { Text(stringResource(Res.string.headline_quick_capture_direct)) },
            )
            FilterChip(
                selected = mode == QuickCaptureWeightMode.BeforeAfter,
                onClick = { mode = QuickCaptureWeightMode.BeforeAfter },
                label = { Text(stringResource(Res.string.headline_quick_capture_before_after)) },
            )
        }
        if (mode == QuickCaptureWeightMode.Direct) {
            WeightField(
                value = direct,
                onValueChange = { direct = it },
                label = stringResource(Res.string.headline_quick_capture_direct),
                modifier = Modifier.focusRequester(weightFocus),
                onDone = ::submit,
                isError = error == QuickCaptureFormError.Weight,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeightField(
                    value = before,
                    onValueChange = { before = it },
                    label = stringResource(Res.string.headline_quick_capture_before),
                    modifier = Modifier.weight(1f).focusRequester(weightFocus),
                )
                WeightField(
                    value = after,
                    onValueChange = { after = it },
                    label = stringResource(Res.string.headline_quick_capture_after),
                    modifier = Modifier.weight(1f),
                    onDone = ::submit,
                    isError = error == QuickCaptureFormError.Weight,
                )
            }
        }
        if (error != null) {
            Text(
                stringResource(
                    if (error == QuickCaptureFormError.Name) Res.string.error_quick_capture_name
                    else Res.string.error_quick_capture_weight
                ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Button(onClick = ::submit, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Text(stringResource(Res.string.action_quick_capture_add))
        }
    }
}

@Composable
internal fun QuickCaptureNameField(
    value: String,
    onValueChange: (String) -> Unit,
    names: List<QuickCaptureFoodName>,
    onNameConfirmed: (String) -> Unit,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
    textFieldModifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val suggestions =
        remember(value, names) {
            quickCaptureNameSuggestions(value, names)
        }
    val menuExpanded = expanded && focused && suggestions.isNotEmpty()
    ExposedDropdownMenuBox(
        expanded = menuExpanded,
        onExpandedChange = { expanded = it && value.isNotBlank() },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = it.isNotBlank()
            },
            modifier =
                textFieldModifier
                    .onFocusChanged {
                        focused = it.isFocused
                        if (!it.isFocused) expanded = false
                    }
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                    .fillMaxWidth(),
            label = { Text(stringResource(Res.string.product_name)) },
            singleLine = true,
            isError = isError,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions =
                KeyboardActions(
                    onNext = {
                        expanded = false
                        onNameConfirmed(value)
                    }
                ),
        )
        ExposedDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { expanded = false },
        ) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion.name) },
                    onClick = {
                        expanded = false
                        onNameConfirmed(suggestion.name)
                    },
                )
            }
        }
    }
}

@Composable
private fun WeightField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        suffix = { Text("g") },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
    )
}

@Composable
private fun SwipeToDeleteBox(
    enabled: Boolean,
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    val coroutineScope = rememberCoroutineScope()
    val deleteLabel = stringResource(Res.string.action_delete)
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
        modifier =
            if (enabled) {
                Modifier.semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(deleteLabel) {
                                onDelete()
                                true
                            }
                        )
                }
            } else {
                Modifier
            },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = enabled,
        gesturesEnabled = enabled,
        onDismiss = {
            coroutineScope.launch { state.reset() }
            onDelete()
        },
    ) {
        content()
    }
}

@Composable
private fun QuickCapturePendingRow(
    entry: QuickCaptureLogEntry,
    onCompleteAfter: () -> Unit,
    onDelete: () -> Unit,
) {
    Column {
        SwipeToDeleteBox(enabled = true, onDelete = onDelete) {
            ListItem(
                headlineContent = { Text(entry.foodName.orEmpty()) },
                supportingContent = {
                    Text(
                        stringResource(Res.string.headline_quick_capture_waiting_after),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                },
                leadingContent =
                    entry.photoPath?.let {
                        {
                            PendingProductPhoto(
                                photoPath = it,
                                photoDirectory = QUICK_CAPTURE_PHOTO_DIRECTORY,
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    },
                trailingContent = {
                    FilledTonalButton(onClick = onCompleteAfter) {
                        Text(stringResource(Res.string.headline_quick_capture_after))
                    }
                },
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun QuickCaptureGroupRow(
    group: QuickCaptureLogGroup,
    expanded: Boolean,
    timeZone: TimeZone,
    onToggleExpanded: () -> Unit,
    onTransfer: () -> Unit,
    onDelete: (QuickCaptureLogEntry) -> Unit,
) {
    Column {
        SwipeToDeleteBox(
            enabled = group.entries.size == 1,
            onDelete = { onDelete(group.entries.single()) },
        ) {
            ListItem(
                modifier = Modifier.clickable(enabled = group.entries.size > 1, onClick = onToggleExpanded),
                headlineContent = { Text(group.foodName) },
                supportingContent = {
                    Text(
                        if (group.entries.size > 1) {
                            stringResource(Res.string.headline_quick_capture_items, group.entries.size)
                        } else {
                            group.entries.single().createdAt.formatQuickCaptureTime(timeZone)
                        }
                    )
                },
                leadingContent =
                    group.entries.firstNotNullOfOrNull { it.photoPath }?.let {
                        {
                            PendingProductPhoto(
                                photoPath = it,
                                photoDirectory = QUICK_CAPTURE_PHOTO_DIRECTORY,
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${group.weightInGrams.formatQuickCaptureWeight()} g",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(onClick = onTransfer) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = stringResource(Res.string.action_quick_capture_to_diary),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        }
        if (expanded) {
            group.entries.forEach { entry ->
                ListItem(
                    headlineContent = { Text("${requireNotNull(entry.effectiveWeightInGrams).formatQuickCaptureWeight()} g") },
                    supportingContent = { Text(entry.createdAt.formatQuickCaptureTime(timeZone)) },
                    trailingContent = {
                        IconButton(onClick = { onDelete(entry) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.action_delete))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                )
            }
        }
        HorizontalDivider()
    }
}

private fun Instant.formatQuickCaptureTime(timeZone: TimeZone): String {
    val time = toLocalDateTime(timeZone).time
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

@Composable
private fun QuickCaptureCompletedRow(
    entry: QuickCaptureLogEntry,
    onDelete: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(entry.foodName.orEmpty()) },
        supportingContent = { Text("${entry.effectiveWeightInGrams?.formatQuickCaptureWeight().orEmpty()} g") },
        leadingContent = { Icon(Icons.Outlined.Check, contentDescription = null) },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.action_delete))
            }
        },
    )
}

internal fun List<QuickCaptureLogEntry>.photoAnalysisSummary(): PhotoAnalysisSummary {
    val photos = filter { it.isPendingPhoto }
    return PhotoAnalysisSummary(
        total = photos.size,
        suggested = photos.count { it.suggestedWeightInGrams != null },
        withoutSuggestion = photos.count { it.suggestedWeightInGrams == null && it.aiAnalysisStatus != null },
    )
}

@Composable
internal fun QuickCapturePhotos(
    entries: List<QuickCaptureLogEntry>,
    onPhoto: (Long) -> Unit,
    onSuggestionRejectedChange: (QuickCaptureLogEntry, Boolean) -> Unit,
    onDelete: (QuickCaptureLogEntry) -> Unit,
) {
    var deletePhoto by remember { mutableStateOf<QuickCaptureLogEntry?>(null) }
    deletePhoto?.let { entry ->
        QuickCaptureDeleteConfirmationDialog(
            target = QuickCaptureDeleteTarget.Photo,
            onDismiss = { deletePhoto = null },
            onConfirm = {
                deletePhoto = null
                onDelete(entry)
            },
        )
    }
    if (entries.isEmpty()) {
        EmptyQuickCaptureState(
            text = stringResource(Res.string.neutral_quick_capture_empty_photos),
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        gridItems(entries.sortedBy { it.createdAt }, key = { it.id }) { entry ->
            val processPhotoLabel = stringResource(Res.string.action_quick_capture_process_photo)
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(onClickLabel = processPhotoLabel) { onPhoto(entry.id) }
            ) {
                PendingProductPhoto(
                    photoPath = requireNotNull(entry.photoPath),
                    photoDirectory = QUICK_CAPTURE_PHOTO_DIRECTORY,
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                )
                PhotoAnalysisBadge(
                    entry = entry,
                    onSuggestionRejectedChange = { rejected ->
                        onSuggestionRejectedChange(entry, rejected)
                    },
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                )
                FilledTonalIconButton(
                    onClick = { deletePhoto = entry },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.action_delete))
                }
            }
        }
    }
}

@Composable
internal fun QuickCaptureLibrary(
    names: List<QuickCaptureFoodName>,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var editing by remember { mutableStateOf<QuickCaptureFoodName?>(null) }
    var deleteName by remember { mutableStateOf<QuickCaptureFoodName?>(null) }
    editing?.let { name ->
        RenameFoodNameDialog(
            name = name,
            onDismiss = { editing = null },
            onSave = {
                onRename(name.id, it)
                editing = null
            },
        )
    }
    deleteName?.let { name ->
        QuickCaptureDeleteConfirmationDialog(
            target = QuickCaptureDeleteTarget.FoodName(name.name),
            onDismiss = { deleteName = null },
            onConfirm = {
                deleteName = null
                onDelete(name.id)
            },
        )
    }
    if (names.isEmpty()) {
        EmptyQuickCaptureState(
            text = stringResource(Res.string.neutral_quick_capture_empty_library),
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    LazyColumn {
        items(names, key = { it.id }) { name ->
            ListItem(
                headlineContent = { Text(name.name) },
                supportingContent = {
                    Text(stringResource(Res.string.headline_quick_capture_usage, name.usageCount))
                },
                trailingContent = {
                    Row {
                        IconButton(onClick = { editing = name }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.action_quick_capture_rename))
                        }
                        IconButton(onClick = { deleteName = name }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.action_delete))
                        }
                    }
                },
            )
        }
    }
}

internal sealed interface QuickCaptureDeleteTarget {
    data object Entry : QuickCaptureDeleteTarget

    data class CompletedEntries(val count: Int) : QuickCaptureDeleteTarget

    data object Photo : QuickCaptureDeleteTarget

    data class FoodName(val name: String) : QuickCaptureDeleteTarget
}

@Composable
internal fun QuickCaptureDeleteConfirmationDialog(
    target: QuickCaptureDeleteTarget,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val title =
        when (target) {
            QuickCaptureDeleteTarget.Entry ->
                stringResource(Res.string.headline_quick_capture_delete_entry)
            is QuickCaptureDeleteTarget.CompletedEntries ->
                stringResource(Res.string.headline_quick_capture_delete_completed)
            QuickCaptureDeleteTarget.Photo ->
                stringResource(Res.string.headline_quick_capture_delete_photo)
            is QuickCaptureDeleteTarget.FoodName ->
                stringResource(Res.string.headline_quick_capture_delete_name)
        }
    val description =
        when (target) {
            QuickCaptureDeleteTarget.Entry ->
                stringResource(Res.string.description_quick_capture_delete_entry)
            is QuickCaptureDeleteTarget.CompletedEntries ->
                stringResource(
                    Res.string.description_quick_capture_delete_completed,
                    target.count,
                )
            QuickCaptureDeleteTarget.Photo ->
                stringResource(Res.string.description_quick_capture_delete_photo)
            is QuickCaptureDeleteTarget.FoodName ->
                stringResource(
                    Res.string.description_quick_capture_delete_name,
                    target.name,
                )
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(description) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(Res.string.action_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
    )
}

@Composable
private fun EmptyQuickCaptureState(text: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun AfterWeightDialog(
    entry: QuickCaptureLogEntry,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    var value by rememberSaveable { mutableStateOf("") }
    val parsed = value.toLocalizedDouble()
    val before = entry.beforeWeightInGrams ?: 0.0
    val valid = parsed != null && parsed >= 0.0 && parsed < before
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.foodName.orEmpty()) },
        text = {
            WeightField(
                value = value,
                onValueChange = { value = it },
                label = stringResource(Res.string.headline_quick_capture_after),
                isError = value.isNotBlank() && !valid,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(requireNotNull(parsed)) }, enabled = valid) {
                Text(stringResource(Res.string.action_quick_capture_save_after))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun RenameFoodNameDialog(
    name: QuickCaptureFoodName,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by rememberSaveable(name.id) { mutableStateOf(name.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.action_quick_capture_rename)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(stringResource(Res.string.product_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }, enabled = value.isNotBlank()) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

private fun String.toLocalizedDouble(): Double? = replace(',', '.').toDoubleOrNull()

internal class QuickCaptureViewModel(
    observe: ObserveQuickCaptureUseCase,
    private val saveEntry: SaveQuickCaptureEntryUseCase,
    private val capture: CaptureQuickCapturePhotoUseCase,
    private val completeAfter: CompleteQuickCaptureAfterUseCase,
    private val deleteEntries: DeleteQuickCaptureEntriesUseCase,
    private val updateLibrary: UpdateQuickCaptureLibraryUseCase,
    private val setAiSuggestionRejected: SetQuickCaptureAiSuggestionRejectedUseCase,
    private val settingsRepository: UserPreferencesRepository<Settings>,
    private val csvParser: QuickAddCsvTableParser,
    private val csvImporter: QuickCaptureCsvImporter,
    private val savedStateHandle: SavedStateHandle,
    private val photoRegistrationScope: CoroutineScope,
    private val nutritionEstimator: suspend (String, NutritionProvider) -> NutritionEstimate = { _, _ -> error("Cloud AI unavailable") },
) : ViewModel() {
    val entries =
        observe.entries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val names =
        observe.foodNames().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val aggregateSameFoods =
        settingsRepository.observe()
            .map { it.quickCaptureAggregateSameFoods }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val cameraOpen = MutableStateFlow(false)
    val formError = MutableStateFlow<QuickCaptureFormError?>(null)
    val copiedEntryIds = savedStateHandle.getStateFlow(CopiedEntryIdsKey, emptyList<Long>())
    val csvImportState = MutableStateFlow<QuickCaptureCsvImportState>(QuickCaptureCsvImportState.Idle)
    val nutritionRunning = MutableStateFlow(false)
    val nutritionRequestProvider = MutableStateFlow<NutritionProvider?>(null)
    val nutritionDraft = MutableStateFlow<QuickCaptureNutritionDraft?>(null)
    val nutritionError = MutableStateFlow<String?>(null)
    private var nutritionJob: Job? = null

    fun calculateNutrition(groups: List<QuickCaptureLogGroup>, provider: NutritionProvider = NutritionProvider.OpenAI) {
        if (groups.isEmpty() || nutritionJob?.isActive == true || nutritionRunning.value || nutritionDraft.value != null ||
            csvImportState.value == QuickCaptureCsvImportState.Submitting) return
        val snapshot = groups.flatMap { it.entries }.toList()
        val prompt = groups.quickCapturePrompt()
        nutritionRequestProvider.value = provider
        nutritionRunning.value = true
        nutritionError.value = null
        nutritionJob = viewModelScope.launch {
            try {
                val result = nutritionEstimator(prompt, provider)
                nutritionDraft.value = QuickCaptureNutritionDraft(result, snapshot, groups.size, provider)
                csvImportState.value = when (val parsed = csvParser.parse(result.csv)) {
                    is QuickAddCsvTableParseResult.Failure -> QuickCaptureCsvImportState.InvalidCsv(parsed.error)
                    is QuickAddCsvTableParseResult.Success -> if (parsed.data.size == groups.size) QuickCaptureCsvImportState.Idle
                        else QuickCaptureCsvImportState.RowCountMismatch(groups.size, parsed.data.size)
                }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { nutritionError.value = e.message ?: "${provider.label}: error" }
            finally { nutritionRunning.value = false }
        }
    }
    fun clearNutritionError() { if (!nutritionRunning.value) nutritionError.value = null }
    fun cancelNutrition() { nutritionJob?.cancel(); nutritionRunning.value = false }
    fun dismissNutritionDraft() {
        if (csvImportState.value != QuickCaptureCsvImportState.Submitting) nutritionDraft.value = null
    }

    private val eventChannel = Channel<QuickCaptureUiEvent>()
    val events = eventChannel.receiveAsFlow()

    fun openCamera() { cameraOpen.value = true }

    fun closeCamera() { cameraOpen.value = false }

    fun capturePhoto(path: String) {
        photoRegistrationScope.launch { capture.capture(path) }
    }

    fun save(
        name: String,
        mode: QuickCaptureWeightMode,
        direct: Double?,
        before: Double?,
        after: Double?,
    ) {
        viewModelScope.launch {
            when (
                    saveEntry.save(
                        foodName = name,
                        weightMode = mode,
                        directWeightInGrams = direct,
                        beforeWeightInGrams = before,
                        afterWeightInGrams = after,
                    )
                ) {
                    is SaveQuickCaptureEntryResult.Saved -> {
                        formError.value = null
                        eventChannel.send(QuickCaptureUiEvent.EntrySaved)
                    }
                    SaveQuickCaptureEntryResult.InvalidName ->
                        formError.value = QuickCaptureFormError.Name
                    SaveQuickCaptureEntryResult.InvalidWeight ->
                        formError.value = QuickCaptureFormError.Weight
                }
        }
    }

    fun resetFormError() {
        formError.value = null
    }

    fun rememberCopiedBatch(entryIds: List<Long>, expectedRowCount: Int) {
        if (csvImportState.value == QuickCaptureCsvImportState.Submitting || nutritionRunning.value || nutritionDraft.value != null) return
        require(expectedRowCount > 0)
        savedStateHandle[CopiedEntryIdsKey] = entryIds.distinct()
        savedStateHandle[CopiedGroupCountKey] = expectedRowCount
        csvImportState.value = QuickCaptureCsvImportState.Idle
    }

    fun resetCsvImportError() {
        if (csvImportState.value != QuickCaptureCsvImportState.Submitting) {
            csvImportState.value = QuickCaptureCsvImportState.Idle
        }
    }

    val csvPreview = MutableStateFlow<QuickCaptureCsvPreview?>(null)
    private var csvPreviewJob: Job? = null

    /** Parses [csv] for the dialog's readable preview; nothing is saved. */
    fun previewCsv(csv: String) {
        csvPreviewJob?.cancel()
        if (csv.isBlank()) {
            csvPreview.value = null
            return
        }
        csvPreviewJob = viewModelScope.launch {
            val parsed = csvParser.parse(csv)
            val expected = nutritionDraft.value?.rowCount ?: savedStateHandle.get<Int>(CopiedGroupCountKey)
            val mealName = try {
                csvImporter.targetMealName()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            csvPreview.value =
                when (parsed) {
                    is QuickAddCsvTableParseResult.Success ->
                        QuickCaptureCsvPreview(csv, parsed.data, expected, mealName)
                    is QuickAddCsvTableParseResult.Failure ->
                        QuickCaptureCsvPreview(csv, null, expected, mealName, parsed.error)
                }
        }
    }

    fun importCsv(csv: String) {
        if (csvImportState.value == QuickCaptureCsvImportState.Submitting) return
        val draft = nutritionDraft.value
        val entryIds = draft?.entries?.map { it.id } ?: copiedEntryIds.value
        if (entryIds.isEmpty()) return
        val expectedRowCount = draft?.rowCount ?: savedStateHandle.get<Int>(CopiedGroupCountKey)
        if (expectedRowCount == null || expectedRowCount <= 0) {
            csvImportState.value = QuickCaptureCsvImportState.ShareAgain
            return
        }

        csvImportState.value = QuickCaptureCsvImportState.Submitting
        viewModelScope.launch {
            try {
                when (val parsed = csvParser.parse(csv)) {
                    is QuickAddCsvTableParseResult.Failure -> {
                        csvImportState.value = QuickCaptureCsvImportState.InvalidCsv(parsed.error)
                    }
                    is QuickAddCsvTableParseResult.Success -> {
                        if (parsed.data.size != expectedRowCount) {
                            csvImportState.value =
                                QuickCaptureCsvImportState.RowCountMismatch(
                                    expectedRowCount, parsed.data.size,
                                )
                            return@launch
                        }
                        when (if (draft == null) csvImporter.import(parsed.data, entryIds) else csvImporter.importSnapshot(parsed.data, draft.entries)) {
                            QuickCaptureCsvImportResult.StaleBatch -> csvImportState.value = QuickCaptureCsvImportState.StaleBatch
                            QuickCaptureCsvImportResult.NoMeal ->
                                csvImportState.value = QuickCaptureCsvImportState.NoMeal
                            QuickCaptureCsvImportResult.Success -> {
                                nutritionDraft.value = null
                                savedStateHandle[CopiedEntryIdsKey] = emptyList<Long>()
                                savedStateHandle.remove<Int>(CopiedGroupCountKey)
                                csvImportState.value = QuickCaptureCsvImportState.Idle
                                eventChannel.send(QuickCaptureUiEvent.CsvImported)
                            }
                        }
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                csvImportState.value = QuickCaptureCsvImportState.SavingFailed
            }
        }
    }

    fun completeAfter(id: Long, after: Double) {
        viewModelScope.launch { completeAfter.complete(id, after) }
    }

    fun delete(entries: List<QuickCaptureLogEntry>) {
        viewModelScope.launch { deleteEntries.delete(entries) }
    }

    fun setSuggestionRejected(entry: QuickCaptureLogEntry, rejected: Boolean) {
        if (entry.suggestedWeightInGrams == null) return
        viewModelScope.launch { setAiSuggestionRejected.set(entry.id, rejected) }
    }

    fun renameName(id: Long, name: String) {
        viewModelScope.launch { updateLibrary.rename(id, name) }
    }

    fun deleteName(id: Long) {
        viewModelScope.launch { updateLibrary.delete(id) }
    }

    fun setAggregateSameFoods(value: Boolean) {
        viewModelScope.launch {
            settingsRepository.update { copy(quickCaptureAggregateSameFoods = value) }
        }
    }
}

internal sealed interface QuickCaptureUiEvent {
    data object EntrySaved : QuickCaptureUiEvent

    data object CsvImported : QuickCaptureUiEvent
}

internal sealed interface QuickCaptureCsvImportState {
    data object Idle : QuickCaptureCsvImportState

    data object Submitting : QuickCaptureCsvImportState

    data class InvalidCsv(val error: QuickAddCsvError) : QuickCaptureCsvImportState

    data class RowCountMismatch(val expected: Int, val actual: Int) : QuickCaptureCsvImportState

    data object StaleBatch : QuickCaptureCsvImportState

    data object ShareAgain : QuickCaptureCsvImportState

    data object NoMeal : QuickCaptureCsvImportState

    data object SavingFailed : QuickCaptureCsvImportState
}

private const val CopiedGroupCountKey = "quickCaptureCopiedGroupCount"
private const val CopiedEntryIdsKey = "quickCaptureCopiedEntryIds"

internal const val QUICK_CAPTURE_PHOTO_DIRECTORY = "food-snap-photos"

@Composable
private fun PhotoAnalysisBadge(
    entry: QuickCaptureLogEntry,
    onSuggestionRejectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rejected = entry.suggestedWeightInGrams != null && entry.aiSuggestionRejected
    val (icon, label, suggested) =
        when {
            entry.suggestedWeightInGrams != null -> Triple(
                if (rejected) Icons.Outlined.Close else Icons.Outlined.Check,
                "Vorschlag · ${entry.suggestedWeightInGrams.formatQuickCaptureWeight()} g",
                true,
            )
            entry.aiAnalysisStatus != null -> Triple(Icons.Outlined.ErrorOutline, "Kein Vorschlag", false)
            else -> Triple(Icons.Outlined.Schedule, "offen", false)
        }
    Box(
        modifier =
            modifier.then(
                if (suggested) {
                    Modifier.minimumInteractiveComponentSize().clickable(
                        onClickLabel =
                            if (rejected) {
                                "Vorschlag wieder verwenden"
                            } else {
                                "Vorschlag als falsch markieren"
                            }
                    ) {
                        onSuggestionRejectedChange(!rejected)
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.TopStart,
    ) {
        Surface(
            shape = CircleShape,
            color =
                when {
                    rejected -> MaterialTheme.colorScheme.errorContainer
                    suggested -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surface
                },
            contentColor =
                when {
                    rejected -> MaterialTheme.colorScheme.onErrorContainer
                    suggested -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    icon,
                    contentDescription =
                        when {
                            rejected -> "Vorschlag abgelehnt"
                            suggested -> "Vorschlag akzeptiert"
                            else -> null
                        },
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

internal data class QuickCaptureNutritionDraft(val result: NutritionEstimate, val entries: List<QuickCaptureLogEntry>, val rowCount: Int, val provider: NutritionProvider = NutritionProvider.OpenAI)
