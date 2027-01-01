package com.maksimowiczm.foodyou.settings.domain.entity

import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferences
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

data class Settings(
    val lastRememberedVersion: String?,
    val hidePreviewDialog: Boolean,
    val showTranslationWarning: Boolean,
    val nutrientsOrder: List<NutrientsOrder>,
    val secureScreen: Boolean,
    val homeCardOrder: List<HomeCard>,
    val supplementalGoalsEnabled: Boolean = true,
    val goalCardModeSwitchingEnabled: Boolean = true,
    val goalDisplayMode: GoalDisplayMode,
    val dietEnergyDeficitKcal: Double?,
    val dietEnergyDeficitOverride: DietEnergyDeficitOverride? = null,
    /**
     * How far, at most, the weekly balancing lowers the diet goal below the normal goal; null lets it
     * catch up the whole week's balance however low the goal gets. Only the diet goal is capped.
     */
    val maxEnergyDeficitKcal: Double? = DEFAULT_MAX_ENERGY_DEFICIT_KCAL,
    /**
     * How far, at least, the diet goal stays below the normal goal when the week is ahead of the
     * diet; null lets the savings raise it up to the normal goal. Only the diet goal is affected.
     */
    val minEnergyDeficitKcal: Double? = null,
    val onboardingFinished: Boolean,
    val energyFormat: EnergyFormat,
    val appLaunchInfo: AppLaunchInfo,
    val stepsCaloriesPerStepKcal: Double?,
    val dailyStepGoal: Int? = null,
    val healthConnectStepsEnabled: Boolean,
    val healthConnectWeightEnabled: Boolean = false,
    val healthConnectStepsLastSyncedEpochSeconds: Long?,
    val healthConnectStepsLastFullSyncEpochDay: Long? = null,
    val healthConnectStepsLastFullSyncTimeZoneId: String? = null,
    val healthConnectWeightLastSyncedEpochSeconds: Long? = null,
    val healthConnectWeightBackfillBeforeEpochSeconds: Long? = null,
    val healthConnectWeightBackfillComplete: Boolean = false,
    val homeSyncHealthConnectEnabled: Boolean = true,
    val homeSyncFddbDiaryEnabled: Boolean = false,
    val fddbDiarySyncLastImported: Int? = null,
    val fddbDiarySyncLastSkipped: Int? = null,
    val fddbDiarySyncLastFailed: Int? = null,
    val fddbDiarySyncLastErrorMessage: String? = null,
    val fddbDiarySyncLastAttemptEpochSeconds: Long? = null,
    val fddbProductSyncLastAttemptEpochSeconds: Long? = null,
    val fddbProductSyncMode: FddbProductSyncMode = FddbProductSyncMode.WithManualFddbSync,
    val fddbProductSyncManualFrequency: FddbProductSyncManualFrequency =
        FddbProductSyncManualFrequency.EveryThirdSync,
    val fddbProductSyncManualTriggerCount: Int = 0,
    val pendingProductPhotoQuality: PendingProductPhotoQuality = PendingProductPhotoQuality.Balanced,
    val crosstrainerCalorieDiscountPercent: Double = 0.0,
    val workoutStrengthDaysPerWeek: Int = 4,
    val workoutStrengthDayMinSets: Int = 1,
    val workoutCardioGoalEnabled: Boolean = false,
    val workoutCardioDaysPerWeek: Int = 3,
    val workoutCardioMinMinutes: Int = 10,
    val todayEnergyGoalAdjustment: TodayEnergyGoalAdjustment? = null,
    val defaultLockedDaySurplusKcal: Double = DEFAULT_LOCKED_DAY_SURPLUS_KCAL,
    val lockedDaySurpluses: List<LockedDaySurplus> = emptyList(),
    /**
     * The surplus each week took over from the week before, as it was applied to the diet goal. The
     * following week needs it to tell a caught-up old surplus from savings of its own.
     */
    val dietCarryOvers: List<WeekDietCarryOver> = emptyList(),
    /** The Monday of the week whose carried-over surplus the user dropped; null when none is. */
    val droppedDietCarryOverWeekStart: LocalDate? = null,
    val quickCaptureAggregateSameFoods: Boolean = false,
    val foodEntryAmountPickerStyle: FoodEntryAmountPickerStyle =
        FoodEntryAmountPickerStyle.PortionList,
    val weeklyDetailsStyle: WeeklyDetailsStyle = WeeklyDetailsStyle.DifferenceBars,
    val weeklyChartEnabled: Boolean = true,
    /** The calorie card's ring size, in percent of its size fitted to the card. */
    val goalGaugeSizePercent: Int = DEFAULT_GOAL_GAUGE_SIZE_PERCENT,
    /** The calorie card's ring line width, in percent of its normal width. */
    val goalGaugeStrokeWidthPercent: Int = DEFAULT_GOAL_GAUGE_STROKE_WIDTH_PERCENT,
    /**
     * The least distance, in degrees of the ring's sweep, between goal markers on the calorie ring
     * and between a goal marker and the ring's end.
     */
    val goalGaugeMarkerGapDegrees: Int = DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES,
    /** The same distance on the gauge widget's ring, set apart since the widget is laid out apart. */
    val widgetGaugeMarkerGapDegrees: Int = DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES,
    /** The diet goal's label in the calorie ring's opening, in percent of its normal size. */
    val goalGaugeDietLabelSizePercent: Int = DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT,
    /** The same label's size on the gauge widget, set apart since the widget is smaller. */
    val widgetGaugeDietLabelSizePercent: Int = DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT,
    /** How a goal off the calorie ring is marked on the ring's end cap, on the card and widget. */
    val goalGaugeCapMarkerStyle: GoalGaugeCapMarkerStyle = GoalGaugeCapMarkerStyle.Teardrop,
    /** Whether a day's calorie goal is adjusted so the week's goal can still be met. */
    val weeklyGoalBalancing: WeeklyGoalBalancing = WeeklyGoalBalancing.Enabled,
    /** Whether the optimized calorie goal is offered at all; the diet goal does not depend on it. */
    val optimizedGoalEnabled: Boolean = true,
) : UserPreferences

