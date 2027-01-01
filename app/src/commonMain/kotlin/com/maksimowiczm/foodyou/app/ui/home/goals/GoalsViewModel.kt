package com.maksimowiczm.foodyou.app.ui.home.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maksimowiczm.foodyou.activity.domain.repository.ActivityRepository
import com.maksimowiczm.foodyou.app.widget.updateCalorieWidgetValues
import com.maksimowiczm.foodyou.common.domain.date.DateProvider
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import com.maksimowiczm.foodyou.common.domain.food.NutritionFactsField
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.fooddiary.domain.usecase.ObserveDiaryMealsUseCase
import com.maksimowiczm.foodyou.goals.domain.repository.GoalsRepository
import com.maksimowiczm.foodyou.settings.domain.entity.GoalDisplayMode as SettingsGoalDisplayMode
import com.maksimowiczm.foodyou.settings.domain.entity.LockedDaySurplus
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import com.maksimowiczm.foodyou.settings.domain.entity.TodayEnergyGoalAdjustment
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyDetailsStyle
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyGoalBalancing
import com.maksimowiczm.foodyou.settings.domain.entity.effectiveDietEnergyDeficitKcal
import com.maksimowiczm.foodyou.settings.domain.entity.weeklyGoalBalancingEnabled
import com.maksimowiczm.foodyou.settings.domain.entity.weeklyGoalBalancingPausedForWeekOf
import com.maksimowiczm.foodyou.settings.domain.entity.effectiveTodayEnergyGoalAdjustment
import com.maksimowiczm.foodyou.settings.domain.entity.dietCarryOverKcal
import com.maksimowiczm.foodyou.settings.domain.entity.lockedDaySurplus
import com.maksimowiczm.foodyou.settings.domain.entity.withDietCarryOver
import com.maksimowiczm.foodyou.weight.domain.repository.WeightRepository
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

