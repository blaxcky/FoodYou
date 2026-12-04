package com.maksimowiczm.foodyou.weight.infrastructure.repository

import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementDao
import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementEntryEntity
import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementTypeEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class RoomBodyMeasurementRepositoryTest {
    private val clock = MutableClock(Instant.parse("2026-12-04T08:00:00Z"))
    private val dao = InMemoryBodyMeasurementDao()
    private val repository = RoomBodyMeasurementRepository(dao, clock)

    @Test
    fun createTrimsInputAppendsAtEndAndRejectsBlankName() = runTest {
        assertNull(repository.createType("   ", "cm"))
        val waist = repository.createType("  Bauchumfang ", " cm ")!!
        val chest = repository.createType("Brustumfang", "cm")!!

        val types = repository.observeTypes().first()
        assertEquals(listOf(waist, chest), types.map { it.id })
        assertEquals("Bauchumfang", types.first().name)
        assertEquals("cm", types.first().unit)
        assertEquals(listOf(0, 1), types.map { it.sortOrder })
    }

    @Test
    fun todayValueIsRoundedToOneDecimalAndReplacedOnSameDay() = runTest {
        val waist = repository.createType("Bauchumfang", "cm")!!

        repository.upsertToday(waist, 92.94)
        clock.now = Instant.parse("2026-12-04T19:00:00Z")
        repository.upsertToday(waist, 92.46)
        repository.upsertToday(waist, 0.04)

        val entries = repository.observeEntries().first().getValue(waist)
        assertEquals(1, entries.size)
        assertEquals(92.5, entries.single().value)
        assertEquals(clock.now.toLocalDateTime(TimeZone.currentSystemDefault()).date, entries.single().date)
    }

    @Test
    fun entriesAreGroupedPerTypeNewestFirstAndCanBeDeleted() = runTest {
        val waist = repository.createType("Bauchumfang", "cm")!!
        val chest = repository.createType("Brustumfang", "cm")!!
        repository.upsertToday(waist, 93.0)
        clock.now = Instant.parse("2026-12-11T08:00:00Z")
        repository.upsertToday(waist, 92.0)
        repository.upsertToday(chest, 104.0)

        val entries = repository.observeEntries().first()
        assertEquals(listOf(92.0, 93.0), entries.getValue(waist).map { it.value })
        assertEquals(listOf(104.0), entries.getValue(chest).map { it.value })

        repository.deleteEntry(waist, entries.getValue(waist).first().date)
        assertEquals(listOf(93.0), repository.observeEntries().first().getValue(waist).map { it.value })
    }

    @Test
    fun moveTypeReordersAndIgnoresMovesPastTheEnds() = runTest {
        val a = repository.createType("A", "cm")!!
        val b = repository.createType("B", "cm")!!
        val c = repository.createType("C", "cm")!!

        repository.moveType(c, -1)
        assertEquals(listOf(a, c, b), repository.observeTypes().first().map { it.id })

        repository.moveType(a, -1)
        repository.moveType(b, 1)
        assertEquals(listOf(a, c, b), repository.observeTypes().first().map { it.id })
    }

    @Test
    fun updateTypeKeepsOrderAndIgnoresBlankName() = runTest {
        val waist = repository.createType("Bauch", "cm")!!

        repository.updateType(waist, " Bauchumfang ", "mm")
        repository.updateType(waist, " ", "in")

        val type = repository.observeTypes().first().single()
        assertEquals("Bauchumfang", type.name)
        assertEquals("mm", type.unit)
        assertEquals(0, type.sortOrder)
    }
}

private class MutableClock(var now: Instant) : Clock {
    override fun now(): Instant = now
}

private class InMemoryBodyMeasurementDao : BodyMeasurementDao {
    private val types = MutableStateFlow<List<BodyMeasurementTypeEntity>>(emptyList())
    private val entries = MutableStateFlow<List<BodyMeasurementEntryEntity>>(emptyList())
    private var nextId = 1L

    override fun observeTypes(): Flow<List<BodyMeasurementTypeEntity>> =
        types.map { list -> list.sortedWith(compareBy({ it.sortOrder }, { it.id })) }

    override suspend fun types(): List<BodyMeasurementTypeEntity> = observeTypes().first()

    override fun observeEntries(): Flow<List<BodyMeasurementEntryEntity>> =
        entries.map { list -> list.sortedByDescending { it.dateEpochDay } }

    override suspend fun insertType(type: BodyMeasurementTypeEntity): Long {
        val id = nextId++
        types.value += type.copy(id = id)
        return id
    }

    override suspend fun updateTypes(types: List<BodyMeasurementTypeEntity>) {
        val byId = types.associateBy { it.id }
        this.types.value = this.types.value.map { byId[it.id] ?: it }
    }

    override suspend fun deleteType(id: Long) {
        types.value = types.value.filterNot { it.id == id }
        entries.value = entries.value.filterNot { it.typeId == id }
    }

    override suspend fun upsertEntry(entry: BodyMeasurementEntryEntity) {
        entries.value =
            entries.value.filterNot { it.typeId == entry.typeId && it.dateEpochDay == entry.dateEpochDay } + entry
    }

    override suspend fun deleteEntry(typeId: Long, dateEpochDay: Long) {
        entries.value = entries.value.filterNot { it.typeId == typeId && it.dateEpochDay == dateEpochDay }
    }
}