/**
 * Whether the diet and optimized calorie goals balance the week: a day over its goal lowers the
 * goals of the week's remaining days, a day under it raises them.
 */
sealed interface WeeklyGoalBalancing {
    data object Enabled : WeeklyGoalBalancing

    /** Off for the week starting on [weekStart], a Monday; on again from the next week. */
    data class PausedForWeek(val weekStart: LocalDate) : WeeklyGoalBalancing

    data object Disabled : WeeklyGoalBalancing

    companion object {
        /** Pauses the balancing for [date]'s week. */
        fun pausedForWeekOf(date: LocalDate): WeeklyGoalBalancing =
            PausedForWeek(date.mondayOfWeek())
    }
}

/** Whether the goals of [date]'s week are balanced over the week. */
fun Settings.weeklyGoalBalancingEnabled(date: LocalDate): Boolean =
    when (val balancing = weeklyGoalBalancing) {
        WeeklyGoalBalancing.Enabled -> true
        WeeklyGoalBalancing.Disabled -> false
        is WeeklyGoalBalancing.PausedForWeek -> balancing.weekStart != date.mondayOfWeek()
    }

/** Whether [weeklyGoalBalancing] is paused for [date]'s week alone. */
fun Settings.weeklyGoalBalancingPausedForWeekOf(date: LocalDate): Boolean =
    (weeklyGoalBalancing as? WeeklyGoalBalancing.PausedForWeek)?.weekStart == date.mondayOfWeek()

private fun LocalDate.mondayOfWeek(): LocalDate = minus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

/**
 * The marker on the calorie ring's end cap for a goal off the ring: at or below zero on the start
 * cap, above the ring's own goal on the end cap. Each points or reads past the ring's end, so the
 * ring keeps its symmetric outline.
 */
enum class GoalGaugeCapMarkerStyle {
    /** A dot drawn out into a tip that points past the end. */
    Teardrop,

    /** A diamond with a corner pointing past the end. */
    Diamond,

    /** A colored arc closing around the ring's cap, with no dot of its own. */
    Bracket,

    /** A dot with a minus sign on the start cap and a plus sign on the end cap. */
    Sign,
}

const val DEFAULT_GOAL_GAUGE_SIZE_PERCENT = 100

val GOAL_GAUGE_SIZE_PERCENT_RANGE = 80..120

const val GOAL_GAUGE_SIZE_PERCENT_STEP = 5

const val DEFAULT_GOAL_GAUGE_STROKE_WIDTH_PERCENT = 100

val GOAL_GAUGE_STROKE_WIDTH_PERCENT_RANGE = 50..200

const val GOAL_GAUGE_STROKE_WIDTH_PERCENT_STEP = 10

const val DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES = 20

val GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE = 0..45

const val GOAL_GAUGE_MARKER_GAP_DEGREES_STEP = 5

const val DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT = 100

val GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE = 70..150

const val GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_STEP = 10

