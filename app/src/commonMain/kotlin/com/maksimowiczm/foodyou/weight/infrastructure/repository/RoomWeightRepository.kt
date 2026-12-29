package com.maksimowiczm.foodyou.weight.infrastructure.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import com.maksimowiczm.foodyou.goals.domain.repository.BasalMetabolicRateProfileRepository
import com.maksimowiczm.foodyou.weight.domain.entity.DailyWeightEntry
import com.maksimowiczm.foodyou.weight.domain.entity.WeightGoal
import com.maksimowiczm.foodyou.weight.domain.repository.WeightRepository
import com.maksimowiczm.foodyou.weight.domain.usecase.latestWeightEntryPerDay
import com.maksimowiczm.foodyou.weight.infrastructure.room.DailyWeightEntryDao
import com.maksimowiczm.foodyou.weight.infrastructure.room.DailyWeightEntryEntity
import kotlin.math.round
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal class RoomWeightRepository(
    private val dao: DailyWeightEntryDao,
    private val dataStore: DataStore<Preferences>,
    private val basalMetabolicRateProfileRepository: BasalMetabolicRateProfileRepository,
) : WeightRepository {
    override fun observeEntries(): Flow<List<DailyWeightEntry>> =
        observeMeasurements().map { measurements ->
            latestWeightEntryPerDay(measurements).sortedByDescending { it.date }
        }

    override fun observeMeasurements(): Flow<List<DailyWeightEntry>> =
        dao.observeAll().map { entries -> entries.map { it.toModel() } }

    override fun observeToday(): Flow<DailyWeightEntry?> =
        observeEntries().map { entries -> entries.firstOrNull { it.date == today() } }

    override fun observeGoal(): Flow<WeightGoal> =
        dataStore.data.map { preferences ->
            WeightGoal(targetWeightKg = preferences[WeightPreferencesKeys.targetWeightKg])
        }

    override suspend fun upsertToday(weightKg: Double): DailyWeightEntry? {
        val now = Clock.System.now()
        val date = today()
        val roundedWeightKg = round(weightKg * 10.0) / 10.0
        val current =
            latestWeightEntryPerDay(dao.observeAll().first().map { it.toModel() })
                .firstOrNull { it.date == date }
        if (current != null && round(current.weightKg * 10.0) / 10.0 == roundedWeightKg) {
            updateProfileWeight(force = true)
            return null
        }
        val entry =
            DailyWeightEntry(
                date = date,
                weightKg = roundedWeightKg,
                measuredAt = now,
                healthConnectRecordId = entry(date)?.healthConnectRecordId,
                isFoodYouRecord = true,
            )
        dao.upsert(entry.toEntity())
        updateProfileWeight(force = true)
        return entry
    }

    override suspend fun upsert(entry: DailyWeightEntry) {
        upsertAll(listOf(entry))
    }

    override suspend fun upsertAll(entries: List<DailyWeightEntry>) {
        if (entries.isEmpty()) return
        dao.upsertImportedPreservingHidden(entries.map { it.toEntity() })
        updateProfileWeight()
    }

    override suspend fun entry(date: LocalDate): DailyWeightEntry? =
        dao.find("local:${date.toEpochDays()}")?.toModel()

    override suspend fun setHidden(id: String, hidden: Boolean) {
        dao.setHidden(id, hidden)
        updateProfileWeight()
    }

    override suspend fun updateGoal(goal: WeightGoal) {
        dataStore.updateData {
            it.toMutablePreferences().apply {
                val value = goal.targetWeightKg
                if (value != null && value > 0.0) {
                    this[WeightPreferencesKeys.targetWeightKg] = value
                } else {
                    remove(WeightPreferencesKeys.targetWeightKg)
                }
            }
        }
    }

    private fun today(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    /** Rounded like the goals form shows and saves it, so saving the form does not change it. */
    private suspend fun latestVisibleWeight(): Double? =
        latestWeightEntryPerDay(dao.observeAll().first().map { it.toModel() })
            .maxByOrNull { it.measuredAt }
            ?.let { round(it.weightKg * 100.0) / 100.0 }

    /**
     * Copies the current weight into the basal metabolic rate profile whenever it differs from the
     * one applied last. A weight typed into the profile therefore survives re-imports of known
     * measurements, but gives way to the next new one. [force] applies the weight regardless.
     */
    private suspend fun updateProfileWeight(force: Boolean = false) {
        val current = latestVisibleWeight()
        val lastApplied = dataStore.data.first()[WeightPreferencesKeys.lastAppliedProfileWeightKg]
        if (!force && current == lastApplied) return

        val profile = basalMetabolicRateProfileRepository.observeProfile().first()
        // Without any measurement left, only clear a weight that came from a measurement.
        val keepTypedWeight = current == null && profile.weightKg != lastApplied
        if (!keepTypedWeight && profile.weightKg != current) {
            basalMetabolicRateProfileRepository.updateProfile(profile.copy(weightKg = current))
        }
        dataStore.updateData { preferences ->
            preferences.toMutablePreferences().apply {
                remove(WeightPreferencesKeys.legacyAutoAppliedWeightKg)
                if (current == null) remove(WeightPreferencesKeys.lastAppliedProfileWeightKg)
                else this[WeightPreferencesKeys.lastAppliedProfileWeightKg] = current
            }
        }
    }
}

private object WeightPreferencesKeys {
    val targetWeightKg = doublePreferencesKey("weight:targetWeightKg")
    val lastAppliedProfileWeightKg = doublePreferencesKey("weight:lastAppliedProfileWeightKg")

    /**
     * Replaced by [lastAppliedProfileWeightKg]. Ignoring its value lets profiles that stopped
     * following the measurements pick up the current weight on the next sync.
     */
    val legacyAutoAppliedWeightKg = doublePreferencesKey("weight:autoAppliedWeightKg")
}

private fun DailyWeightEntryEntity.toModel(): DailyWeightEntry =
    DailyWeightEntry(
        id = id,
        date = LocalDate.fromEpochDays(dateEpochDay),
        weightKg = weightKg,
        measuredAt = Instant.fromEpochSeconds(measuredEpochSeconds),
        healthConnectRecordId = healthConnectRecordId,
        isFoodYouRecord = isFoodYouRecord,
        sourcePackageName = sourcePackageName,
        sourceDeviceType = sourceDeviceType,
        isHidden = isHidden,
    )

private fun DailyWeightEntry.toEntity(): DailyWeightEntryEntity =
    DailyWeightEntryEntity(
        id = id,
        dateEpochDay = date.toEpochDays(),
        measuredEpochSeconds = measuredAt.epochSeconds,
        weightKg = weightKg,
        healthConnectRecordId = healthConnectRecordId,
        isFoodYouRecord = isFoodYouRecord,
        sourcePackageName = sourcePackageName,
        sourceDeviceType = sourceDeviceType,
        isHidden = isHidden,
    )
