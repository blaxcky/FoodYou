package com.maksimowiczm.foodyou.app.ui.activity

import com.maksimowiczm.foodyou.goals.domain.entity.BasalMetabolicRateProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActivitySettingsViewModelTest {
    @Test
    fun kcalPerStepTextKeepsCurrentInputOverPersistedValue() {
        assertEquals("0,", kcalPerStepText(input = "0,", persisted = 0.0))
    }

    @Test
    fun kcalPerStepTextUsesPersistedValueWhenInputHasNotBeenEdited() {
        assertEquals("0.004", kcalPerStepText(input = null, persisted = 0.004))
    }

    @Test
    fun kcalPerStepTextAllowsEmptyInput() {
        assertEquals("", kcalPerStepText(input = "", persisted = 0.0))
    }

    @Test
    fun completeKcalPerStepAcceptsCommaDecimalNumber() {
        assertEquals(0.004, "0,004".toCompleteKcalPerStepOrNull())
    }

    @Test
    fun completeKcalPerStepRejectsIntermediateDecimalSeparator() {
        assertNull("0,".toCompleteKcalPerStepOrNull())
        assertNull("0.".toCompleteKcalPerStepOrNull())
    }

    @Test
    fun suggestionUsesStoredHeightWithoutAskingForIt() {
        val suggestion = kcalPerStepSuggestion(bodyProfile(heightCm = 180.0), heightInput = null)

        assertEquals(0.026, suggestion.kcalPerStep)
        assertEquals(180.0, suggestion.heightCm)
        assertNull(suggestion.heightInput)
    }

    @Test
    fun suggestionAsksForMissingOrImplausibleHeight() {
        listOf(null, 1.8).forEach { heightCm ->
            val suggestion = kcalPerStepSuggestion(bodyProfile(heightCm), heightInput = null)

            assertNull(suggestion.kcalPerStep)
            assertEquals("", suggestion.heightInput)
        }
    }

    @Test
    fun heightFieldStaysVisibleWhileItsInputIsSaved() {
        val unfinished = kcalPerStepSuggestion(bodyProfile(heightCm = null), heightInput = "18")
        val saved = kcalPerStepSuggestion(bodyProfile(heightCm = 180.0), heightInput = "180")
        val corrected = kcalPerStepSuggestion(bodyProfile(heightCm = 180.0), heightInput = "18")

        assertNull(unfinished.kcalPerStep)
        assertEquals("18", unfinished.heightInput)
        assertEquals(0.026, saved.kcalPerStep)
        assertEquals("180", saved.heightInput)
        assertNull(corrected.kcalPerStep)
    }

    private fun bodyProfile(heightCm: Double?) =
        BasalMetabolicRateProfile.Empty.copy(weightKg = 80.0, heightCm = heightCm)

    @Test
    fun dailyStepGoalTextPrefersInputOverPersistedValue() {
        assertEquals("", dailyStepGoalText(input = "", persisted = 8_000))
        assertEquals("8000", dailyStepGoalText(input = null, persisted = 8_000))
        assertEquals("", dailyStepGoalText(input = null, persisted = null))
    }

    @Test
    fun dailyStepGoalAcceptsOnlyPositiveWholeNumbers() {
        assertEquals(8_000, "8000".toDailyStepGoalOrNull())
        assertNull("0".toDailyStepGoalOrNull())
        assertNull("".toDailyStepGoalOrNull())
    }
}
