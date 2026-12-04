package com.maksimowiczm.foodyou.app.ui.weight

import androidx.lifecycle.viewModelScope
import com.maksimowiczm.foodyou.activity.HealthConnectAvailability
import com.maksimowiczm.foodyou.activity.HealthConnectSyncResult
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.goals.domain.entity.BasalMetabolicRateProfile
import com.maksimowiczm.foodyou.goals.domain.repository.BasalMetabolicRateProfileRepository
import com.maksimowiczm.foodyou.settings.domain.entity.AppLaunchInfo
import com.maksimowiczm.foodyou.settings.domain.entity.EnergyFormat
import com.maksimowiczm.foodyou.settings.domain.entity.GoalDisplayMode
import com.maksimowiczm.foodyou.settings.domain.entity.HomeCard
import com.maksimowiczm.foodyou.settings.domain.entity.NutrientsOrder
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import com.maksimowiczm.foodyou.weight.HealthConnectWeightSync
import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementEntry
import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementType
import com.maksimowiczm.foodyou.weight.domain.entity.DailyWeightEntry
import com.maksimowiczm.foodyou.weight.domain.entity.WeightGoal
import com.maksimowiczm.foodyou.weight.domain.repository.BodyMeasurementRepository
import com.maksimowiczm.foodyou.weight.domain.repository.WeightRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

class WeightReportViewModelTest {
    @Test
    fun openingReportAndGrantingPermissionDoNotImportHistory() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sync = FakeWeightSync(granted = true)
        val viewModel = createViewModel(FakeWeightRepository(null), sync)
        try {
            advanceUntilIdle()
            assertEquals(0, sync.historicalCalls)
            viewModel.onHealthConnectPermissionResult(true)
            advanceUntilIdle()
            assertEquals(0, sync.historicalCalls)
            assertEquals(emptyList(), sync.exportedEntries)
        } finally {
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }


