package com.maksimowiczm.foodyou.weight.infrastructure.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import com.maksimowiczm.foodyou.goals.domain.entity.BasalMetabolicRateProfile
import com.maksimowiczm.foodyou.goals.domain.repository.BasalMetabolicRateProfileRepository
import com.maksimowiczm.foodyou.weight.domain.entity.DailyWeightEntry
import com.maksimowiczm.foodyou.weight.infrastructure.room.DailyWeightEntryDao
import com.maksimowiczm.foodyou.weight.infrastructure.room.DailyWeightEntryEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.LocalDate

class RoomWeightRepositoryTest {
    @Test
    fun unchangedReimportDoesNotWriteAndMetadataChangesStillDo() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val repository = RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())
        val entry = measurement(LocalDate(2026, 6, 7), "first", 80.0, "2026-06-07T06:00:00Z")
        repository.upsert(entry)
        repository.setHidden(entry.id, true)
        dao.writeBatches.clear()
        dao.readBatches.clear()

        repository.upsert(entry)
        assertEquals(emptyList(), dao.writeBatches)
        assertEquals(listOf(listOf(entry.id)), dao.readBatches)
        assertTrue(dao.entries.value.getValue(entry.id).isHidden)

        repository.upsert(entry.copy(sourcePackageName = "changed.source"))
        assertEquals(1, dao.writeBatches.size)
        assertEquals("changed.source", dao.entries.value.getValue(entry.id).sourcePackageName)
        assertTrue(dao.entries.value.getValue(entry.id).isHidden)
    }

    @Test
    fun bulkImportChunksReadsAndDoesNotWriteEmptyOrUnchangedBatches() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val repository = RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())
        repository.upsertAll(emptyList())
        assertEquals(emptyList(), dao.readBatches)
        assertEquals(emptyList(), dao.writeBatches)
        val entries = (1..1801).map {
            measurement(LocalDate(2026, 6, 7), "$it", 80.0, "2026-06-07T06:00:00Z")
        }
        repository.upsertAll(entries)
        assertEquals(listOf(900, 900, 1), dao.readBatches.map { it.size })
        assertEquals(1801, dao.writeBatches.single().size)
        dao.writeBatches.clear()
        repository.upsertAll(entries)
        assertEquals(emptyList(), dao.writeBatches)
    }

    @Test
    fun duplicateIdsRespectInputOrderAndProtectNewerLocalWeights() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val repository = RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())
        val entry = measurement(LocalDate(2026, 6, 7), "first", 80.0, "2026-06-07T06:00:00Z")
        repository.upsertAll(listOf(entry, entry.copy(weightKg = 79.0)))
        assertEquals(79.0, dao.entries.value.getValue(entry.id).weightKg)
        assertEquals(1, dao.writeBatches.single().size)

        val local = entry.copy(id = "local:1", isFoodYouRecord = true,
            measuredAt = Instant.parse("2026-06-07T08:00:00Z"))
        repository.upsertAll(listOf(local, local.copy(weightKg = 78.0,
            measuredAt = Instant.parse("2026-06-07T07:00:00Z"))))
        assertEquals(80.0, dao.entries.value.getValue(local.id).weightKg)
        dao.writeBatches.clear()
        repository.upsert(local.copy(weightKg = 77.0, measuredAt = Instant.parse("2026-06-07T07:00:00Z")))
        assertEquals(emptyList(), dao.writeBatches)
    }


    @Test
    fun todayWeightIsUpsertedByDateAndUpdatesBmrWeight() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val bmrRepository = FakeBmrRepository()
        val repository = RoomWeightRepository(dao, InMemoryPreferencesDataStore(), bmrRepository)

        repository.upsertToday(80.0)
        repository.upsertToday(79.8)

        assertEquals(1, dao.entries.value.size)
        assertEquals(79.8, dao.entries.value.values.single().weightKg)
        assertEquals(79.8, bmrRepository.profile.value.weightKg)
    }

    @Test
    fun weightMeasurementKeepsFixedBasalMetabolicRateAndActivityLevel() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val bmrRepository = FakeBmrRepository()
        bmrRepository.updateProfile(
            BasalMetabolicRateProfile.Empty.copy(
                basalMetabolicRateKcal = 1775.0,
                physicalActivityLevelPercent = 105,
                calculateEnergyGoal = true,
            )
        )
        val repository = RoomWeightRepository(dao, InMemoryPreferencesDataStore(), bmrRepository)

        repository.upsertToday(80.4)

        val profile = bmrRepository.profile.value
        assertEquals(80.4, profile.weightKg)
        assertEquals(1775.0, profile.basalMetabolicRateKcal)
        assertEquals(105, profile.physicalActivityLevelPercent)
        assertTrue(profile.calculateEnergyGoal)
    }

    @Test
    fun foreignHealthConnectRecordIdIsNotPreservedWhenWritingToday() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val repository =
            RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())
        dao.upsert(
            DailyWeightEntryEntity(
                id = "hc:foreign",
                dateEpochDay = todayEpochDay(),
                measuredEpochSeconds = 1,
                weightKg = 80.0,
                healthConnectRecordId = "foreign",
                isFoodYouRecord = false,
                sourcePackageName = "com.fitbit.FitbitMobile",
                sourceDeviceType = 3,
                isHidden = false,
            )
        )

        val created = repository.upsertToday(79.8)

        val saved = dao.entries.value.getValue("local:${todayEpochDay()}")
        assertNotNull(created)
        assertNull(saved.healthConnectRecordId)
        assertTrue(saved.isFoodYouRecord)
    }

    @Test
    fun unchangedImportedTodayWeightIsNotPromotedToFoodYouEntry() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val repository =
            RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())
        dao.upsert(
            DailyWeightEntryEntity(
                id = "hc:foreign",
                dateEpochDay = todayEpochDay(),
                measuredEpochSeconds = 1,
                weightKg = 79.84,
                healthConnectRecordId = "foreign",
                isFoodYouRecord = false,
                sourcePackageName = "com.fitbit.FitbitMobile",
                sourceDeviceType = 3,
                isHidden = false,
            )
        )

        val created = repository.upsertToday(79.8)

        assertNull(created)
        assertEquals(setOf("hc:foreign"), dao.entries.value.keys)
    }

    @Test
    fun unchangedFoodYouWeightIsNotWrittenAgain() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val repository =
            RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())

        val first = repository.upsertToday(80.0)
        val unchanged = repository.upsertToday(80.04)

        assertNotNull(first)
        assertNull(unchanged)
        assertEquals(1, dao.entries.value.size)
    }

    @Test
    fun changedFoodYouWeightKeepsExistingHealthConnectIdentity() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val repository =
            RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())
        dao.upsert(
            DailyWeightEntryEntity(
                id = "local:${todayEpochDay()}",
                dateEpochDay = todayEpochDay(),
                measuredEpochSeconds = 1,
                weightKg = 80.0,
                healthConnectRecordId = "own-id",
                isFoodYouRecord = true,
                sourcePackageName = "com.maksimowiczm.foodyou",
                sourceDeviceType = null,
                isHidden = false,
            )
        )

        val changed = repository.upsertToday(79.9)

        assertNotNull(changed)
        assertEquals("own-id", changed.healthConnectRecordId)
        assertEquals(79.9, changed.weightKg)
        assertTrue(changed.isFoodYouRecord)
    }

    @Test
    fun hidingNewestMeasurementFallsBackAndSurvivesReimport() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val bmrRepository = FakeBmrRepository()
        val repository = RoomWeightRepository(dao, InMemoryPreferencesDataStore(), bmrRepository)
        val date = LocalDate(2026, 6, 7)
        val earlier = measurement(date, "first", 80.0, "2026-06-07T06:00:00Z")
        val later = measurement(date, "second", 79.5, "2026-06-07T08:00:00Z")

        repository.upsertAll(listOf(earlier, later))
        assertEquals(79.5, repository.observeEntries().first().single().weightKg)
        assertEquals(79.5, bmrRepository.profile.value.weightKg)

        repository.setHidden(later.id, true)
        repository.upsertAll(listOf(later.copy(weightKg = 79.4)))
        assertEquals(80.0, repository.observeEntries().first().single().weightKg)
        assertEquals(80.0, bmrRepository.profile.value.weightKg)
        assertTrue(repository.observeMeasurements().first().first { it.id == later.id }.isHidden)

        repository.setHidden(later.id, false)
        assertEquals(79.4, repository.observeEntries().first().single().weightKg)
    }

    @Test
    fun manualProfileChangeSurvivesReimportButYieldsToNewMeasurement() = runTest {
        val dao = InMemoryDailyWeightEntryDao()
        val bmrRepository = FakeBmrRepository()
        val repository = RoomWeightRepository(dao, InMemoryPreferencesDataStore(), bmrRepository)
        val date = LocalDate(2026, 6, 7)
        val first = measurement(date, "first", 80.0, "2026-06-07T06:00:00Z")
        repository.upsert(first)
        bmrRepository.updateProfile(bmrRepository.profile.value.copy(weightKg = 88.0))

        repository.upsert(first)
        assertEquals(88.0, bmrRepository.profile.value.weightKg)

        repository.upsert(measurement(date, "second", 79.0, "2026-06-07T08:00:00Z"))
        assertEquals(79.0, bmrRepository.profile.value.weightKg)
    }

    @Test
    fun importedWeightIsStoredWithTheFormsPrecision() = runTest {
        val bmrRepository = FakeBmrRepository()
        val repository = RoomWeightRepository(
            InMemoryDailyWeightEntryDao(), InMemoryPreferencesDataStore(), bmrRepository
        )

        repository.upsert(
            measurement(LocalDate(2026, 6, 7), "first", 109.04999542, "2026-06-07T06:00:00Z")
        )

        assertEquals(109.05, bmrRepository.profile.value.weightKg)
    }

    @Test
    fun detachedProfileCatchesUpWhenKnownMeasurementsAreReimported() = runTest {
        // Older versions stopped following once the form had saved a rounded or outdated weight.
        val legacyKey = doublePreferencesKey("weight:autoAppliedWeightKg")
        for (legacyApplied in listOf(109.04999542, 113.0)) {
            val dao = InMemoryDailyWeightEntryDao()
            val bmrRepository = FakeBmrRepository()
            bmrRepository.updateProfile(BasalMetabolicRateProfile.Empty.copy(weightKg = 109.05))
            val dataStore = InMemoryPreferencesDataStore(preferencesOf(legacyKey to legacyApplied))
            val current = measurement(LocalDate(2026, 6, 8), "now", 113.0, "2026-06-08T06:00:00Z")
            RoomWeightRepository(dao, InMemoryPreferencesDataStore(), FakeBmrRepository())
                .upsert(current)

            RoomWeightRepository(dao, dataStore, bmrRepository).upsert(current)

            assertEquals(113.0, bmrRepository.profile.value.weightKg)
        }
    }

    @Test
    fun confirmingTodaysWeightReplacesManualProfileWeight() = runTest {
        val bmrRepository = FakeBmrRepository()
        val repository = RoomWeightRepository(
            InMemoryDailyWeightEntryDao(), InMemoryPreferencesDataStore(), bmrRepository
        )
        repository.upsertToday(113.0)
        bmrRepository.updateProfile(bmrRepository.profile.value.copy(weightKg = 109.0))

        assertNull(repository.upsertToday(113.0))

        assertEquals(113.0, bmrRepository.profile.value.weightKg)
    }

    @Test
    fun hidingOnlyMeasurementKeepsTypedProfileWeight() = runTest {
        val bmrRepository = FakeBmrRepository()
        val repository = RoomWeightRepository(
            InMemoryDailyWeightEntryDao(), InMemoryPreferencesDataStore(), bmrRepository
        )
        val entry = measurement(LocalDate(2026, 6, 7), "first", 80.0, "2026-06-07T06:00:00Z")
        repository.upsert(entry)
        bmrRepository.updateProfile(bmrRepository.profile.value.copy(weightKg = 88.0))

        repository.setHidden(entry.id, true)

        assertEquals(88.0, bmrRepository.profile.value.weightKg)
    }

    @Test
    fun hidingOnlyMeasurementClearsAutoManagedProfileWeight() = runTest {
        val bmrRepository = FakeBmrRepository()
        val repository = RoomWeightRepository(
            InMemoryDailyWeightEntryDao(), InMemoryPreferencesDataStore(), bmrRepository
        )
        val entry = measurement(LocalDate(2026, 6, 7), "first", 80.0, "2026-06-07T06:00:00Z")
        repository.upsert(entry)

        repository.setHidden(entry.id, true)

        assertNull(bmrRepository.profile.value.weightKg)
        assertTrue(repository.observeEntries().first().isEmpty())
    }
}