internal class GoalsViewModel(
    private val settingsRepository: UserPreferencesRepository<Settings>,
    private val observeDiaryMealsUseCase: ObserveDiaryMealsUseCase,
    private val goalsRepository: GoalsRepository,
    private val activityRepository: ActivityRepository,
    private val weightRepository: WeightRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val dateState = MutableStateFlow<LocalDate?>(null)

    fun setDate(date: LocalDate) {
        dateState.value = date
    }

    private val _weeklyChartEnabled = settingsRepository.observe().map { it.weeklyChartEnabled }
    val weeklyChartEnabled: StateFlow<Boolean> =
        _weeklyChartEnabled.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _weeklyChartEnabled.first() },
        )

    private val _weeklyDetailsStyle = settingsRepository.observe().map { it.weeklyDetailsStyle }
    val weeklyDetailsStyle: StateFlow<WeeklyDetailsStyle> =
        _weeklyDetailsStyle.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _weeklyDetailsStyle.first() },
        )

    private val _goalGaugeSizePercent = settingsRepository.observe().map { it.goalGaugeSizePercent }
    val goalGaugeSizePercent: StateFlow<Int> =
        _goalGaugeSizePercent.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _goalGaugeSizePercent.first() },
        )

    private val _goalGaugeStrokeWidthPercent =
        settingsRepository.observe().map { it.goalGaugeStrokeWidthPercent }
    val goalGaugeStrokeWidthPercent: StateFlow<Int> =
        _goalGaugeStrokeWidthPercent.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _goalGaugeStrokeWidthPercent.first() },
        )

    private val _goalGaugeMarkerGapDegrees =
        settingsRepository.observe().map { it.goalGaugeMarkerGapDegrees }
    val goalGaugeMarkerGapDegrees: StateFlow<Int> =
        _goalGaugeMarkerGapDegrees.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _goalGaugeMarkerGapDegrees.first() },
        )

    private val _goalGaugeDietLabelSizePercent =
        settingsRepository.observe().map { it.goalGaugeDietLabelSizePercent }
    val goalGaugeDietLabelSizePercent: StateFlow<Int> =
        _goalGaugeDietLabelSizePercent.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _goalGaugeDietLabelSizePercent.first() },
        )

    private val _goalGaugeCapMarkerStyle =
        settingsRepository.observe().map { it.goalGaugeCapMarkerStyle }
    val goalGaugeCapMarkerStyle: StateFlow<GoalGaugeCapMarkerStyle> =
        _goalGaugeCapMarkerStyle.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _goalGaugeCapMarkerStyle.first() },
        )

    fun setGoalDisplayMode(goalDisplayMode: SettingsGoalDisplayMode) {
        viewModelScope.launch {
            settingsRepository.update { copy(goalDisplayMode = goalDisplayMode) }
        }
    }

    fun setTodayEnergyGoalReduction(reductionKcal: Double) {
        if (reductionKcal <= 0.0) return
        viewModelScope.launch {
            val today = dateProvider.now().date
            settingsRepository.update {
                copy(
                    todayEnergyGoalAdjustment =
                        TodayEnergyGoalAdjustment(date = today, reductionKcal = reductionKcal)
                )
            }
            updateCalorieWidgetValues()
        }
    }

    private val _weeklyGoalBalancing =
        combine(settingsRepository.observe(), dateProvider.observeDate()) { settings, today ->
                settings.weeklyGoalBalancingChoice(today)
            }
            .distinctUntilChanged()
    val weeklyGoalBalancing: StateFlow<WeeklyGoalBalancingChoice> =
        _weeklyGoalBalancing.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue =
                runBlocking { settingsRepository.observe().first() }
                    .weeklyGoalBalancingChoice(dateProvider.now().date),
        )

    fun setWeeklyGoalBalancing(choice: WeeklyGoalBalancingChoice) {
        viewModelScope.launch {
            val today = dateProvider.now().date
            settingsRepository.update {
                copy(
                    weeklyGoalBalancing =
                        when (choice) {
                            WeeklyGoalBalancingChoice.Enabled -> WeeklyGoalBalancing.Enabled
                            WeeklyGoalBalancingChoice.PausedThisWeek ->
                                WeeklyGoalBalancing.pausedForWeekOf(today)
                            WeeklyGoalBalancingChoice.Disabled -> WeeklyGoalBalancing.Disabled
                        }
                )
            }
            updateCalorieWidgetValues()
        }
    }

    fun resetTodayEnergyGoalReduction() {
        viewModelScope.launch {
            settingsRepository.update { copy(todayEnergyGoalAdjustment = null) }
            updateCalorieWidgetValues()
        }
    }

    private val _lockedDaySettings =
        settingsRepository.observe().map {
            LockedDaySettings(
                defaultSurplusKcal = it.defaultLockedDaySurplusKcal,
                lockedDays = it.lockedDaySurpluses,
            )
        }
    val lockedDaySettings: StateFlow<LockedDaySettings> =
        _lockedDaySettings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _lockedDaySettings.first() },
        )

    fun lockDay(date: LocalDate, surplusKcal: Double) {
        if (!surplusKcal.isFinite() || surplusKcal < 0.0) return
        viewModelScope.launch {
            settingsRepository.update {
                copy(
                    lockedDaySurpluses =
                        lockedDaySurpluses
                            .filterNot { it.date == date }
                            .plus(LockedDaySurplus(date, surplusKcal))
                            .sortedBy { it.date }
                )
            }
            updateCalorieWidgetValues()
        }
    }

    fun unlockDay(date: LocalDate) {
        viewModelScope.launch {
            settingsRepository.update {
                copy(lockedDaySurpluses = lockedDaySurpluses.filterNot { it.date == date })
            }
            updateCalorieWidgetValues()
        }
    }

    private val dietCarryOverSource =
        DietCarryOverSource(
            observeDiaryMealsUseCase = observeDiaryMealsUseCase,
            goalsRepository = goalsRepository,
            activityRepository = activityRepository,
        )

    /** The surplus the running week took over from the week before. */
    private val currentDietCarryOver: SharedFlow<DietCarryOver> =
        combine(dateProvider.observeDate(), settingsRepository.observe(), ::Pair)
            .flatMapLatest { (today, settings) -> dietCarryOverSource.observe(today, settings) }
            .distinctUntilChanged()
            .shareIn(scope = viewModelScope, started = SharingStarted.Eagerly, replay = 1)

    init {
        // Next week needs to know what this week started with, see dietCarryOverKcal.
        viewModelScope.launch {
            currentDietCarryOver.collect { carryOver ->
                val recorded =
                    settingsRepository.observe().first().dietCarryOverKcal(carryOver.weekStart)
                if (recorded != carryOver.effectiveKcal) {
                    settingsRepository.update {
                        withDietCarryOver(carryOver.weekStart, carryOver.effectiveKcal)
                    }
                }
            }
        }
    }

    fun dropDietCarryOver() = setDroppedDietCarryOverWeek { it.startOfWeek() }

    fun restoreDietCarryOver() = setDroppedDietCarryOverWeek { null }

    private fun setDroppedDietCarryOverWeek(weekStart: (today: LocalDate) -> LocalDate?) {
        viewModelScope.launch {
            val dropped = weekStart(dateProvider.now().date)
            settingsRepository.update { copy(droppedDietCarryOverWeekStart = dropped) }
            updateCalorieWidgetValues()
        }
    }

    /** The surplus [date]'s week took over; a past week keeps the one it was balanced with. */
    private fun observeDietCarryOver(
        date: LocalDate,
        today: LocalDate,
        settings: Settings,
    ): Flow<DietCarryOver> {
        val weekStart = date.startOfWeek()
        return if (weekStart == today.startOfWeek()) {
            currentDietCarryOver
        } else {
            flowOf(DietCarryOver(weekStart = weekStart, kcal = settings.dietCarryOverKcal(date)))
        }
    }

    val model: StateFlow<DaySummaryModel?> =
        combine(dateState.filterNotNull(), dateProvider.observeDate(), settingsRepository.observe()) {
                selectedDate,
                today,
                settings ->
                Triple(selectedDate, today, settings)
            }
            .flatMapLatest { (date, today, settings) ->
                val currentWeek = date.startOfWeek() == today.startOfWeek()
                val dietEnergyDeficitKcal = settings.effectiveDietEnergyDeficitKcal(date)
                val weeklyBalancingEnabled = settings.weeklyGoalBalancingEnabled(date)
                val availableGoalDisplayModes =
                    availableGoalDisplayModes(
                        currentWeek = currentWeek,
                        dietEnergyDeficitKcal = dietEnergyDeficitKcal,
                        weeklyBalancingEnabled = weeklyBalancingEnabled,
                        optimizedGoalEnabled = settings.optimizedGoalEnabled,
                    )
                val requestedGoalDisplayMode =
                    if (settings.goalCardModeSwitchingEnabled) settings.goalDisplayMode
                    else SettingsGoalDisplayMode.Normal
                val goalDisplayMode =
                    requestedGoalDisplayMode.selectedGoalDisplayMode(
                        currentWeek = currentWeek,
                        dietEnergyDeficitKcal = dietEnergyDeficitKcal,
                        weeklyBalancingEnabled = weeklyBalancingEnabled,
                        optimizedGoalEnabled = settings.optimizedGoalEnabled,
                    )
                val selectedDay =
                    combine(
                        observeDiaryMealsUseCase.observeNutritionFacts(date),
                        goalsRepository.observeDailyGoals(date),
                        activityRepository.observeDailySummary(
                            date,
                            settings.stepsCaloriesPerStepKcal,
                        ),
                    ) { facts, goal, activity ->
                        val consumedEnergy = facts.energy.value ?: 0.0
                        val burnedEnergy = activity.totalEnergyKcal
                        val baseEnergyGoal = goal[NutritionFactsField.Energy]

                        SelectedGoalDay(
                            consumedEnergy = consumedEnergy,
                            burnedEnergy = burnedEnergy,
                            baseEnergyGoal = baseEnergyGoal,
                            proteins = facts.proteins.value?.roundToInt() ?: 0,
                            proteinsGoal = goal[NutritionFactsField.Proteins].roundToInt(),
                            carbohydrates = facts.carbohydrates.value?.roundToInt() ?: 0,
                            carbohydratesGoal =
                                goal[NutritionFactsField.Carbohydrates].roundToInt(),
                            fats = facts.fats.value?.roundToInt() ?: 0,
                            fatsGoal = goal[NutritionFactsField.Fats].roundToInt(),
                            countedSteps = activity.countedSteps,
                        )
                    }
                val calculationDates =
                    goalCalculationDates(selectedDate = date, today = today).takeIf {
                        weeklyBalancingEnabled &&
                            availableGoalDisplayModes.any { mode -> mode != GoalDisplayMode.Normal }
                    }
                val previousDays = calculationDates?.previousDays.orEmpty()
                val plannedFutureDays = calculationDates?.plannedFutureDays.orEmpty()
                val previousDaySummaries =
                    if (previousDays.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        combine(
                            previousDays.map { previousDate ->
                                combine(
                                    observeDiaryMealsUseCase.observeNutritionFacts(previousDate),
                                    goalsRepository.observeDailyGoals(previousDate),
                                    activityRepository.observeDailySummary(
                                        previousDate,
                                        settings.stepsCaloriesPerStepKcal,
                                    ),
                                ) { facts, goal, activity ->
                                    GoalEnergyOptimizationDay(
                                        date = previousDate,
                                        consumedEnergyKcal = facts.energy.value ?: 0.0,
                                        baseEnergyGoalKcal = goal[NutritionFactsField.Energy],
                                        burnedEnergyKcal = activity.totalEnergyKcal,
                                        dietEnergyDeficitKcal =
                                            settings.effectiveDietEnergyDeficitKcal(previousDate)
                                                ?: 0.0,
                                        lockedSurplusKcal =
                                            settings.lockedDaySurplus(previousDate)?.surplusKcal,
                                    )
                                }
                            }
                        ) {
                            it.toList()
                        }
                    }

                val plannedFutureDaySummaries =
                    if (plannedFutureDays.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        combine(
                            plannedFutureDays.map { futureDate ->
                                combine(
                                    observeDiaryMealsUseCase.observeNutritionFacts(futureDate),
                                    goalsRepository.observeDailyGoals(futureDate),
                                    activityRepository.observeDailySummary(
                                        futureDate,
                                        settings.stepsCaloriesPerStepKcal,
                                    ),
                                ) { facts, goal, activity ->
                                    GoalEnergyOptimizationDay(
                                        date = futureDate,
                                        consumedEnergyKcal = facts.energy.value ?: 0.0,
                                        baseEnergyGoalKcal = goal[NutritionFactsField.Energy],
                                        burnedEnergyKcal = activity.totalEnergyKcal,
                                        dietEnergyDeficitKcal =
                                            settings.effectiveDietEnergyDeficitKcal(futureDate)
                                                ?: 0.0,
                                        lockedSurplusKcal =
                                            settings.lockedDaySurplus(futureDate)?.surplusKcal,
                                    )
                                }
                            }
                        ) { it.toList() }
                    }

                combine(
                    selectedDay,
                    previousDaySummaries,
                    plannedFutureDaySummaries,
                    observeDietCarryOver(date, today, settings),
                ) { day, previous, plannedFuture, carryOver ->
                    val goalDisplaySummaries =
                        availableGoalDisplayModes.map { mode ->
                            mode.summary(
                                selectedDate = date,
                                calculationDate = calculationDates?.calculationDate ?: today,
                                baseEnergyGoalKcal = day.baseEnergyGoal,
                                dietEnergyDeficitKcal = dietEnergyDeficitKcal,
                                previousDays = previous,
                                plannedFutureDays = plannedFuture,
                                weeklyBalancingEnabled = weeklyBalancingEnabled,
                                maxEnergyDeficitKcal = settings.maxEnergyDeficitKcal,
                                minEnergyDeficitKcal = settings.minEnergyDeficitKcal,
                                carriedOverKcal = carryOver.effectiveKcal,
                            )
                        }
                    val selectedGoalDisplaySummary =
                        goalDisplaySummaries.firstOrNull { it.mode == goalDisplayMode }
                            ?: goalDisplaySummaries.first()
                    val netEnergy =
                        roundedNetEnergyKcal(day.consumedEnergy, day.burnedEnergy)
                    val todayAdjustment =
                        settings
                            .effectiveTodayEnergyGoalAdjustment(date, today)
                            ?.takeIf { it.reductionKcal <= day.baseEnergyGoal }
                    val baseEnergyGoal = roundedEnergyKcal(day.baseEnergyGoal)
                    val todayValues =
                        todayEnergyGoalValues(
                            baseGoalKcal = day.baseEnergyGoal,
                            netEnergyKcal = netEnergy,
                            reductionKcal = todayAdjustment?.reductionKcal,
                        )

                    DaySummaryModel(
                        energy = roundedEnergyKcal(day.consumedEnergy),
                        burnedEnergy = roundedEnergyKcal(day.burnedEnergy),
                        netEnergy = netEnergy,
                        energyGoal = selectedGoalDisplaySummary.energyGoal,
                        showEnergyGoalValue = selectedGoalDisplaySummary.showEnergyGoalValue,
                        goalCardModeSwitchingEnabled = settings.goalCardModeSwitchingEnabled,
                        supplementalGoalsEnabled = settings.supplementalGoalsEnabled,
                        optimizedGoalEnabled = settings.optimizedGoalEnabled,
                        goalDisplayMode = goalDisplayMode,
                        goalDisplaySummaries = goalDisplaySummaries,
                        dietGoalDisplayModeEnabled = dietEnergyDeficitKcal != null,
                        proteins = day.proteins,
                        proteinsGoal = day.proteinsGoal,
                        carbohydrates = day.carbohydrates,
                        carbohydratesGoal = day.carbohydratesGoal,
                        fats = day.fats,
                        fatsGoal = day.fatsGoal,
                        todayEnergyGoal = todayValues?.goalKcal,
                        todayRemainingEnergy = todayValues?.remainingKcal,
                        todayEnergyGoalReductionKcal = todayAdjustment?.reductionKcal,
                        todayEnergyGoalEditable = date == today && baseEnergyGoal > 0,
                        header =
                            GoalsCardHeaderModel(
                                date = date,
                                isToday = date == today,
                                countedSteps = day.countedSteps,
                            ),
                    )
                }
            }
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(2_000),
                initialValue = null,
            )

    val weekModel: StateFlow<WeekSummaryModel?> =
        combine(dateState.filterNotNull(), dateProvider.observeDate(), settingsRepository.observe()) {
                selectedDate,
                today,
                settings ->
                Triple(selectedDate, today, settings)
            }
            .flatMapLatest { (selectedDate, today, settings) ->
                val dates = selectedDate.weekDatesUntil(today)
                if (dates.isEmpty()) {
                    return@flatMapLatest flowOf(
                        WeekSummaryModel(
                            days = emptyList(),
                            totalEnergy = 0,
                            totalGoal = 0,
                            today = today,
                        )
                    )
                }
                val dayFlows =
                    dates.map { date ->
                        combine(
                            observeDiaryMealsUseCase.observeNutritionFacts(date),
                            goalsRepository.observeDailyGoals(date),
                            activityRepository.observeDailySummary(
                                date,
                                settings.stepsCaloriesPerStepKcal,
                            ),
                        ) { facts, goal, activity ->
                            val consumedEnergy = facts.energy.value ?: 0.0
                            val baseGoal = goal[NutritionFactsField.Energy]
                            val burnedEnergy = activity.totalEnergyKcal
                            val lockedSurplus = settings.lockedDaySurplus(date)?.surplusKcal
                            val goalWithActivity =
                                roundedEnergyKcal(baseGoal) + roundedEnergyKcal(burnedEnergy)
                            val energy =
                                lockedSurplus?.let { goalWithActivity + roundedEnergyKcal(it) }
                                    ?: roundedEnergyKcal(consumedEnergy)
                            val summary =
                                WeekDaySummaryModel(
                                    date = date,
                                    energy = energy,
                                    goal = goalWithActivity,
                                    locked = lockedSurplus != null,
                                    dietGoalReached =
                                        lockedSurplus == null &&
                                            date < today &&
                                            weekDayDietGoalReached(
                                                energy = energy,
                                                goal = goalWithActivity,
                                                dietEnergyDeficitKcal =
                                                    settings.effectiveDietEnergyDeficitKcal(date),
                                            ),
                                )
                            summary to
                                GoalEnergyOptimizationDay(
                                    date = date,
                                    consumedEnergyKcal = consumedEnergy,
                                    baseEnergyGoalKcal = baseGoal,
                                    burnedEnergyKcal = burnedEnergy,
                                    dietEnergyDeficitKcal =
                                        settings.effectiveDietEnergyDeficitKcal(date) ?: 0.0,
                                    lockedSurplusKcal = lockedSurplus,
                                )
                        }
                    }

                // The days ahead only matter for the running week's outlook and carry-over.
                val dietPlanEnabled =
                    dates.last() == today &&
                        (settings.effectiveDietEnergyDeficitKcal(today) ?: 0.0) > 0.0 &&
                        settings.weeklyGoalBalancingEnabled(today)
                val plannedFutureDates =
                    if (dietPlanEnabled) {
                        List(7 - today.dayOfWeek.isoDayNumber) {
                            today.plus(it + 1, DateTimeUnit.DAY)
                        }
                    } else {
                        emptyList()
                    }
                val plannedFutureDays =
                    if (plannedFutureDates.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        combine(
                            plannedFutureDates.map { futureDate ->
                                combine(
                                    observeDiaryMealsUseCase.observeNutritionFacts(futureDate),
                                    goalsRepository.observeDailyGoals(futureDate),
                                    activityRepository.observeDailySummary(
                                        futureDate,
                                        settings.stepsCaloriesPerStepKcal,
                                    ),
                                ) { facts, goal, activity ->
                                    GoalEnergyOptimizationDay(
                                        date = futureDate,
                                        consumedEnergyKcal = facts.energy.value ?: 0.0,
                                        baseEnergyGoalKcal = goal[NutritionFactsField.Energy],
                                        burnedEnergyKcal = activity.totalEnergyKcal,
                                        dietEnergyDeficitKcal =
                                            settings.effectiveDietEnergyDeficitKcal(futureDate)
                                                ?: 0.0,
                                        lockedSurplusKcal =
                                            settings.lockedDaySurplus(futureDate)?.surplusKcal,
                                    )
                                }
                            }
                        ) {
                            it.toList()
                        }
                    }

                combine(
                    combine(dayFlows) { it.toList() },
                    plannedFutureDays,
                    observeDietCarryOver(selectedDate, today, settings),
                ) { days, plannedFuture, carryOver ->
                    val summaries = days.map { it.first }
                    WeekSummaryModel(
                        days = summaries,
                        totalEnergy = summaries.sumOf { it.energy },
                        totalGoal = summaries.sumOf { it.goal },
                        today = today,
                        dietOutlook =
                            if (dietPlanEnabled) {
                                weekDietOutlook(
                                    today = today,
                                    weekDays = days.map { it.second },
                                    plannedFutureDays = plannedFuture,
                                    dietEnergyDeficitKcal =
                                        settings.effectiveDietEnergyDeficitKcal(today) ?: 0.0,
                                    maxEnergyDeficitKcal = settings.maxEnergyDeficitKcal,
                                    carriedOverKcal = carryOver.effectiveKcal,
                                )
                            } else {
                                null
                            },
                        carryOver =
                            roundedEnergyKcal(carryOver.kcal)
                                .takeIf { it > 0 }
                                ?.let {
                                    WeekCarryOverModel(
                                        kcal = it,
                                        dropped = carryOver.dropped,
                                        editable = dates.last() == today,
                                        progress =
                                            if (carryOver.dropped) {
                                                null
                                            } else {
                                                dietCarryOverProgress(
                                                    today = today,
                                                    weekDays = days.map { day -> day.second },
                                                    plannedFutureDays = plannedFuture,
                                                    openingCarryOverKcal = carryOver.kcal,
                                                    maxEnergyDeficitKcal =
                                                        settings.maxEnergyDeficitKcal,
                                                    minEnergyDeficitKcal =
                                                        settings.minEnergyDeficitKcal,
                                                )
                                            },
                                    )
                                },
                    )
                }
            }
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    val latestWeight: StateFlow<LatestWeightState> =
        weightRepository
            .observeEntries()
            .map { entries ->
                entries.firstOrNull()?.let { LatestWeightState.Measured(it.weightKg, it.date) }
                    ?: LatestWeightState.None
            }
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(2_000),
                initialValue = LatestWeightState.Loading,
            )
}