    @Test
    fun unchangedImportedWeightIsNotExported() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repository = FakeWeightRepository(nextManualEntry = null)
        val sync = FakeWeightSync()
        val viewModel = createViewModel(repository, sync)
        try {
            viewModel.setWeight(102.5)
            advanceUntilIdle()

            assertEquals(1, repository.upsertTodayCalls)
            assertEquals(emptyList(), sync.exportedEntries)
        } finally {
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun changedWeightExportsReturnedFoodYouEntryExactlyOnce() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val date = LocalDate(2026, 6, 7)
        val entry =
            DailyWeightEntry(
                id = "local:${date.toEpochDays()}",
                date = date,
                weightKg = 102.6,
                measuredAt = Instant.parse("2026-06-07T08:00:00Z"),
                healthConnectRecordId = null,
                isFoodYouRecord = true,
            )
        val repository = FakeWeightRepository(nextManualEntry = entry)
        val sync = FakeWeightSync()
        val viewModel = createViewModel(repository, sync)
        try {
            viewModel.setWeight(102.6)
            advanceUntilIdle()

            assertEquals(1, repository.upsertTodayCalls)
            assertEquals(listOf(entry), sync.exportedEntries)
            assertEquals(0, sync.historicalCalls)
        } finally {
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun creatingMeasurementSelectsItAndDeletingFallsBackToWeight() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val bodyMeasurements = FakeBodyMeasurementRepository()
        val viewModel =
            createViewModel(FakeWeightRepository(null), FakeWeightSync(), bodyMeasurements)
        try {
            viewModel.state.launchIn(viewModel.viewModelScope)
            advanceUntilIdle()
            assertEquals(listOf("Gewicht"), viewModel.state.value.measurementOptions.map { it.name })
            assertNull(viewModel.state.value.selectedMeasurement)

            viewModel.createMeasurementType("Bauchumfang", "cm")
            advanceUntilIdle()
            val selected = viewModel.state.value.selectedMeasurement
            assertEquals("Bauchumfang", selected?.name)
            assertEquals(listOf("Gewicht", "Bauchumfang"), viewModel.state.value.measurementOptions.map { it.name })

            viewModel.setMeasurementValue(selected!!.typeId!!, 92.5)
            advanceUntilIdle()
            assertEquals(listOf(92.5), viewModel.state.value.measurementEntries.map { it.value })
            assertEquals(92.5, viewModel.state.value.selectedMeasurement?.latestValue)

            viewModel.deleteMeasurementType(selected.typeId!!)
            advanceUntilIdle()
            assertNull(viewModel.state.value.selectedMeasurement)
            assertEquals(emptyList(), viewModel.state.value.measurementEntries)
            assertEquals(listOf("Gewicht"), viewModel.state.value.measurementOptions.map { it.name })
        } finally {
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    private fun createViewModel(
        repository: WeightRepository,
        sync: HealthConnectWeightSync,
        bodyMeasurements: BodyMeasurementRepository = FakeBodyMeasurementRepository(),
    ) =
        WeightReportViewModel(
            repository = repository,
            basalMetabolicRateProfileRepository = FakeBmrRepository(),
            healthConnectWeightSync = sync,
            settingsRepository = FakeSettingsRepository(),
            bodyMeasurementRepository = bodyMeasurements,
        )
}

private class FakeBodyMeasurementRepository : BodyMeasurementRepository {
    private val types = MutableStateFlow<List<BodyMeasurementType>>(emptyList())
    private val entries = MutableStateFlow<List<BodyMeasurementEntry>>(emptyList())

    override fun observeTypes(): Flow<List<BodyMeasurementType>> = types

    override fun observeEntries(): Flow<Map<Long, List<BodyMeasurementEntry>>> =
        entries.map { list -> list.groupBy { it.typeId } }

    override suspend fun createType(name: String, unit: String): Long {
        val id = types.value.size + 1L
        types.value += BodyMeasurementType(id, name, unit, types.value.size)
        return id
    }

    override suspend fun updateType(id: Long, name: String, unit: String) = Unit

    override suspend fun deleteType(id: Long) {
        types.value = types.value.filterNot { it.id == id }
        entries.value = entries.value.filterNot { it.typeId == id }
    }

    override suspend fun moveType(id: Long, offset: Int) = Unit

    override suspend fun upsertToday(typeId: Long, value: Double) {
        entries.value +=
            BodyMeasurementEntry(typeId, LocalDate(2026, 12, 4), value, Instant.parse("2026-12-04T08:00:00Z"))
    }

    override suspend fun deleteEntry(typeId: Long, date: LocalDate) = Unit
}

private class FakeWeightRepository(
    private val nextManualEntry: DailyWeightEntry?,
) : WeightRepository {
    var upsertTodayCalls = 0

    override fun observeEntries(): Flow<List<DailyWeightEntry>> = flowOf(emptyList())

    override fun observeMeasurements(): Flow<List<DailyWeightEntry>> = flowOf(emptyList())

    override fun observeToday(): Flow<DailyWeightEntry?> = flowOf(null)

    override fun observeGoal(): Flow<WeightGoal> = flowOf(WeightGoal(null))

    override suspend fun upsertToday(weightKg: Double): DailyWeightEntry? {
        upsertTodayCalls += 1
        return nextManualEntry
    }

    override suspend fun upsert(entry: DailyWeightEntry) = Unit

    override suspend fun upsertAll(entries: List<DailyWeightEntry>) = Unit

    override suspend fun entry(date: LocalDate): DailyWeightEntry? = null

    override suspend fun setHidden(id: String, hidden: Boolean) = Unit

    override suspend fun updateGoal(goal: WeightGoal) = Unit
}

private class FakeWeightSync(private val granted: Boolean = false) : HealthConnectWeightSync {
    var historicalCalls = 0
    val exportedEntries = mutableListOf<DailyWeightEntry>()

    override suspend fun availability() = HealthConnectAvailability.Unavailable

    override suspend fun hasWeightPermission() = granted

    override suspend fun syncHistorical(): HealthConnectSyncResult {
        historicalCalls++
        return HealthConnectSyncResult.Synced
    }

    override suspend fun writeFoodYouEntry(entry: DailyWeightEntry): HealthConnectSyncResult {
        exportedEntries += entry
        return HealthConnectSyncResult.Synced
    }
}

private class FakeBmrRepository : BasalMetabolicRateProfileRepository {
    override suspend fun updateProfile(profile: BasalMetabolicRateProfile) = Unit

    override fun observeProfile(): Flow<BasalMetabolicRateProfile> =
        flowOf(BasalMetabolicRateProfile.Empty)
}

private class FakeSettingsRepository : UserPreferencesRepository<Settings> {
    private val settings =
        MutableStateFlow(
            Settings(
                lastRememberedVersion = null,
                hidePreviewDialog = false,
                showTranslationWarning = false,
                nutrientsOrder = NutrientsOrder.defaultOrder,
                secureScreen = false,
                homeCardOrder = HomeCard.defaultOrder,
                goalDisplayMode = GoalDisplayMode.Normal,
                dietEnergyDeficitKcal = null,
                onboardingFinished = true,
                energyFormat = EnergyFormat.DEFAULT,
                appLaunchInfo = AppLaunchInfo(null, null, 0),
                stepsCaloriesPerStepKcal = null,
                healthConnectStepsEnabled = false,
                healthConnectStepsLastSyncedEpochSeconds = null,
            )
        )

    override fun observe(): Flow<Settings> = settings

    override suspend fun update(transform: Settings.() -> Settings) {
        settings.value = transform(settings.value)
    }
}
