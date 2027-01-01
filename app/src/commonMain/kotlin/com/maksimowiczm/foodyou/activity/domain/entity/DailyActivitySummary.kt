package com.maksimowiczm.foodyou.activity.domain.entity

import kotlin.time.Instant

data class DailyActivitySummary(
    val rawSteps: Long,
    val excludedSteps: Long,
    val countedSteps: Long,
    val stepEnergyKcal: Double,
    val manualEnergyKcal: Double,
    val totalEnergyKcal: Double,
    val importedEnergyKcal: Double = 0.0,
    val workoutEnergyKcal: Double = 0.0,
    /** When the steps were last synced; null without a sync of this day. */
    val stepsSyncedAt: Instant? = null,
)
