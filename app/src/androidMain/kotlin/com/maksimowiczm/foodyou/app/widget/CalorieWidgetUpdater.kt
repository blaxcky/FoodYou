package com.maksimowiczm.foodyou.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.maksimowiczm.foodyou.R
import com.maksimowiczm.foodyou.activity.TodaySteps
import com.maksimowiczm.foodyou.activity.domain.repository.ActivityRepository
import com.maksimowiczm.foodyou.app.infrastructure.android.ACTION_OPEN_HOME
import com.maksimowiczm.foodyou.app.infrastructure.android.MainActivity
import com.maksimowiczm.foodyou.app.infrastructure.android.barcodeScanIntent
import com.maksimowiczm.foodyou.app.infrastructure.android.quickCaptureCameraIntent
import com.maksimowiczm.foodyou.app.ui.home.goals.DietCarryOverSource
import com.maksimowiczm.foodyou.app.ui.home.goals.GoalEnergyOptimizationDay
import com.maksimowiczm.foodyou.app.ui.home.goals.startOfWeek
import com.maksimowiczm.foodyou.common.domain.date.DateProvider
import com.maksimowiczm.foodyou.common.domain.food.NutritionFactsField
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.fooddiary.domain.usecase.ObserveDiaryMealsUseCase
import com.maksimowiczm.foodyou.goals.domain.repository.GoalsRepository
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import com.maksimowiczm.foodyou.settings.domain.entity.effectiveDietEnergyDeficitKcal
import com.maksimowiczm.foodyou.settings.domain.entity.effectiveTodayEnergyGoalAdjustment
import com.maksimowiczm.foodyou.settings.domain.entity.lockedDaySurplus
import com.maksimowiczm.foodyou.settings.domain.entity.weeklyGoalBalancingEnabled
import java.time.format.DateTimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate

