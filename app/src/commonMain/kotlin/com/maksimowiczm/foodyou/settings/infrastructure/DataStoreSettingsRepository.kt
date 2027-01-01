package com.maksimowiczm.foodyou.settings.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maksimowiczm.foodyou.common.infrastructure.datastore.AbstractDataStoreUserPreferencesRepository
import com.maksimowiczm.foodyou.common.infrastructure.datastore.set
import com.maksimowiczm.foodyou.settings.domain.entity.AppLaunchInfo
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_LOCKED_DAY_SURPLUS_KCAL
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_MAX_ENERGY_DEFICIT_KCAL
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_SIZE_PERCENT
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_STROKE_WIDTH_PERCENT
import com.maksimowiczm.foodyou.settings.domain.entity.DietEnergyDeficitOverride
import com.maksimowiczm.foodyou.settings.domain.entity.EnergyFormat
import com.maksimowiczm.foodyou.settings.domain.entity.FddbProductSyncManualFrequency
import com.maksimowiczm.foodyou.settings.domain.entity.FddbProductSyncMode
import com.maksimowiczm.foodyou.settings.domain.entity.FoodEntryAmountPickerStyle
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_SIZE_PERCENT_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_STROKE_WIDTH_PERCENT_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GoalDisplayMode
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import com.maksimowiczm.foodyou.settings.domain.entity.WeekDietCarryOver
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyGoalBalancing
import com.maksimowiczm.foodyou.settings.domain.entity.HomeCard
import com.maksimowiczm.foodyou.settings.domain.entity.LockedDaySurplus
import com.maksimowiczm.foodyou.settings.domain.entity.NutrientsOrder
import com.maksimowiczm.foodyou.settings.domain.entity.PendingProductPhotoQuality
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyDetailsStyle
import com.maksimowiczm.foodyou.settings.domain.entity.TodayEnergyGoalAdjustment
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

