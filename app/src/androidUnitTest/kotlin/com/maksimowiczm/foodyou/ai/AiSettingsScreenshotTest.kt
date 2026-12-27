package com.maksimowiczm.foodyou.ai

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.*
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-rDE-w390dp-h844dp-mdpi", application = Application::class)
class AiSettingsScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var activity: ActivityController<ComponentActivity>
    @After fun tearDown() { if (::activity.isInitialized) activity.close() }

    @Test fun localDownload() = showSettings(AiSettings(), ModelDownloadState(bytes = 900_000_000, running = true), "local-download")
    @Test fun localReady() = showSettings(
        AiSettings(), ModelDownloadState(bytes = GemmaModel.E4B.size, ready = true), "local-ready",
    )
    @Test fun localReadyVisionOnCpu() = showSettings(
        AiSettings(visionOnCpu = true), ModelDownloadState(bytes = GemmaModel.E4B.size, ready = true), "local-ready-vision-cpu",
    )
    @Test fun localE2BReady() = showSettings(
        AiSettings(AiProvider.LocalE2B),
        ModelDownloadState(bytes = GemmaModel.E2B.size, total = GemmaModel.E2B.size, ready = true),
        "local-e2b-ready",
    )
    @Test fun geminiSettings() = showSettings(AiSettings(AiProvider.Gemini, hasApiKey = true), ModelDownloadState(), "gemini")

    @Test fun diagnosticReport() {
        val report = """
            FoodYou KI-Diagnose · 3.4.8
            100 pid=7 Durchlauf=42; Modellladen=4.200 s; Status=Completed
            110 pid=7 Durchlauf=42; Foto 1: Gesamt=20.000 s; Erste Antwort=14.500 s; Status=Completed
            120 pid=7 Durchlauf=42; Foto 2: Gesamt=2.400 s; Erste Antwort=1.800 s; Status=Error
            119 pid=7 phase=result_ResponseFormat availableMiB=3046 lowMemory=false
            Antwort (JSON-kodiert): "The weight is 269 g"
        """.trimIndent()
        show { AiDiagnosticDialog(report, {}, {}) }
        compose.onNodeWithText("Bericht kopieren").assertExists()
        compose.onNodeWithText("KI-Diagnose").assertExists()
        compose.onNodeWithText("1 von 2 Fotos fehlgeschlagen").assertExists()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.diagnostics.png")
        compose.onNodeWithText("Technische Details anzeigen").performClick()
        compose.onNodeWithText(report).assertExists()
    }

    @Test fun batchProgress() {
        val progress = AnalysisProgress(true, 7, 10, 6, elapsedMillis = 83_000)
        show {
            Column {
                AiAnalysisControls(AiProvider.Local, progress, true, PhotoAnalysisSummary(total = 10), {}, {})
                AiAnalysisActionButton(progress, true, true, {}, {})
            }
        }
        compose.onNodeWithText("01:23").assertIsDisplayed()
        compose.onNodeWithText("Analysiere 8 von 10").assertIsDisplayed()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.batch-progress.png")
    }

    @Test fun backgroundQueued() {
        var cancelled = false
        show {
            androidx.compose.material3.Scaffold(
                floatingActionButton = { AiAnalysisActionButton(AnalysisProgress(queued = true), true, true, {}, { cancelled = true }) },
            ) { padding ->
                Column(Modifier.padding(padding)) {
                    AiAnalysisControls(AiProvider.OpenAI, AnalysisProgress(queued = true),
                        true, PhotoAnalysisSummary(total = 2), {}, {})
                }
            }
        }
        compose.onNodeWithText("Erkennung eingeplant").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.background-queued.png")
        compose.onNodeWithText("Abbrechen", useUnmergedTree = true).assertExists()
        compose.onNode(hasClickAction() and hasAnyDescendant(hasText("Abbrechen")), useUnmergedTree = true)
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { action -> assertEquals(true, action()) }
        assertEquals(true, cancelled)
    }

    @Test fun batchCompleted() {
        show {
            AiAnalysisControls(AiProvider.Local,
                AnalysisProgress(completed = 10, total = 10, recognized = 9, elapsedMillis = 125_999),
                true, PhotoAnalysisSummary(total = 10, suggested = 9, withoutSuggestion = 1), {}, {})
        }
        compose.onNodeWithText("9 erkannt · 1 ohne Vorschlag").assertIsDisplayed()
        compose.onNodeWithText("02:05").assertDoesNotExist()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.batch-completed.png")
    }

    @Test fun singlePhotoWithoutSuggestion() {
        show {
            AiAnalysisControls(AiProvider.OpenAI,
                AnalysisProgress(completed = 1, total = 1, elapsedMillis = 2_400),
                true, PhotoAnalysisSummary(total = 1, withoutSuggestion = 1), {}, {})
        }
        compose.onNodeWithText("1 Foto ohne Vorschlag").assertIsDisplayed()
        compose.onNodeWithText("Fotos werden zur Analyse an OpenAI gesendet", substring = true).assertDoesNotExist()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.single-photo-without-suggestion.png")
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test fun providerSheet() {
        show {
            AiAnalysisControls(AiProvider.OpenAI,
                AnalysisProgress(completed = 1, total = 1, elapsedMillis = 2_400),
                true, PhotoAnalysisSummary(total = 1, withoutSuggestion = 1), {}, {},
                modelLabel = AiSettings(AiProvider.OpenAI).photoModelLabel(
                    mapOf(AiProvider.OpenAI to listOf(CloudModel("gpt-6-luna", "luna")))))
        }
        compose.onNodeWithText("OpenAI").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Fotos werden zur Analyse an OpenAI gesendet", substring = true).assertIsDisplayed()
        compose.onNodeWithText("gpt-6-luna · Reasoning low").assertIsDisplayed()
        compose.onNodeWithText("1 Foto · 2 s").assertIsDisplayed()
        captureScreenRoboImage("AiSettingsScreenshotTest.provider-sheet.png")
    }

    @Test fun batchPaused() {
        show {
            AiAnalysisControls(AiProvider.Local,
                AnalysisProgress(completed = 7, total = 10, recognized = 6, paused = true, elapsedMillis = 3_661_000),
                true, PhotoAnalysisSummary(total = 10, suggested = 6, withoutSuggestion = 1), {}, {})
        }
        compose.onNodeWithText("01:01:01").assertDoesNotExist()
        compose.onNodeWithText("Angehalten").assertIsDisplayed()
        compose.onNodeWithText("Fortsetzen").assertIsDisplayed()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.batch-paused.png")
    }

    @Test fun notConfigured() {
        show {
            AiAnalysisControls(AiProvider.OpenAI, AnalysisProgress(), false, PhotoAnalysisSummary(total = 2), {}, {})
        }
        compose.onNodeWithText("Nicht eingerichtet").assertIsDisplayed()
        compose.onNodeWithText("Einrichten").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h640dp-mdpi")
    fun batchNarrowLargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        show {
            AiAnalysisControls(AiProvider.Gemini,
                AnalysisProgress(true, 77, 100, 66, elapsedMillis = 3_661_000),
                true, PhotoAnalysisSummary(total = 100), {}, {})
        }
        compose.onNodeWithText("01:01:01").assertIsDisplayed()
        compose.onNodeWithText("Analysiere 78 von 100").assertIsDisplayed()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.batch-narrow-large-font.png")
    }

    @Test fun openAiSettings() = showSettings(
        AiSettings(AiProvider.OpenAI, openAi = OpenAiSettings(hasApiKey = true)), ModelDownloadState(), "openai",
    )

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h640dp-mdpi")
    fun openAiNarrowLargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        show { AiSettingsContent(AiSettings(AiProvider.OpenAI), emptyMap(), false) }
        compose.onNodeWithText("Gleichzeitige Fotoanalysen").performScrollTo().assertIsDisplayed()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.openai-narrow.png")
    }

    @Test fun claudeSettings() = showSettings(
        AiSettings(AiProvider.Claude, claude = ClaudeSettings(hasApiKey = true), nutritionProvider = NutritionProvider.Claude),
        ModelDownloadState(), "claude",
    )

    /** Whole page in one image, so the section layout can be reviewed at a glance. */
    @Test
    @Config(qualifiers = "de-rDE-w390dp-h1900dp-mdpi")
    fun claudeFullPage() = showSettings(
        AiSettings(AiProvider.Claude, claude = ClaudeSettings(hasApiKey = true), openAi = OpenAiSettings(hasApiKey = true),
            nutritionProvider = NutritionProvider.Claude),
        ModelDownloadState(), "claude-full-page",
    )

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h640dp-mdpi")
    fun claudeNarrowLargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        show { AiSettingsContent(AiSettings(AiProvider.Claude, nutritionProvider = NutritionProvider.Claude), emptyMap(), false) }
        compose.onNodeWithText("Gleichzeitige Fotoanalysen").performScrollTo().assertIsDisplayed()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.claude-narrow.png")
    }

    /** An automatic choice names the model it stands for once the provider's list is loaded. */
    @Test
    @Config(qualifiers = "de-rDE-w390dp-h1900dp-mdpi")
    fun geminiNutritionWithLoadedModels() {
        show {
            AiSettingsContent(
                AiSettings(AiProvider.Claude, hasApiKey = true, claude = ClaudeSettings(ClaudeTask("auto:opus", "low"), hasApiKey = true),
                    nutritionProvider = NutritionProvider.Gemini), emptyMap(), false,
                cloudModels = mapOf(
                    AiProvider.Claude to listOf(CloudModel("claude-opus-5-6", "opus"), CloudModel("claude-opus-5-5", "opus")),
                    AiProvider.Gemini to listOf(CloudModel("gemini-flash-latest", "flash")),
                ),
            )
        }
        compose.onNodeWithText("Für anspruchsvolle Aufgaben · aktuell claude-opus-5-6").assertExists()
        compose.onNodeWithText("Schnell und günstig · aktuell gemini-flash-latest").assertExists()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.gemini-nutrition.png")
        compose.onNodeWithText("Opus (neuestes)", useUnmergedTree = true).performClick()
        compose.onNodeWithText("claude-opus-5-5").assertExists()
    }

    @Test fun openAiParallelProgress() {
        show { AiAnalysisControls(AiProvider.OpenAI,
            AnalysisProgress(running = true, completed = 3, total = 10), true,
            PhotoAnalysisSummary(total = 10), {}, {}) }
        compose.onNodeWithText("3 von 10 Fotos verarbeitet").assertIsDisplayed()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.openai-parallel-progress.png")
    }

    @Test fun onlySelectedPhotoProviderShowsItsOptions() {
        show { AiSettingsContent(AiSettings(AiProvider.Local), emptyMap(), false) }
        compose.onNodeWithText("Fotos automatisch im Hintergrund erkennen").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Bildanalyse auf der CPU").assertExists()
        compose.onNodeWithText("Gleichzeitige Fotoanalysen").assertDoesNotExist()
        compose.onNodeWithText("Fotoerkennung testen").assertDoesNotExist()
        compose.onNodeWithText("Speichern").assertDoesNotExist()
    }

    @Test fun oneSaveStoresAllEditsAndDisablesTestsUntilSaved() {
        var saved: AiSettingsDraft? = null
        show {
            AiSettingsContent(
                AiSettings(AiProvider.OpenAI, openAi = OpenAiSettings(hasApiKey = true)), emptyMap(), false,
                onSave = { saved = it },
            )
        }
        compose.onNodeWithText("Fotos automatisch im Hintergrund erkennen").performScrollTo().performClick()
        compose.onNodeWithText("Gleichzeitige Fotoanalysen").performScrollTo().performClick()
        compose.onNodeWithText("5", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Claude").performScrollTo().performClick()
        compose.onNodeWithText("Fotoerkennung testen").performScrollTo().assertIsNotEnabled()
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.unsaved-changes.png")
        compose.onNodeWithText("Speichern").performClick()
        assertEquals(true, saved?.backgroundPhotoAnalysisEnabled)
        assertEquals(5, saved?.openAi?.photoParallelism)
        assertEquals(NutritionProvider.Claude, saved?.nutritionProvider)
        assertEquals(AiProvider.OpenAI, saved?.provider)
    }

    @Test fun photoOptionsAreDisabledWhileBusy() {
        show { AiSettingsContent(AiSettings(AiProvider.OpenAI), emptyMap(), true) }
        compose.onNodeWithText("Gleichzeitige Fotoanalysen").assertIsNotEnabled()
    }

    private fun showSettings(settings: AiSettings, download: ModelDownloadState, name: String) {
        val downloads = settings.provider.localModel?.let { mapOf(settings.provider to download) }.orEmpty()
        show { AiSettingsContent(settings, downloads, false) }
        compose.onRoot().captureRoboImage("AiSettingsScreenshotTest.$name.png")
    }
    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity.get().setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { content() } } }
        compose.waitForIdle()
    }
}
