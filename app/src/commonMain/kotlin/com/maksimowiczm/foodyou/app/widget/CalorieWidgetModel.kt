package com.maksimowiczm.foodyou.app.widget

import com.maksimowiczm.foodyou.app.ui.home.goals.GoalEnergyOptimizationDay
import com.maksimowiczm.foodyou.app.ui.home.goals.adjustedEnergyGoalKcal
import com.maksimowiczm.foodyou.app.ui.home.goals.energyGoalDiffersFromBase
import com.maksimowiczm.foodyou.app.ui.home.goals.optimizedEnergyGoalKcal
import com.maksimowiczm.foodyou.app.ui.home.goals.roundedEnergyKcal
import com.maksimowiczm.foodyou.app.ui.home.goals.roundedNetEnergyKcal
import com.maksimowiczm.foodyou.app.ui.home.goals.roundedRemainingEnergyKcal
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

internal data class CalorieWidgetModel(
    val date: LocalDate,
    val countedSteps: Long,
    val eatenKcal: Int,
    val burnedKcal: Int,
    val netKcal: Int,
    val normalGoalKcal: Int,
    val normalLeftKcal: Int,
    val optimizedGoalKcal: Int?,
    val optimizedLeftKcal: Int?,
    val dietGoalConfigured: Boolean,
    val dietGoalKcal: Int?,
    val dietLeftKcal: Int?,
    /** Off when the user turned the optimized goal off, so the widgets leave its place out. */
    val optimizedGoalEnabled: Boolean = true,
    /** The least distance between goal markers on the gauge's ring, set for the widget alone. */
    val markerGapDegrees: Int = DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES,
    /** The size of the diet goal's label in the gauge's opening, set for the widget alone. */
    val dietLabelSizePercent: Int = DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT,
    /** How a goal off the gauge's ring is marked on its end cap, as on the goals card. */
    val capMarkerStyle: GoalGaugeCapMarkerStyle = GoalGaugeCapMarkerStyle.Teardrop,
    /** When today's steps were last read, by a sync or automatically; null if not read today. */
    val stepsReadAt: Instant? = null,
)

internal fun calorieWidgetModel(
    today: LocalDate,
    eatenKcal: Double,
    burnedKcal: Double,
    countedSteps: Long = 0,
    baseGoalKcal: Double,
    dietEnergyDeficitKcal: Double?,
    todayEnergyGoalReductionKcal: Double? = null,
    previousDays: List<GoalEnergyOptimizationDay>,
    plannedFutureDays: List<GoalEnergyOptimizationDay> = emptyList(),
    weeklyBalancingEnabled: Boolean = true,
    optimizedGoalEnabled: Boolean = true,
    maxEnergyDeficitKcal: Double? = null,
    minEnergyDeficitKcal: Double? = null,
    dietCarryOverKcal: Double = 0.0,
    markerGapDegrees: Int = DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES,
    dietLabelSizePercent: Int = DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT,
    capMarkerStyle: GoalGaugeCapMarkerStyle = GoalGaugeCapMarkerStyle.Teardrop,
    stepsReadAt: Instant? = null,
): CalorieWidgetModel {
    val netEnergyKcal = roundedNetEnergyKcal(eatenKcal, burnedKcal)
    val optimizedGoal =
        optimizedEnergyGoalKcal(
            selectedDate = today,
            calculationDate = today,
            baseEnergyGoalKcal = baseGoalKcal,
            previousDays = previousDays,
            plannedFutureDays = plannedFutureDays,
            weeklyBalancingEnabled = weeklyBalancingEnabled,
        )
    val dietDeficit = dietEnergyDeficitKcal?.takeIf { it > 0.0 }
    val dietGoal =
        dietDeficit?.let {
            adjustedEnergyGoalKcal(
                selectedDate = today,
                calculationDate = today,
                baseEnergyGoalKcal = baseGoalKcal,
                dailyEnergyDeficitKcal = it,
                previousDays = previousDays,
                plannedFutureDays = plannedFutureDays,
                weeklyBalancingEnabled = weeklyBalancingEnabled,
                maxEnergyDeficitKcal = maxEnergyDeficitKcal,
                minEnergyDeficitKcal = minEnergyDeficitKcal,
                carriedOverKcal = dietCarryOverKcal,
            )
        }

    val baseNormalLeftKcal = roundedRemainingEnergyKcal(baseGoalKcal, netEnergyKcal)
    val effectiveNormalGoalKcal =
        todayEnergyGoalReductionKcal
            ?.takeIf { it > 0.0 && it <= baseGoalKcal }
            ?.let { baseGoalKcal - it } ?: baseGoalKcal
    val normalLeftKcal = roundedRemainingEnergyKcal(effectiveNormalGoalKcal, netEnergyKcal)
    val optimizedLeftKcal = roundedRemainingEnergyKcal(optimizedGoal, netEnergyKcal)
    val showOptimized = optimizedGoalEnabled && optimizedLeftKcal != baseNormalLeftKcal
    val showDiet =
        dietGoal?.let {
            energyGoalDiffersFromBase(
                baseEnergyGoalKcal = baseGoalKcal,
                adjustedEnergyGoalKcal = it,
            )
        } == true

    return CalorieWidgetModel(
        date = today,
        countedSteps = countedSteps,
        eatenKcal = roundedEnergyKcal(eatenKcal),
        burnedKcal = roundedEnergyKcal(burnedKcal),
        netKcal = netEnergyKcal,
        normalGoalKcal = roundedEnergyKcal(effectiveNormalGoalKcal),
        normalLeftKcal = normalLeftKcal,
        optimizedGoalKcal = roundedEnergyKcal(optimizedGoal).takeIf { showOptimized },
        optimizedLeftKcal = optimizedLeftKcal.takeIf { showOptimized },
        dietGoalConfigured = dietDeficit != null,
        dietGoalKcal = dietGoal?.takeIf { showDiet }?.let(::roundedEnergyKcal),
        dietLeftKcal =
            dietGoal?.takeIf { showDiet }?.let { roundedRemainingEnergyKcal(it, netEnergyKcal) },
        optimizedGoalEnabled = optimizedGoalEnabled,
        markerGapDegrees = markerGapDegrees,
        dietLabelSizePercent = dietLabelSizePercent,
        capMarkerStyle = capMarkerStyle,
        stepsReadAt = stepsReadAt,
    )
}