internal class DataStoreSettingsRepository(dataStore: DataStore<Preferences>) :
    AbstractDataStoreUserPreferencesRepository<Settings>(dataStore) {
    override fun Preferences.toUserPreferences(): Settings =
        Settings(
            lastRememberedVersion = this[SettingsPreferencesKeys.lastRememberedVersion],
            hidePreviewDialog = this[SettingsPreferencesKeys.hidePreviewDialog] ?: false,
            showTranslationWarning = this[SettingsPreferencesKeys.showTranslationWarning] ?: true,
            nutrientsOrder = this.getNutrientsOrder(SettingsPreferencesKeys.nutrientsOrder),
            secureScreen = this[SettingsPreferencesKeys.secureScreen] ?: false,
            homeCardOrder = this.getHomeCardOrder(SettingsPreferencesKeys.homeCardOrder),
            goalCardModeSwitchingEnabled = this[SettingsPreferencesKeys.goalCardModeSwitchingEnabled] ?: true,
            supplementalGoalsEnabled = this[SettingsPreferencesKeys.supplementalGoalsEnabled] ?: true,
            goalDisplayMode = this.getGoalDisplayMode(),
            dietEnergyDeficitKcal = this[SettingsPreferencesKeys.dietEnergyDeficitKcal],
            dietEnergyDeficitOverride = this.getDietEnergyDeficitOverride(),
            maxEnergyDeficitKcal = this.getMaxEnergyDeficitKcal(),
            minEnergyDeficitKcal =
                this[SettingsPreferencesKeys.minEnergyDeficitKcal]?.takeIf {
                    it.isFinite() && it > 0.0
                },
            onboardingFinished = this[SettingsPreferencesKeys.onboardingFinished] ?: false,
            energyFormat = this.getEnergyFormat(SettingsPreferencesKeys.energyFormat),
            appLaunchInfo = this.getAppLaunchInfo(),
            stepsCaloriesPerStepKcal = this[SettingsPreferencesKeys.stepsCaloriesPerStepKcal],
            dailyStepGoal = this[SettingsPreferencesKeys.dailyStepGoal]?.takeIf { it > 0 },
            healthConnectStepsEnabled =
                this[SettingsPreferencesKeys.healthConnectStepsEnabled] ?: false,
            healthConnectWeightEnabled =
                this[SettingsPreferencesKeys.healthConnectWeightEnabled] ?: false,
            healthConnectStepsLastSyncedEpochSeconds =
                this[SettingsPreferencesKeys.healthConnectStepsLastSyncedEpochSeconds],
            healthConnectStepsLastFullSyncEpochDay =
                this[SettingsPreferencesKeys.healthConnectStepsLastFullSyncEpochDay],
            healthConnectStepsLastFullSyncTimeZoneId =
                this[SettingsPreferencesKeys.healthConnectStepsLastFullSyncTimeZoneId],
            healthConnectWeightLastSyncedEpochSeconds =
                this[SettingsPreferencesKeys.healthConnectWeightLastSyncedEpochSeconds],
            healthConnectWeightBackfillBeforeEpochSeconds =
                this[SettingsPreferencesKeys.healthConnectWeightBackfillBeforeEpochSeconds],
            healthConnectWeightBackfillComplete =
                this[SettingsPreferencesKeys.healthConnectWeightBackfillComplete] ?: false,
            homeSyncHealthConnectEnabled =
                this[SettingsPreferencesKeys.homeSyncHealthConnectEnabled] ?: true,
            homeSyncFddbDiaryEnabled =
                this[SettingsPreferencesKeys.homeSyncFddbDiaryEnabled] ?: false,
            fddbDiarySyncLastImported = this[SettingsPreferencesKeys.fddbDiarySyncLastImported],
            fddbDiarySyncLastSkipped = this[SettingsPreferencesKeys.fddbDiarySyncLastSkipped],
            fddbDiarySyncLastFailed = this[SettingsPreferencesKeys.fddbDiarySyncLastFailed],
            fddbDiarySyncLastErrorMessage =
                this[SettingsPreferencesKeys.fddbDiarySyncLastErrorMessage],
            fddbDiarySyncLastAttemptEpochSeconds =
                this[SettingsPreferencesKeys.fddbDiarySyncLastAttemptEpochSeconds],
            fddbProductSyncLastAttemptEpochSeconds =
                this[SettingsPreferencesKeys.fddbProductSyncLastAttemptEpochSeconds],
            fddbProductSyncMode = getFddbProductSyncMode(),
            fddbProductSyncManualFrequency = getFddbProductSyncManualFrequency(),
            fddbProductSyncManualTriggerCount =
                if (hasCurrentFddbProductSyncMode()) {
                    (this[SettingsPreferencesKeys.fddbProductSyncManualTriggerCountV2] ?: 0)
                        .coerceIn(0, 2)
                } else 0,
            pendingProductPhotoQuality = this.getPendingProductPhotoQuality(),
            foodEntryAmountPickerStyle = this.getFoodEntryAmountPickerStyle(),
            weeklyDetailsStyle = this.getWeeklyDetailsStyle(),
            goalGaugeCapMarkerStyle = this.getGoalGaugeCapMarkerStyle(),
            weeklyGoalBalancing = this.getWeeklyGoalBalancing(),
            weeklyChartEnabled = this[SettingsPreferencesKeys.weeklyChartEnabled] ?: true,
            optimizedGoalEnabled = this[SettingsPreferencesKeys.optimizedGoalEnabled] ?: true,
            goalGaugeSizePercent =
                (this[SettingsPreferencesKeys.goalGaugeSizePercent] ?: DEFAULT_GOAL_GAUGE_SIZE_PERCENT)
                    .coerceIn(GOAL_GAUGE_SIZE_PERCENT_RANGE),
            goalGaugeStrokeWidthPercent =
                (this[SettingsPreferencesKeys.goalGaugeStrokeWidthPercent]
                        ?: DEFAULT_GOAL_GAUGE_STROKE_WIDTH_PERCENT)
                    .coerceIn(GOAL_GAUGE_STROKE_WIDTH_PERCENT_RANGE),
            goalGaugeMarkerGapDegrees =
                (this[SettingsPreferencesKeys.goalGaugeMarkerGapDegrees]
                        ?: DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES)
                    .coerceIn(GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE),
            widgetGaugeMarkerGapDegrees =
                (this[SettingsPreferencesKeys.widgetGaugeMarkerGapDegrees]
                        ?: DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES)
                    .coerceIn(GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE),
            goalGaugeDietLabelSizePercent =
                (this[SettingsPreferencesKeys.goalGaugeDietLabelSizePercent]
                        ?: DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT)
                    .coerceIn(GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE),
            widgetGaugeDietLabelSizePercent =
                (this[SettingsPreferencesKeys.widgetGaugeDietLabelSizePercent]
                        ?: DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT)
                    .coerceIn(GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE),
            crosstrainerCalorieDiscountPercent =
                this[SettingsPreferencesKeys.crosstrainerCalorieDiscountPercent] ?: 0.0,
            workoutStrengthDaysPerWeek =
                (this[SettingsPreferencesKeys.workoutStrengthDaysPerWeek] ?: 4).coerceIn(1, 7),
            workoutStrengthDayMinSets =
                (this[SettingsPreferencesKeys.workoutStrengthDayMinSets] ?: 1).coerceIn(1, 20),
            workoutCardioGoalEnabled = this[SettingsPreferencesKeys.workoutCardioGoalEnabled] ?: false,
            workoutCardioDaysPerWeek =
                (this[SettingsPreferencesKeys.workoutCardioDaysPerWeek] ?: 3).coerceIn(1, 7),
            workoutCardioMinMinutes =
                (this[SettingsPreferencesKeys.workoutCardioMinMinutes] ?: 10).coerceIn(1, 240),
            todayEnergyGoalAdjustment = this.getTodayEnergyGoalAdjustment(),
            defaultLockedDaySurplusKcal =
                this[SettingsPreferencesKeys.defaultLockedDaySurplusKcal]
                    ?.takeIf { it.isFinite() && it >= 0.0 }
                    ?: DEFAULT_LOCKED_DAY_SURPLUS_KCAL,
            lockedDaySurpluses = this.getLockedDaySurpluses(),
            dietCarryOvers = this.getDietCarryOvers(),
            droppedDietCarryOverWeekStart =
                this[SettingsPreferencesKeys.droppedDietCarryOverWeekStartEpochDay]?.let {
                    LocalDate.fromEpochDays(it.toInt())
                },
            quickCaptureAggregateSameFoods =
                this[SettingsPreferencesKeys.quickCaptureAggregateSameFoods] ?: false,
        )

    override fun MutablePreferences.applyUserPreferences(updated: Settings) {
        this[SettingsPreferencesKeys.lastRememberedVersion] = updated.lastRememberedVersion
        this[SettingsPreferencesKeys.hidePreviewDialog] = updated.hidePreviewDialog
        this[SettingsPreferencesKeys.showTranslationWarning] = updated.showTranslationWarning
        setNutrientsOrder(SettingsPreferencesKeys.nutrientsOrder, updated.nutrientsOrder)
        this[SettingsPreferencesKeys.secureScreen] = updated.secureScreen
        setHomeCardOrder(SettingsPreferencesKeys.homeCardOrder, updated.homeCardOrder)
        this[SettingsPreferencesKeys.goalCardModeSwitchingEnabled] = updated.goalCardModeSwitchingEnabled
        this[SettingsPreferencesKeys.supplementalGoalsEnabled] = updated.supplementalGoalsEnabled
        setGoalDisplayMode(updated.goalDisplayMode)
        setWithNull(
            SettingsPreferencesKeys.dietEnergyDeficitKcal,
            updated.dietEnergyDeficitKcal?.takeIf { it > 0.0 },
        )
        setDietEnergyDeficitOverride(updated.dietEnergyDeficitOverride)
        setMaxEnergyDeficitKcal(updated.maxEnergyDeficitKcal)
        setWithNull(
            SettingsPreferencesKeys.minEnergyDeficitKcal,
            updated.minEnergyDeficitKcal?.takeIf { it.isFinite() && it > 0.0 },
        )
        this[SettingsPreferencesKeys.onboardingFinished] = updated.onboardingFinished
        setEnergyFormat(SettingsPreferencesKeys.energyFormat, updated.energyFormat)
        setAppLaunchInfo(updated.appLaunchInfo)
        this[SettingsPreferencesKeys.stepsCaloriesPerStepKcal] = updated.stepsCaloriesPerStepKcal
        setWithNull(SettingsPreferencesKeys.dailyStepGoal, updated.dailyStepGoal?.takeIf { it > 0 })
        this[SettingsPreferencesKeys.healthConnectStepsEnabled] = updated.healthConnectStepsEnabled
        this[SettingsPreferencesKeys.healthConnectWeightEnabled] = updated.healthConnectWeightEnabled
        this[SettingsPreferencesKeys.healthConnectStepsLastSyncedEpochSeconds] =
            updated.healthConnectStepsLastSyncedEpochSeconds
        this[SettingsPreferencesKeys.healthConnectStepsLastFullSyncEpochDay] =
            updated.healthConnectStepsLastFullSyncEpochDay
        this[SettingsPreferencesKeys.healthConnectStepsLastFullSyncTimeZoneId] =
            updated.healthConnectStepsLastFullSyncTimeZoneId
        this[SettingsPreferencesKeys.healthConnectWeightLastSyncedEpochSeconds] =
            updated.healthConnectWeightLastSyncedEpochSeconds
        this[SettingsPreferencesKeys.healthConnectWeightBackfillBeforeEpochSeconds] =
            updated.healthConnectWeightBackfillBeforeEpochSeconds
        this[SettingsPreferencesKeys.healthConnectWeightBackfillComplete] =
            updated.healthConnectWeightBackfillComplete
        this[SettingsPreferencesKeys.homeSyncHealthConnectEnabled] =
            updated.homeSyncHealthConnectEnabled
        this[SettingsPreferencesKeys.homeSyncFddbDiaryEnabled] = updated.homeSyncFddbDiaryEnabled
        setWithNull(
            SettingsPreferencesKeys.fddbDiarySyncLastImported,
            updated.fddbDiarySyncLastImported,
        )
        setWithNull(
            SettingsPreferencesKeys.fddbDiarySyncLastSkipped,
            updated.fddbDiarySyncLastSkipped,
        )
        setWithNull(
            SettingsPreferencesKeys.fddbDiarySyncLastFailed,
            updated.fddbDiarySyncLastFailed,
        )
        setWithNull(
            SettingsPreferencesKeys.fddbDiarySyncLastErrorMessage,
            updated.fddbDiarySyncLastErrorMessage,
        )
        setWithNull(
            SettingsPreferencesKeys.fddbDiarySyncLastAttemptEpochSeconds,
            updated.fddbDiarySyncLastAttemptEpochSeconds,
        )
        setWithNull(
            SettingsPreferencesKeys.fddbProductSyncLastAttemptEpochSeconds,
            updated.fddbProductSyncLastAttemptEpochSeconds,
        )
        this[SettingsPreferencesKeys.fddbProductSyncMode] = updated.fddbProductSyncMode.name
        this[SettingsPreferencesKeys.fddbProductSyncManualFrequency] =
            updated.fddbProductSyncManualFrequency.name
        this[SettingsPreferencesKeys.fddbProductSyncManualTriggerCountV2] =
            updated.fddbProductSyncManualTriggerCount.coerceIn(0, 2)
        setPendingProductPhotoQuality(updated.pendingProductPhotoQuality)
        setFoodEntryAmountPickerStyle(updated.foodEntryAmountPickerStyle)
        setWithNull(SettingsPreferencesKeys.weeklyDetailsStyle, updated.weeklyDetailsStyle.name)
        this[SettingsPreferencesKeys.goalGaugeCapMarkerStyle] = updated.goalGaugeCapMarkerStyle.name
        setWeeklyGoalBalancing(updated.weeklyGoalBalancing)
        this[SettingsPreferencesKeys.weeklyChartEnabled] = updated.weeklyChartEnabled
        this[SettingsPreferencesKeys.optimizedGoalEnabled] = updated.optimizedGoalEnabled
        this[SettingsPreferencesKeys.goalGaugeSizePercent] =
            updated.goalGaugeSizePercent.coerceIn(GOAL_GAUGE_SIZE_PERCENT_RANGE)
        this[SettingsPreferencesKeys.goalGaugeStrokeWidthPercent] =
            updated.goalGaugeStrokeWidthPercent.coerceIn(GOAL_GAUGE_STROKE_WIDTH_PERCENT_RANGE)
        this[SettingsPreferencesKeys.goalGaugeMarkerGapDegrees] =
            updated.goalGaugeMarkerGapDegrees.coerceIn(GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE)
        this[SettingsPreferencesKeys.widgetGaugeMarkerGapDegrees] =
            updated.widgetGaugeMarkerGapDegrees.coerceIn(GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE)
        this[SettingsPreferencesKeys.goalGaugeDietLabelSizePercent] =
            updated.goalGaugeDietLabelSizePercent.coerceIn(GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE)
        this[SettingsPreferencesKeys.widgetGaugeDietLabelSizePercent] =
            updated.widgetGaugeDietLabelSizePercent.coerceIn(GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE)
        this[SettingsPreferencesKeys.crosstrainerCalorieDiscountPercent] =
            updated.crosstrainerCalorieDiscountPercent
        this[SettingsPreferencesKeys.workoutStrengthDaysPerWeek] =
            updated.workoutStrengthDaysPerWeek.coerceIn(1, 7)
        this[SettingsPreferencesKeys.workoutStrengthDayMinSets] =
            updated.workoutStrengthDayMinSets.coerceIn(1, 20)
        this[SettingsPreferencesKeys.workoutCardioGoalEnabled] = updated.workoutCardioGoalEnabled
        this[SettingsPreferencesKeys.workoutCardioDaysPerWeek] =
            updated.workoutCardioDaysPerWeek.coerceIn(1, 7)
        this[SettingsPreferencesKeys.workoutCardioMinMinutes] =
            updated.workoutCardioMinMinutes.coerceIn(1, 240)
        setTodayEnergyGoalAdjustment(updated.todayEnergyGoalAdjustment)
        this[SettingsPreferencesKeys.defaultLockedDaySurplusKcal] =
            updated.defaultLockedDaySurplusKcal.takeIf { it.isFinite() && it >= 0.0 }
                ?: DEFAULT_LOCKED_DAY_SURPLUS_KCAL
        setLockedDaySurpluses(updated.lockedDaySurpluses)
        setDietCarryOvers(updated.dietCarryOvers)
        setWithNull(
            SettingsPreferencesKeys.droppedDietCarryOverWeekStartEpochDay,
            updated.droppedDietCarryOverWeekStart?.toEpochDays(),
        )
        this[SettingsPreferencesKeys.quickCaptureAggregateSameFoods] =
            updated.quickCaptureAggregateSameFoods
    }
}

