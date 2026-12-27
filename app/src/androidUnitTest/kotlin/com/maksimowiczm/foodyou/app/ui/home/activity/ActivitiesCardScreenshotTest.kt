package com.maksimowiczm.foodyou.app.ui.home.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.locale
import com.github.takahirom.roborazzi.size
import com.maksimowiczm.foodyou.activity.domain.usecase.stepGoalProgress
import com.maksimowiczm.foodyou.app.ui.common.utility.EnergyFormatter
import com.maksimowiczm.foodyou.app.ui.common.utility.EnergyFormatterProvider
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-rDE-w390dp-h420dp-mdpi")
@OptIn(ExperimentalRoborazziApi::class)
class ActivitiesCardScreenshotTest {
    @After fun tearDown() = stopKoin()

    @Test
    fun countedAndExcludedSteps() {
        captureRoboImage(
            filePath = "ActivitiesCardScreenshotTest.step-exclusions.png",
            roborazziComposeOptions =
                RoborazziComposeOptions.Builder().size(390, 420).locale("de-rDE").build(),
        ) {
            ActivitiesCardGolden()
        }
    }

    @Test
    fun importedTraining() {
        captureRoboImage(
            filePath = "ActivitiesCardScreenshotTest.training-import.png",
            roborazziComposeOptions = RoborazziComposeOptions.Builder().size(390, 420).locale("de-rDE").build(),
        ) { ActivitiesCardGolden(imported = true) }
    }

    @Test
    fun stepGoal() {
        captureRoboImage(
            filePath = "ActivitiesCardScreenshotTest.step-goal.png",
            roborazziComposeOptions = RoborazziComposeOptions.Builder().size(390, 420).locale("de-rDE").build(),
        ) { ActivitiesCardGolden(stepGoal = true) }
    }

    @Composable
    private fun ActivitiesCardGolden(imported: Boolean = false, stepGoal: Boolean = false) {
        MaterialTheme {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                Box(
                    Modifier.requiredSize(390.dp, 420.dp)
                        .background(Color(0xFFEEF5FA))
                        .padding(horizontal = 8.dp, vertical = 24.dp)
                ) {
                    ActivitiesCardContent(
                        model =
                            ActivitiesCardModel(
                                countedSteps = if (stepGoal) 1_528 else 8_436,
                                excludedSteps = if (stepGoal) 0 else 1_284,
                                healthConnectStepsEnabled = true,
                                stepEnergyKcal = if (stepGoal) 61 else 34,
                                manualEnergyKcal = 0,
                                totalEnergyKcal = if (imported) 364 else if (stepGoal) 61 else 34,
                                importedEntries = if (imported) listOf(
                                    com.maksimowiczm.foodyou.training.ImportedActivity(
                                        com.maksimowiczm.foodyou.training.ImportedActivityId(1),
                                        "strength", kotlinx.datetime.LocalDate(2026, 9, 27), "Krafttraining", 210),
                                    com.maksimowiczm.foodyou.training.ImportedActivity(
                                        com.maksimowiczm.foodyou.training.ImportedActivityId(2),
                                        "cardio", kotlinx.datetime.LocalDate(2026, 9, 27), "Cardio", 120),
                                ) else emptyList(),
                                manualEntries = emptyList(),
                                stepGoal =
                                    if (stepGoal) {
                                        stepGoalProgress(
                                            countedSteps = 1_528,
                                            dailyStepGoal = 8_000,
                                            kcalPerStep = 0.04,
                                        )
                                    } else {
                                        null
                                    },
                            ),
                        onAdd = {},
                        onEdit = {},
                        onEditImported = {},
                        onStepExclusions = {},
                        onTraining = {},
                        onLongClick = {},
                    )
                }
            }
        }
    }
}
