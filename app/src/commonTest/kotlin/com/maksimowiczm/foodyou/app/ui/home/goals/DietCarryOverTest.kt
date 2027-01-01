package com.maksimowiczm.foodyou.app.ui.home.goals

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

class DietCarryOverTest {
    private val monday = LocalDate(2026, 11, 16)

    /** A day that ends [balanceKcal] above (or, negative, below) its diet target of 1700 kcal. */
    private fun day(date: LocalDate, balanceKcal: Double) =
        GoalEnergyOptimizationDay(
            date = date,
            consumedEnergyKcal = BASE - DEFICIT + balanceKcal,
            baseEnergyGoalKcal = BASE,
            burnedEnergyKcal = 0.0,
            dietEnergyDeficitKcal = DEFICIT,
        )

    private fun week(vararg balancesKcal: Double, start: LocalDate = monday) =
        balancesKcal.mapIndexed { index, balance ->
            day(start.plus(index, DateTimeUnit.DAY), balance)
        }

    private fun goal(
        date: LocalDate,
        previousDays: List<GoalEnergyOptimizationDay>,
        carriedOverKcal: Double,
    ) =
        adjustedEnergyGoal(
            selectedDate = date,
            calculationDate = date,
            baseEnergyGoalKcal = BASE,
            dailyEnergyDeficitKcal = DEFICIT,
            previousDays = previousDays,
            maxEnergyDeficitKcal = CAP,
            carriedOverKcal = carriedOverKcal,
        )

    /**
     * Lives a week exactly on the shown diet goal. With [sundaySurplusKcal], Sunday ends that far
     * above the plain diet target instead, like a locked day.
     */
    private fun weekOnGoal(
        start: LocalDate,
        carriedOverKcal: Double,
        sundaySurplusKcal: Double? = null,
    ): List<GoalEnergyOptimizationDay> =
        (0..6).fold(emptyList()) { days, index ->
            val date = start.plus(index, DateTimeUnit.DAY)
            val goalBalance =
                goal(date, days, carriedOverKcal).energyGoalKcal - (BASE - DEFICIT)
            days + day(date, sundaySurplusKcal?.takeIf { index == 6 } ?: goalBalance)
        }

    @Test
    fun aSundaySurplusMovesOnCompletely() {
        val carryOver = dietCarryOverKcal(week(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1_500.0), 0.0)

        assertEquals(1_500.0, carryOver)
    }

    @Test
    fun aLockedDayMovesItsSurplusAndTheMissedDeficitOn() {
        val days =
            week(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0).dropLast(1) +
                day(LocalDate(2026, 11, 22), 0.0).copy(lockedSurplusKcal = 1_000.0)

        assertEquals(1_500.0, dietCarryOverKcal(days, 0.0))
    }

    @Test
    fun savingsNeverMoveOn() {
        assertEquals(0.0, dietCarryOverKcal(week(-300.0, -200.0, 100.0), 0.0))
        assertEquals(0.0, dietCarryOverKcal(week(-300.0, -200.0, 100.0), 200.0))
    }

    @Test
    fun savingsOfTheSameWeekReduceItsOwnSurplus() {
        assertEquals(900.0, dietCarryOverKcal(week(-300.0, -300.0, 1_500.0), 0.0))
    }

    @Test
    fun catchingUpTheOldSurplusDoesNotCountAgainstANewOne() {
        val days = week(-250.0, -250.0, -250.0, -250.0, -250.0, -250.0, 1_500.0)

        assertEquals(1_500.0, dietCarryOverKcal(days, openingCarryOverKcal = 1_500.0))
    }

    @Test
    fun savingsBeyondTheOldSurplusReduceTheNewOne() {
        val days = week(-250.0, -250.0, -250.0, -250.0, -250.0, -250.0, 1_500.0)

        assertEquals(500.0, dietCarryOverKcal(days, openingCarryOverKcal = 500.0))
    }