// A missing key is the default cap; 0 stores the cap turned off, so it stays apart from the default.
private fun Preferences.getMaxEnergyDeficitKcal(): Double? =
    when (val stored = this[SettingsPreferencesKeys.maxEnergyDeficitKcal]) {
        null -> DEFAULT_MAX_ENERGY_DEFICIT_KCAL
        else -> stored.takeIf { it.isFinite() && it > 0.0 }
    }

private fun MutablePreferences.setMaxEnergyDeficitKcal(value: Double?) {
    this[SettingsPreferencesKeys.maxEnergyDeficitKcal] =
        value?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
}

private fun <T> MutablePreferences.setWithNull(key: Preferences.Key<T>, value: T?) {
    if (value != null) {
        this[key] = value
    } else {
        this.remove(key)
    }
}

private fun MutablePreferences.setNutrientsOrder(
    key: Preferences.Key<String>,
    value: List<NutrientsOrder>,
) = setWithNull(key, value.joinToString(",") { it.ordinal.toString() })

private fun Preferences.getNutrientsOrder(key: Preferences.Key<String>): List<NutrientsOrder> =
    runCatching { this[key]?.split(",")?.map { NutrientsOrder.entries[it.toInt()] } }.getOrNull()
        ?: NutrientsOrder.defaultOrder

