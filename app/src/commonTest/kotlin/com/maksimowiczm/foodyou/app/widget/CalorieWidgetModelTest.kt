package com.maksimowiczm.foodyou.app.widget

import com.maksimowiczm.foodyou.app.ui.home.goals.GoalEnergyOptimizationDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class CalorieWidgetModelTest {
    @Test
    fun preservesCountedStepsIncludingZeroAndLargeCounts() {
        for (steps in listOf(0L, 8_432L, 12_345L, 3_000_000_000L)) {
            val model = calorieWidgetModel(
                today = LocalDate(2026, 9, 8),
                eatenKcal = 0.0,
                burnedKcal = 0.0,
                countedSteps = steps,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )
            assertEquals(steps, model.countedSteps)
        }
    }


    @Test
    fun optimizedGoalTurnedOffIsLeftOutWithoutChangingTheOtherGoals() {
        fun model(optimizedGoalEnabled: Boolean) =
            calorieWidgetModel(
                today = LocalDate(2026, 7, 28),
                eatenKcal = 1_000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2_000.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 7, 27),
                            consumedEnergyKcal = 2_600.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
                optimizedGoalEnabled = optimizedGoalEnabled,
            )

        val on = model(optimizedGoalEnabled = true)
        assertNotNull(on.optimizedGoalKcal)
        assertNotNull(on.dietGoalKcal)
        assertEquals(
            on.copy(
                optimizedGoalKcal = null,
                optimizedLeftKcal = null,
                optimizedGoalEnabled = false,
            ),
            model(optimizedGoalEnabled = false),
        )
    }

    @Test
    fun plannedLockedDayUsesFixedSurplusForOptimizedAndDietGoals() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 7, 27),
                eatenKcal = 1_000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2_000.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
                plannedFutureDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 7, 28),
                            consumedEnergyKcal = 0.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 700.0,
                            lockedSurplusKcal = 500.0,
                        )
                    ),
            )

        assertEquals(917, model.optimizedLeftKcal)
        assertEquals(333, model.dietLeftKcal)
    }


    @Test
    fun todayAdjustmentChangesOnlyNormalRemainingEnergy() {
        val baseline =
            calorieWidgetModel(
                today = LocalDate(2026, 7, 17),
                eatenKcal = 1200.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2100.0,
                dietEnergyDeficitKcal = 300.0,
                previousDays = emptyList(),
            )
        val adjusted =
            calorieWidgetModel(
                today = LocalDate(2026, 7, 17),
                eatenKcal = 1200.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2100.0,
                dietEnergyDeficitKcal = 300.0,
                todayEnergyGoalReductionKcal = 500.0,
                previousDays = emptyList(),
            )

        assertEquals(900, baseline.normalLeftKcal)
        assertEquals(400, adjusted.normalLeftKcal)
        assertEquals(baseline.optimizedLeftKcal, adjusted.optimizedLeftKcal)
        assertEquals(baseline.dietLeftKcal, adjusted.dietLeftKcal)
    }

    @Test
    fun netEnergyUsesTheIndividuallyRoundedDisplayedValues() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1999.49,
                burnedKcal = 0.51,
                baseGoalKcal = 1809.0,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )

        assertEquals(1999, model.eatenKcal)
        assertEquals(1, model.burnedKcal)
        assertEquals(-189, model.normalLeftKcal)
    }

    @Test
    fun calculatesAllRemainingEnergyModesFromSameNetEnergy() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1520.6,
                burnedKcal = 120.2,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2600.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        ),
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1800.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 100.0,
                        ),
                    ),
            )

        assertEquals(599, model.normalLeftKcal)
        assertEquals(539, model.optimizedLeftKcal)
        assertEquals(-161, model.dietLeftKcal)
    }

    @Test
    fun normalRemainingEnergyUsesRoundedGoalAndRoundedNetEnergy() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1520.6,
                burnedKcal = 120.2,
                baseGoalKcal = 2000.6,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )

        assertEquals(600, model.normalLeftKcal)
    }

    @Test
    fun hidesOptimizedRemainingEnergyWhenRoundedAdjustedGoalMatchesNormalGoal() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 824.2,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = null,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2002.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1176, model.normalLeftKcal)
        assertNull(model.optimizedLeftKcal)
    }

    @Test
    fun hidesDietGoalWhenRoundedAdjustedGoalMatchesNormalGoal() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 18),
                eatenKcal = 824.2,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 0.4,
                previousDays = emptyList(),
            )

        assertEquals(true, model.dietGoalConfigured)
        assertNull(model.dietGoalKcal)
        assertNull(model.dietLeftKcal)
    }

    @Test
    fun hidesOptimizedRemainingEnergyWhenItMatchesNormalRemainingEnergy() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1200.0,
                burnedKcal = 100.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )

        assertEquals(900, model.normalLeftKcal)
        assertNull(model.optimizedLeftKcal)
    }

    @Test
    fun roundsEatenAndBurnedOnceForDisplay() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1520.6,
                burnedKcal = 120.2,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
            )

        assertEquals(1521, model.eatenKcal)
        assertEquals(120, model.burnedKcal)
    }

    @Test
    fun missingDietDeficitProducesNoDietValue() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1200.0,
                burnedKcal = 100.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )

        assertEquals(false, model.dietGoalConfigured)
        assertNull(model.dietGoalKcal)
        assertNull(model.dietLeftKcal)
    }

    @Test
    fun keepsTodayAsWidgetDate() {
        val today = LocalDate(2026, 5, 25)

        val model =
            calorieWidgetModel(
                today = today,
                eatenKcal = 0.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )

        assertEquals(today, model.date)
        assertEquals(0L, model.countedSteps)
    }

    @Test
    fun plannedSurplusUsesTheSameOptimizedAndDietBudgetAsTheHomeScreen() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 18),
                eatenKcal = 0.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
                plannedFutureDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 3000.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1833, model.optimizedLeftKcal)
        assertEquals(1250, model.dietLeftKcal)
    }

    @Test
    fun goalValuesAreConsistentWithRemainingValues() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1520.6,
                burnedKcal = 120.2,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2600.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1401, model.netKcal)
        assertEquals(2000, model.normalGoalKcal)
        assertEquals(model.normalLeftKcal, model.normalGoalKcal - model.netKcal)
        val optimizedGoal = assertNotNull(model.optimizedGoalKcal)
        assertEquals(model.optimizedLeftKcal, optimizedGoal - model.netKcal)
        val dietGoal = assertNotNull(model.dietGoalKcal)
        assertEquals(true, model.dietGoalConfigured)
        assertEquals(model.dietLeftKcal, dietGoal - model.netKcal)
    }

    @Test
    fun goalValuesAreHiddenTogetherWithRemainingValues() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 5, 20),
                eatenKcal = 1000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )

        assertNull(model.optimizedLeftKcal)
        assertNull(model.optimizedGoalKcal)
        assertNull(model.dietLeftKcal)
        assertNull(model.dietGoalKcal)
    }

    @Test
    fun todayReductionLowersNormalGoal() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 7, 17),
                eatenKcal = 1200.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2100.0,
                dietEnergyDeficitKcal = null,
                todayEnergyGoalReductionKcal = 500.0,
                previousDays = emptyList(),
            )

        assertEquals(1600, model.normalGoalKcal)
        assertEquals(400, model.normalLeftKcal)
    }

    @Test
    fun withoutWeeklyBalancingDietGoalIsBaseMinusDeficitAndOptimizedIsHidden() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 7, 28),
                eatenKcal = 1_000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2_000.0,
                dietEnergyDeficitKcal = 550.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 7, 27),
                            consumedEnergyKcal = 4_000.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
                weeklyBalancingEnabled = false,
            )

        assertEquals(1450, model.dietGoalKcal)
        assertEquals(450, model.dietLeftKcal)
        assertNull(model.optimizedGoalKcal)
        assertNull(model.optimizedLeftKcal)
    }

    @Test
    fun maxEnergyDeficitCapsOnlyTheDietGoal() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 11, 17),
                eatenKcal = 0.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2_200.0,
                dietEnergyDeficitKcal = 550.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 11, 16),
                            consumedEnergyKcal = 4_200.0,
                            baseEnergyGoalKcal = 2_200.0,
                            burnedEnergyKcal = 0.0,
                            dietEnergyDeficitKcal = 550.0,
                        )
                    ),
                maxEnergyDeficitKcal = 800.0,
            )

        assertEquals(1400, model.dietGoalKcal)
        // The optimized goal keeps catching up the whole surplus: 2200 - 2000 / 6.
        assertEquals(1867, model.optimizedGoalKcal)
    }

    @Test
    fun carriedOverSurplusLowersOnlyTheDietGoal() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 11, 16),
                eatenKcal = 0.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2_200.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
                maxEnergyDeficitKcal = 800.0,
                dietCarryOverKcal = 1_400.0,
            )

        assertEquals(1500, model.dietGoalKcal)
        assertNull(model.optimizedGoalKcal)
    }

    @Test
    fun minEnergyDeficitLowersOnlyTheDietGoal() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 11, 17),
                eatenKcal = 0.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2_200.0,
                dietEnergyDeficitKcal = 250.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 11, 16),
                            consumedEnergyKcal = 200.0,
                            baseEnergyGoalKcal = 2_200.0,
                            burnedEnergyKcal = 0.0,
                            dietEnergyDeficitKcal = 250.0,
                        )
                    ),
                minEnergyDeficitKcal = 125.0,
            )

        assertEquals(2075, model.dietGoalKcal)
        assertEquals(2200, model.normalGoalKcal)
        // Savings never raise the optimized goal, so it equals the normal one and stays hidden.
        assertNull(model.optimizedGoalKcal)
    }
}