    @Test
    fun whatStaysOpenOfTheOldSurplusExpires() {
        assertEquals(
            0.0,
            dietCarryOverKcal(week(-300.0, -300.0), openingCarryOverKcal = 1_500.0),
        )
        // 900 of the old surplus are still open, but only Sunday's new 1500 move on.
        assertEquals(
            1_500.0,
            dietCarryOverKcal(week(-300.0, -300.0, 1_500.0), openingCarryOverKcal = 1_500.0),
        )
    }

    @Test
    fun theCarriedOverSurplusIsSpreadOverTheWholeWeek() {
        val result = goal(monday, previousDays = emptyList(), carriedOverKcal = 1_400.0)

        assertEquals(BASE - DEFICIT - 200.0, result.energyGoalKcal)
        assertEquals(0.0, result.uncaughtBalanceKcal)
    }

    @Test
    fun theMaximumDeficitStillLimitsTheGoal() {
        val result = goal(monday, previousDays = emptyList(), carriedOverKcal = 5_000.0)

        assertEquals(BASE - CAP, result.energyGoalKcal)
        // 7 x 300 fit into the week, the rest of the old surplus expires.
        assertEquals(2_900.0, result.uncaughtBalanceKcal, absoluteTolerance = 0.001)
        assertEquals(2_900.0, result.expiringCarryOverKcal, absoluteTolerance = 0.001)
    }

    @Test
    fun theCarriedOverSurplusOnlyAffectsTheDietGoal() {
        val optimized =
            adjustedEnergyGoal(
                selectedDate = monday,
                calculationDate = monday,
                baseEnergyGoalKcal = BASE,
                dailyEnergyDeficitKcal = 0.0,
                previousDays = emptyList(),
                carriedOverKcal = 1_400.0,
            )

        assertEquals(BASE, optimized.energyGoalKcal)
    }

    @Test
    fun aSurplusOnEverySundayIsCaughtUpInItsOwnWeekEachTime() {
        var carriedOver = 0.0
        repeat(20) { index ->
            val start = monday.plus(index * 7, DateTimeUnit.DAY)
            val days = weekOnGoal(start, carriedOver, sundaySurplusKcal = 1_500.0)
            carriedOver = dietCarryOverKcal(days, carriedOver)
            assertEquals(1_500.0, carriedOver, absoluteTolerance = 0.001)
        }

        val quietWeek = weekOnGoal(monday.plus(140, DateTimeUnit.DAY), carriedOver)
        assertEquals(0.0, dietCarryOverKcal(quietWeek, carriedOver), absoluteTolerance = 0.001)
    }

    @Test
    fun aHugeSurplusLowersOnlyTheFollowingWeek() {
        val followingWeek = weekOnGoal(monday, carriedOverKcal = 9_000.0)
        val nextCarryOver = dietCarryOverKcal(followingWeek, openingCarryOverKcal = 9_000.0)

        assertEquals(List(7) { BASE - CAP }, followingWeek.map { it.consumedEnergyKcal })
        assertEquals(0.0, nextCarryOver)
        assertEquals(
            BASE - DEFICIT,
            goal(monday.plus(7, DateTimeUnit.DAY), emptyList(), nextCarryOver).energyGoalKcal,
        )
    }

    @Test
    fun theAnnouncedRestIsWhatReallyMovesOnAndExpires() {
        val carriedOver = 2_500.0
        val untilSaturday = week(-100.0, -100.0, -100.0, -100.0, -100.0, 2_000.0)
        val sunday = LocalDate(2026, 11, 22)
        val result = goal(sunday, untilSaturday, carriedOver)
        val finishedWeek = untilSaturday + day(sunday, result.energyGoalKcal - (BASE - DEFICIT))

        // 500 + 300 of the old 2500 are caught up; Saturday's 2000 are new and move on.
        assertEquals(1_700.0, result.expiringCarryOverKcal)
        assertEquals(2_000.0, result.uncaughtBalanceKcal - result.expiringCarryOverKcal)
        assertEquals(2_000.0, dietCarryOverKcal(finishedWeek, carriedOver))
    }

    private companion object {
        const val BASE = 2_200.0
        const val DEFICIT = 500.0
        const val CAP = 800.0
    }
}