private fun MutablePreferences.setHomeCardOrder(
    key: Preferences.Key<String>,
    value: List<HomeCard>,
) = setWithNull(key, value.joinToString(",") { it.name })

private fun Preferences.getHomeCardOrder(key: Preferences.Key<String>): List<HomeCard> =
    runCatching {
            this[key]
                ?.split(",")
                ?.filter(String::isNotBlank)
                ?.map {
                    it.toIntOrNull()?.let { ordinal -> HomeCard.entries[ordinal] }
                        ?: HomeCard.valueOf(it)
                }
                ?.let { savedOrder ->
                    savedOrder + HomeCard.defaultOrder.filterNot(savedOrder::contains)
                }
        }
        .getOrNull() ?: HomeCard.defaultOrder

private fun MutablePreferences.setEnergyFormat(key: Preferences.Key<Int>, value: EnergyFormat) =
    setWithNull(key, value.ordinal)

private fun Preferences.getEnergyFormat(key: Preferences.Key<Int>): EnergyFormat =
    runCatching { EnergyFormat.entries[this[key] ?: EnergyFormat.DEFAULT.ordinal] }
        .getOrElse { EnergyFormat.DEFAULT }

private fun MutablePreferences.setGoalDisplayMode(value: GoalDisplayMode) =
    setWithNull(SettingsPreferencesKeys.goalDisplayMode, value.name)