internal data class LockedDaySettings(
    val defaultSurplusKcal: Double,
    val lockedDays: List<LockedDaySurplus>,
)

internal data class TodayEnergyGoalValues(val goalKcal: Int, val remainingKcal: Int)

internal fun todayEnergyGoalValues(
    baseGoalKcal: Double,
    netEnergyKcal: Int,
    reductionKcal: Double?,
): TodayEnergyGoalValues? =
    reductionKcal
        ?.takeIf { it > 0.0 && it <= baseGoalKcal }
        ?.let {
            val goal = roundedEnergyKcal(baseGoalKcal - it)
            TodayEnergyGoalValues(goalKcal = goal, remainingKcal = goal - netEnergyKcal)
        }

/**
 * A day reaches the diet when its consumed energy stays at least the daily diet deficit below the
 * goal. Days without any logged energy never count as reached.
 */
internal fun weekDayDietGoalReached(energy: Int, goal: Int, dietEnergyDeficitKcal: Double?): Boolean {
    val deficit = dietEnergyDeficitKcal?.let(::roundedEnergyKcal) ?: return false
    return deficit > 0 && energy > 0 && goal > 0 && energy - goal <= -deficit
}

internal fun LocalDate.weekDatesUntil(today: LocalDate): List<LocalDate> {
    val weekStart = startOfWeek()
    return List(7) { weekStart.plus(it, DateTimeUnit.DAY) }.takeWhile { it <= today }
}

