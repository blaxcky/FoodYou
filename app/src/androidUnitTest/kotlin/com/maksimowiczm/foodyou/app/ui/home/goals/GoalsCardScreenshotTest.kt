package com.maksimowiczm.foodyou.app.ui.home.goals

import com.maksimowiczm.foodyou.app.widget.CalorieWidgetModel
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.locale
import com.github.takahirom.roborazzi.size
import com.maksimowiczm.foodyou.app.ui.common.utility.EnergyFormatter
import com.maksimowiczm.foodyou.app.ui.common.utility.EnergyFormatterProvider
import com.maksimowiczm.foodyou.common.compose.utility.AndroidDateFormatter
import com.maksimowiczm.foodyou.common.compose.utility.DateFormatterProvider
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyDetailsStyle
import java.util.Locale
import kotlin.test.assertNotNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-rDE-w620dp-h388dp-mdpi")
@OptIn(ExperimentalRoborazziApi::class)
class GoalsCardScreenshotTest {

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun visibilityCombinations() {
        for (modeSwitching in listOf(true, false)) {
            for (supplemental in listOf(true, false)) {
                captureGoalsCard(
                    filePath = "GoalsCardScreenshotTest.visibility-$modeSwitching-$supplemental.png",
                    height = 500,
                    fixture = SupplementalFixture.copy(
                        goalDisplayMode = GoalDisplayMode.Diet,
                        goalCardModeSwitchingEnabled = modeSwitching,
                        supplementalGoalsEnabled = supplemental,
                    ),
                )
            }
        }
    }

    @Test
    fun settingsVisibilityCombinations() {
        for (modeSwitching in listOf(true, false)) {
            for (supplemental in listOf(true, false)) {
                captureRoboImage(
                    filePath = "GoalsCardScreenshotTest.settings-$modeSwitching-$supplemental.png",
                    roborazziComposeOptions = goalsCardOptions(width = 414, height = 915),
                ) {
                    GermanFormatters {
                        MaterialTheme {
                            GoalsCardSettingsContent(
                                onBack = {},
                                preview = SettingsPreviewDay,
                                goalCardModeSwitchingEnabled = modeSwitching,
                                supplementalGoalsEnabled = supplemental,
                                weeklyDetailsStyle = WeeklyDetailsStyle.DifferenceBars,
                                weeklyChartEnabled = true,
                                gaugeSizePercent = 100,
                                onModeSwitchingChange = {},
                                onSupplementalGoalsChange = {},
                                onWeeklyDetailsStyleChange = {},
                                onWeeklyChartChange = {},
                                onGaugeSizeChange = {},
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun optimizedGoalTurnedOff() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.optimized-off.png",
            height = 500,
            fixture =
                SupplementalFixture.copy(
                    goalDisplayMode = GoalDisplayMode.Diet,
                    goalDisplaySummaries =
                        SupplementalFixture.goalDisplaySummaries.filter {
                            it.mode != GoalDisplayMode.Optimized
                        },
                    optimizedGoalEnabled = false,
                ),
        )
    }

    @Test
    fun settingsOptimizedGoalTurnedOff() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.settings-optimized-off.png",
            roborazziComposeOptions = goalsCardOptions(width = 414, height = 915),
        ) {
            GermanFormatters {
                MaterialTheme {
                    GoalsCardSettingsContent(
                        onBack = {},
                        preview =
                            SettingsPreviewDay.copy(
                                goalDisplaySummaries =
                                    SettingsPreviewDay.goalDisplaySummaries.filter {
                                        it.mode != GoalDisplayMode.Optimized
                                    },
                                optimizedGoalEnabled = false,
                            ),
                        goalCardModeSwitchingEnabled = true,
                        supplementalGoalsEnabled = true,
                        optimizedGoalEnabled = false,
                        weeklyDetailsStyle = WeeklyDetailsStyle.DifferenceBars,
                        weeklyChartEnabled = true,
                        gaugeSizePercent = 100,
                        onModeSwitchingChange = {},
                        onSupplementalGoalsChange = {},
                        onWeeklyDetailsStyleChange = {},
                        onWeeklyChartChange = {},
                        onGaugeSizeChange = {},
                    )
                }
            }
        }
    }

    /** The widget's side of the page, with its values in the ring's opening or in a row below. */
    @Test
    fun settingsWidget() {
        captureWidgetSettings("settings-widget", SettingsPreviewWidget, height = 915)
        captureWidgetSettings(
            "settings-widget-optimized",
            SettingsPreviewWidget.copy(
                optimizedGoalKcal = 1700,
                optimizedLeftKcal = 580,
                optimizedGoalEnabled = true,
            ),
            height = 915,
        )
        // Too low to pin the preview above the settings.
        captureWidgetSettings("settings-widget-low", SettingsPreviewWidget, height = 480)
    }

    private fun captureWidgetSettings(name: String, model: CalorieWidgetModel, height: Int) {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.$name.png",
            roborazziComposeOptions = goalsCardOptions(width = 414, height = height),
        ) {
            MaterialTheme {
                GoalsCardSettingsContent(
                    onBack = {},
                    preview = SettingsPreviewDay,
                    widgetPreview = model,
                    initialSurface = CalorieRingSurface.Widget,
                    goalCardModeSwitchingEnabled = true,
                    supplementalGoalsEnabled = true,
                    optimizedGoalEnabled = model.optimizedGoalEnabled,
                    weeklyDetailsStyle = WeeklyDetailsStyle.DifferenceBars,
                    weeklyChartEnabled = true,
                    gaugeSizePercent = 100,
                    widgetDietLabelSizePercent = 120,
                    onModeSwitchingChange = {},
                    onSupplementalGoalsChange = {},
                    onWeeklyDetailsStyleChange = {},
                    onWeeklyChartChange = {},
                    onGaugeSizeChange = {},
                )
            }
        }
    }

    @Test
    fun reference() {
        captureGoalsCard("GoalsCardScreenshotTest.reference.png", ReferenceFixture)
    }

    @Test
    fun activeDay() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.active-day.png",
            fixture =
                GoalsCardFixture(
                    energy = 1280,
                    burnedEnergy = 140,
                    netEnergy = 1140,
                    energyGoal = 2100,
                    proteins = 82,
                    proteinsGoal = 130,
                    carbohydrates = 146,
                    carbohydratesGoal = 230,
                    fats = 48,
                    fatsGoal = 70,
                ),
        )
    }