private fun Preferences.getGoalDisplayMode(): GoalDisplayMode =
    runCatching {
            this[SettingsPreferencesKeys.goalDisplayMode]?.let(GoalDisplayMode::valueOf)
                ?: if (this[SettingsPreferencesKeys.optimizedGoalDisplayEnabled] == true) {
                    GoalDisplayMode.Optimized
                } else {
                    GoalDisplayMode.Normal
                }
        }
        .getOrElse { GoalDisplayMode.Normal }

private fun MutablePreferences.setDietEnergyDeficitOverride(
    value: DietEnergyDeficitOverride?
) {
    if (value != null && value.energyDeficitKcal > 0.0 && value.endDate >= value.startDate) {
        this[SettingsPreferencesKeys.dietEnergyDeficitOverrideKcal] = value.energyDeficitKcal
        this[SettingsPreferencesKeys.dietEnergyDeficitOverrideStartEpochDay] =
            value.startDate.toEpochDays()
        this[SettingsPreferencesKeys.dietEnergyDeficitOverrideEndEpochDay] =
            value.endDate.toEpochDays()
    } else {
        remove(SettingsPreferencesKeys.dietEnergyDeficitOverrideKcal)
        remove(SettingsPreferencesKeys.dietEnergyDeficitOverrideStartEpochDay)
        remove(SettingsPreferencesKeys.dietEnergyDeficitOverrideEndEpochDay)
    }
}

private fun Preferences.getDietEnergyDeficitOverride(): DietEnergyDeficitOverride? {
    val kcal = this[SettingsPreferencesKeys.dietEnergyDeficitOverrideKcal]?.takeIf { it > 0.0 }
    val startEpochDay = this[SettingsPreferencesKeys.dietEnergyDeficitOverrideStartEpochDay]
    val endEpochDay = this[SettingsPreferencesKeys.dietEnergyDeficitOverrideEndEpochDay]

    if (kcal == null || startEpochDay == null || endEpochDay == null) return null

    val startDate = LocalDate.fromEpochDays(startEpochDay.toInt())
    val endDate = LocalDate.fromEpochDays(endEpochDay.toInt())
    return DietEnergyDeficitOverride(
        energyDeficitKcal = kcal,
        startDate = startDate,
        endDate = endDate,
    ).takeIf { it.endDate >= it.startDate }
}

private fun MutablePreferences.setTodayEnergyGoalAdjustment(
    value: TodayEnergyGoalAdjustment?
) {
    if (value != null && value.reductionKcal > 0.0) {
        this[SettingsPreferencesKeys.todayEnergyGoalAdjustmentEpochDay] = value.date.toEpochDays()
        this[SettingsPreferencesKeys.todayEnergyGoalAdjustmentKcal] = value.reductionKcal
    } else {
        remove(SettingsPreferencesKeys.todayEnergyGoalAdjustmentEpochDay)
        remove(SettingsPreferencesKeys.todayEnergyGoalAdjustmentKcal)
    }
}

private fun Preferences.getTodayEnergyGoalAdjustment(): TodayEnergyGoalAdjustment? {
    val epochDay = this[SettingsPreferencesKeys.todayEnergyGoalAdjustmentEpochDay] ?: return null
    val reductionKcal =
        this[SettingsPreferencesKeys.todayEnergyGoalAdjustmentKcal]?.takeIf { it > 0.0 }
            ?: return null
    return TodayEnergyGoalAdjustment(
        date = LocalDate.fromEpochDays(epochDay.toInt()),
        reductionKcal = reductionKcal,
    )
}

private fun MutablePreferences.setLockedDaySurpluses(value: List<LockedDaySurplus>) {
    val serialized =
        value
            .asSequence()
            .filter { it.surplusKcal.isFinite() && it.surplusKcal >= 0.0 }
            .associateBy { it.date }
            .values
            .sortedBy { it.date }
            .joinToString(",") { "${it.date.toEpochDays()}:${it.surplusKcal}" }
    setWithNull(SettingsPreferencesKeys.lockedDaySurpluses, serialized.takeIf(String::isNotEmpty))
}

private fun Preferences.getLockedDaySurpluses(): List<LockedDaySurplus> =
    this[SettingsPreferencesKeys.lockedDaySurpluses]
        ?.split(',')
        .orEmpty()
        .mapNotNull { entry ->
            val parts = entry.split(':')
            if (parts.size != 2) return@mapNotNull null
            val epochDay = parts[0].toIntOrNull() ?: return@mapNotNull null
            val surplus = parts[1].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                ?: return@mapNotNull null
            runCatching { LockedDaySurplus(LocalDate.fromEpochDays(epochDay), surplus) }.getOrNull()
        }
        .associateBy { it.date }
        .values
        .sortedBy { it.date }

private fun MutablePreferences.setDietCarryOvers(value: List<WeekDietCarryOver>) {
    val serialized =
        value
            .filter { it.kcal.isFinite() && it.kcal > 0.0 }
            .joinToString(",") { "${it.weekStart.toEpochDays()}:${it.kcal}" }
    setWithNull(SettingsPreferencesKeys.dietCarryOvers, serialized.takeIf(String::isNotEmpty))
}

