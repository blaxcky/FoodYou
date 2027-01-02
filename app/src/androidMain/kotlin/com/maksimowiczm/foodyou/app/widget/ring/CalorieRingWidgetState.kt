package com.maksimowiczm.foodyou.app.widget.ring

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maksimowiczm.foodyou.app.widget.CalorieWidgetModel
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/** Stores the widget model in the Glance widget state so `update()` always renders fresh data. */
internal object CalorieRingWidgetState {
    val date = stringPreferencesKey("date")
    val countedSteps = longPreferencesKey("counted_steps")
    val eatenKcal = intPreferencesKey("eaten_kcal")
    val burnedKcal = intPreferencesKey("burned_kcal")
    val netKcal = intPreferencesKey("net_kcal")
    val normalGoalKcal = intPreferencesKey("normal_goal_kcal")
    val normalLeftKcal = intPreferencesKey("normal_left_kcal")
    val optimizedGoalKcal = intPreferencesKey("optimized_goal_kcal")
    val optimizedLeftKcal = intPreferencesKey("optimized_left_kcal")
    val optimizedGoalEnabled = booleanPreferencesKey("optimized_goal_enabled")
    val dietGoalConfigured = booleanPreferencesKey("diet_goal_configured")
    val dietGoalKcal = intPreferencesKey("diet_goal_kcal")
    val dietLeftKcal = intPreferencesKey("diet_left_kcal")
    val markerGapDegrees = intPreferencesKey("marker_gap_degrees")
    val dietLabelSizePercent = intPreferencesKey("diet_label_size_percent")
    val capMarkerStyle = stringPreferencesKey("cap_marker_style")
    val stepsReadAt = longPreferencesKey("steps_read_at")
}

internal fun MutablePreferences.write(model: CalorieWidgetModel) {
    this[CalorieRingWidgetState.date] = model.date.toString()
    this[CalorieRingWidgetState.countedSteps] = model.countedSteps
    this[CalorieRingWidgetState.eatenKcal] = model.eatenKcal
    this[CalorieRingWidgetState.burnedKcal] = model.burnedKcal
    this[CalorieRingWidgetState.netKcal] = model.netKcal
    this[CalorieRingWidgetState.normalGoalKcal] = model.normalGoalKcal
    this[CalorieRingWidgetState.normalLeftKcal] = model.normalLeftKcal
    setOrRemove(CalorieRingWidgetState.optimizedGoalKcal, model.optimizedGoalKcal)
    setOrRemove(CalorieRingWidgetState.optimizedLeftKcal, model.optimizedLeftKcal)
    this[CalorieRingWidgetState.optimizedGoalEnabled] = model.optimizedGoalEnabled
    this[CalorieRingWidgetState.dietGoalConfigured] = model.dietGoalConfigured
    setOrRemove(CalorieRingWidgetState.dietGoalKcal, model.dietGoalKcal)
    setOrRemove(CalorieRingWidgetState.dietLeftKcal, model.dietLeftKcal)
    this[CalorieRingWidgetState.markerGapDegrees] = model.markerGapDegrees
    this[CalorieRingWidgetState.dietLabelSizePercent] = model.dietLabelSizePercent
    this[CalorieRingWidgetState.capMarkerStyle] = model.capMarkerStyle.name
    setOrRemove(CalorieRingWidgetState.stepsReadAt, model.stepsReadAt?.epochSeconds)
}

private fun <T : Any> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
    if (value == null) remove(key) else this[key] = value
}

internal fun Preferences.toCalorieWidgetModel(): CalorieWidgetModel? {
    val date = this[CalorieRingWidgetState.date]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return null
    val dietGoalKcal = this[CalorieRingWidgetState.dietGoalKcal]
    val dietLeftKcal = this[CalorieRingWidgetState.dietLeftKcal]
    return CalorieWidgetModel(
        date = date,
        countedSteps = this[CalorieRingWidgetState.countedSteps] ?: 0L,
        eatenKcal = this[CalorieRingWidgetState.eatenKcal] ?: 0,
        burnedKcal = this[CalorieRingWidgetState.burnedKcal] ?: 0,
        netKcal = this[CalorieRingWidgetState.netKcal] ?: 0,
        normalGoalKcal = this[CalorieRingWidgetState.normalGoalKcal] ?: 0,
        normalLeftKcal = this[CalorieRingWidgetState.normalLeftKcal] ?: 0,
        optimizedGoalKcal = this[CalorieRingWidgetState.optimizedGoalKcal],
        optimizedLeftKcal = this[CalorieRingWidgetState.optimizedLeftKcal],
        dietGoalConfigured =
            this[CalorieRingWidgetState.dietGoalConfigured]
                ?: (dietGoalKcal != null || dietLeftKcal != null),
        dietGoalKcal = dietGoalKcal,
        dietLeftKcal = dietLeftKcal,
        optimizedGoalEnabled = this[CalorieRingWidgetState.optimizedGoalEnabled] ?: true,
        markerGapDegrees =
            this[CalorieRingWidgetState.markerGapDegrees] ?: DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES,
        dietLabelSizePercent =
            this[CalorieRingWidgetState.dietLabelSizePercent]
                ?: DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT,
        capMarkerStyle =
            this[CalorieRingWidgetState.capMarkerStyle]
                ?.let { name -> GoalGaugeCapMarkerStyle.entries.firstOrNull { it.name == name } }
                ?: GoalGaugeCapMarkerStyle.Teardrop,
        stepsReadAt = this[CalorieRingWidgetState.stepsReadAt]?.let(Instant::fromEpochSeconds),
    )
}