internal class CalorieWidgetUpdater(
    private val observeDiaryMealsUseCase: ObserveDiaryMealsUseCase,
    private val goalsRepository: GoalsRepository,
    private val activityRepository: ActivityRepository,
    private val settingsRepository: UserPreferencesRepository<Settings>,
    private val dateProvider: DateProvider,
    private val snapshotStore: CalorieWidgetSnapshotStore,
) {

    suspend fun update(
        context: Context,
        appWidgetIds: IntArray,
        load: suspend () -> CalorieWidgetModel = ::loadModel,
    ) {
        if (appWidgetIds.isEmpty()) return

        val manager = AppWidgetManager.getInstance(context)
        val model = load()
        appWidgetIds.forEach { appWidgetId ->
            manager.updateAppWidget(
                appWidgetId,
                createRemoteViews(context, manager, appWidgetId, model),
            )
        }
    }

    /** Returns whether the widgets have to be updated to show [steps]. */
    suspend fun saveSteps(steps: TodaySteps): Boolean = snapshotStore.saveSteps(steps)

    /** What the widgets show with the latest steps, calculated anew only when the day changed. */
    suspend fun loadShownModel(): CalorieWidgetModel =
        snapshotStore.model()?.takeIf { it.date == dateProvider.now().date } ?: loadModel()

    internal suspend fun loadModel(): CalorieWidgetModel {
        val settings = settingsRepository.observe().first()
        val today = dateProvider.now().date
        val facts = observeDiaryMealsUseCase.observeNutritionFacts(today).first()
        val goal = goalsRepository.observeDailyGoals(today).first()
        val activity =
            activityRepository
                .observeDailySummary(today, settings.stepsCaloriesPerStepKcal)
                .first()
        // Without weekly balancing the goals ignore the week's other days, so skip loading them.
        val weeklyBalancingEnabled = settings.weeklyGoalBalancingEnabled(today)
        val previousDays =
            previousWeekDates(today).filter { weeklyBalancingEnabled }.map { date ->
                val previousFacts = observeDiaryMealsUseCase.observeNutritionFacts(date).first()
                val previousGoal = goalsRepository.observeDailyGoals(date).first()
                val previousActivity =
                    activityRepository
                        .observeDailySummary(date, settings.stepsCaloriesPerStepKcal)
                        .first()

                GoalEnergyOptimizationDay(
                    date = date,
                    consumedEnergyKcal = previousFacts.energy.value ?: 0.0,
                    baseEnergyGoalKcal = previousGoal[NutritionFactsField.Energy],
                    burnedEnergyKcal = previousActivity.totalEnergyKcal,
                    dietEnergyDeficitKcal =
                        settings.effectiveDietEnergyDeficitKcal(date) ?: 0.0,
                    lockedSurplusKcal = settings.lockedDaySurplus(date)?.surplusKcal,
                )
            }
        val plannedFutureDays =
            futureWeekDates(today).filter { weeklyBalancingEnabled }.map { date ->
                val futureFacts = observeDiaryMealsUseCase.observeNutritionFacts(date).first()
                val futureGoal = goalsRepository.observeDailyGoals(date).first()
                val futureActivity =
                    activityRepository
                        .observeDailySummary(date, settings.stepsCaloriesPerStepKcal)
                        .first()

                GoalEnergyOptimizationDay(
                    date = date,
                    consumedEnergyKcal = futureFacts.energy.value ?: 0.0,
                    baseEnergyGoalKcal = futureGoal[NutritionFactsField.Energy],
                    burnedEnergyKcal = futureActivity.totalEnergyKcal,
                    dietEnergyDeficitKcal =
                        settings.effectiveDietEnergyDeficitKcal(date) ?: 0.0,
                    lockedSurplusKcal = settings.lockedDaySurplus(date)?.surplusKcal,
                )
            }

        val dietCarryOver =
            DietCarryOverSource(observeDiaryMealsUseCase, goalsRepository, activityRepository)
                .observe(today, settings)
                .first()
        val stepsSyncedAt = activity.stepsSyncedAt
        val newerSteps =
            snapshotStore.steps()?.takeIf {
                settings.healthConnectStepsEnabled &&
                    it.date == today &&
                    (stepsSyncedAt == null || it.readAt > stepsSyncedAt)
            }

        return calorieWidgetModel(
            today = today,
            eatenKcal = facts.energy.value ?: 0.0,
            burnedKcal = activity.totalEnergyKcal,
            countedSteps = newerSteps?.countedSteps ?: activity.countedSteps,
            baseGoalKcal = goal[NutritionFactsField.Energy],
            dietEnergyDeficitKcal = settings.effectiveDietEnergyDeficitKcal(today),
            todayEnergyGoalReductionKcal =
                settings.effectiveTodayEnergyGoalAdjustment(today, today)?.reductionKcal,
            previousDays = previousDays,
            plannedFutureDays = plannedFutureDays,
            weeklyBalancingEnabled = weeklyBalancingEnabled,
            optimizedGoalEnabled = settings.optimizedGoalEnabled,
            maxEnergyDeficitKcal = settings.maxEnergyDeficitKcal,
            minEnergyDeficitKcal = settings.minEnergyDeficitKcal,
            dietCarryOverKcal = dietCarryOver.effectiveKcal,
            markerGapDegrees = settings.widgetGaugeMarkerGapDegrees,
            dietLabelSizePercent = settings.widgetGaugeDietLabelSizePercent,
            capMarkerStyle = settings.goalGaugeCapMarkerStyle,
        ).also { snapshotStore.saveModel(it) }
    }

    private fun createRemoteViews(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        model: CalorieWidgetModel,
    ): RemoteViews =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RemoteViews(
                mapOf(
                    CalorieWidgetLayoutSelector.mediumSize to
                        createCalorieWidgetRemoteViews(context, R.layout.widget_calories_medium, model),
                    CalorieWidgetLayoutSelector.largeSize to
                        createCalorieWidgetRemoteViews(context, R.layout.widget_calories_large, model),
                )
            )
        } else {
            createCalorieWidgetRemoteViews(context, layout(manager, appWidgetId), model)
        }

    private fun layout(manager: AppWidgetManager, appWidgetId: Int): Int =
        CalorieWidgetLayoutSelector.layout(manager.getAppWidgetOptions(appWidgetId))
}

internal fun createCalorieWidgetRemoteViews(context: Context, layout: Int, model: CalorieWidgetModel) =
    RemoteViews(context.packageName, layout).apply { setValues(context, model) }