private fun Preferences.getDietCarryOvers(): List<WeekDietCarryOver> =
    this[SettingsPreferencesKeys.dietCarryOvers]?.split(',').orEmpty().mapNotNull { entry ->
        val parts = entry.split(':')
        if (parts.size != 2) return@mapNotNull null
        val epochDay = parts[0].toIntOrNull() ?: return@mapNotNull null
        val kcal =
            parts[1].toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                ?: return@mapNotNull null
        runCatching { WeekDietCarryOver(LocalDate.fromEpochDays(epochDay), kcal) }.getOrNull()
    }

private fun MutablePreferences.setPendingProductPhotoQuality(value: PendingProductPhotoQuality) =
    setWithNull(SettingsPreferencesKeys.pendingProductPhotoQuality, value.name)

private fun Preferences.getPendingProductPhotoQuality(): PendingProductPhotoQuality =
    runCatching {
            this[SettingsPreferencesKeys.pendingProductPhotoQuality]?.let(
                PendingProductPhotoQuality::valueOf
            ) ?: PendingProductPhotoQuality.Balanced
        }
        .getOrElse { PendingProductPhotoQuality.Balanced }

private fun MutablePreferences.setFoodEntryAmountPickerStyle(value: FoodEntryAmountPickerStyle) =
    setWithNull(SettingsPreferencesKeys.foodEntryAmountPickerStyle, value.name)

private fun Preferences.getFoodEntryAmountPickerStyle(): FoodEntryAmountPickerStyle =
    runCatching {
            this[SettingsPreferencesKeys.foodEntryAmountPickerStyle]?.let(
                FoodEntryAmountPickerStyle::valueOf
            ) ?: FoodEntryAmountPickerStyle.PortionList
        }
        .getOrElse { FoodEntryAmountPickerStyle.PortionList }

private fun Preferences.getGoalGaugeCapMarkerStyle(): GoalGaugeCapMarkerStyle =
    runCatching {
            this[SettingsPreferencesKeys.goalGaugeCapMarkerStyle]
                ?.let(GoalGaugeCapMarkerStyle::valueOf)
                ?: GoalGaugeCapMarkerStyle.Teardrop
        }
        .getOrElse { GoalGaugeCapMarkerStyle.Teardrop }

private fun MutablePreferences.setWeeklyGoalBalancing(value: WeeklyGoalBalancing) {
    when (value) {
        WeeklyGoalBalancing.Enabled -> {
            this[SettingsPreferencesKeys.weeklyGoalBalancing] = WEEKLY_GOAL_BALANCING_ENABLED
            remove(SettingsPreferencesKeys.weeklyGoalBalancingPausedWeekStartEpochDay)
        }
        WeeklyGoalBalancing.Disabled -> {
            this[SettingsPreferencesKeys.weeklyGoalBalancing] = WEEKLY_GOAL_BALANCING_DISABLED
            remove(SettingsPreferencesKeys.weeklyGoalBalancingPausedWeekStartEpochDay)
        }
        is WeeklyGoalBalancing.PausedForWeek -> {
            this[SettingsPreferencesKeys.weeklyGoalBalancing] = WEEKLY_GOAL_BALANCING_PAUSED_FOR_WEEK
            this[SettingsPreferencesKeys.weeklyGoalBalancingPausedWeekStartEpochDay] =
                value.weekStart.toEpochDays()
        }
    }
}

private fun Preferences.getWeeklyGoalBalancing(): WeeklyGoalBalancing =
    when (this[SettingsPreferencesKeys.weeklyGoalBalancing]) {
        WEEKLY_GOAL_BALANCING_DISABLED -> WeeklyGoalBalancing.Disabled
        WEEKLY_GOAL_BALANCING_PAUSED_FOR_WEEK ->
            this[SettingsPreferencesKeys.weeklyGoalBalancingPausedWeekStartEpochDay]
                ?.let { WeeklyGoalBalancing.PausedForWeek(LocalDate.fromEpochDays(it.toInt())) }
                ?: WeeklyGoalBalancing.Enabled
        else -> WeeklyGoalBalancing.Enabled
    }

private const val WEEKLY_GOAL_BALANCING_ENABLED = "Enabled"
private const val WEEKLY_GOAL_BALANCING_PAUSED_FOR_WEEK = "PausedForWeek"
private const val WEEKLY_GOAL_BALANCING_DISABLED = "Disabled"

private fun Preferences.getWeeklyDetailsStyle(): WeeklyDetailsStyle =
    runCatching {
            this[SettingsPreferencesKeys.weeklyDetailsStyle]?.let(WeeklyDetailsStyle::valueOf)
                ?: WeeklyDetailsStyle.DifferenceBars
        }
        .getOrElse { WeeklyDetailsStyle.DifferenceBars }

private fun Preferences.getFddbProductSyncMode(): FddbProductSyncMode =
    runCatching {
            this[SettingsPreferencesKeys.fddbProductSyncMode]?.let(FddbProductSyncMode::valueOf)
                ?: FddbProductSyncMode.WithManualFddbSync
        }
        .getOrElse { FddbProductSyncMode.WithManualFddbSync }