internal data class GoalCalculationDates(
    val calculationDate: LocalDate,
    val previousDays: List<LocalDate>,
    val plannedFutureDays: List<LocalDate>,
)

internal fun goalCalculationDates(selectedDate: LocalDate, today: LocalDate): GoalCalculationDates {
    val futureDateInCurrentWeek =
        selectedDate > today && selectedDate.startOfWeek() == today.startOfWeek()
    val calculationDate =
        if (selectedDate < today || futureDateInCurrentWeek) selectedDate else today
    val sharedWeek = selectedDate.startOfWeek() == calculationDate.startOfWeek()
    val previousDays =
        if (sharedWeek) {
            val weekStart = calculationDate.startOfWeek()
            List(calculationDate.dayOfWeek.isoDayNumber - 1) {
                weekStart.plus(it, DateTimeUnit.DAY)
            }
        } else {
            emptyList()
        }
    val plannedFutureDays =
        if (sharedWeek && selectedDate >= today) {
            val firstPlannedDate =
                if (futureDateInCurrentWeek) calculationDate
                else calculationDate.plus(1, DateTimeUnit.DAY)
            List(8 - firstPlannedDate.dayOfWeek.isoDayNumber) {
                firstPlannedDate.plus(it, DateTimeUnit.DAY)
            }
        } else {
            emptyList()
        }

    return GoalCalculationDates(
        calculationDate = calculationDate,
        previousDays = previousDays,
        plannedFutureDays = plannedFutureDays,
    )
}