private fun RemoteViews.setValues(context: Context, model: CalorieWidgetModel) {
    setOnClickPendingIntent(
        R.id.widget_calories_root,
        calorieWidgetLaunchPendingIntent(context),
    )
    setOnClickPendingIntent(
        R.id.widget_calories_eaten_section,
        calorieWidgetQuickCapturePendingIntent(context),
    )
    setOnClickPendingIntent(
        R.id.widget_calories_burned_section,
        calorieWidgetScanBarcodePendingIntent(context),
    )
    setTextViewText(R.id.widget_calories_date, context.formatWidgetDate(model.date))
    val steps = context.formatWidgetNumber(model.countedSteps)
    setTextViewText(R.id.widget_calories_steps, steps)
    setContentDescription(
        R.id.widget_calories_steps,
        context.getString(R.string.widget_calories_steps_format, steps),
    )
    setTextViewText(R.id.widget_calories_eaten, context.formatWidgetNumber(model.eatenKcal))
    setTextViewText(R.id.widget_calories_burned, context.formatWidgetNumber(model.burnedKcal))
    setTextViewText(R.id.widget_calories_left_normal, context.formatWidgetNumber(model.normalLeftKcal))
    setTextViewText(
        R.id.widget_calories_left_optimized,
        model.optimizedLeftKcal?.let { context.formatWidgetNumber(it) } ?: "-",
    )
    setTextViewText(
        R.id.widget_calories_left_diet,
        model.dietLeftKcal?.let { context.formatWidgetNumber(it) } ?: "--",
    )
    setLeftColors(
        context = context,
        cardId = R.id.widget_calories_left_normal_card,
        valueId = R.id.widget_calories_left_normal,
        value = model.normalLeftKcal,
    )
    setViewVisibility(
        R.id.widget_calories_left_optimized_card,
        if (model.optimizedGoalEnabled) View.VISIBLE else View.GONE,
    )
    if (model.optimizedLeftKcal == null) {
        setInt(
            R.id.widget_calories_left_optimized,
            "setTextColor",
            context.getColor(R.color.widget_calories_muted_text),
        )
        setInt(
            R.id.widget_calories_left_optimized_card,
            "setBackgroundResource",
            R.drawable.widget_calories_left_optimized,
        )
    } else {
        setLeftColors(
            context = context,
            cardId = R.id.widget_calories_left_optimized_card,
            valueId = R.id.widget_calories_left_optimized,
            value = model.optimizedLeftKcal,
        )
    }
    if (model.dietLeftKcal == null) {
        setInt(
            R.id.widget_calories_left_diet,
            "setTextColor",
            context.getColor(R.color.widget_calories_muted_text),
        )
        setInt(
            R.id.widget_calories_left_diet_card,
            "setBackgroundResource",
            R.drawable.widget_calories_left_diet,
        )
    } else {
        setLeftColors(
            context = context,
            cardId = R.id.widget_calories_left_diet_card,
            valueId = R.id.widget_calories_left_diet,
            value = model.dietLeftKcal,
        )
    }
    setViewVisibility(
        R.id.widget_calories_diet_disabled,
        if (model.dietGoalConfigured) View.GONE else View.VISIBLE,
    )
    setViewVisibility(
        R.id.widget_calories_diet_unit,
        if (model.dietGoalConfigured) View.VISIBLE else View.GONE,
    )
}

private fun RemoteViews.setLeftColors(
    context: Context,
    cardId: Int,
    valueId: Int,
    value: Int,
) {
    val isOpen = value >= 0
    setInt(
        valueId,
        "setTextColor",
        context.getColor(
            if (isOpen) R.color.widget_calories_green else R.color.widget_calories_red
        ),
    )
    setInt(
        cardId,
        "setBackgroundResource",
        if (isOpen) {
            R.drawable.widget_calories_left_normal
        } else {
            R.drawable.widget_calories_left_negative
        },
    )
}

internal fun calorieWidgetLaunchPendingIntent(context: Context): PendingIntent =
    widgetPendingIntent(context, REQUEST_CODE_LAUNCH, calorieWidgetLaunchIntent(context))

internal fun calorieWidgetQuickCapturePendingIntent(context: Context): PendingIntent =
    widgetPendingIntent(context, REQUEST_CODE_QUICK_CAPTURE, quickCaptureCameraIntent(context))

internal fun calorieWidgetScanBarcodePendingIntent(context: Context): PendingIntent =
    widgetPendingIntent(context, REQUEST_CODE_SCAN_BARCODE, barcodeScanIntent(context))

private const val REQUEST_CODE_LAUNCH = 0
private const val REQUEST_CODE_QUICK_CAPTURE = 1
private const val REQUEST_CODE_SCAN_BARCODE = 2

private fun widgetPendingIntent(context: Context, requestCode: Int, intent: Intent): PendingIntent =
    PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

internal fun calorieWidgetLaunchIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = ACTION_OPEN_HOME
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

private fun previousWeekDates(today: LocalDate): List<LocalDate> {
    val weekStart = today.startOfWeek()
    return List(today.dayOfWeek.ordinal) { weekStart.plus(it, DateTimeUnit.DAY) }
}

private fun futureWeekDates(today: LocalDate): List<LocalDate> {
    val weekStart = today.startOfWeek()
    return List(6 - today.dayOfWeek.ordinal) {
        weekStart.plus(today.dayOfWeek.ordinal + it + 1, DateTimeUnit.DAY)
    }
}

internal fun Context.formatWidgetNumber(value: Int): String =
    NumberFormat.getIntegerInstance().format(value)

internal fun Context.formatWidgetNumber(value: Long): String =
    NumberFormat.getIntegerInstance().format(value)

internal fun Context.formatWidgetDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    val formattedDate =
        DateTimeFormatter.ofPattern(
                if (locale.language == Locale.GERMAN.language) {
                    "d. MMM"
                } else {
                    "MMM d"
                },
                locale,
            )
            .format(date.toJavaLocalDate())
    return getString(R.string.widget_calories_today_format, formattedDate)
}