private fun Preferences.hasCurrentFddbProductSyncMode(): Boolean =
    this[SettingsPreferencesKeys.fddbProductSyncMode] in FddbProductSyncMode.entries.map { it.name }

private fun Preferences.getFddbProductSyncManualFrequency(): FddbProductSyncManualFrequency =
    if (!hasCurrentFddbProductSyncMode()) FddbProductSyncManualFrequency.EveryThirdSync
    else runCatching {
            this[SettingsPreferencesKeys.fddbProductSyncManualFrequency]?.let(
                FddbProductSyncManualFrequency::valueOf
            ) ?: FddbProductSyncManualFrequency.EveryThirdSync
        }
        .getOrElse { FddbProductSyncManualFrequency.EveryThirdSync }

private fun Preferences.getAppLaunchInfo(): AppLaunchInfo =
    AppLaunchInfo(
        firstLaunch = getInstantFromEpochSeconds(SettingsPreferencesKeys.firstLaunchEpoch),
        firstLaunchCurrentVersion =
            run {
                val version = this[SettingsPreferencesKeys.firstLaunchCurrentVersionName]
                val epoch =
                    getInstantFromEpochSeconds(
                        SettingsPreferencesKeys.firstLaunchCurrentVersionEpoch
                    )
                if (version != null && epoch != null) version to epoch else null
            },
        launchesCount = this[SettingsPreferencesKeys.launchesCount] ?: 0,
    )

private fun MutablePreferences.setAppLaunchInfo(appLaunchInfo: AppLaunchInfo): MutablePreferences =
    apply {
        setInstantAsEpochSeconds(
            SettingsPreferencesKeys.firstLaunchEpoch,
            appLaunchInfo.firstLaunch,
        )
        setWithNull(
            SettingsPreferencesKeys.firstLaunchCurrentVersionName,
            appLaunchInfo.firstLaunchCurrentVersion?.first,
        )
        setInstantAsEpochSeconds(
            SettingsPreferencesKeys.firstLaunchCurrentVersionEpoch,
            appLaunchInfo.firstLaunchCurrentVersion?.second,
        )
        setWithNull(SettingsPreferencesKeys.launchesCount, appLaunchInfo.launchesCount)
    }

private fun Preferences.getInstantFromEpochSeconds(key: Preferences.Key<Long>): Instant? =
    this[key]?.let(Instant::fromEpochSeconds)

private fun MutablePreferences.setInstantAsEpochSeconds(
    key: Preferences.Key<Long>,
    value: Instant?,
) =
    when (val epochSeconds = value?.epochSeconds) {
        null -> remove(key)
        else -> this[key] = epochSeconds
    }

