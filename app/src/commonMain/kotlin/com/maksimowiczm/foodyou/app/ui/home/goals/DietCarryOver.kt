package com.maksimowiczm.foodyou.app.ui.home.goals

import com.maksimowiczm.foodyou.activity.domain.repository.ActivityRepository
import com.maksimowiczm.foodyou.common.domain.food.NutritionFactsField
import com.maksimowiczm.foodyou.fooddiary.domain.usecase.ObserveDiaryMealsUseCase
import com.maksimowiczm.foodyou.goals.domain.repository.GoalsRepository
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import com.maksimowiczm.foodyou.settings.domain.entity.dietCarryOverKcal
import com.maksimowiczm.foodyou.settings.domain.entity.effectiveDietEnergyDeficitKcal
import com.maksimowiczm.foodyou.settings.domain.entity.lockedDaySurplus
import com.maksimowiczm.foodyou.settings.domain.entity.weeklyGoalBalancingEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * The surplus the week starting on [weekStart] takes over from the week before.
 *
 * @param kcal The surplus over the diet target that week left open; 0 when there is none.
 * @param dropped Whether the user dropped it, so the week starts at zero.
 */
internal data class DietCarryOver(
    val weekStart: LocalDate,
    val kcal: Double,
    val dropped: Boolean = false,
) {
    val effectiveKcal: Double
        get() = if (dropped) 0.0 else kcal
}

/**
 * The surplus a finished week passes on to the next one. Every surplus gets a single following week:
 *
 * The week's savings first pay off [openingCarryOverKcal], which the week took over itself. What
 * they leave of it expires, so it never moves on. Only the remaining savings count against the
 * week's own surplus, and only what is left of that surplus is passed on. Savings never are.
 *
 * Paying the old surplus first matters for a surplus late in the week: catching up last Sunday's
 * surplus must not count as having saved for this Sunday's.
 */
internal fun dietCarryOverKcal(
    weekDays: List<GoalEnergyOptimizationDay>,
    openingCarryOverKcal: Double,
): Double {
    val balances = weekDays.map { it.dietBalanceKcal(defaultDietEnergyDeficitKcal = 0.0) }
    val surplus = balances.sumOf { it.coerceAtLeast(0.0) }
    val savings = balances.sumOf { (-it).coerceAtLeast(0.0) }
    val paidOff = minOf(openingCarryOverKcal.coerceAtLeast(0.0), savings)
    return (surplus - (savings - paidOff)).coerceAtLeast(0.0)
}

/** Works out the running week's [DietCarryOver] from the days of the week before. */
internal class DietCarryOverSource(
    private val observeDiaryMealsUseCase: ObserveDiaryMealsUseCase,
    private val goalsRepository: GoalsRepository,
    private val activityRepository: ActivityRepository,
) {
    fun observe(today: LocalDate, settings: Settings): Flow<DietCarryOver> {
        val weekStart = today.startOfWeek()
        val previousWeekStart = weekStart.minus(7, DateTimeUnit.DAY)
        val applies =
            (settings.effectiveDietEnergyDeficitKcal(today) ?: 0.0) > 0.0 &&
                settings.weeklyGoalBalancingEnabled(today) &&
                // A week the user took out of the balancing leaves nothing to catch up either.
                settings.weeklyGoalBalancingEnabled(previousWeekStart)
        if (!applies) return flowOf(DietCarryOver(weekStart = weekStart, kcal = 0.0))

        return combine(
            List(7) { observeDay(previousWeekStart.plus(it, DateTimeUnit.DAY), settings) }
        ) { days ->
            DietCarryOver(
                weekStart = weekStart,
                kcal =
                    dietCarryOverKcal(
                        weekDays = days.toList(),
                        openingCarryOverKcal = settings.dietCarryOverKcal(previousWeekStart),
                    ),
                dropped = settings.droppedDietCarryOverWeekStart == weekStart,
            )
        }
    }

    private fun observeDay(
        date: LocalDate,
        settings: Settings,
    ): Flow<GoalEnergyOptimizationDay> =
        combine(
            observeDiaryMealsUseCase.observeNutritionFacts(date),
            goalsRepository.observeDailyGoals(date),
            activityRepository.observeDailySummary(date, settings.stepsCaloriesPerStepKcal),
        ) { facts, goal, activity ->
            GoalEnergyOptimizationDay(
                date = date,
                consumedEnergyKcal = facts.energy.value ?: 0.0,
                baseEnergyGoalKcal = goal[NutritionFactsField.Energy],
                burnedEnergyKcal = activity.totalEnergyKcal,
                dietEnergyDeficitKcal = settings.effectiveDietEnergyDeficitKcal(date) ?: 0.0,
                lockedSurplusKcal = settings.lockedDaySurplus(date)?.surplusKcal,
            )
        }
}
