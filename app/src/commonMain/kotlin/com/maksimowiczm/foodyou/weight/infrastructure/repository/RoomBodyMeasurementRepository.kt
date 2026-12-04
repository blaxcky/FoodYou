package com.maksimowiczm.foodyou.weight.infrastructure.repository

import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementEntry
import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementType
import com.maksimowiczm.foodyou.weight.domain.repository.BodyMeasurementRepository
import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementDao
import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementEntryEntity
import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementTypeEntity
import kotlin.math.round
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal class RoomBodyMeasurementRepository(
    private val dao: BodyMeasurementDao,
    private val clock: Clock = Clock.System,
) : BodyMeasurementRepository {
    override fun observeTypes(): Flow<List<BodyMeasurementType>> =
        dao.observeTypes().map { types -> types.map { it.toModel() } }

    override fun observeEntries(): Flow<Map<Long, List<BodyMeasurementEntry>>> =
        dao.observeEntries().map { entries ->
            entries
                .map { it.toModel() }
                .sortedByDescending { it.date }
                .groupBy { it.typeId }
        }

    override suspend fun createType(name: String, unit: String): Long? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return null
        val nextSortOrder = (dao.types().maxOfOrNull { it.sortOrder } ?: -1) + 1
        return dao.insertType(
            BodyMeasurementTypeEntity(
                name = trimmedName,
                unit = unit.trim(),
                sortOrder = nextSortOrder,
                createdEpochSeconds = clock.now().epochSeconds,
            )
        )
    }

    override suspend fun updateType(id: Long, name: String, unit: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val type = dao.types().firstOrNull { it.id == id } ?: return
        dao.updateTypes(listOf(type.copy(name = trimmedName, unit = unit.trim())))
    }

    override suspend fun deleteType(id: Long) {
        dao.deleteType(id)
    }

    override suspend fun moveType(id: Long, offset: Int) {
        val types = dao.types().toMutableList()
        val from = types.indexOfFirst { it.id == id }
        val to = from + offset
        if (from < 0 || to !in types.indices) return
        types.add(to, types.removeAt(from))
        val changed =
            types.mapIndexedNotNull { index, type ->
                if (type.sortOrder == index) null else type.copy(sortOrder = index)
            }
        if (changed.isNotEmpty()) dao.updateTypes(changed)
    }

    override suspend fun upsertToday(typeId: Long, value: Double) {
        val rounded = round(value * 10.0) / 10.0
        if (rounded <= 0.0) return
        val now = clock.now()
        dao.upsertEntry(
            BodyMeasurementEntryEntity(
                typeId = typeId,
                dateEpochDay = now.toLocalDateTime(TimeZone.currentSystemDefault()).date.toEpochDays(),
                value = rounded,
                measuredEpochSeconds = now.epochSeconds,
            )
        )
    }

    override suspend fun deleteEntry(typeId: Long, date: LocalDate) {
        dao.deleteEntry(typeId, date.toEpochDays())
    }
}

private fun BodyMeasurementTypeEntity.toModel(): BodyMeasurementType =
    BodyMeasurementType(id = id, name = name, unit = unit, sortOrder = sortOrder)

private fun BodyMeasurementEntryEntity.toModel(): BodyMeasurementEntry =
    BodyMeasurementEntry(
        typeId = typeId,
        date = LocalDate.fromEpochDays(dateEpochDay),
        value = value,
        measuredAt = Instant.fromEpochSeconds(measuredEpochSeconds),
    )
