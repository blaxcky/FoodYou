package com.maksimowiczm.foodyou.activity.domain.usecase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActivityCalculationsTest {
    @Test
    fun netEnergySubtractsBurnedEnergy() {
        assertEquals(1550.0, calculateNetEnergyKcal(consumedKcal = 2000.0, burnedKcal = 450.0))
    }

    @Test
    fun stepEnergyUsesConfiguredKcalPerStep() {
        assertEquals(40.0, calculateStepEnergyKcal(steps = 10_000, kcalPerStep = 0.004))
    }

    @Test
    fun stepEnergyIsZeroUntilUserConfiguresFactor() {
        assertEquals(0.0, calculateStepEnergyKcal(steps = 10_000, kcalPerStep = null))
    }

    @Test
    fun suggestedKcalPerStepIsConservativeAndRoundedDown() {
        // 80 kg × 0.5 kcal/kg/km × 0.00072 km = 0.0288
        assertEquals(0.028, suggestKcalPerStep(weightKg = 80.0, heightCm = 180.0))
        // 110 kg × 0.5 kcal/kg/km × 0.000744 km = 0.04092
        assertEquals(0.040, suggestKcalPerStep(weightKg = 110.0, heightCm = 186.0))
    }

    @Test
    fun suggestedKcalPerStepKeepsExactValues() {
        // Every multiple of 25 kg at 200 cm lands exactly on a multiple of 0.01.
        listOf(25.0 to 0.01, 50.0 to 0.02, 75.0 to 0.03, 100.0 to 0.04, 125.0 to 0.05).forEach {
            (weightKg, expected) ->
            assertEquals(expected, suggestKcalPerStep(weightKg, heightCm = 200.0))
        }
        assertEquals(0.036, suggestKcalPerStep(weightKg = 100.0, heightCm = 180.0))
    }

    @Test
    fun suggestedKcalPerStepNeedsWeightAndPlausibleHeight() {
        assertNull(suggestKcalPerStep(weightKg = null, heightCm = 180.0))
        assertNull(suggestKcalPerStep(weightKg = 0.0, heightCm = 180.0))
        assertNull(suggestKcalPerStep(weightKg = 80.0, heightCm = null))
        assertNull(suggestKcalPerStep(weightKg = 80.0, heightCm = 1.8))
    }

    @Test
    fun discountedActivityEnergyAppliesPercentDiscount() {
        assertEquals(
            400.0,
            calculateDiscountedActivityEnergyKcal(energyKcal = 500.0, discountPercent = 20.0),
        )
    }

    @Test
    fun discountedActivityEnergyWithZeroDiscountKeepsEnergy() {
        assertEquals(
            500.0,
            calculateDiscountedActivityEnergyKcal(energyKcal = 500.0, discountPercent = 0.0),
        )
    }

    @Test
    fun completeActivityDiscountPercentAcceptsCommaDecimalNumber() {
        assertEquals(20.5, "20,5".toCompleteActivityDiscountPercentOrNull())
    }

    @Test
    fun completeActivityDiscountPercentRejectsIncompleteInput() {
        assertNull("20,".toCompleteActivityDiscountPercentOrNull())
    }

    @Test
    fun completeActivityDiscountPercentRejectsValuesOutsidePercentRange() {
        assertNull("-1".toCompleteActivityDiscountPercentOrNull())
        assertNull("100.1".toCompleteActivityDiscountPercentOrNull())
    }
}
