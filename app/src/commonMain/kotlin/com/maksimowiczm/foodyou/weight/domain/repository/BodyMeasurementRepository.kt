package com.maksimowiczm.foodyou.weight.domain.repository

import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementEntry
import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface BodyMeasurementRepository {
    fun observeTypes(): Flow<List<BodyMeasurementType>>

    /** Entries per type id, newest first. */
    fun observeEntries(): Flow<Map<Long, List<BodyMeasurementEntry>>>

    /** Returns the new type's id, or null when [name] is blank. */
    suspend fun createType(name: String, unit: String): Long?

    suspend fun updateType(id: Long, name: String, unit: String)

    suspend fun deleteType(id: Long)

    /** Moves the type one place up ([offset] = -1) or down ([offset] = 1). */
    suspend fun moveType(id: Long, offset: Int)

    /** Stores [value] rounded to one decimal as today's value of the type. */
    suspend fun upsertToday(typeId: Long, value: Double)

    suspend fun deleteEntry(typeId: Long, date: LocalDate)
}