private data class SelectedGoalDay(
    val consumedEnergy: Double,
    val burnedEnergy: Double,
    val baseEnergyGoal: Double,
    val proteins: Int,
    val proteinsGoal: Int,
    val carbohydrates: Int,
    val carbohydratesGoal: Int,
    val fats: Int,
    val fatsGoal: Int,
    val countedSteps: Long,
)

/** The weekly goal balancing as offered to the user for the current week. */
internal enum class WeeklyGoalBalancingChoice {
    Enabled,
    PausedThisWeek,
    Disabled,
}

internal fun Settings.weeklyGoalBalancingChoice(today: LocalDate): WeeklyGoalBalancingChoice =
    when {
        weeklyGoalBalancing == WeeklyGoalBalancing.Disabled -> WeeklyGoalBalancingChoice.Disabled
        weeklyGoalBalancingPausedForWeekOf(today) -> WeeklyGoalBalancingChoice.PausedThisWeek
        else -> WeeklyGoalBalancingChoice.Enabled
    }

internal fun availableGoalDisplayModes(
    currentWeek: Boolean,
    dietEnergyDeficitKcal: Double?,
    weeklyBalancingEnabled: Boolean = true,
    optimizedGoalEnabled: Boolean = true,
): List<GoalDisplayMode> =
    buildList {
        add(GoalDisplayMode.Normal)
        // The optimized goal only balances the week, so without balancing it is the normal goal.
        if (currentWeek && weeklyBalancingEnabled && optimizedGoalEnabled) {
            add(GoalDisplayMode.Optimized)
        }
        if (dietEnergyDeficitKcal != null) add(GoalDisplayMode.Diet)
    }

