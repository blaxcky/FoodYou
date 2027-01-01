package com.maksimowiczm.foodyou.app.ui.home.goals

import androidx.compose.runtime.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

@Immutable
internal data class DaySummaryModel(
    val energy: Int,
    val burnedEnergy: Int,
    val netEnergy: Int,
    val energyGoal: Int,
    val showEnergyGoalValue: Boolean,
    val goalDisplayMode: GoalDisplayMode,
    val goalDisplaySummaries: List<GoalDisplaySummaryModel>,
    val dietGoalDisplayModeEnabled: Boolean,
    val proteins: Int,
    val proteinsGoal: Int,
    val carbohydrates: Int,
    val carbohydratesGoal: Int,
    val fats: Int,
    val fatsGoal: Int,
    val goalCardModeSwitchingEnabled: Boolean = true,
    val supplementalGoalsEnabled: Boolean = true,
    val optimizedGoalEnabled: Boolean = true,
    val todayEnergyGoal: Int? = null,
    val todayRemainingEnergy: Int? = null,
    val todayEnergyGoalReductionKcal: Double? = null,
    val todayEnergyGoalEditable: Boolean = false,
    val header: GoalsCardHeaderModel? = null,
)

/** The card's top row: the shown day and the steps counted for it, as in the widget's header. */
@Immutable
internal data class GoalsCardHeaderModel(
    val date: LocalDate,
    val isToday: Boolean,
    val countedSteps: Long,
)

internal enum class GoalDisplayMode {
    Normal,
    Optimized,
    Diet,
}

@Immutable
internal data class GoalDisplaySummaryModel(
    val mode: GoalDisplayMode,
    val energyGoal: Int,
    val showEnergyGoalValue: Boolean,
    val percentageEnergyGoal: Int = energyGoal,
    /**
     * The week's own surplus the capped diet goal no longer catches up, so it moves on to the next
     * week; null when nothing is left.
     */
    val uncaughtBalanceKcal: Int? = null,
    /** What stays open of the surplus taken over from the week before and expires on Sunday. */
    val expiringCarryOverKcal: Int? = null,
)

@Immutable
internal data class WeekSummaryModel(
    val days: List<WeekDaySummaryModel>,
    val totalEnergy: Int,
    val totalGoal: Int,
    val today: kotlinx.datetime.LocalDate,
    val dietOutlook: WeekDietOutlook? = null,
    val carryOver: WeekCarryOverModel? = null,
)

/**
 * The surplus the shown week took over from the week before.
 *
 * @param dropped Whether the user dropped it; the diet goal then ignores it.
 * @param editable Whether it can be dropped or taken back, which only the running week allows.
 * @param progress How far the week has paid it off; null once it is dropped.
 */
@Immutable
internal data class WeekCarryOverModel(
    val kcal: Int,
    val dropped: Boolean,
    val editable: Boolean,
    val progress: DietCarryOverProgress? = null,
)

/**
 * How far a week has paid off the surplus it took over, see [dietCarryOverProgress].
 *
 * @param openKcal What the finished days leave open of it.
 * @param weekBalanceKcal The week's own open surplus; negative when it is ahead of its diet target.
 *   Savings count here only once the surplus taken over is paid off.
 * @param days The days from Monday on, the remaining ones projected to end on their diet goal.
 * @param goal Today's diet goal; null for a finished week.
 */
@Immutable
internal data class DietCarryOverProgress(
    val openKcal: Int,
    val weekBalanceKcal: Int,
    val days: List<DietCarryOverDay>,
    val goal: DietCarryOverGoal?,
)

/**
 * What is open at the end of one day.
 *
 * @param balanceKcal The day's energy against its diet target; negative below it.
 * @param planned Whether the day is today or still ahead.
 * @param goalKcal The diet goal a planned day is assumed to end on; null when it counts as logged.
 */
@Immutable
internal data class DietCarryOverDay(
    val date: LocalDate,
    val balanceKcal: Int,
    val openCarryOverKcal: Int,
    val openWeekSurplusKcal: Int,
    val planned: Boolean,
    val goalKcal: Int?,
)

/**
 * Today's diet goal and what moves it.
 *
 * @param plainGoalKcal The goal without any balancing.
 * @param withoutCarryOverKcal The goal if the surplus taken over were dropped.
 * @param limitedToDeficitKcal The deficit the goal is capped at; null while it is not.
 */
@Immutable
internal data class DietCarryOverGoal(
    val goalKcal: Int,
    val plainGoalKcal: Int,
    val withoutCarryOverKcal: Int,
    val limitedToDeficitKcal: Int?,
)

/**
 * How the current week ends at best when the capped diet goal can no longer reach the week's diet
 * target.
 *
 * @param bestCaseKcal The week's energy against its normal goals if every remaining day ends on the
 *   capped diet goal; negative for a deficit.
 * @param overDietGoalKcal How far that best case stays above the week's diet target.
 */
@Immutable
internal data class WeekDietOutlook(val bestCaseKcal: Int, val overDietGoalKcal: Int)

@Immutable
internal data class WeekDaySummaryModel(
    val date: kotlinx.datetime.LocalDate,
    val energy: Int,
    val goal: Int,
    val locked: Boolean = false,
    val dietGoalReached: Boolean = false,
) {
    val difference: Int = energy - goal
    val percent: Int =
        if (goal <= 0) 0 else (energy.toFloat() / goal * 100).toInt().coerceAtLeast(0)
}

/** The most recent visible weight measurement, as far as the weekly summary needs it. */
internal sealed interface LatestWeightState {
    data object Loading : LatestWeightState

    data object None : LatestWeightState

    data class Measured(val weightKg: Double, val date: kotlinx.datetime.LocalDate) :
        LatestWeightState
}

/** A measurement younger than this many days is shown next to the weekly weight estimate. */
internal const val RecentWeightMeasurementDays = 7

internal sealed interface WeeklyWeightStatus {
    data class Recent(val weightKg: Double, val daysAgo: Int) : WeeklyWeightStatus

    /** No measurement in the last [RecentWeightMeasurementDays] days; [daysAgo] null if none. */
    data class Stale(val daysAgo: Int?) : WeeklyWeightStatus
}

/** Null while the measurements are still loading. */
internal fun weeklyWeightStatus(
    latestWeight: LatestWeightState,
    today: kotlinx.datetime.LocalDate,
): WeeklyWeightStatus? =
    when (latestWeight) {
        LatestWeightState.Loading -> null
        LatestWeightState.None -> WeeklyWeightStatus.Stale(daysAgo = null)
        is LatestWeightState.Measured -> {
            val daysAgo = latestWeight.date.daysUntil(today).coerceAtLeast(0)
            if (daysAgo < RecentWeightMeasurementDays) {
                WeeklyWeightStatus.Recent(weightKg = latestWeight.weightKg, daysAgo = daysAgo)
            } else {
                WeeklyWeightStatus.Stale(daysAgo = daysAgo)
            }
        }
    }
