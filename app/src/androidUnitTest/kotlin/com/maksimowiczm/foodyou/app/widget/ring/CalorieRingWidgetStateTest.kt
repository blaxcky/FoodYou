package com.maksimowiczm.foodyou.app.widget.ring

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.maksimowiczm.foodyou.app.widget.calorieWidgetModel
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class CalorieRingWidgetStateTest {
    @Test
    fun roundTripsModelWithAllGoals() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 9, 15),
                eatenKcal = 2960.0,
                burnedKcal = 307.0,
                countedSteps = 8_169,
                baseGoalKcal = 2100.0,
                dietEnergyDeficitKcal = 500.0,
                previousDays = emptyList(),
                dietLabelSizePercent = 130,
                capMarkerStyle = GoalGaugeCapMarkerStyle.Diamond,
                stepsReadAt = Instant.fromEpochSeconds(1_789_482_720),
            )

        val preferences = mutablePreferencesOf().apply { write(model) }

        assertEquals(model, preferences.toCalorieWidgetModel())
    }

    @Test
    fun roundTripsModelWithoutOptionalGoalsAndClearsStaleValues() {
        val withGoals =
            calorieWidgetModel(
                today = LocalDate(2026, 9, 15),
                eatenKcal = 1000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 300.0,
                previousDays = emptyList(),
            )
        val withoutGoals =
            calorieWidgetModel(
                today = LocalDate(2026, 9, 16),
                eatenKcal = 1000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = null,
                previousDays = emptyList(),
            )

        val preferences = mutablePreferencesOf().apply { write(withGoals) }
        preferences.write(withoutGoals)

        assertEquals(withoutGoals, preferences.toCalorieWidgetModel())
        assertFalse(preferences.toCalorieWidgetModel()!!.dietGoalConfigured)
        assertNull(preferences.toCalorieWidgetModel()?.dietLeftKcal)
    }

    @Test
    fun roundTripsConfiguredDietWithoutDistinctGoal() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 9, 15),
                eatenKcal = 1000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 0.4,
                previousDays = emptyList(),
            )

        val restored = mutablePreferencesOf().apply { write(model) }.toCalorieWidgetModel()!!

        assertTrue(restored.dietGoalConfigured)
        assertNull(restored.dietGoalKcal)
        assertNull(restored.dietLeftKcal)
    }

    @Test
    fun restoresConfiguredDietFromLegacyStateWithDietValues() {
        val restored =
            mutablePreferencesOf(
                    CalorieRingWidgetState.date to "2026-09-15",
                    CalorieRingWidgetState.dietGoalKcal to 1700,
                    CalorieRingWidgetState.dietLeftKcal to 700,
                )
                .toCalorieWidgetModel()!!

        assertTrue(restored.dietGoalConfigured)
        assertEquals(1700, restored.dietGoalKcal)
        assertEquals(700, restored.dietLeftKcal)
    }

    @Test
    fun roundTripsOptimizedGoalTurnedOffAndDefaultsToOn() {
        val model =
            calorieWidgetModel(
                today = LocalDate(2026, 9, 15),
                eatenKcal = 1000.0,
                burnedKcal = 0.0,
                baseGoalKcal = 2000.0,
                dietEnergyDeficitKcal = 300.0,
                previousDays = emptyList(),
                optimizedGoalEnabled = false,
            )

        assertEquals(
            model,
            mutablePreferencesOf().apply { write(model) }.toCalorieWidgetModel(),
        )
        assertTrue(
            mutablePreferencesOf(CalorieRingWidgetState.date to "2026-09-15")
                .toCalorieWidgetModel()!!
                .optimizedGoalEnabled
        )
    }

    @Test
    fun emptyStateHasNoModel() {
        assertNull(mutablePreferencesOf().toCalorieWidgetModel())
    }
}
