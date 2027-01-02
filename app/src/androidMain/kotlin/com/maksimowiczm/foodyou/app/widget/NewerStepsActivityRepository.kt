package com.maksimowiczm.foodyou.app.widget

import com.maksimowiczm.foodyou.activity.RecentSteps
import com.maksimowiczm.foodyou.activity.domain.entity.DailyActivitySummary
import com.maksimowiczm.foodyou.activity.domain.repository.ActivityRepository
import com.maksimowiczm.foodyou.activity.domain.usecase.calculateStepEnergyKcal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Lets the widgets calculate with automatically read [steps] the database does not know. A day that
 * was synced after they were read keeps its synced steps.
 */
internal class NewerStepsActivityRepository(
    private val repository: ActivityRepository,
    private val steps: RecentSteps,
) : ActivityRepository by repository {

    override fun observeDailySummary(
        date: LocalDate,
        kcalPerStep: Double?,
    ): Flow<DailyActivitySummary> {
        val summary = repository.observeDailySummary(date, kcalPerStep)
        val countedSteps =
            when (date) {
                steps.date -> steps.countedSteps
                steps.date.minus(1, DateTimeUnit.DAY) -> steps.previousDayCountedSteps
                else -> return summary
            }
        return summary.map { synced ->
            if (synced.stepsSyncedAt?.let { it >= steps.readAt } == true) return@map synced
            val stepEnergyKcal = calculateStepEnergyKcal(countedSteps, kcalPerStep)
            synced.copy(
                countedSteps = countedSteps,
                stepEnergyKcal = stepEnergyKcal,
                totalEnergyKcal = synced.totalEnergyKcal - synced.stepEnergyKcal + stepEnergyKcal,
                stepsSyncedAt = steps.readAt,
            )
        }
    }
}
