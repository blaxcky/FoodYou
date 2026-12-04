package com.maksimowiczm.foodyou.weight.domain.entity

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/** A body value the user defined themselves, such as waist circumference in cm. */
data class BodyMeasurementType(val id: Long, val name: String, val unit: String, val sortOrder: Int)

/** The value of one [BodyMeasurementType] on one day; a later entry on the same day replaces it. */
data class BodyMeasurementEntry(
    val typeId: Long,
    val date: LocalDate,
    val value: Double,
    val measuredAt: Instant,
)
