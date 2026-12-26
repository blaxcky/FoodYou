package com.maksimowiczm.foodyou.app.ui.home.goals

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class GoalEnergyOptimizationTest {
    @Test
    fun lockedPastDayContributesExactSurplusRegardlessOfActualValues() {
        val result =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 7, 30),
                calculationDate = LocalDate(2026, 7, 30),
                baseEnergyGoalKcal = 2_000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 7, 29),
                            consumedEnergyKcal = 100.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 800.0,
                            lockedSurplusKcal = 500.0,
                        )
                    ),
            )

        assertEquals(1_875.0, result)
    }

    @Test
    fun lockedDayInDietModeAddsItsSurplusAndEffectiveDeficit() {
        val result =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 7, 30),
                calculationDate = LocalDate(2026, 7, 30),
                baseEnergyGoalKcal = 2_000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 7, 29),
                            consumedEnergyKcal = 0.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 300.0,
                            dietEnergyDeficitKcal = 500.0,
                            lockedSurplusKcal = 500.0,
                        )
                    ),
            )

        assertEquals(1_250.0, result)
    }

    @Test
    fun zeroLockedFutureDayIsExcludedWithoutAddingBalance() {
        val result =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 7, 31),
                calculationDate = LocalDate(2026, 7, 31),
                baseEnergyGoalKcal = 2_000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2_400.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
                plannedFutureDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 8, 1),
                            consumedEnergyKcal = 5_000.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 0.0,
                            lockedSurplusKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1_800.0, result)
    }

    @Test
    fun selectedLockedFutureDayKeepsItsOwnNormalTarget() {
        val result =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 7, 31),
                calculationDate = LocalDate(2026, 7, 30),
                baseEnergyGoalKcal = 2_000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2_500.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
                plannedFutureDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = LocalDate(2026, 7, 31),
                            consumedEnergyKcal = 0.0,
                            baseEnergyGoalKcal = 2_000.0,
                            burnedEnergyKcal = 0.0,
                            lockedSurplusKcal = 500.0,
                        )
                    ),
            )

        assertEquals(2_000.0, result)
    }

    @Test
    fun historicalTuesdayDistributesMondaysDietSavingsAcrossOpenWeekDays() {
        val monday =
            GoalEnergyOptimizationDay(
                date = LocalDate(2026, 5, 18),
                consumedEnergyKcal = 311.0,
                baseEnergyGoalKcal = 1500.0,
                burnedEnergyKcal = 36.0,
                dietEnergyDeficitKcal = 500.0,
            )

        val tuesdayGoal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 1500.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = listOf(monday),
            )

        assertEquals(1120.833333, tuesdayGoal, 0.000001)
        assertEquals(-74, roundedRemainingEnergyKcal(tuesdayGoal, netEnergyKcal = 1195))
    }

    @Test
    fun historicalMondayWithoutPreviousDaysKeepsDietDailyTarget() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 18),
                calculationDate = LocalDate(2026, 5, 18),
                baseEnergyGoalKcal = 1500.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
            )

        assertEquals(1000.0, goal)
    }

    @Test
    fun netEnergyUsesTheIndividuallyRoundedDisplayedValues() {
        val eaten = roundedEnergyKcal(1999.49)
        val burned = roundedEnergyKcal(0.51)
        val goal = roundedEnergyKcal(1809.0) + burned
        val netEnergy = roundedNetEnergyKcal(consumedEnergy = 1999.49, burnedEnergy = 0.51)
        val weeklyDay =
            WeekDaySummaryModel(
                date = LocalDate(2026, 5, 25),
                energy = eaten,
                goal = goal,
            )

        assertEquals(1999, eaten)
        assertEquals(1, burned)
        assertEquals(1998, netEnergy)
        assertEquals(1810, goal)
        assertEquals(-189, roundedRemainingEnergyKcal(energyGoalKcal = 1809.0, netEnergy))
        assertEquals(-189, weeklyDay.goal - weeklyDay.energy)
    }

    @Test
    fun weeklyRemainingUsesConsumedEnergyAndActivityAdjustedGoal() {
        val eaten = roundedEnergyKcal(2185.7)
        val goal = roundedEnergyKcal(1999.6) + roundedEnergyKcal(216.9)
        val weeklyDay =
            WeekDaySummaryModel(
                date = LocalDate(2026, 5, 25),
                energy = eaten,
                goal = goal,
            )

        assertEquals(31, goal - eaten)
        assertEquals(goal - eaten, weeklyDay.goal - weeklyDay.energy)
    }

    @Test
    fun weeklyActivityIncreasesGoalWithoutReducingConsumedEnergy() {
        val weeklyDay =
            WeekDaySummaryModel(
                date = LocalDate(2026, 5, 25),
                energy = roundedEnergyKcal(0.0),
                goal = roundedEnergyKcal(2100.0) + roundedEnergyKcal(300.4),
            )

        assertEquals(0, weeklyDay.energy)
        assertEquals(2400, weeklyDay.goal)
        assertEquals(2400, weeklyDay.goal - weeklyDay.energy)
    }

    @Test
    fun roundedRemainingEnergyUsesDisplayRoundedGoalAndNetEnergy() {
        val netEnergy = roundedNetEnergyKcal(consumedEnergy = 824.2, burnedEnergy = 0.0)

        assertEquals(1176, roundedRemainingEnergyKcal(energyGoalKcal = 1999.6, netEnergy))
    }

    @Test
    fun mondaySurplusReducesTuesdayGoalAcrossRemainingWeek() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2600.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1900.0, goal)
    }

    @Test
    fun noPreviousSurplusKeepsBaseGoal() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 20),
                calculationDate = LocalDate(2026, 5, 20),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1800.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(2000.0, goal)
    }

    @Test
    fun plannedSaturdaySurplusIsSharedAcrossCurrentAndUnplannedDays() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 18),
                calculationDate = LocalDate(2026, 5, 18),
                baseEnergyGoalKcal = 2000.0,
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

        assertEquals(2000.0 - 1000.0 / 6.0, goal)
    }

    @Test
    fun plannedSurplusIsAddedToDietDeficitAcrossUnplannedDays() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 18),
                calculationDate = LocalDate(2026, 5, 18),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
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

        assertEquals(1500.0 - 1500.0 / 6.0, goal)
    }

    @Test
    fun dietOptimizationUsesEachDaysOwnDeficit() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 20),
                calculationDate = LocalDate(2026, 5, 20),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 300.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1800.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                            dietEnergyDeficitKcal = 500.0,
                        ),
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2100.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                            dietEnergyDeficitKcal = 0.0,
                        ),
                    ),
            )

        assertEquals(1620.0, goal)
    }

    @Test
    fun plannedEnergyBelowDailyTargetDoesNotChangeGoal() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 18),
                calculationDate = LocalDate(2026, 5, 18),
                baseEnergyGoalKcal = 2000.0,
                previousDays = emptyList(),
                plannedFutureDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 500.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(2000.0, goal)
    }

    @Test
    fun adjustedGoalDoesNotDifferWhenRoundedValueMatchesBaseGoal() {
        assertEquals(
            false,
            energyGoalDiffersFromBase(
                baseEnergyGoalKcal = 2000.0,
                adjustedEnergyGoalKcal = 1999.6,
            ),
        )
    }

    @Test
    fun adjustedGoalDiffersWhenRoundedValueChangesFromBaseGoal() {
        assertEquals(
            true,
            energyGoalDiffersFromBase(
                baseEnergyGoalKcal = 2000.0,
                adjustedEnergyGoalKcal = 1999.4,
            ),
        )
    }

    @Test
    fun previousBurnedActivityIncreasesSurplusBasis() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2600.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 300.0,
                        )
                    ),
            )

        assertEquals(1950.0, goal)
    }

    @Test
    fun previousDeficitOffsetsPreviousSurplus() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 20),
                calculationDate = LocalDate(2026, 5, 20),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 3812.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        ),
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = -355.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        ),
                    ),
            )

        assertEquals(2000.0, goal)
    }

    @Test
    fun previousWeekDeficitDoesNotIncreaseOptimizedGoal() {
        val previousDays =
            buildList {
                repeat(5) {
                    add(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1000.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    )
                }
                add(
                    GoalEnergyOptimizationDay(
                        consumedEnergyKcal = 4000.0,
                        baseEnergyGoalKcal = 2000.0,
                        burnedEnergyKcal = 0.0,
                    )
                )
            }

        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 24),
                calculationDate = LocalDate(2026, 5, 24),
                baseEnergyGoalKcal = 2000.0,
                previousDays = previousDays,
            )

        assertEquals(2000.0, goal)
    }

    @Test
    fun sundayUsesFullPreviousWeekSurplus() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 24),
                calculationDate = LocalDate(2026, 5, 24),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2600.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1400.0, goal)
    }

    @Test
    fun optimizedGoalCanGoNegative() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 24),
                calculationDate = LocalDate(2026, 5, 24),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 6000.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(-2000.0, goal)
    }

    @Test
    fun calorieProgressForPositiveGoalShowsReachedPercentageWithoutOverflow() {
        val progress =
            calorieGoalProgress(netEnergy = 322, energyGoal = 2100, percentageEnergyGoal = 2100)

        assertEquals(0.153f, progress.progress, absoluteTolerance = 0.001f)
        assertEquals(0f, progress.overflowProgress)
        assertEquals(15, progress.reachedPercentage)
    }

    @Test
    fun calorieProgressForPositiveGoalShowsOverflow() {
        val progress =
            calorieGoalProgress(netEnergy = 2300, energyGoal = 2100, percentageEnergyGoal = 2100)

        assertEquals(1f, progress.progress)
        assertEquals(0.095f, progress.overflowProgress, absoluteTolerance = 0.001f)
        assertEquals(110, progress.reachedPercentage)
    }

    @Test
    fun calorieProgressForNegativeGoalShowsFullOverflowForPositiveNetEnergy() {
        val progress =
            calorieGoalProgress(netEnergy = 322, energyGoal = -2100, percentageEnergyGoal = 2100)

        assertEquals(0f, progress.progress)
        assertEquals(1f, progress.overflowProgress)
        assertEquals(0, progress.reachedPercentage)
    }

    @Test
    fun calorieProgressForNegativeGoalShowsProgressTowardDeficit() {
        val progress =
            calorieGoalProgress(netEnergy = -1050, energyGoal = -2100, percentageEnergyGoal = 2100)

        assertEquals(0.5f, progress.progress)
        assertEquals(0.5f, progress.overflowProgress)
        assertEquals(50, progress.reachedPercentage)
    }

    @Test
    fun calorieProgressForNegativeGoalIsCompleteAtTarget() {
        val progress =
            calorieGoalProgress(netEnergy = -2100, energyGoal = -2100, percentageEnergyGoal = 2100)

        assertEquals(1f, progress.progress)
        assertEquals(0f, progress.overflowProgress)
        assertEquals(100, progress.reachedPercentage)
    }

    @Test
    fun nonCurrentWeekKeepsBaseGoal() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 26),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 2600.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(2000.0, goal)
    }

    @Test
    fun dietWithoutPreviousDaysUsesBaseGoalMinusDeficit() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 18),
                calculationDate = LocalDate(2026, 5, 18),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
            )

        assertEquals(1500.0, goal)
    }

    @Test
    fun dietMissedDeficitReducesRemainingDays() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1800.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1450.0, goal)
    }

    @Test
    fun dietExtraSavingsIncreaseRemainingDays() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1400.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(1516.666666, goal, 0.000001)
    }

    @Test
    fun dietExtraSavingsCarryForwardAfterNextPlannedDeficit() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 20),
                calculationDate = LocalDate(2026, 5, 20),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1400.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        ),
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1500.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        ),
                    ),
            )

        assertEquals(1520.0, goal)
    }

    @Test
    fun dietExtraSavingsAndLaterMissesUseWeeklyBalance() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 20),
                calculationDate = LocalDate(2026, 5, 20),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1400.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        ),
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1800.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        ),
                    ),
            )

        assertEquals(1460.0, goal)
    }

    @Test
    fun dietExtraSavingsDoNotIncreaseGoalAboveBaseGoal() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 0.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 3000.0,
                        )
                    ),
            )

        assertEquals(2000.0, goal)
    }

    @Test
    fun dietPreviousBurnedActivityIncreasesDeficitBasis() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 1800.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 300.0,
                        )
                    ),
            )

        assertEquals(1500.0, goal)
    }

    @Test
    fun dietNonCurrentWeekUsesBaseGoalMinusDeficit() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 26),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 550.0,
                previousDays = emptyList(),
            )

        assertEquals(1450.0, goal)
    }

    @Test
    fun dietGoalUsesTheSameOpenWeekDaysForEveryUnplannedFutureDate() {
        val today = LocalDate(2026, 5, 19)
        val previousDays =
            listOf(
                GoalEnergyOptimizationDay(
                    date = LocalDate(2026, 5, 18),
                    consumedEnergyKcal = 2600.0,
                    baseEnergyGoalKcal = 2000.0,
                    burnedEnergyKcal = 0.0,
                )
            )

        val wednesdayGoal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 20),
                calculationDate = today,
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = previousDays,
            )
        val sundayGoal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 24),
                calculationDate = today,
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = previousDays,
            )

        assertEquals(1316.666666, wednesdayGoal, 0.000001)
        assertEquals(wednesdayGoal, sundayGoal)
    }

    @Test
    fun plannedFutureSurplusKeepsItsOwnTargetAndAdjustsOtherOpenDays() {
        val today = LocalDate(2026, 5, 18)
        val wednesday = LocalDate(2026, 5, 20)
        val plannedFutureDays =
            listOf(
                GoalEnergyOptimizationDay(
                    date = wednesday,
                    consumedEnergyKcal = 3000.0,
                    baseEnergyGoalKcal = 2000.0,
                    burnedEnergyKcal = 0.0,
                )
            )

        val optimizedTuesday =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = today,
                baseEnergyGoalKcal = 2000.0,
                previousDays = emptyList(),
                plannedFutureDays = plannedFutureDays,
            )
        val optimizedWednesday =
            optimizedEnergyGoalKcal(
                selectedDate = wednesday,
                calculationDate = today,
                baseEnergyGoalKcal = 2000.0,
                previousDays = emptyList(),
                plannedFutureDays = plannedFutureDays,
            )
        val dietTuesday =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = today,
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
                plannedFutureDays = plannedFutureDays,
            )
        val dietWednesday =
            adjustedEnergyGoalKcal(
                selectedDate = wednesday,
                calculationDate = today,
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
                plannedFutureDays = plannedFutureDays,
            )

        assertEquals(2000.0 - 1000.0 / 6.0, optimizedTuesday)
        assertEquals(2000.0, optimizedWednesday)
        assertEquals(1500.0 - 1500.0 / 6.0, dietTuesday)
        assertEquals(1500.0, dietWednesday)
    }

    @Test
    fun optimizedGoalOnlyUsesTodayDeficitAfterTheDayIsCompleted() {
        val today = LocalDate(2026, 5, 19)
        val currentDayGoal =
            optimizedEnergyGoalKcal(
                selectedDate = today,
                calculationDate = today,
                baseEnergyGoalKcal = 2000.0,
                previousDays = emptyList(),
            )
        val nextDayGoal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 20),
                calculationDate = LocalDate(2026, 5, 20),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            date = today,
                            consumedEnergyKcal = 1500.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
            )

        assertEquals(2000.0, currentDayGoal)
        assertEquals(2000.0, nextDayGoal)
    }

    @Test
    fun futureOptimizedGoalIncludesTodaysBalance() {
        val saturday = LocalDate(2026, 5, 23)
        val previousDays =
            listOf(
                GoalEnergyOptimizationDay(
                    date = LocalDate(2026, 5, 20),
                    consumedEnergyKcal = 2600.0,
                    baseEnergyGoalKcal = 2000.0,
                    burnedEnergyKcal = 0.0,
                )
            )

        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = saturday,
                calculationDate = saturday,
                baseEnergyGoalKcal = 2000.0,
                previousDays = previousDays,
            )

        assertEquals(1700.0, goal)
    }

    @Test
    fun futureDietGoalIncludesTodaysBalance() {
        val saturday = LocalDate(2026, 5, 23)
        val previousDays =
            listOf(
                GoalEnergyOptimizationDay(
                    date = LocalDate(2026, 5, 20),
                    consumedEnergyKcal = 1800.0,
                    baseEnergyGoalKcal = 2000.0,
                    burnedEnergyKcal = 0.0,
                    dietEnergyDeficitKcal = 500.0,
                )
            )

        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = saturday,
                calculationDate = saturday,
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 500.0,
                previousDays = previousDays,
            )

        assertEquals(1350.0, goal)
    }

    @Test
    fun dietWithoutWeeklyBalancingIgnoresMissedDeficit() {
        val goal =
            adjustedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                dailyEnergyDeficitKcal = 550.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 3500.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
                weeklyBalancingEnabled = false,
            )

        assertEquals(1450.0, goal)
    }

    @Test
    fun optimizedWithoutWeeklyBalancingUsesBaseGoal() {
        val goal =
            optimizedEnergyGoalKcal(
                selectedDate = LocalDate(2026, 5, 19),
                calculationDate = LocalDate(2026, 5, 19),
                baseEnergyGoalKcal = 2000.0,
                previousDays =
                    listOf(
                        GoalEnergyOptimizationDay(
                            consumedEnergyKcal = 3500.0,
                            baseEnergyGoalKcal = 2000.0,
                            burnedEnergyKcal = 0.0,
                        )
                    ),
                weeklyBalancingEnabled = false,
            )

        assertEquals(2000.0, goal)
    }

    private fun cappedDietDay(date: LocalDate, consumedEnergyKcal: Double, deficitKcal: Double = 550.0) =
        GoalEnergyOptimizationDay(
            date = date,
            consumedEnergyKcal = consumedEnergyKcal,
            baseEnergyGoalKcal = 2_200.0,
            burnedEnergyKcal = 0.0,
            dietEnergyDeficitKcal = deficitKcal,
        )

    private val monday = LocalDate(2026, 11, 16)
    private val tuesday = LocalDate(2026, 11, 17)
    private val sunday = LocalDate(2026, 11, 22)

    // Mon to Fri on the diet target, Sat 2550 kcal over it.
    private val dietWeekUntilSunday =
        List(5) { cappedDietDay(LocalDate(2026, 11, 16 + it), 1_650.0) } +
            cappedDietDay(LocalDate(2026, 11, 21), 4_200.0)

    @Test
    fun maxEnergyDeficitCapsTuesdaysCatchUpAfterAnExcessiveMonday() {
        val result =
            adjustedEnergyGoal(
                selectedDate = tuesday,
                calculationDate = tuesday,
                baseEnergyGoalKcal = 2_200.0,
                dailyEnergyDeficitKcal = 550.0,
                previousDays = listOf(cappedDietDay(monday, 4_200.0)),
                maxEnergyDeficitKcal = 800.0,
            )

        assertEquals(1_400.0, result.energyGoalKcal)
        assertEquals(1_050.0, result.uncaughtBalanceKcal)
    }

    @Test
    fun withoutMaxEnergyDeficitTheWholeBalanceIsCaughtUp() {
        val result =
            adjustedEnergyGoal(
                selectedDate = tuesday,
                calculationDate = tuesday,
                baseEnergyGoalKcal = 2_200.0,
                dailyEnergyDeficitKcal = 550.0,
                previousDays = listOf(cappedDietDay(monday, 4_200.0)),
                maxEnergyDeficitKcal = null,
            )

        assertEquals(1_225.0, result.energyGoalKcal)
        assertEquals(0.0, result.uncaughtBalanceKcal)
    }

    @Test
    fun maxEnergyDeficitKeepsSundayReachableAfterAnExcessiveSaturday() {
        val capped =
            adjustedEnergyGoal(
                selectedDate = sunday,
                calculationDate = sunday,
                baseEnergyGoalKcal = 2_200.0,
                dailyEnergyDeficitKcal = 550.0,
                previousDays = dietWeekUntilSunday,
                maxEnergyDeficitKcal = 800.0,
            )
        val uncapped =
            adjustedEnergyGoalKcal(
                selectedDate = sunday,
                calculationDate = sunday,
                baseEnergyGoalKcal = 2_200.0,
                dailyEnergyDeficitKcal = 550.0,
                previousDays = dietWeekUntilSunday,
            )

        assertEquals(-900.0, uncapped)
        assertEquals(1_400.0, capped.energyGoalKcal)
        assertEquals(2_300.0, capped.uncaughtBalanceKcal)
    }

    @Test
    fun dietDeficitAboveTheCapKeepsThePlainDietTarget() {
        val result =
            adjustedEnergyGoal(
                selectedDate = tuesday,
                calculationDate = tuesday,
                baseEnergyGoalKcal = 2_200.0,
                dailyEnergyDeficitKcal = 1_000.0,
                previousDays = listOf(cappedDietDay(monday, 4_200.0, deficitKcal = 1_000.0)),
                maxEnergyDeficitKcal = 800.0,
            )

        assertEquals(1_200.0, result.energyGoalKcal)
    }

    @Test
    fun maxEnergyDeficitLeavesDietSavingsUntouched() {
        val result =
            adjustedEnergyGoal(
                selectedDate = tuesday,
                calculationDate = tuesday,
                baseEnergyGoalKcal = 2_200.0,
                dailyEnergyDeficitKcal = 550.0,
                previousDays = listOf(cappedDietDay(monday, 1_050.0)),
                maxEnergyDeficitKcal = 800.0,
            )

        assertEquals(1_750.0, result.energyGoalKcal)
        assertEquals(0.0, result.uncaughtBalanceKcal)
    }

    @Test
    fun maxEnergyDeficitNeverCapsTheOptimizedGoal() {
        val week =
            List(5) { cappedDietDay(LocalDate(2026, 11, 16 + it), 2_200.0, deficitKcal = 0.0) } +
                cappedDietDay(LocalDate(2026, 11, 21), 4_700.0, deficitKcal = 0.0)

        val result =
            adjustedEnergyGoal(
                selectedDate = sunday,
                calculationDate = sunday,
                baseEnergyGoalKcal = 2_200.0,
                dailyEnergyDeficitKcal = 0.0,
                previousDays = week,
                maxEnergyDeficitKcal = 800.0,
            )

        assertEquals(-300.0, result.energyGoalKcal)
        assertEquals(0.0, result.uncaughtBalanceKcal)
    }

    private val thursday = LocalDate(2026, 11, 19)

    private fun thursdayDietGoal(
        consumedMondayToWednesday: Double,
        minEnergyDeficitKcal: Double?,
        maxEnergyDeficitKcal: Double? = null,
        deficitKcal: Double = 250.0,
        plannedFutureDays: List<GoalEnergyOptimizationDay> = emptyList(),
        weeklyBalancingEnabled: Boolean = true,
    ): Double =
        adjustedEnergyGoalKcal(
            selectedDate = thursday,
            calculationDate = thursday,
            baseEnergyGoalKcal = 2_200.0,
            dailyEnergyDeficitKcal = deficitKcal,
            previousDays =
                List(3) {
                    cappedDietDay(
                        LocalDate(2026, 11, 16 + it),
                        consumedMondayToWednesday,
                        deficitKcal = deficitKcal,
                    )
                },
            plannedFutureDays = plannedFutureDays,
            weeklyBalancingEnabled = weeklyBalancingEnabled,
            maxEnergyDeficitKcal = maxEnergyDeficitKcal,
            minEnergyDeficitKcal = minEnergyDeficitKcal,
        )

    @Test
    fun minEnergyDeficitStillAsksForSavingsWhenTheWeekIsFarAhead() {
        assertEquals(2_075.0, thursdayDietGoal(1_200.0, minEnergyDeficitKcal = 125.0))
    }

    @Test
    fun withoutMinEnergyDeficitSavingsRaiseTheDietGoalToTheNormalGoal() {
        assertEquals(2_200.0, thursdayDietGoal(1_200.0, minEnergyDeficitKcal = null))
    }

    @Test
    fun minEnergyDeficitLeavesSmallSavingsUntouched() {
        // 3 x 80 kcal ahead, spread over four days: 1950 + 60.
        assertEquals(2_010.0, thursdayDietGoal(1_870.0, minEnergyDeficitKcal = 125.0))
    }

    @Test
    fun minEnergyDeficitAboveTheDietDeficitKeepsThePlainDietTarget() {
        assertEquals(1_950.0, thursdayDietGoal(1_200.0, minEnergyDeficitKcal = 400.0))
        assertEquals(1_950.0, thursdayDietGoal(1_950.0, minEnergyDeficitKcal = 400.0))
    }

    @Test
    fun minEnergyDeficitDoesNotChangeTheCappedCatchUp() {
        assertEquals(
            1_700.0,
            thursdayDietGoal(
                3_200.0,
                minEnergyDeficitKcal = 125.0,
                maxEnergyDeficitKcal = 500.0,
            ),
        )
    }

    @Test
    fun minEnergyDeficitLeavesLockedDaysAndUnbalancedWeeksAtThePlainDietTarget() {
        val lockedThursday =
            cappedDietDay(thursday, 0.0, deficitKcal = 250.0).copy(lockedSurplusKcal = 500.0)

        assertEquals(
            1_950.0,
            thursdayDietGoal(
                1_200.0,
                minEnergyDeficitKcal = 125.0,
                plannedFutureDays = listOf(lockedThursday),
            ),
        )
        assertEquals(
            1_950.0,
            thursdayDietGoal(
                1_200.0,
                minEnergyDeficitKcal = 125.0,
                weeklyBalancingEnabled = false,
            ),
        )
    }

    @Test
    fun minEnergyDeficitNeverLowersTheOptimizedGoal() {
        assertEquals(
            2_200.0,
            thursdayDietGoal(1_200.0, minEnergyDeficitKcal = 125.0, deficitKcal = 0.0),
        )
    }
}
