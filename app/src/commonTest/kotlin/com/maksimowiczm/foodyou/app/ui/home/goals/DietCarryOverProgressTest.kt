package com.maksimowiczm.foodyou.app.ui.home.goals

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

class DietCarryOverProgressTest {
    private val monday = LocalDate(2026, 12, 28)

    /** The week's days from Monday on, each ending [balancesKcal] above its diet target of 1800. */
    private fun week(vararg balancesKcal: Double) =
        balancesKcal.mapIndexed { index, balance ->
            emptyDay(index).copy(consumedEnergyKcal = BASE + BURNED - DEFICIT + balance)
        }

    private fun emptyDay(index: Int) =
        GoalEnergyOptimizationDay(
            date = monday.plus(index, DateTimeUnit.DAY),
            consumedEnergyKcal = 0.0,
            baseEnergyGoalKcal = BASE,
            burnedEnergyKcal = BURNED,
            dietEnergyDeficitKcal = DEFICIT,
        )

    /** The week after [finishedDays], with [todayDay] running and [plannedDays] after it. */
    private fun progress(
        finishedDays: List<GoalEnergyOptimizationDay>,
        openingKcal: Double = 1_500.0,
        todayDay: GoalEnergyOptimizationDay = emptyDay(finishedDays.size),
        plannedDays: List<GoalEnergyOptimizationDay> =
            (finishedDays.size + 1..6).map(::emptyDay),
    ) =
        dietCarryOverProgress(
            today = assertNotNull(todayDay.date),
            weekDays = finishedDays + todayDay,
            plannedFutureDays = plannedDays,
            openingCarryOverKcal = openingKcal,
            maxEnergyDeficitKcal = CAP,
            minEnergyDeficitKcal = null,
        )

    private fun DietCarryOverProgress.openPerDay() =
        days.map { it.openCarryOverKcal to it.openWeekSurplusKcal }

    @Test
    fun savingsPayOffTheOldSurplusBeforeTheNewOne() {
        val progress = progress(week(-370.0, -410.0, 740.0, -350.0))

        assertEquals(370, progress.openKcal)
        assertEquals(740, progress.weekBalanceKcal)
        assertEquals(
            listOf(1_130 to 0, 720 to 0, 720 to 740, 370 to 740, 0 to 740, 0 to 370, 0 to 0),
            progress.openPerDay(),
        )
        assertEquals(listOf(null, null, null, null, 1_430, 1_430, 1_430), progress.days.map { it.goalKcal })
        assertEquals(List(4) { false } + List(3) { true }, progress.days.map { it.planned })
        assertEquals(
            DietCarryOverGoal(
                goalKcal = 1_430,
                plainGoalKcal = 1_800,
                withoutCarryOverKcal = 1_930,
                limitedToDeficitKcal = null,
            ),
            progress.goal,
        )
    }

    @Test
    fun theMaximumDeficitLeavesARestThatExpiresAndOneThatMovesOn() {
        val progress = progress(week(-100.0, 600.0, 0.0, -200.0, 100.0))

        assertEquals(1_200, progress.openKcal)
        assertEquals(700, progress.weekBalanceKcal)
        assertEquals(400 to 700, progress.openPerDay().last())
        assertEquals(1_400, progress.goal?.goalKcal)
        assertEquals(1_600, progress.goal?.withoutCarryOverKcal)
        assertEquals(900, progress.goal?.limitedToDeficitKcal)
    }

    @Test
    fun savingsBeyondTheOldSurplusPutTheWeekAhead() {
        val progress = progress(week(-370.0, -410.0, -420.0, -450.0))

        assertEquals(0, progress.openKcal)
        assertEquals(-150, progress.weekBalanceKcal)
        assertEquals(listOf(1_130, 720, 300, 0, 0, 0, 0), progress.days.map { it.openCarryOverKcal })
        assertEquals(1_850, progress.goal?.goalKcal)
    }

    @Test
    fun theFirstDayOfTheWeekStillHasEverythingOpen() {
        val progress = progress(emptyList(), openingKcal = 1_400.0)

        assertEquals(1_400, progress.openKcal)
        assertEquals(0, progress.weekBalanceKcal)
        assertEquals(
            listOf(1_200, 1_000, 800, 600, 400, 200, 0),
            progress.days.map { it.openCarryOverKcal },
        )
    }

    @Test
    fun todayAboveItsGoalCountsAsLoggedAndTheRestOfTheWeekCatchesUp() {
        val finished = week(-370.0, -410.0, 740.0, -350.0)
        val progress = progress(finished, todayDay = week(0.0, 0.0, 0.0, 0.0, 90.0).last())
        val today = progress.days[4]

        assertNull(today.goalKcal)
        assertEquals(90, today.balanceKcal)
        // Today's goal stays the one of the goals card; only the days after it get lower.
        assertEquals(1_430, progress.goal?.goalKcal)
        assertEquals(listOf(1_400, 1_400), progress.days.drop(5).map { it.goalKcal })
        assertEquals(0 to 400, progress.openPerDay().last())
    }

    @Test
    fun aLockedDayAheadKeepsItsSurplus() {
        val locked = emptyDay(6).copy(lockedSurplusKcal = 0.0)
        val progress =
            progress(
                week(-300.0, -300.0, -300.0, -300.0),
                openingKcal = 1_200.0,
                plannedDays = listOf(emptyDay(5), locked),
            )

        // The locked Sunday ends 500 over the diet target, which Friday and Saturday save ahead.
        assertEquals(listOf(1_550, 1_550, null), progress.days.drop(4).map { it.goalKcal })
        assertEquals(500, progress.days.last().balanceKcal)
        assertEquals(0 to 0, progress.openPerDay().last())
    }

    @Test
    fun theProjectedRestIsWhatMovesOn() {
        val finished = week(-100.0, 600.0, 0.0, -200.0, 100.0)
        val projected =
            progress(finished).days.drop(5).map { day ->
                emptyDay(0)
                    .copy(
                        date = day.date,
                        consumedEnergyKcal = BURNED + assertNotNull(day.goalKcal),
                    )
            }

        assertEquals(700.0, dietCarryOverKcal(finished + projected, 1_500.0))
    }

    @Test
    fun aFinishedWeekHasNoGoalAndNoPlan() {
        val days = week(-300.0, 0.0, 0.0, 0.0, 0.0, 0.0, 200.0)
        val progress =
            dietCarryOverProgress(
                today = monday.plus(9, DateTimeUnit.DAY),
                weekDays = days,
                plannedFutureDays = emptyList(),
                openingCarryOverKcal = 1_000.0,
                maxEnergyDeficitKcal = CAP,
                minEnergyDeficitKcal = null,
            )

        assertEquals(700, progress.openKcal)
        assertEquals(200, progress.weekBalanceKcal)
        assertNull(progress.goal)
        assertEquals(7, progress.days.count { !it.planned })
    }

    private companion object {
        const val BASE = 2_300.0
        const val BURNED = 150.0
        const val DEFICIT = 500.0
        const val CAP = 900.0
    }
}
