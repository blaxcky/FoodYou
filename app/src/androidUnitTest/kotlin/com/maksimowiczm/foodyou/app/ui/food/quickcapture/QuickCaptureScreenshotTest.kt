package com.maksimowiczm.foodyou.app.ui.food.quickcapture

import com.maksimowiczm.foodyou.ai.NutritionProvider
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maksimowiczm.foodyou.app.ui.common.component.ArrowBackIconButton
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.maksimowiczm.foodyou.food.domain.entity.QuickCaptureFoodName
import com.maksimowiczm.foodyou.food.domain.entity.QuickCaptureLogEntry
import com.maksimowiczm.foodyou.food.domain.entity.QuickCaptureWeightMode
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-rDE-w390dp-h844dp-mdpi", application = Application::class)
class QuickCaptureScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var activity: ActivityController<ComponentActivity>

    private val names =
        listOf(
            QuickCaptureFoodName(1, "Skyr Natur", "skyr natur", 12, instant(40)),
            QuickCaptureFoodName(2, "Apfel", "apfel", 8, instant(30)),
            QuickCaptureFoodName(3, "Haferflocken", "haferflocken", 4, instant(20)),
        )

    @After
    fun tearDown() {
        if (::activity.isInitialized) activity.close()
    }

    @Test
    fun logWithGroupedEntries() {
        show {
            QuickCaptureLog(
                entries =
                    listOf(
                        direct(1, 1, "Skyr Natur", 200.0),
                        direct(2, 1, "Skyr Natur", 150.0),
                        direct(3, 2, "Apfel", 125.5),
                    ),
                aggregate = true,
                onCompleteAfter = { _, _ -> },
                onDelete = {},
                onClearCompleted = {},
                onSharePrompt = {},
                hasCopiedBatch = true,
                onQuickAdd = {},
                onTransfer = {},
                openAi = QuickCaptureCloudState(configured = true),
                timeZone = TimeZone.UTC,
            )
        }
        capture("log-grouped")
    }

    @Test
    fun pendingAfter() {
        show {
            QuickCaptureLog(
                entries = listOf(beforeAfter(4, 3, "Haferflocken", 420.0)),
                aggregate = false,
                onCompleteAfter = { _, _ -> },
                onDelete = {},
                onClearCompleted = {},
                onSharePrompt = {},
                hasCopiedBatch = false,
                onQuickAdd = {},
                onTransfer = {},
                openAi = QuickCaptureCloudState(configured = true),
                timeZone = TimeZone.UTC,
            )
        }
        capture("pending-after")
    }

    @Test
    fun completedFilter() {
        show {
            QuickCaptureLog(
                entries = listOf(direct(5, 2, "Apfel", 180.0, completed = true)),
                aggregate = false,
                onCompleteAfter = { _, _ -> },
                onDelete = {},
                onClearCompleted = {},
                onSharePrompt = {},
                hasCopiedBatch = false,
                onQuickAdd = {},
                onTransfer = {},
                openAi = QuickCaptureCloudState(configured = true),
                timeZone = TimeZone.UTC,
            )
        }
        compose.onNodeWithText("Erledigt · 1").performClick()
        compose.waitForIdle()
        capture("completed")
    }

    @Test
    fun entrySheet() {
        show {
            QuickCaptureEntrySheet(
                names = names,
                error = null,
                onDismiss = {},
                onSave = { _, _, _, _, _ -> },
            )
        }
        capture("entry-sheet")
    }

    @Test
    fun invalidEntryKeepsSheetOpen() {
        show {
            var error by remember { mutableStateOf<QuickCaptureFormError?>(null) }
            QuickCaptureEntrySheet(
                names = names,
                error = error,
                onDismiss = {},
                onSave = { _, _, _, _, _ -> error = QuickCaptureFormError.Name },
            )
        }

        compose.onNodeWithText("Zum Log hinzufügen").performClick()
        compose.onNodeWithText("Neuer Eintrag").assertExists()
        compose.onNodeWithText("Lebensmittelname eingeben").assertExists()
    }

    @Test
    fun successfulEntryClosesSheet() {
        show {
            var visible by remember { mutableStateOf(true) }
            if (visible) {
                QuickCaptureEntrySheet(
                    names = names,
                    error = null,
                    onDismiss = { visible = false },
                    onSave = { _, _, _, _, _ -> visible = false },
                )
            }
        }

        compose.onNode(hasText("Name") and hasSetTextAction()).performTextInput("Skyr Natur")
        compose.onNode(hasText("Gewicht") and hasSetTextAction()).performTextInput("200")
        compose.onNodeWithText("Zum Log hinzufügen").performClick()
        compose.onNodeWithText("Neuer Eintrag").assertDoesNotExist()
    }

    @Test
    fun entryDeleteRequiresConfirmation() {
        var deleted = false
        show {
            QuickCaptureLog(
                entries = listOf(direct(1, 1, "Skyr Natur", 200.0)),
                aggregate = false,
                onCompleteAfter = { _, _ -> },
                onDelete = { deleted = true },
                onClearCompleted = {},
                onSharePrompt = {},
                hasCopiedBatch = false,
                onQuickAdd = {},
                onTransfer = {},
                openAi = QuickCaptureCloudState(configured = true),
                timeZone = TimeZone.UTC,
            )
        }

        val swipeRow = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
        swipeRow.performTouchInput { swipeLeft() }
        compose.runOnIdle { kotlin.test.assertFalse(deleted) }
        compose.onNodeWithText("Abbrechen").performClick()
        compose.runOnIdle { kotlin.test.assertFalse(deleted) }
        compose.runOnIdle {
            swipeRow
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .single { it.label == "Löschen" }
                .action()
        }
        compose.onNodeWithText("Löschen").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(deleted) }
    }

    @Test
    fun clearingCompletedEntriesRequiresConfirmation() {
        var cleared = false
        show {
            QuickCaptureLog(
                entries = listOf(direct(1, 1, "Skyr Natur", 200.0, completed = true)),
                aggregate = false,
                onCompleteAfter = { _, _ -> },
                onDelete = {},
                onClearCompleted = { cleared = true },
                onSharePrompt = {},
                hasCopiedBatch = false,
                onQuickAdd = {},
                onTransfer = {},
                openAi = QuickCaptureCloudState(configured = true),
                timeZone = TimeZone.UTC,
            )
        }

        compose.onNodeWithText("Erledigt · 1").performClick()
        compose.onNodeWithText("Alle erledigten löschen").performClick()
        compose.runOnIdle { kotlin.test.assertFalse(cleared) }
        compose.onNodeWithText("Löschen").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(cleared) }
    }

    @Test
    fun floatingActionButtonMatchesContext() {
        show {
            var tab by remember { mutableStateOf(QuickCaptureTab.Log) }
            Surface(Modifier.fillMaxSize()) {
                QuickCaptureFloatingActionButton(
                    selectedTab = tab,
                    cameraOpen = false,
                    onAddEntry = { tab = QuickCaptureTab.Photos },
                    onOpenCamera = { tab = QuickCaptureTab.Library },
                )
            }
        }

        compose.onNodeWithText("Neuer Eintrag", useUnmergedTree = true).performClick()
        compose.onNodeWithContentDescription("Fotos aufnehmen").performClick()
        compose.onNodeWithText("Neuer Eintrag", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Fotos aufnehmen").assertDoesNotExist()
    }

    @Test
    fun photoInbox() {
        show {
            androidx.compose.foundation.layout.Column {
                com.maksimowiczm.foodyou.ai.AiAnalysisControls(
                    com.maksimowiczm.foodyou.ai.AiProvider.Local,
                    com.maksimowiczm.foodyou.ai.AnalysisProgress(), true,
                    com.maksimowiczm.foodyou.ai.PhotoAnalysisSummary(total = 3, suggested = 2, withoutSuggestion = 1), {}, {},
                )
                QuickCapturePhotos(
                    entries = listOf(
                        pendingPhoto(6, suggestedWeight = 104.0, analysisStatus = "recognized"),
                        pendingPhoto(7, suggestedWeight = 118.0, analysisStatus = "recognized")
                            .copy(aiSuggestionRejected = true),
                        pendingPhoto(8, analysisStatus = "error_format"),
                    ),
                    onPhoto = {}, onSuggestionRejectedChange = { _, _ -> }, onDelete = {},
                )
            }
        }
        compose.onNodeWithText("Vorschlag · 104 g").assertExists()
        compose.onNodeWithText("Vorschlag · 118 g").assertExists()
        compose.onNodeWithContentDescription("Vorschlag abgelehnt").assertExists()
        compose.onNodeWithText("Kein Vorschlag").assertExists()
        compose.onNodeWithText("2 erkannt · 1 ohne Vorschlag").assertExists()
        capture("photo-inbox")
    }

    @Test
    fun photoDeleteRequiresConfirmation() {
        var deleted = false
        show {
            QuickCapturePhotos(
                entries = listOf(pendingPhoto(6)),
                onPhoto = {},
                onSuggestionRejectedChange = { _, _ -> },
                onDelete = { deleted = true },
            )
        }

        compose.onNodeWithContentDescription("Löschen").performClick()
        compose.runOnIdle { kotlin.test.assertFalse(deleted) }
        compose.onNodeWithText("Löschen").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(deleted) }
    }

    @Test
    fun suggestionBadgeTogglesWithoutOpeningPhoto() {
        var opened = false
        var rejected = false
        show {
            var isRejected by remember { mutableStateOf(false) }
            QuickCapturePhotos(
                entries =
                    listOf(
                        pendingPhoto(6, suggestedWeight = 104.0, analysisStatus = "recognized")
                            .copy(aiSuggestionRejected = isRejected)
                    ),
                onPhoto = { opened = true },
                onSuggestionRejectedChange = { _, value ->
                    rejected = value
                    isRejected = value
                },
                onDelete = {},
            )
        }

        compose.onNodeWithText("Vorschlag · 104 g").performClick()
        compose.runOnIdle {
            kotlin.test.assertTrue(rejected)
            kotlin.test.assertFalse(opened)
        }
        compose.onNodeWithContentDescription("Vorschlag abgelehnt").assertExists()

        compose.onNodeWithText("Vorschlag · 104 g").performClick()
        compose.runOnIdle { kotlin.test.assertFalse(rejected) }
        compose.onNodeWithContentDescription("Vorschlag akzeptiert").assertExists()
    }

    @Test
    fun library() {
        show { QuickCaptureLibrary(names = names, onRename = { _, _ -> }, onDelete = {}) }
        capture("library")
    }

    @Test
    fun libraryDeleteRequiresConfirmation() {
        var deletedId: Long? = null
        show {
            QuickCaptureLibrary(
                names = listOf(names.first()),
                onRename = { _, _ -> },
                onDelete = { deletedId = it },
            )
        }

        compose.onNodeWithContentDescription("Löschen").performClick()
        compose.runOnIdle { kotlin.test.assertNull(deletedId) }
        compose.onNodeWithText("Löschen").performClick()
        compose.runOnIdle { kotlin.test.assertEquals(1L, deletedId) }
    }

    @Test
    fun photoActions() {
        show {
            TopAppBar(
                title = { Text("Fotos") },
                actions = {
                    QuickCapturePhotoActions(
                        onRotateLeft = {},
                        onRotateRight = {},
                        onDelete = {},
                    )
                },
            )
        }
        capture("photo-actions")
    }

    @Test
    @Config(qualifiers = "de-rDE-w360dp-h640dp-mdpi")
    fun photoActionsWithSuggestionFitNarrowPhone() {
        var rejected by mutableStateOf(false)
        show {
            TopAppBar(
                title = {
                    Text(
                        "Fotos",
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { ArrowBackIconButton({}) },
                actions = {
                    QuickCapturePhotoActions(
                        onRotateLeft = {},
                        onRotateRight = {},
                        onDelete = {},
                        suggestedWeight = 1250.0,
                        suggestionRejected = rejected,
                        onSuggestionRejectedChange = { rejected = it },
                    )
                },
            )
        }

        compose.onNodeWithText("Fotos").assertIsDisplayed()
        compose.onNodeWithContentDescription("Löschen").assertIsDisplayed()
        compose.onNodeWithText("1250 g").assertIsDisplayed().assertIsSelected()
        capture("photo-actions-suggestion")

        compose.onNodeWithText("1250 g").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(rejected) }
        compose.onNodeWithText("1250 g").assertIsNotSelected()
        capture("photo-actions-suggestion-rejected")

        compose.onNodeWithText("1250 g").performClick()
        compose.runOnIdle { kotlin.test.assertFalse(rejected) }
    }

    @Test
    fun deleteConfirmation() {
        show {
            QuickCaptureDeleteConfirmationDialog(
                target = QuickCaptureDeleteTarget.Photo,
                onDismiss = {},
                onConfirm = {},
            )
        }
        capture("delete-confirmation")
    }

    @Test
    fun csvImportDialog() {
        show {
            Box(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                QuickCaptureCsvImportDialogCard(
                    csv = TwoRowCsv,
                    state = QuickCaptureCsvImportState.Idle,
                    onCsvChange = {},
                    onDismiss = {},
                    onImport = {},
                    preview = QuickCaptureCsvPreview(TwoRowCsv, TwoRows, 2, "Abendessen"),
                )
            }
        }
        compose.onNodeWithText("Krapfen").assertIsDisplayed()
        compose.onNodeWithText("131 g").assertIsDisplayed()
        compose.onNodeWithText("Gesamt").assertIsDisplayed()
        compose.onNodeWithText("2 Posten für Abendessen · heute").assertIsDisplayed()
        capture("csv-import")
    }

    @Test
    fun csvImportEmptyOffersPaste() {
        show {
            Box(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                QuickCaptureCsvImportDialogCard(
                    csv = "",
                    state = QuickCaptureCsvImportState.Idle,
                    onCsvChange = {},
                    onDismiss = {},
                    onImport = {},
                )
            }
        }
        compose.onNodeWithText("Aus Zwischenablage einfügen").assertIsDisplayed()
        compose.onNodeWithText("Eintragen").assertIsNotEnabled()
        capture("csv-import-empty")
    }

    @Test
    fun csvImportShowsRawCsvOnRequest() {
        show {
            Box(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                QuickCaptureCsvImportDialogCard(
                    csv = TwoRowCsv,
                    state = QuickCaptureCsvImportState.Idle,
                    onCsvChange = {},
                    onDismiss = {},
                    onImport = {},
                    preview = QuickCaptureCsvPreview(TwoRowCsv, TwoRows, 2, "Abendessen"),
                    initiallyShowCsv = true,
                )
            }
        }
        compose.onNodeWithText("CSV ausblenden").assertIsDisplayed()
        capture("csv-import-raw")
    }

    @Test
    fun csvImportRowCountError() {
        show {
            Box(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                val csv = "name,energy,proteins,carbohydrates,fats\n\"131g Krapfen\",480.8,7.3,62.9,21.0"
                QuickCaptureCsvImportDialogCard(
                    csv = csv,
                    state = QuickCaptureCsvImportState.RowCountMismatch(2, 1),
                    onCsvChange = {},
                    onDismiss = {},
                    onImport = {},
                    preview = QuickCaptureCsvPreview(csv, TwoRows.take(1), 2, "Abendessen"),
                )
            }
        }
        compose.onNodeWithText("Posten im Prompt: 2. Datenzeilen in der CSV: 1.", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithText("1 Posten fehlt").assertIsDisplayed()
        compose.onNodeWithText("Eintragen").assertIsNotEnabled()
        capture("csv-import-row-count-error")
    }

    @Test
    fun quickAddRequiresSharedBatchAndOpensImport() {
        var opened = false
        show {
            var hasCopiedBatch by remember { mutableStateOf(false) }
            QuickCaptureLog(
                entries = listOf(direct(1, 1, "Skyr Natur", 200.0)),
                aggregate = false,
                onCompleteAfter = { _, _ -> },
                onDelete = {},
                onClearCompleted = {},
                onSharePrompt = { hasCopiedBatch = true },
                hasCopiedBatch = hasCopiedBatch,
                onQuickAdd = { opened = true },
                onTransfer = {},
                openAi = QuickCaptureCloudState(configured = false),
                timeZone = TimeZone.UTC,
            )
        }

        compose.onNodeWithText("CSV einfügen").assertDoesNotExist()
        compose.onNodeWithText("OpenAI einrichten").assertIsDisplayed()
        capture("ready-for-chatgpt")
        compose.onNodeWithText("An ChatGPT").performClick()
        compose.onNodeWithText("Prompt geteilt").assertIsDisplayed()
        compose.onNodeWithContentDescription("An ChatGPT teilen").assertIsEnabled()
        compose.onNodeWithText("CSV einfügen").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(opened) }
    }

    @Test
    fun aggregateToggleLivesInOverflowMenu() {
        var aggregate = false
        show {
            var checked by remember { mutableStateOf(false) }
            QuickCaptureLogMenu(
                aggregate = checked,
                onAggregateChange = {
                    checked = it
                    aggregate = it
                },
            )
        }

        compose.onNodeWithText("Gleiche Lebensmittel addieren").assertDoesNotExist()
        compose.onNodeWithContentDescription("Mehr anzeigen").performClick()
        compose.onNodeWithText("Gleiche Lebensmittel addieren").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(aggregate) }
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun autocompleteKeepsInputFocusedAndSelectionClosesMenu() {
        var confirmed: String? = null
        show {
            var value by remember { mutableStateOf("") }
            QuickCaptureNameField(
                value = value,
                onValueChange = { value = it },
                names = names,
                onNameConfirmed = {
                    value = it
                    confirmed = it
                },
            )
        }

        val nameField = compose.onNodeWithText("Name")
        nameField.performTextInput("Sky")
        nameField.assertIsFocused()
        val suggestion = compose.onNode(hasText("Skyr Natur") and hasClickAction())
        suggestion.assertExists()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        captureScreenRoboImage("QuickCaptureScreenshotTest.autocomplete.png")

        suggestion.performSemanticsAction(SemanticsActions.OnClick) {
            kotlin.test.assertTrue(it())
        }
        compose.waitForIdle()
        compose.runOnIdle { kotlin.test.assertEquals("Skyr Natur", confirmed) }
        compose.onAllNodesWithText("Skyr Natur").assertCountEquals(1)
    }

    @Test
    fun autocompleteWaitsForFirstNonBlankCharacter() {
        show {
            var value by remember { mutableStateOf("") }
            QuickCaptureNameField(
                value = value,
                onValueChange = { value = it },
                names = names,
                onNameConfirmed = { value = it },
            )
        }

        val nameField = compose.onNodeWithText("Name")
        nameField.performClick()
        compose.onNodeWithText("Skyr Natur").assertDoesNotExist()
        nameField.performTextInput(" ")
        compose.onNodeWithText("Skyr Natur").assertDoesNotExist()
        nameField.performTextClearance()
        nameField.performTextInput("S")
        compose.onNode(hasText("Skyr Natur") and hasClickAction()).assertExists()
    }

    @Test
    fun photoNameImeClosesSuggestionsAndFocusesWeight() {
        show {
            QuickCapturePhotoEditor(
                entryId = 6,
                names = names,
                onProcess = { _, _ -> },
            )
        }

        val nameField = compose.onNodeWithText("Name")
        nameField.assertIsFocused()
        nameField.performTextInput("Sky")
        compose.onNode(hasText("Skyr Natur") and hasClickAction()).assertExists()
        nameField.performImeAction()
        compose.onNode(hasText("Skyr Natur") and hasClickAction()).assertDoesNotExist()
        compose.onNodeWithText("Name").assertDoesNotExist()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
        compose.onAllNodes(hasSetTextAction())[0].assertIsFocused()
    }

    @Test
    fun emptyPhotoNameDoesNotAdvance() {
        show {
            QuickCapturePhotoEditor(
                entryId = 6,
                names = names,
                onProcess = { _, _ -> },
            )
        }

        compose.onNodeWithText("Name").apply {
            performImeAction()
            assertIsFocused()
        }
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
    }

    @Test
    fun fractionalAiWeightIsExplainedWithoutPrefillingWeight() {
        show {
            androidx.compose.foundation.layout.Column {
                QuickCapturePhotoEditor(entryId = 6, names = names,
                    analysisStatus = "error_whole_grams", onProcess = { _, _ -> })
            }
        }
        compose.onNodeWithText("Name").apply {
            performTextInput("Test")
            performImeAction()
        }
        compose.onNodeWithText("Kein gültiger Vorschlag in ganzen Gramm").assertExists()
        compose.onAllNodes(hasSetTextAction())[0].assert(
            SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.EditableText,
                androidx.compose.ui.text.AnnotatedString("")))
        capture("ai-whole-grams-error")
    }

    @Test
    fun acceptedAiSuggestionIsSubmittedImmediatelyAfterName() {
        var submitted: Double? = null
        show {
            androidx.compose.foundation.layout.Column {
                QuickCapturePhotoEditor(entryId = 6, names = names,
                    suggestedWeight = 125.0, analysisStatus = "recognized",
                    onProcess = { _, weight -> submitted = weight })
            }
        }
        compose.onNodeWithText("Name").apply {
            performTextInput("Test")
            performImeAction()
        }
        compose.runOnIdle { kotlin.test.assertEquals(125.0, submitted) }
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
    }

    @Test
    fun recognizedAiSuggestionShowsNoHintBelowPhoto() {
        show {
            androidx.compose.foundation.layout.Column {
                QuickCapturePhotoEditor(entryId = 6, names = names,
                    suggestedWeight = 125.0, analysisStatus = "recognized",
                    onProcess = { _, _ -> })
            }
        }
        compose.onNodeWithText("KI-Vorschlag", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Name").assertIsFocused()
    }

    @Test
    fun rejectedAiSuggestionRequiresManualWeight() {
        var submitted: Double? = null
        show {
            androidx.compose.foundation.layout.Column {
                QuickCapturePhotoEditor(
                    entryId = 6,
                    names = names,
                    suggestedWeight = 125.0,
                    suggestionRejected = true,
                    analysisStatus = "recognized",
                    onProcess = { _, weight -> submitted = weight },
                )
            }
        }
        compose.onNodeWithText("Name").apply {
            performTextInput("Test")
            performImeAction()
        }
        compose.onNodeWithText("KI-Vorschlag", substring = true).assertDoesNotExist()
        val weight = compose.onAllNodes(hasSetTextAction())[0]
        weight.assert(
            SemanticsMatcher.expectValue(
                androidx.compose.ui.semantics.SemanticsProperties.EditableText,
                androidx.compose.ui.text.AnnotatedString(""),
            )
        )
        compose.runOnIdle { kotlin.test.assertNull(submitted) }
        capture("ai-weight-suggestion")
        weight.performTextInput("126")
        weight.performImeAction()
        compose.runOnIdle { kotlin.test.assertEquals(126.0, submitted) }
    }

    @Test
    fun photoWeightImeSubmitsOnlyOnce() {
        var submitCount = 0
        show {
            QuickCapturePhotoEditor(
                entryId = 6,
                names = names,
                onProcess = { _, _ ->
                    submitCount += 1
                },
            )
        }

        compose.onNodeWithText("Name").apply {
            performTextInput("Test")
            performImeAction()
        }
        val weightField = compose.onAllNodes(hasSetTextAction())[0]
        weightField.performTextInput("125")
        weightField.performImeAction()
        compose.runOnIdle { kotlin.test.assertEquals(1, submitCount) }
        compose.onNode(hasText("Gewicht") and isNotEnabled()).assertExists()
    }

    @Test
    fun invalidPhotoWeightStaysUnprocessed() {
        var submitCount = 0
        show {
            QuickCapturePhotoEditor(
                entryId = 6,
                names = names,
                onProcess = { _, _ -> submitCount += 1 },
            )
        }

        compose.onNodeWithText("Name").apply {
            performTextInput("Test")
            performImeAction()
        }
        compose.onAllNodes(hasSetTextAction())[0].apply {
            performTextInput("0")
            performImeAction()
            assertIsFocused()
        }
        compose.runOnIdle { kotlin.test.assertEquals(0, submitCount) }
        compose.onNodeWithText("Ein gültiges positives Gewicht eingeben").assertExists()
    }

    @Test
    fun photoFormHasNoVisibleProcessButton() {
        show {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                QuickCapturePhotoForm(
                    step = QuickCapturePhotoStep.Weight,
                    name = "Test",
                    onNameChange = {},
                    onNameConfirmed = {},
                    weight = "125",
                    onWeightChange = {},
                    names = names,
                    nameError = false,
                    submitted = false,
                    processing = false,
                    onSubmit = {},
                    modifier = Modifier.padding(16.dp),
                )
            }
        }

        compose.onNodeWithText("Foto bearbeiten").assertDoesNotExist()
        capture("photo-form")
    }

    @Test
    fun photoNameForm() {
        show {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                QuickCapturePhotoForm(
                    step = QuickCapturePhotoStep.Name,
                    name = "",
                    onNameChange = {},
                    onNameConfirmed = {},
                    weight = "",
                    onWeightChange = {},
                    names = names,
                    nameError = false,
                    submitted = false,
                    processing = false,
                    onSubmit = {},
                    modifier = Modifier.padding(16.dp),
                )
            }
        }

        compose.onNodeWithText("Gewicht").assertDoesNotExist()
        capture("photo-name-form")
    }

    @Test
    fun shareLabelsNameTheSelectedApp() {
        var shared = false
        show {
            QuickCaptureLog(listOf(direct(1, 1, "Skyr Natur", 200.0)), false,
                { _, _ -> }, {}, {}, { shared = true }, false, {}, {},
                timeZone = TimeZone.UTC,
                shareAppLabel = "Gemini")
        }
        compose.onNodeWithText("An ChatGPT").assertDoesNotExist()
        compose.onNodeWithText("An Gemini").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(shared) }
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h640dp-mdpi")
    fun openAiNarrowLargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        show {
            QuickCaptureLog(listOf(direct(1, 1, "Skyr Natur", 200.0)), false,
                { _, _ -> }, {}, {}, {}, false, {}, {},
                openAi = QuickCaptureCloudState(configured = true))
        }
        compose.onNodeWithText("Berechnen").assertIsDisplayed()
        capture("openai-narrow")
    }

    @Test
    fun openAiRunningOffersOnlyCancel() {
        var cancelled = false
        show {
            QuickCaptureLog(listOf(direct(1, 1, "Skyr Natur", 200.0)), false,
                { _, _ -> }, {}, {}, {}, false, {}, {},
                openAi = QuickCaptureCloudState(configured = true, running = true, onCancel = { cancelled = true }))
        }
        compose.onNodeWithText("OpenAI · Berechnung mit Websuche …").assertIsDisplayed()
        compose.onNodeWithText("Berechnen").assertDoesNotExist()
        compose.onNodeWithContentDescription("An ChatGPT teilen").assertDoesNotExist()
        compose.onNodeWithText("Abbrechen").performClick()
        compose.runOnIdle { kotlin.test.assertTrue(cancelled) }
    }

    @Test
    fun openAiErrorOffersRetry() {
        show {
            QuickCaptureLog(listOf(direct(1, 1, "Skyr Natur", 200.0)), false,
                { _, _ -> }, {}, {}, {}, false, {}, {},
                openAi = QuickCaptureCloudState(configured = true, error = "OpenAI nicht erreichbar"))
        }
        compose.onNodeWithText("OpenAI nicht erreichbar").assertIsDisplayed()
        compose.onNodeWithText("Erneut").assertIsDisplayed()
        capture("openai-error")
    }

    @Test fun csvWithoutReportedSearch() {
        show {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                QuickCaptureCsvImportDialogCard(
                    TwoRowCsv,
                    QuickCaptureCsvImportState.Idle, {}, {}, {},
                    preview = QuickCaptureCsvPreview(TwoRowCsv, TwoRows, 2, "Abendessen"),
                    searchConfirmed = false)
            }
        }
        compose.onNodeWithText("Für diese Antwort wurde keine Websuche gemeldet", substring = true).assertIsDisplayed()
        capture("csv-without-search")
    }

    @Test fun openAiCsvWithSources() {
        show {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                QuickCaptureCsvImportDialogCard(
                    TwoRowCsv,
                    QuickCaptureCsvImportState.Idle, {}, {}, {},
                    preview = QuickCaptureCsvPreview(TwoRowCsv, TwoRows, 2, "Abendessen"),
                    sources = listOf(
                        com.maksimowiczm.foodyou.ai.AiSource(
                            "https://www.heissundsuess.at/wp-content/uploads/2026/01/Sachertorte_Classic_SPEZIFIKATION.pdf",
                            "https://www.heissundsuess.at/wp-content/uploads/2026/01/Sachertorte_Classic_SPEZIFIKATION.pdf",
                        ),
                        com.maksimowiczm.foodyou.ai.AiSource("Nährwertangaben", "https://www.erlenbacher.de/docs/krapfen.pdf"),
                    ),
                    model = com.maksimowiczm.foodyou.ai.UsedModel("gemini-4-neon", "medium"))
            }
        }
        compose.onNodeWithText("gemini-4-neon · Denkaufwand: Mittel").assertIsDisplayed()
        compose.onNodeWithText("heissundsuess.at").assertIsDisplayed()
        compose.onNodeWithText("erlenbacher.de").assertIsDisplayed()
        capture("openai-csv-sources")
    }

    @Test fun claudeProviderCanBeSelected() {
        show {
            var provider by remember { mutableStateOf(NutritionProvider.OpenAI) }
            QuickCaptureLog(listOf(direct(1, 1, "Skyr Natur", 200.0)), false,
                { _, _ -> }, {}, {}, {}, false, {}, {},
                openAi = QuickCaptureCloudState(configured = true, provider = provider, onSelectProvider = { provider = it }))
        }
        compose.onNodeWithContentDescription("Anbieter: OpenAI ▾").performClick()
        compose.onNodeWithText("Claude").performClick()
        compose.onNodeWithContentDescription("Anbieter: Claude ▾").assertIsDisplayed()
        capture("claude-log")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h640dp-mdpi")
    fun claudeNarrowRunningLocksProvider() {
        RuntimeEnvironment.setFontScale(1.5f)
        show {
            QuickCaptureLog(listOf(direct(1, 1, "Skyr Natur", 200.0)), false,
                { _, _ -> }, {}, {}, {}, false, {}, {},
                openAi = QuickCaptureCloudState(configured = true, running = true, provider = NutritionProvider.Claude))
        }
        compose.onNodeWithContentDescription("Anbieter: Claude ▾").assertIsNotEnabled()
        compose.onNodeWithText("Claude · Berechnung mit Websuche …").assertIsDisplayed()
        compose.onNodeWithText("Abbrechen").assertIsDisplayed()
        capture("claude-narrow-running")
    }

    private companion object {
        const val TwoRowCsv =
            "name,energy,proteins,carbohydrates,fats\n" +
                "\"131g Krapfen\",480.8,7.3,62.9,21.0\n\"269g Sachertorte\",1076.0,16.1,129.1,55.0"
        val TwoRows =
            listOf(
                com.maksimowiczm.foodyou.app.ui.food.diary.quickadd.QuickAddCsvData("131g Krapfen", 480.8, 7.3, 62.9, 21.0),
                com.maksimowiczm.foodyou.app.ui.food.diary.quickadd.QuickAddCsvData("269g Sachertorte", 1076.0, 16.1, 129.1, 55.0),
            )
    }

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity.get().setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) { content() }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.onNode(isRoot()).captureRoboImage("QuickCaptureScreenshotTest.$name.png")
    }

    private fun direct(
        id: Long,
        foodNameId: Long,
        foodName: String,
        weight: Double,
        completed: Boolean = false,
    ) =
        QuickCaptureLogEntry(
            id = id,
            foodNameId = foodNameId,
            foodName = foodName,
            weightMode = QuickCaptureWeightMode.Direct,
            directWeightInGrams = weight,
            beforeWeightInGrams = null,
            afterWeightInGrams = null,
            photoPath = null,
            createdAt = instant(id),
            completedAt = if (completed) instant(100) else null,
        )

    private fun beforeAfter(id: Long, foodNameId: Long, foodName: String, before: Double) =
        QuickCaptureLogEntry(
            id = id,
            foodNameId = foodNameId,
            foodName = foodName,
            weightMode = QuickCaptureWeightMode.BeforeAfter,
            directWeightInGrams = null,
            beforeWeightInGrams = before,
            afterWeightInGrams = null,
            photoPath = null,
            createdAt = instant(id),
            completedAt = null,
        )

    private fun pendingPhoto(
        id: Long,
        suggestedWeight: Double? = null,
        analysisStatus: String? = null,
    ) =
        QuickCaptureLogEntry(
            id = id,
            foodNameId = null,
            foodName = null,
            weightMode = QuickCaptureWeightMode.Direct,
            directWeightInGrams = null,
            beforeWeightInGrams = null,
            afterWeightInGrams = null,
            photoPath = "photo-$id.jpg",
            createdAt = instant(id),
            completedAt = null,
            suggestedWeightInGrams = suggestedWeight,
            aiAnalysisStatus = analysisStatus,
        )

    private fun instant(value: Long) = Instant.fromEpochSeconds(value)
}
