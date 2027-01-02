package com.maksimowiczm.foodyou.activity.domain.usecase

import kotlin.math.floor

/**
 * Net cost of level walking: the 0.1 ml O2/kg/m horizontal term of the ACSM walking equation at
 * 5 kcal per litre of O2. Measured values are mostly higher, so this is a cautious figure. The
 * equation's resting term is left out because the energy goal already covers resting energy.
 */
private const val NET_WALKING_KCAL_PER_KG_PER_KM = 0.5

/** Slightly below the common 0.414, because everyday steps are often short. */
private const val STEP_LENGTH_PER_HEIGHT = 0.40

private const val CENTIMETERS_PER_KILOMETER = 100_000.0

/** Keeps floating-point noise from rounding an exact value such as 0.036 down to 0.035. */
private const val ROUNDING_TOLERANCE = 1e-9

/** Body heights outside this range are treated as typing errors or unfinished input. */
val PLAUSIBLE_HEIGHT_CM = 100.0..250.0

fun calculateStepEnergyKcal(steps: Long, kcalPerStep: Double?): Double =
    steps.coerceAtLeast(0) * (kcalPerStep ?: 0.0).coerceAtLeast(0.0)

/**
 * Conservative suggestion for the energy of one step, rounded down to three decimals, or null when
 * the weight or a plausible height is missing.
 */
fun suggestKcalPerStep(weightKg: Double?, heightCm: Double?): Double? {
    val weight = weightKg?.takeIf { it > 0.0 } ?: return null
    val height = heightCm?.takeIf { it in PLAUSIBLE_HEIGHT_CM } ?: return null
    val stepLengthKm = height * STEP_LENGTH_PER_HEIGHT / CENTIMETERS_PER_KILOMETER
    val kcalPerStep = weight * NET_WALKING_KCAL_PER_KG_PER_KM * stepLengthKm
    return (floor(kcalPerStep * 1_000.0 + ROUNDING_TOLERANCE) / 1_000.0).takeIf { it > 0.0 }
}

fun calculateNetEnergyKcal(consumedKcal: Double, burnedKcal: Double): Double =
    consumedKcal - burnedKcal

fun calculateDiscountedActivityEnergyKcal(energyKcal: Double, discountPercent: Double): Double =
    energyKcal * (1.0 - discountPercent / 100.0)

fun String.toCompleteActivityDiscountPercentOrNull(): Double? {
    val normalized = trim().replace(',', '.')
    if (normalized.isEmpty() || normalized.endsWith(".")) return null

    return normalized.toDoubleOrNull()?.takeIf { it in 0.0..100.0 }
}