    @Test
    fun todayGoalAdjustment() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.today-goal-adjustment.png",
            fixture =
                ReferenceFixture.copy(
                    energy = 1200,
                    burnedEnergy = 0,
                    netEnergy = 1200,
                    todayRemainingEnergy = 400,
                ),
        )
    }

    @Test
    fun todayGoalAdjustmentCompact() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.today-goal-adjustment-compact.png",
            fixture =
                ReferenceFixture.copy(
                    energy = 1700,
                    burnedEnergy = 0,
                    netEnergy = 1700,
                    todayRemainingEnergy = -100,
                ),
            width = 320,
            height = 480,
        )
    }

    @Test
    fun almostDone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.almost-done.png",
            fixture =
                GoalsCardFixture(
                    energy = 1960,
                    burnedEnergy = 320,
                    netEnergy = 1640,
                    energyGoal = 1800,
                    proteins = 118,
                    proteinsGoal = 125,
                    carbohydrates = 205,
                    carbohydratesGoal = 220,
                    fats = 61,
                    fatsGoal = 65,
                ),
        )
    }

    @Test
    fun overGoal() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.over-goal.png",
            fixture =
                GoalsCardFixture(
                    energy = 2380,
                    burnedEnergy = 160,
                    netEnergy = 2220,
                    energyGoal = 2100,
                    proteins = 152,
                    proteinsGoal = 130,
                    carbohydrates = 282,
                    carbohydratesGoal = 230,
                    fats = 89,
                    fatsGoal = 70,
                ),
        )
    }

    @Test
    fun phoneOverGoal() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.phone-over-goal.png",
            fixture =
                GoalsCardFixture(
                    energy = 2380,
                    burnedEnergy = 160,
                    netEnergy = 2220,
                    energyGoal = 2100,
                    proteins = 152,
                    proteinsGoal = 130,
                    carbohydrates = 282,
                    carbohydratesGoal = 230,
                    fats = 89,
                    fatsGoal = 70,
                ),
            width = 414,
            height = 322,
        )
    }

    @Test
    fun weeklyChartLargeValueNarrowPhone() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-chart-large-value-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 220),
        ) {
            WeeklyGoalsChartGolden()
        }
    }

    @Test
    fun weeklyLoading() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-loading.png",
            roborazziComposeOptions = goalsCardOptions(width = 414, height = 430),
        ) {
            WeeklyGoalsLoadingGolden()
        }
    }

    @Test
    fun weeklyLockedDay() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-locked-day.png",
            roborazziComposeOptions = goalsCardOptions(width = 414, height = 220),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    Box(Modifier.requiredSize(414.dp, 220.dp).background(Color.White).padding(16.dp)) {
                        WeeklyGoalsChart(
                            days =
                                listOf(
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 7, 27),
                                        energy = 2_500,
                                        goal = 2_000,
                                        locked = true,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 7, 28),
                                        energy = 1_750,
                                        goal = 2_000,
                                    ),
                                ),
                            today = LocalDate(2026, 7, 28),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun weeklyDetailsDietGoalReachedNarrowPhone() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-details-diet-goal-reached-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 200),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    Box(Modifier.requiredSize(320.dp, 200.dp).background(Color.White).padding(24.dp)) {
                        WeeklyDetailsTable(
                            days =
                                listOf(
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 7, 27),
                                        energy = 1_050,
                                        goal = 2_600,
                                        dietGoalReached = true,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 7, 28),
                                        energy = 1_700,
                                        goal = 2_100,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 7, 29),
                                        energy = 1_400,
                                        goal = 2_000,
                                        dietGoalReached = true,
                                    ),
                                ),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun weeklyDifferenceBarsNarrowPhone() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-difference-bars-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 250),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    Box(Modifier.requiredSize(320.dp, 250.dp).background(Color.White).padding(24.dp)) {
                        WeeklyDifferenceBars(
                            days =
                                listOf(
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 9, 28),
                                        energy = 2_145,
                                        goal = 2_733,
                                        dietGoalReached = true,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 9, 29),
                                        energy = 3_374,
                                        goal = 2_863,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 9, 30),
                                        energy = 1_676,
                                        goal = 2_763,
                                        dietGoalReached = true,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 10, 1),
                                        energy = 4_952,
                                        goal = 2_739,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 10, 2),
                                        energy = 6_028,
                                        goal = 2_325,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 10, 3),
                                        energy = 3_784,
                                        goal = 2_784,
                                        locked = true,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 10, 4),
                                        energy = 0,
                                        goal = 2_151,
                                    ),
                                ),
                        )
                    }
                }
            }
        }
    }

    /** Up to today, Thursday, with the rest of the week still ahead. */
    @Test
    fun weeklyDifferenceBarsPartialWeekNarrowPhone() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-difference-bars-partial-week-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 250),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    Box(Modifier.requiredSize(320.dp, 250.dp).background(Color.White).padding(24.dp)) {
                        WeeklyDifferenceBars(
                            days =
                                listOf(
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 11, 2),
                                        energy = 3_600,
                                        goal = 2_600,
                                        locked = true,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 11, 3),
                                        energy = 2_423,
                                        goal = 2_600,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 11, 4),
                                        energy = 3_443,
                                        goal = 2_600,
                                    ),
                                    WeekDaySummaryModel(
                                        date = LocalDate(2026, 11, 5),
                                        energy = 1_589,
                                        goal = 2_600,
                                        dietGoalReached = true,
                                    ),
                                ),
                            today = LocalDate(2026, 11, 5),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun weeklyHeaderNarrowPhone() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-header-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 90),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    WeeklyGoalsHeader(
                        model =
                            WeekSummaryModel(
                                days =
                                    listOf(
                                        WeekDaySummaryModel(
                                            date = LocalDate(2026, 10, 5),
                                            energy = 13_944,
                                            goal = 12_882,
                                        )
                                    ),
                                totalEnergy = 13_944,
                                totalGoal = 12_882,
                                today = LocalDate(2026, 10, 5),
                            ),
                        modifier = Modifier.requiredSize(320.dp, 90.dp),
                    )
                }
            }
        }
    }

    @Test
    fun weeklyCarryOverNarrowPhone() {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-carry-over-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 180),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    Column(
                        modifier = Modifier.requiredSize(320.dp, 180.dp).background(Color.White)
                    ) {
                        val carryOver = CarryOverFixture
                        val progress = assertNotNull(carryOver.progress)
                        WeeklyCarryOverRow(carryOver, onClick = {}, onRestore = {})
                        WeeklyCarryOverRow(
                            carryOver.copy(progress = progress.copy(openKcal = 0)),
                            onClick = {},
                            onRestore = {},
                        )
                        WeeklyCarryOverRow(
                            carryOver.copy(dropped = true, progress = null),
                            onClick = {},
                            onRestore = {},
                        )
                    }
                }
            }
        }
    }

    @Test
    fun carryOverDetails() {
        captureCarryOverDetails("carry-over-details", carryOverProgress(-370.0, -410.0, 740.0, -350.0))
    }

    @Test
    fun carryOverDetailsLimitedByTheMaximumDeficit() {
        captureCarryOverDetails(
            "carry-over-details-limited",
            carryOverProgress(-100.0, 600.0, 0.0, -200.0, 100.0),
        )
    }

    @Test
    fun carryOverDetailsPaidOff() {
        captureCarryOverDetails(
            "carry-over-details-paid-off",
            carryOverProgress(-370.0, -410.0, -420.0, -450.0),
        )
    }

    @Test
    fun carryOverDetailsNarrowPhoneLargeFont() {
        captureCarryOverDetails(
            "carry-over-details-narrow-phone-large-font",
            carryOverProgress(-370.0, -410.0, 740.0, -350.0),
            width = 320,
            height = 900,
            fontScale = 1.3f,
        )
    }

    private fun captureCarryOverDetails(
        name: String,
        progress: DietCarryOverProgress,
        width: Int = 390,
        height: Int = 720,
        fontScale: Float = 1f,
    ) {
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.$name.png",
            roborazziComposeOptions = goalsCardOptions(width = width, height = height),
        ) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                GermanFormatters {
                    MaterialTheme {
                        Box(Modifier.requiredSize(width.dp, height.dp).background(Color.White)) {
                            CarryOverDetails(
                                carryOverKcal = 1_500,
                                progress = progress,
                                today = progress.days.first { it.planned }.date,
                                onDrop = {},
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun weeklyDietOutlookNarrowPhone() {
        val model =
            WeekSummaryModel(
                days =
                    listOf(
                        WeekDaySummaryModel(date = LocalDate(2026, 11, 16), energy = 3_200, goal = 2_300),
                        WeekDaySummaryModel(date = LocalDate(2026, 11, 17), energy = 1_900, goal = 2_300),
                        WeekDaySummaryModel(date = LocalDate(2026, 11, 18), energy = 3_300, goal = 2_300),
                        WeekDaySummaryModel(date = LocalDate(2026, 11, 19), energy = 1_500, goal = 2_300),
                    ),
                totalEnergy = 9_900,
                totalGoal = 9_200,
                today = LocalDate(2026, 11, 19),
                dietOutlook = WeekDietOutlook(bestCaseKcal = -1_700, overDietGoalKcal = 2_150),
            )
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-diet-outlook-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 150),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    Column(
                        modifier =
                            Modifier.requiredSize(320.dp, 150.dp).background(Color.White).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WeeklySummaryFooter(
                            model = model,
                            weightStatus = WeeklyWeightStatus.Recent(weightKg = 84.6, daysAgo = 2),
                            onWeightClick = {},
                            onWeightEntryClick = {},
                        )
                        androidx.compose.material3.HorizontalDivider(color = Color(0xFFEDF1F4))
                        WeeklyDietOutlook(requireNotNull(model.dietOutlook))
                    }
                }
            }
        }
    }

    @Test
    fun weeklySummaryFooterWeightNarrowPhone() {
        val model =
            WeekSummaryModel(
                days =
                    listOf(
                        WeekDaySummaryModel(date = LocalDate(2026, 9, 28), energy = 3_374, goal = 2_863),
                        WeekDaySummaryModel(date = LocalDate(2026, 9, 29), energy = 4_952, goal = 2_739),
                    ),
                totalEnergy = 8_326,
                totalGoal = 5_602,
                today = LocalDate(2026, 9, 29),
            )
        captureRoboImage(
            filePath = "GoalsCardScreenshotTest.weekly-summary-footer-weight-narrow-phone.png",
            roborazziComposeOptions = goalsCardOptions(width = 320, height = 280),
        ) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories) {
                MaterialTheme {
                    Column(
                        modifier =
                            Modifier.requiredSize(320.dp, 280.dp).background(Color.White).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(28.dp),
                    ) {
                        for (status in
                            listOf(
                                WeeklyWeightStatus.Recent(weightKg = 78.43, daysAgo = 2),
                                WeeklyWeightStatus.Stale(daysAgo = 9),
                                WeeklyWeightStatus.Stale(daysAgo = null),
                            )) {
                            WeeklySummaryFooter(
                                model = model,
                                weightStatus = status,
                                onWeightClick = {},
                                onWeightEntryClick = {},
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun burnedEnergyDelta() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.burned-energy-delta.png",
            fixture =
                GoalsCardFixture(
                    energy = 1280,
                    burnedEnergy = 145,
                    burnedEnergyDelta = 5,
                    netEnergy = 1135,
                    energyGoal = 2100,
                    proteins = 82,
                    proteinsGoal = 130,
                    carbohydrates = 146,
                    carbohydratesGoal = 230,
                    fats = 48,
                    fatsGoal = 70,
                ),
        )
    }

    @Test
    fun normalModeActive() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.mode-normal.png",
            fixture = SupplementalFixture.copy(goalDisplayMode = GoalDisplayMode.Normal),
            width = 414,
            height = 500,
        )
    }

    @Test
    fun optimizedModeActive() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.mode-optimized.png",
            fixture = SupplementalFixture.copy(goalDisplayMode = GoalDisplayMode.Optimized),
            width = 414,
            height = 500,
        )
    }

    @Test
    fun dietModeActive() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.mode-diet.png",
            fixture = SupplementalFixture.copy(goalDisplayMode = GoalDisplayMode.Diet),
            width = 414,
            height = 500,
        )
    }

    @Test
    fun dietModeCappedCatchUp() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.mode-diet-capped.png",
            fixture =
                SupplementalFixture.copy(
                    goalDisplayMode = GoalDisplayMode.Diet,
                    goalDisplaySummaries =
                        SupplementalFixture.goalDisplaySummaries.map {
                            if (it.mode == GoalDisplayMode.Diet) {
                                it.copy(
                                    energyGoal = 1300,
                                    uncaughtBalanceKcal = 700,
                                    expiringCarryOverKcal = 250,
                                )
                            } else {
                                it
                            }
                        },
                ),
            width = 414,
            height = 500,
        )
    }

    @Test
    fun dietModeDisabled() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.mode-diet-disabled.png",
            fixture = ReferenceFixture.copy(dietGoalDisplayModeEnabled = false),
            width = 414,
            height = 322,
        )
    }

    @Test
    fun supplementalOneRow() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.supplemental-one-row.png",
            fixture = SupplementalFixture.copy(dietGoalDisplayModeEnabled = false),
            width = 414,
            height = 430,
        )
    }

    @Test
    fun supplementalOverflow() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.supplemental-overflow.png",
            fixture =
                SupplementalFixture.copy(
                    energy = 2450,
                    burnedEnergy = 150,
                    netEnergy = 2300,
                ),
            width = 414,
            height = 500,
        )
    }

    @Test
    fun ringGoalZonesPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-phone.png",
            fixture = RingZonesFixture,
            width = 414,
            height = 360,
        )
    }

    /** With the Optimized goal turned off, the Diet goal's value sits in the ring's opening. */
    @Test
    fun dietGoalInRingOpeningPhone() {
        val states =
            mapOf(
                "day-start" to DietOnlyFixture.copy(energy = 0, burnedEnergy = 0, netEnergy = 0),
                "midday" to DietOnlyFixture,
                "exceeded" to DietOnlyFixture.copy(energy = 2184, netEnergy = 1850),
                "budget-used-up" to
                    DietOnlyFixture.copy(
                        goalDisplaySummaries =
                            DietOnlyFixture.goalDisplaySummaries.map {
                                if (it.mode == GoalDisplayMode.Diet) it.copy(energyGoal = -240)
                                else it
                            }
                    ),
                "small-thick-ring" to
                    DietOnlyFixture.copy(gaugeSizePercent = 80, gaugeStrokeWidthPercent = 200),
                "label-70" to DietOnlyFixture.copy(dietLabelSizePercent = 70),
                "label-150" to DietOnlyFixture.copy(dietLabelSizePercent = 150),
            )
        states.forEach { (name, fixture) ->
            captureGoalsCard(
                filePath = "GoalsCardScreenshotTest.diet-in-ring-$name-phone.png",
                fixture = fixture,
                width = 414,
                height = 320,
            )
        }
    }

    @Test
    fun dietGoalInRingOpeningLargeFont() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.diet-in-ring-large-font.png",
            fixture = DietOnlyFixture,
            width = 414,
            height = 360,
            fontScale = 1.25f,
        )
    }

    /** Today's target takes the room in the ring, so the Diet goal's value moves below it. */
    @Test
    fun dietGoalBelowRingWithTodayTarget() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.diet-below-ring-today-target.png",
            fixture = DietOnlyFixture.copy(todayRemainingEnergy = 720),
            width = 414,
            height = 360,
        )
    }

    @Test
    fun ringGoalZonesAllExceededPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-exceeded-phone.png",
            fixture = RingZonesFixture.copy(energy = 2340, netEnergy = 2006),
            width = 414,
            height = 360,
        )
    }

    @Test
    fun ringGoalZonesOverGoalPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-over-goal-phone.png",
            fixture = RingZonesFixture.copy(energy = 2650, netEnergy = 2316),
            width = 414,
            height = 360,
        )
    }

    @Test
    fun ringGoalZonesFarOverGoalPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-far-over-goal-phone.png",
            fixture = RingZonesFixture.copy(energy = 3502, burnedEnergy = 537, netEnergy = 2965),
            width = 414,
            height = 360,
        )
    }

    @Test
    fun ringGoalZonesJustOverGoalPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-just-over-goal-phone.png",
            fixture = RingZonesFixture.copy(energy = 2483, netEnergy = 2149),
            width = 414,
            height = 360,
        )
    }

    @Test
    fun ringGoalZoneNearTheEndPhone() {
        // Optimized 10 kcal below the ring's goal keeps its distance from the end marker, and
        // 2000 kcal stay short of it.
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zone-near-end-phone.png",
            fixture =
                RingZonesFixture.copy(
                    energy = 2334,
                    netEnergy = 2000,
                    goalDisplaySummaries =
                        RingZonesFixture.goalDisplaySummaries.map {
                            if (it.mode == GoalDisplayMode.Optimized) it.copy(energyGoal = 2090)
                            else it
                        },
                ),
            width = 414,
            height = 340,
        )
    }

    @Test
    fun gaugeSizesPhone() {
        for (percent in listOf(80, 120)) {
            captureGoalsCard(
                filePath = "GoalsCardScreenshotTest.gauge-size-$percent-phone.png",
                fixture = RingZonesFixture.copy(gaugeSizePercent = percent),
                width = 414,
                height = 400,
            )
        }
    }

    @Test
    fun gaugeStrokeWidthsPhone() {
        for (percent in listOf(50, 200)) {
            captureGoalsCard(
                filePath = "GoalsCardScreenshotTest.gauge-stroke-width-$percent-phone.png",
                fixture = RingZonesFixture.copy(gaugeStrokeWidthPercent = percent),
                width = 414,
                height = 340,
            )
        }
    }

    @Test
    fun ringGoalZonesDayStartPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-day-start-phone.png",
            fixture = RingZonesFixture.copy(energy = 0, burnedEnergy = 0, netEnergy = 0),
            width = 414,
            height = 360,
        )
    }

    @Test
    fun ringGoalZonesBudgetUsedUpPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-budget-used-up-phone.png",
            fixture =
                RingZonesFixture.copy(
                    goalDisplaySummaries =
                        RingZonesFixture.goalDisplaySummaries.map {
                            if (it.mode == GoalDisplayMode.Diet) it.copy(energyGoal = -240) else it
                        }
                ),
            width = 414,
            height = 360,
        )
    }

    /** Both goals used up share the start cap's marker, which keeps the end marker's size. */
    @Test
    fun ringGoalZonesBothUsedUpPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-both-used-up-phone.png",
            fixture =
                RingZonesFixture.copy(
                    goalDisplaySummaries =
                        RingZonesFixture.goalDisplaySummaries.map {
                            when (it.mode) {
                                GoalDisplayMode.Optimized -> it.copy(energyGoal = -40)
                                GoalDisplayMode.Diet -> it.copy(energyGoal = -240)
                                else -> it
                            }
                        }
                ),
            width = 414,
            height = 360,
        )
    }

    /**
     * Each cap marker style with one goal off each end: the Diet goal used up before the start and
     * the Optimized goal saved ahead past the end, where it shares the ring's own marker.
     */
    @Test
    fun ringGoalZonesCapMarkerStylesPhone() {
        for (style in GoalGaugeCapMarkerStyle.entries) {
            captureGoalsCard(
                filePath =
                    "GoalsCardScreenshotTest.ring-goal-zones-cap-${style.name.lowercase()}-phone.png",
                fixture =
                    RingZonesFixture.copy(
                        goalDisplaySummaries =
                            RingZonesFixture.goalDisplaySummaries.map {
                                when (it.mode) {
                                    GoalDisplayMode.Optimized -> it.copy(energyGoal = 2760)
                                    GoalDisplayMode.Diet -> it.copy(energyGoal = -240)
                                    else -> it
                                }
                            }
                    ),
                width = 414,
                height = 360,
                capMarkerStyle = style,
            )
        }
    }

    @Test
    fun ringGoalZonesSavedAheadPhone() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.ring-goal-zones-saved-ahead-phone.png",
            fixture =
                RingZonesFixture.copy(
                    goalDisplaySummaries =
                        RingZonesFixture.goalDisplaySummaries.map {
                            when (it.mode) {
                                GoalDisplayMode.Optimized -> it.copy(energyGoal = 2760)
                                GoalDisplayMode.Diet -> it.copy(energyGoal = 2260)
                                else -> it
                            }
                        }
                ),
            width = 414,
            height = 360,
        )
    }

    @Test
    fun supplementalLargeFont() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.supplemental-large-font.png",
            fixture = SupplementalFixture,
            width = 414,
            height = 520,
            fontScale = 1.25f,
        )
    }

    @Test
    fun phoneBurnedEnergyDelta() {
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.phone-burned-energy-delta.png",
            fixture =
                GoalsCardFixture(
                    energy = 1280,
                    burnedEnergy = 333,
                    burnedEnergyDelta = 333,
                    netEnergy = 947,
                    energyGoal = 2100,
                    proteins = 82,
                    proteinsGoal = 130,
                    carbohydrates = 146,
                    carbohydratesGoal = 230,
                    fats = 48,
                    fatsGoal = 70,
                ),
            width = 414,
            height = 322,
        )
    }

    @Test
    fun stepsInHeader() {
        val today = GoalsCardHeaderModel(LocalDate(2027, 1, 1), isToday = true, 8_432)
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.header-steps-today-phone.png",
            fixture = DietOnlyFixture.copy(header = today),
            width = 414,
            height = 349,
        )
        captureGoalsCard(
            filePath = "GoalsCardScreenshotTest.header-steps-past-day-large-font.png",
            fixture =
                DietOnlyFixture.copy(
                    header =
                        GoalsCardHeaderModel(LocalDate(2026, 12, 31), isToday = false, 12_345)
                ),
            width = 414,
            height = 460,
            fontScale = 1.5f,
        )
    }

    private fun captureGoalsCard(
        filePath: String,
        fixture: GoalsCardFixture,
        width: Int = 620,
        height: Int = 430,
        fontScale: Float = 1f,
        capMarkerStyle: GoalGaugeCapMarkerStyle = GoalGaugeCapMarkerStyle.Teardrop,
    ) {
        captureRoboImage(
            filePath = filePath,
            roborazziComposeOptions = goalsCardOptions(width = width, height = height),
        ) {
            GoalsCardGolden(
                fixture = fixture,
                width = width,
                height = height,
                fontScale = fontScale,
                capMarkerStyle = capMarkerStyle,
            )
        }
    }

    @Composable
    private fun GermanFormatters(content: @Composable () -> Unit) {
        val context = LocalContext.current
        DateFormatterProvider(AndroidDateFormatter(context) { Locale.GERMANY }) {
            EnergyFormatterProvider(EnergyFormatter.kilocalories, content)
        }
    }

    @Composable
    private fun GoalsCardGolden(
        fixture: GoalsCardFixture,
        width: Int,
        height: Int,
        fontScale: Float,
        capMarkerStyle: GoalGaugeCapMarkerStyle,
    ) {
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density = density.density, fontScale = fontScale),
            LocalGoalGaugeCapMarkerStyle provides capMarkerStyle,
        ) {
            GermanFormatters {
                MaterialTheme {
                    Box(
                        modifier =
                            Modifier.requiredSize(width = width.dp, height = height.dp)
                                .background(Color(0xFFEEF5FA))
                    ) {
                        GoalsCard(
                            energy = fixture.energy,
                            burnedEnergy = fixture.burnedEnergy,
                            burnedEnergyDelta = fixture.burnedEnergyDelta,
                            netEnergy = fixture.netEnergy,
                            energyGoal = fixture.energyGoal,
                            goalDisplayMode = fixture.goalDisplayMode,
                            goalDisplaySummaries = fixture.goalDisplaySummaries,
                            goalCardModeSwitchingEnabled = fixture.goalCardModeSwitchingEnabled,
                            supplementalGoalsEnabled = fixture.supplementalGoalsEnabled,
                            optimizedGoalEnabled = fixture.optimizedGoalEnabled,
                            dietGoalDisplayModeEnabled = fixture.dietGoalDisplayModeEnabled,
                            proteins = fixture.proteins,
                            proteinsGoal = fixture.proteinsGoal,
                            carbohydrates = fixture.carbohydrates,
                            carbohydratesGoal = fixture.carbohydratesGoal,
                            fats = fixture.fats,
                            fatsGoal = fixture.fatsGoal,
                            header = fixture.header,
                            todayRemainingEnergy = fixture.todayRemainingEnergy,
                            onClick = {},
                            onLongClick = {},
                            gaugeSizePercent = fixture.gaugeSizePercent,
                            gaugeStrokeWidthPercent = fixture.gaugeStrokeWidthPercent,
                            dietLabelSizePercent = fixture.dietLabelSizePercent,
                            modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun WeeklyGoalsChartGolden() {
        MaterialTheme {
            Box(
                modifier =
                    Modifier.requiredSize(width = 320.dp, height = 220.dp)
                        .background(Color(0xFFEEF5FA))
                        .padding(horizontal = 12.dp, vertical = 18.dp)
            ) {
                WeeklyGoalsChart(
                    days = WeeklyChartLargeValueFixture,
                    today = WeeklyChartToday,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Composable
    private fun WeeklyGoalsLoadingGolden() {
        MaterialTheme {
            Box(
                modifier =
                    Modifier.requiredSize(width = 414.dp, height = 430.dp)
                        .background(Color(0xFFEEF5FA))
                        .padding(horizontal = 12.dp, vertical = 18.dp)
            ) {
                WeeklyGoalsSkeleton(
                    modifier = Modifier.fillMaxWidth(),
                    shimmerEnabled = false,
                )
            }
        }
    }

    private data class GoalsCardFixture(
        val energy: Int,
        val burnedEnergy: Int,
        val burnedEnergyDelta: Int? = null,
        val netEnergy: Int,
        val energyGoal: Int,
        val goalDisplayMode: GoalDisplayMode = GoalDisplayMode.Normal,
        val goalDisplaySummaries: List<GoalDisplaySummaryModel> =
            defaultGoalDisplaySummaries(energyGoal),
        val goalCardModeSwitchingEnabled: Boolean = true,
        val supplementalGoalsEnabled: Boolean = true,
        val optimizedGoalEnabled: Boolean = true,
        val dietGoalDisplayModeEnabled: Boolean = true,
        val proteins: Int,
        val proteinsGoal: Int,
        val carbohydrates: Int,
        val carbohydratesGoal: Int,
        val fats: Int,
        val fatsGoal: Int,
        val header: GoalsCardHeaderModel? = null,
        val todayRemainingEnergy: Int? = null,
        val gaugeSizePercent: Int = 100,
        val gaugeStrokeWidthPercent: Int = 100,
        val dietLabelSizePercent: Int = 100,
    )

    private companion object {
        fun goalsCardOptions(width: Int, height: Int): RoborazziComposeOptions =
            RoborazziComposeOptions.Builder().size(widthDp = width, heightDp = height)
                .locale("de-rDE")
                .build()

        /** A week that took over 1500 kcal; its finished days end [balancesKcal] off the diet goal. */
        fun carryOverProgress(vararg balancesKcal: Double): DietCarryOverProgress {
            fun day(index: Int, balanceKcal: Double?) =
                GoalEnergyOptimizationDay(
                    date = LocalDate(2026, 12, 28).plus(index, DateTimeUnit.DAY),
                    consumedEnergyKcal = balanceKcal?.let { 1_800.0 + it } ?: 0.0,
                    baseEnergyGoalKcal = 2_300.0,
                    burnedEnergyKcal = 0.0,
                    dietEnergyDeficitKcal = 500.0,
                )
            val todayIndex = balancesKcal.size
            val today = day(todayIndex, null)
            return dietCarryOverProgress(
                today = assertNotNull(today.date),
                weekDays = balancesKcal.mapIndexed(::day) + today,
                plannedFutureDays = (todayIndex + 1..6).map { day(it, null) },
                openingCarryOverKcal = 1_500.0,
                maxEnergyDeficitKcal = 900.0,
                minEnergyDeficitKcal = null,
            )
        }

        val CarryOverFixture =
            WeekCarryOverModel(
                kcal = 1_500,
                dropped = false,
                editable = true,
                progress = carryOverProgress(-370.0, -410.0, 740.0, -350.0),
            )

        val ReferenceFixture =
            GoalsCardFixture(
                energy = 0,
                burnedEnergy = 1,
                netEnergy = -1,
                energyGoal = 2100,
                proteins = 0,
                proteinsGoal = 231,
                carbohydrates = 0,
                carbohydratesGoal = 128,
                fats = 0,
                fatsGoal = 68,
            )

        val SupplementalFixture =
            ReferenceFixture.copy(
                energy = 1300,
                burnedEnergy = 100,
                netEnergy = 1200,
                goalDisplaySummaries =
                    listOf(
                        GoalDisplaySummaryModel(
                            mode = GoalDisplayMode.Normal,
                            energyGoal = 2100,
                            showEnergyGoalValue = true,
                        ),
                        GoalDisplaySummaryModel(
                            mode = GoalDisplayMode.Optimized,
                            energyGoal = 2250,
                            showEnergyGoalValue = true,
                        ),
                        GoalDisplaySummaryModel(
                            mode = GoalDisplayMode.Diet,
                            energyGoal = 1800,
                            showEnergyGoalValue = true,
                        ),
                    ),
            )

        /** Diet and Optimized both below the Normal goal, with the Diet goal already exceeded. */
        val RingZonesFixture =
            ReferenceFixture.copy(
                energy = 1982,
                burnedEnergy = 334,
                netEnergy = 1648,
                energyGoal = 2100,
                proteins = 59,
                proteinsGoal = 189,
                carbohydrates = 245,
                carbohydratesGoal = 152,
                fats = 98,
                fatsGoal = 82,
                goalDisplaySummaries =
                    listOf(
                        GoalDisplaySummaryModel(
                            mode = GoalDisplayMode.Normal,
                            energyGoal = 2100,
                            showEnergyGoalValue = true,
                        ),
                        GoalDisplaySummaryModel(
                            mode = GoalDisplayMode.Optimized,
                            energyGoal = 1935,
                            showEnergyGoalValue = true,
                        ),
                        GoalDisplaySummaryModel(
                            mode = GoalDisplayMode.Diet,
                            energyGoal = 1165,
                            showEnergyGoalValue = true,
                        ),
                    ),
            )

        val DietOnlyFixture =
            RingZonesFixture.copy(
                energy = 1454,
                netEnergy = 1120,
                optimizedGoalEnabled = false,
                goalDisplaySummaries =
                    listOf(
                        GoalDisplaySummaryModel(GoalDisplayMode.Normal, 2100, true),
                        GoalDisplaySummaryModel(GoalDisplayMode.Diet, 1600, true),
                    ),
            )

        val SettingsPreviewWidget =
            CalorieWidgetModel(
                date = LocalDate.parse("2026-11-05"),
                countedSteps = 1_999,
                eatenKcal = 1120,
                burnedKcal = 0,
                netKcal = 1120,
                normalGoalKcal = 2100,
                normalLeftKcal = 980,
                optimizedGoalKcal = null,
                optimizedLeftKcal = null,
                dietGoalConfigured = true,
                dietGoalKcal = 1600,
                dietLeftKcal = 480,
                optimizedGoalEnabled = false,
            )

        val SettingsPreviewDay =
            DaySummaryModel(
                energy = 1600,
                burnedEnergy = 250,
                netEnergy = 1350,
                energyGoal = 2000,
                showEnergyGoalValue = true,
                goalDisplayMode = GoalDisplayMode.Normal,
                goalDisplaySummaries =
                    listOf(
                        GoalDisplaySummaryModel(GoalDisplayMode.Normal, 2000, true),
                        GoalDisplaySummaryModel(GoalDisplayMode.Optimized, 2200, true),
                        GoalDisplaySummaryModel(GoalDisplayMode.Diet, 1700, true),
                    ),
                dietGoalDisplayModeEnabled = true,
                proteins = 50,
                proteinsGoal = 75,
                carbohydrates = 200,
                carbohydratesGoal = 300,
                fats = 70,
                fatsGoal = 90,
                header =
                    GoalsCardHeaderModel(
                        date = LocalDate.parse("2026-11-05"),
                        isToday = true,
                        countedSteps = 1_999,
                    ),
            )

        val WeeklyChartToday = LocalDate.parse("2026-07-01")

        val WeeklyChartLargeValueFixture =
            listOf(
                WeekDaySummaryModel(
                    date = LocalDate.parse("2026-06-29"),
                    energy = 1800,
                    goal = 2100,
                ),
                WeekDaySummaryModel(
                    date = LocalDate.parse("2026-06-30"),
                    energy = 2400,
                    goal = 2100,
                ),
                WeekDaySummaryModel(
                    date = WeeklyChartToday,
                    energy = 5000,
                    goal = 2100,
                ),
                WeekDaySummaryModel(
                    date = LocalDate.parse("2026-07-02"),
                    energy = 0,
                    goal = 2100,
                ),
                WeekDaySummaryModel(
                    date = LocalDate.parse("2026-07-03"),
                    energy = 2100,
                    goal = 2100,
                ),
                WeekDaySummaryModel(
                    date = LocalDate.parse("2026-07-04"),
                    energy = 1650,
                    goal = 2100,
                ),
                WeekDaySummaryModel(
                    date = LocalDate.parse("2026-07-05"),
                    energy = 1950,
                    goal = 2100,
                ),
            )

        fun defaultGoalDisplaySummaries(energyGoal: Int): List<GoalDisplaySummaryModel> =
            listOf(
                GoalDisplaySummaryModel(
                    mode = GoalDisplayMode.Normal,
                    energyGoal = energyGoal,
                    showEnergyGoalValue = true,
                ),
                GoalDisplaySummaryModel(
                    mode = GoalDisplayMode.Optimized,
                    energyGoal = energyGoal,
                    showEnergyGoalValue = true,
                ),
                GoalDisplaySummaryModel(
                    mode = GoalDisplayMode.Diet,
                    energyGoal = energyGoal,
                    showEnergyGoalValue = true,
                ),
            )
    }
}