data class LockedDaySurplus(val date: LocalDate, val surplusKcal: Double)

const val DEFAULT_LOCKED_DAY_SURPLUS_KCAL = 500.0

/** A 500-600 kcal diet deficit plus a moderate catch-up of a day over the goal. */
const val DEFAULT_MAX_ENERGY_DEFICIT_KCAL = 800.0

/** Suggested when the user turns the minimum deficit on; it is off by default. */
const val DEFAULT_MIN_ENERGY_DEFICIT_KCAL = 125.0

fun Settings.lockedDaySurplus(date: LocalDate): LockedDaySurplus? =
    lockedDaySurpluses.firstOrNull { it.date == date }

/** The surplus over the diet target the week starting on [weekStart] took over; always positive. */
data class WeekDietCarryOver(val weekStart: LocalDate, val kcal: Double)

/** The surplus [date]'s week took over from the week before; 0 when there was none. */
fun Settings.dietCarryOverKcal(date: LocalDate): Double {
    val weekStart = date.mondayOfWeek()
    return dietCarryOvers.firstOrNull { it.weekStart == weekStart }?.kcal ?: 0.0
}

/** Records [kcal] as the surplus the week starting on [weekStart] took over. */
fun Settings.withDietCarryOver(weekStart: LocalDate, kcal: Double): Settings =
    copy(
        dietCarryOvers =
            dietCarryOvers
                .filterNot { it.weekStart == weekStart }
                .plus(listOf(WeekDietCarryOver(weekStart, kcal)).filter { it.kcal > 0.0 })
                .sortedBy { it.weekStart }
    )

data class TodayEnergyGoalAdjustment(
    val date: LocalDate,
    val reductionKcal: Double,
)

fun Settings.effectiveTodayEnergyGoalAdjustment(
    selectedDate: LocalDate,
    today: LocalDate,
): TodayEnergyGoalAdjustment? =
    todayEnergyGoalAdjustment?.takeIf {
        selectedDate == today && it.date == today && it.reductionKcal > 0.0
    }

data class DietEnergyDeficitOverride(
    val energyDeficitKcal: Double,
    val startDate: LocalDate,
    val endDate: LocalDate,
)

fun Settings.effectiveDietEnergyDeficitKcal(date: LocalDate): Double? =
    dietEnergyDeficitOverride
        ?.takeIf { date >= it.startDate && date <= it.endDate }
        ?.energyDeficitKcal
        ?.takeIf { it > 0.0 }
        ?: dietEnergyDeficitKcal?.takeIf { it > 0.0 }

data class FddbDiarySyncStatus(
    val imported: Int,
    val skipped: Int,
    val failed: Int,
    val errorMessage: String?,
    val attemptEpochSeconds: Long?,
) {
    val hasFailure: Boolean
        get() = failed > 0 || errorMessage != null
}

fun Settings.fddbDiarySyncStatus(): FddbDiarySyncStatus? {
    if (
        fddbDiarySyncLastImported == null &&
            fddbDiarySyncLastSkipped == null &&
            fddbDiarySyncLastFailed == null &&
            fddbDiarySyncLastErrorMessage == null &&
            fddbDiarySyncLastAttemptEpochSeconds == null
    ) {
        return null
    }

    return FddbDiarySyncStatus(
        imported = fddbDiarySyncLastImported ?: 0,
        skipped = fddbDiarySyncLastSkipped ?: 0,
        failed = fddbDiarySyncLastFailed ?: 0,
        errorMessage = fddbDiarySyncLastErrorMessage,
        attemptEpochSeconds = fddbDiarySyncLastAttemptEpochSeconds,
    )
}

enum class GoalDisplayMode {
    Normal,
    Optimized,
    Diet,
}

/** Layout of the amount input on the food entry screen. */
enum class FoodEntryAmountPickerStyle {
    /** Amount field with a unit dropdown and suggestion chips below the save button. */
    Classic,

    /** Amount field followed by a selectable list of portions and units. */
    PortionList,
}

/** How the days are listed in the expanded weekly goals details. */
enum class WeeklyDetailsStyle {
    /** Goal, consumed, difference and percent columns per day. */
    Table,

    /** One bar per day that grows left of a center line below the goal and right above it. */
    DifferenceBars,
}

enum class PendingProductPhotoQuality {
    Fast,
    Balanced,
    High,
}

enum class FddbProductSyncMode {
    WithManualFddbSync,
    Disabled,
}

enum class FddbProductSyncManualFrequency {
    EverySync,
    EveryThirdSync,
}