/** With the optimized goal turned off, a saved Optimized choice shows the diet goal instead. */
internal fun SettingsGoalDisplayMode.selectedGoalDisplayMode(
    currentWeek: Boolean,
    dietEnergyDeficitKcal: Double?,
    weeklyBalancingEnabled: Boolean = true,
    optimizedGoalEnabled: Boolean = true,
): GoalDisplayMode =
    when {
        this == SettingsGoalDisplayMode.Optimized && !optimizedGoalEnabled ->
            if (dietEnergyDeficitKcal != null) GoalDisplayMode.Diet else GoalDisplayMode.Normal
        this == SettingsGoalDisplayMode.Optimized && currentWeek && weeklyBalancingEnabled ->
            GoalDisplayMode.Optimized
        this == SettingsGoalDisplayMode.Diet && dietEnergyDeficitKcal != null ->
            GoalDisplayMode.Diet
        else -> GoalDisplayMode.Normal
    }

internal fun percentageEnergyGoalKcal(energyGoalKcal: Double, baseEnergyGoalKcal: Double): Int =
    if (energyGoalKcal > 0.0) {
        roundedEnergyKcal(energyGoalKcal)
    } else {
        roundedEnergyKcal(baseEnergyGoalKcal)
    }

internal fun GoalDisplayMode.summary(
    selectedDate: LocalDate,
    calculationDate: LocalDate,
    baseEnergyGoalKcal: Double,
    dietEnergyDeficitKcal: Double?,
    previousDays: List<GoalEnergyOptimizationDay>,
    plannedFutureDays: List<GoalEnergyOptimizationDay>,
    weeklyBalancingEnabled: Boolean,
    maxEnergyDeficitKcal: Double?,
    minEnergyDeficitKcal: Double? = null,
    carriedOverKcal: Double = 0.0,
): GoalDisplaySummaryModel {
    val adjustedGoal =
        if (this != GoalDisplayMode.Normal) {
            adjustedEnergyGoal(
                selectedDate = selectedDate,
                calculationDate = calculationDate,
                baseEnergyGoalKcal = baseEnergyGoalKcal,
                dailyEnergyDeficitKcal =
                    if (this == GoalDisplayMode.Diet) {
                        dietEnergyDeficitKcal ?: 0.0
                    } else {
                        0.0
                    },
                previousDays = previousDays,
                plannedFutureDays = plannedFutureDays,
                weeklyBalancingEnabled = weeklyBalancingEnabled,
                // Only the diet goal is limited; the optimized goal shows the whole balance.
                maxEnergyDeficitKcal =
                    maxEnergyDeficitKcal.takeIf { this == GoalDisplayMode.Diet },
                minEnergyDeficitKcal =
                    minEnergyDeficitKcal.takeIf { this == GoalDisplayMode.Diet },
                carriedOverKcal = if (this == GoalDisplayMode.Diet) carriedOverKcal else 0.0,
            )
        } else {
            null
        }
    val energyGoal = adjustedGoal?.energyGoalKcal ?: baseEnergyGoalKcal

    val showEnergyGoalValue =
        when (this) {
            GoalDisplayMode.Normal -> true
            GoalDisplayMode.Optimized,
            GoalDisplayMode.Diet ->
                energyGoalDiffersFromBase(
                    baseEnergyGoalKcal = baseEnergyGoalKcal,
                    adjustedEnergyGoalKcal = energyGoal,
                )
        }

    return GoalDisplaySummaryModel(
        mode = this,
        energyGoal = roundedEnergyKcal(energyGoal),
        showEnergyGoalValue = showEnergyGoalValue,
        percentageEnergyGoal =
            percentageEnergyGoalKcal(
                energyGoalKcal = energyGoal,
                baseEnergyGoalKcal = baseEnergyGoalKcal,
            ),
        uncaughtBalanceKcal =
            adjustedGoal
                ?.let { roundedEnergyKcal(it.uncaughtBalanceKcal - it.expiringCarryOverKcal) }
                ?.takeIf { it > 0 },
        expiringCarryOverKcal =
            adjustedGoal?.expiringCarryOverKcal?.let(::roundedEnergyKcal)?.takeIf { it > 0 },
    )
}