private object SettingsPreferencesKeys {
    val lastRememberedVersion = stringPreferencesKey("settings:lastRememberedVersion")
    val hidePreviewDialog = booleanPreferencesKey("settings:hidePreviewDialog")
    val showTranslationWarning = booleanPreferencesKey("settings:showTranslationWarning")
    val nutrientsOrder = stringPreferencesKey("settings:nutrientsOrder")
    val secureScreen = booleanPreferencesKey("settings:secureScreen")
    val homeCardOrder = stringPreferencesKey("settings:homeCardOrder")
    val optimizedGoalDisplayEnabled =
        booleanPreferencesKey("settings:optimizedGoalDisplayEnabled")
    val goalCardModeSwitchingEnabled = booleanPreferencesKey("settings:goalCardModeSwitchingEnabled")
    val supplementalGoalsEnabled = booleanPreferencesKey("settings:supplementalGoalsEnabled")
    val goalDisplayMode = stringPreferencesKey("settings:goalDisplayMode")
    val dietEnergyDeficitKcal = doublePreferencesKey("settings:dietEnergyDeficitKcal")
    val dietEnergyDeficitOverrideKcal =
        doublePreferencesKey("settings:dietEnergyDeficitOverrideKcal")
    val maxEnergyDeficitKcal = doublePreferencesKey("settings:maxEnergyDeficitKcal")
    val minEnergyDeficitKcal = doublePreferencesKey("settings:minEnergyDeficitKcal")
    val dietEnergyDeficitOverrideStartEpochDay =
        longPreferencesKey("settings:dietEnergyDeficitOverrideStartEpochDay")
    val dietEnergyDeficitOverrideEndEpochDay =
        longPreferencesKey("settings:dietEnergyDeficitOverrideEndEpochDay")
    val onboardingFinished = booleanPreferencesKey("settings:onboardingFinished")
    val energyFormat = intPreferencesKey("settings:energyFormat")
    val stepsCaloriesPerStepKcal = doublePreferencesKey("settings:stepsCaloriesPerStepKcal")
    val dailyStepGoal = intPreferencesKey("settings:dailyStepGoal")
    val healthConnectStepsEnabled = booleanPreferencesKey("settings:healthConnectStepsEnabled")
    val healthConnectWeightEnabled = booleanPreferencesKey("settings:healthConnectWeightEnabled")
    val healthConnectStepsLastFullSyncEpochDay =
        longPreferencesKey("settings:healthConnectStepsLastFullSyncEpochDay")
    val healthConnectStepsLastFullSyncTimeZoneId =
        stringPreferencesKey("settings:healthConnectStepsLastFullSyncTimeZoneId")
    val healthConnectStepsLastSyncedEpochSeconds =
        longPreferencesKey("settings:healthConnectStepsLastSyncedEpochSeconds")
    val healthConnectWeightLastSyncedEpochSeconds =
        longPreferencesKey("settings:healthConnectWeightLastSyncedEpochSeconds")
    val healthConnectWeightBackfillBeforeEpochSeconds =
        longPreferencesKey("settings:healthConnectWeightBackfillBeforeEpochSeconds")
    val healthConnectWeightBackfillComplete =
        booleanPreferencesKey("settings:healthConnectWeightBackfillComplete")
    val homeSyncHealthConnectEnabled =
        booleanPreferencesKey("settings:homeSyncHealthConnectEnabled")
    val homeSyncFddbDiaryEnabled = booleanPreferencesKey("settings:homeSyncFddbDiaryEnabled")
    val fddbDiarySyncLastImported = intPreferencesKey("settings:fddbDiarySyncLastImported")
    val fddbDiarySyncLastSkipped = intPreferencesKey("settings:fddbDiarySyncLastSkipped")
    val fddbDiarySyncLastFailed = intPreferencesKey("settings:fddbDiarySyncLastFailed")
    val fddbDiarySyncLastErrorMessage =
        stringPreferencesKey("settings:fddbDiarySyncLastErrorMessage")
    val fddbDiarySyncLastAttemptEpochSeconds =
        longPreferencesKey("settings:fddbDiarySyncLastAttemptEpochSeconds")
    val fddbProductSyncLastAttemptEpochSeconds =
        longPreferencesKey("settings:fddbProductSyncLastAttemptEpochSeconds")
    val fddbProductSyncMode = stringPreferencesKey("settings:fddbProductSyncMode")
    val fddbProductSyncManualFrequency =
        stringPreferencesKey("settings:fddbProductSyncManualFrequency")
    val fddbProductSyncManualTriggerCountV2 =
        intPreferencesKey("settings:fddbProductSyncManualTriggerCountV2")
    val pendingProductPhotoQuality = stringPreferencesKey("settings:pendingProductPhotoQuality")
    val foodEntryAmountPickerStyle = stringPreferencesKey("settings:foodEntryAmountPickerStyle")
    val weeklyDetailsStyle = stringPreferencesKey("settings:weeklyDetailsStyle")
    val goalGaugeCapMarkerStyle = stringPreferencesKey("settings:goalGaugeCapMarkerStyle")
    val weeklyChartEnabled = booleanPreferencesKey("settings:weeklyChartEnabled")
    val optimizedGoalEnabled = booleanPreferencesKey("settings:optimizedGoalEnabled")
    val weeklyGoalBalancing = stringPreferencesKey("settings:weeklyGoalBalancing")
    val weeklyGoalBalancingPausedWeekStartEpochDay =
        longPreferencesKey("settings:weeklyGoalBalancingPausedWeekStartEpochDay")
    val goalGaugeSizePercent = intPreferencesKey("settings:goalGaugeSizePercent")
    val goalGaugeStrokeWidthPercent = intPreferencesKey("settings:goalGaugeStrokeWidthPercent")
    val goalGaugeMarkerGapDegrees = intPreferencesKey("settings:goalGaugeMarkerGapDegrees")
    val widgetGaugeMarkerGapDegrees = intPreferencesKey("settings:widgetGaugeMarkerGapDegrees")
    val goalGaugeDietLabelSizePercent =
        intPreferencesKey("settings:goalGaugeDietLabelSizePercent")
    val widgetGaugeDietLabelSizePercent =
        intPreferencesKey("settings:widgetGaugeDietLabelSizePercent")
    val crosstrainerCalorieDiscountPercent =
        doublePreferencesKey("settings:crosstrainerCalorieDiscountPercent")
    val workoutStrengthDaysPerWeek = intPreferencesKey("settings:workoutStrengthDaysPerWeek")
    val workoutStrengthDayMinSets = intPreferencesKey("settings:workoutStrengthDayMinSets")
    val workoutCardioGoalEnabled = booleanPreferencesKey("settings:workoutCardioGoalEnabled")
    val workoutCardioDaysPerWeek = intPreferencesKey("settings:workoutCardioDaysPerWeek")
    val workoutCardioMinMinutes = intPreferencesKey("settings:workoutCardioMinMinutes")
    val todayEnergyGoalAdjustmentEpochDay =
        longPreferencesKey("settings:todayEnergyGoalAdjustmentEpochDay")
    val todayEnergyGoalAdjustmentKcal =
        doublePreferencesKey("settings:todayEnergyGoalAdjustmentKcal")
    val defaultLockedDaySurplusKcal =
        doublePreferencesKey("settings:defaultLockedDaySurplusKcal")
    val lockedDaySurpluses = stringPreferencesKey("settings:lockedDaySurpluses")
    val dietCarryOvers = stringPreferencesKey("settings:dietCarryOvers")
    val droppedDietCarryOverWeekStartEpochDay =
        longPreferencesKey("settings:droppedDietCarryOverWeekStartEpochDay")
    val quickCaptureAggregateSameFoods =
        booleanPreferencesKey("settings:quickCaptureAggregateSameFoods")
    val firstLaunchEpoch = longPreferencesKey("first_launch_epoch")
    val firstLaunchCurrentVersionName = stringPreferencesKey("first_launch_current_version_name")
    val firstLaunchCurrentVersionEpoch = longPreferencesKey("first_launch_current_version_epoch")
    val launchesCount = intPreferencesKey("launches_count")
}