private fun measurement(date: LocalDate, id: String, kg: Double, time: String) =
    DailyWeightEntry(
        date = date,
        weightKg = kg,
        measuredAt = Instant.parse(time),
        healthConnectRecordId = id,
        isFoodYouRecord = false,
        id = "hc:$id",
        sourcePackageName = "com.fitbit.FitbitMobile",
        sourceDeviceType = 3,
    )

private class InMemoryDailyWeightEntryDao : DailyWeightEntryDao {
    val entries = MutableStateFlow<Map<String, DailyWeightEntryEntity>>(emptyMap())
    val readBatches = mutableListOf<List<String>>()
    val writeBatches = mutableListOf<List<DailyWeightEntryEntity>>()

    override fun observeAll(): Flow<List<DailyWeightEntryEntity>> =
        entries.map { it.values.sortedByDescending(DailyWeightEntryEntity::dateEpochDay) }

    override suspend fun find(id: String): DailyWeightEntryEntity? = entries.value[id]

    override suspend fun findAll(ids: List<String>): List<DailyWeightEntryEntity> {
        readBatches += ids
        return ids.mapNotNull { entries.value[it] }
    }

    override suspend fun setHidden(id: String, hidden: Boolean) {
        entries.value = entries.value + (id to entries.value.getValue(id).copy(isHidden = hidden))
    }

    override suspend fun upsert(entry: DailyWeightEntryEntity) {
        entries.value = entries.value + (entry.id to entry)
    }

    override suspend fun upsertAll(entries: List<DailyWeightEntryEntity>) {
        writeBatches += entries
        this.entries.value = this.entries.value + entries.associateBy { it.id }
    }
}

private class FakeBmrRepository : BasalMetabolicRateProfileRepository {
    val profile = MutableStateFlow(BasalMetabolicRateProfile.Empty)

    override suspend fun updateProfile(profile: BasalMetabolicRateProfile) {
        this.profile.value = profile
    }

    override fun observeProfile(): Flow<BasalMetabolicRateProfile> = profile
}

private class InMemoryPreferencesDataStore(
    initialPreferences: Preferences = emptyPreferences()
) : DataStore<Preferences> {
    private val flow = MutableStateFlow(initialPreferences)

    override val data: Flow<Preferences> = flow

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(flow.value)
        flow.value = updated
        return updated
    }
}

private fun todayEpochDay(): Long {
    val now = kotlin.time.Clock.System.now()
    return now.toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date.toEpochDays()
}
