package com.maksimowiczm.foodyou.settings.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maksimowiczm.foodyou.settings.domain.entity.DietEnergyDeficitOverride
import com.maksimowiczm.foodyou.settings.domain.entity.FddbProductSyncManualFrequency
import com.maksimowiczm.foodyou.settings.domain.entity.FddbProductSyncMode
import com.maksimowiczm.foodyou.settings.domain.entity.FoodEntryAmountPickerStyle
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyDetailsStyle
import com.maksimowiczm.foodyou.settings.domain.entity.LockedDaySurplus
import com.maksimowiczm.foodyou.settings.domain.entity.PendingProductPhotoQuality
import com.maksimowiczm.foodyou.settings.domain.entity.TodayEnergyGoalAdjustment
import com.maksimowiczm.foodyou.settings.domain.entity.WeekDietCarryOver
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyGoalBalancing
import com.maksimowiczm.foodyou.settings.domain.entity.dietCarryOverKcal
import com.maksimowiczm.foodyou.settings.domain.entity.withDietCarryOver
import com.maksimowiczm.foodyou.settings.domain.entity.effectiveDietEnergyDeficitKcal
import com.maksimowiczm.foodyou.settings.domain.entity.effectiveTodayEnergyGoalAdjustment
import com.maksimowiczm.foodyou.settings.domain.entity.weeklyGoalBalancingEnabled
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class DataStoreSettingsRepositoryTest {
    @Test
    fun stepFullSyncCoverageDefaultsRoundTripsAndCanBeReset() = runTest {
        val store = InMemoryPreferencesDataStore()
        val repository = DataStoreSettingsRepository(store)
        assertNull(repository.observe().first().healthConnectStepsLastFullSyncEpochDay)
        assertNull(repository.observe().first().healthConnectStepsLastFullSyncTimeZoneId)
        repository.update {
            copy(healthConnectStepsLastFullSyncEpochDay = 20_729,
                healthConnectStepsLastFullSyncTimeZoneId = "Europe/Vienna")
        }
        val reloaded = DataStoreSettingsRepository(store).observe().first()
        assertEquals(20_729L, reloaded.healthConnectStepsLastFullSyncEpochDay)
        assertEquals("Europe/Vienna", reloaded.healthConnectStepsLastFullSyncTimeZoneId)
        repository.update {
            copy(healthConnectStepsLastFullSyncEpochDay = null,
                healthConnectStepsLastFullSyncTimeZoneId = null)
        }
        assertNull(DataStoreSettingsRepository(store).observe().first().healthConnectStepsLastFullSyncEpochDay)
        assertNull(DataStoreSettingsRepository(store).observe().first().healthConnectStepsLastFullSyncTimeZoneId)
    }

    @Test
    fun legacyAndUnknownModesResetFrequencyAndCounterButCurrentModesPreserveThem() = runTest {
        for (mode in listOf("EveryThirtyMinutes", "Unknown", "WithManualFddbSync", "Disabled")) {
            val store = InMemoryPreferencesDataStore(mutablePreferencesOf(
                stringPreferencesKey("settings:fddbProductSyncMode") to mode,
                stringPreferencesKey("settings:fddbProductSyncManualFrequency") to "EverySync",
                androidx.datastore.preferences.core.intPreferencesKey(
                    "settings:fddbProductSyncManualTriggerCountV2"
                ) to 2,
            ))
            val repository = DataStoreSettingsRepository(store)
            val settings = repository.observe().first()
            val current = mode == "WithManualFddbSync" || mode == "Disabled"
            assertEquals(
                if (mode == "Disabled") FddbProductSyncMode.Disabled else FddbProductSyncMode.WithManualFddbSync,
                settings.fddbProductSyncMode,
            )
            assertEquals(if (current) 2 else 0, settings.fddbProductSyncManualTriggerCount)
            assertEquals(
                if (current) FddbProductSyncManualFrequency.EverySync else FddbProductSyncManualFrequency.EveryThirdSync,
                settings.fddbProductSyncManualFrequency,
            )
            repository.update { copy(fddbProductSyncManualTriggerCount = 1) }
            assertEquals(1, DataStoreSettingsRepository(store).observe().first().fddbProductSyncManualTriggerCount)
        }
    }

    @Test
    fun fddbProductSyncPolicyDefaultsAndRoundTrips() = runTest {
        val store = InMemoryPreferencesDataStore()
        val repository = DataStoreSettingsRepository(store)
        val defaults = repository.observe().first()
        assertEquals(FddbProductSyncMode.WithManualFddbSync, defaults.fddbProductSyncMode)
        assertEquals(
            FddbProductSyncManualFrequency.EveryThirdSync,
            defaults.fddbProductSyncManualFrequency,
        )
        assertEquals(0, defaults.fddbProductSyncManualTriggerCount)

        repository.update {
            copy(
                fddbProductSyncMode = FddbProductSyncMode.WithManualFddbSync,
                fddbProductSyncManualFrequency = FddbProductSyncManualFrequency.EverySync,
                fddbProductSyncManualTriggerCount = 2,
            )
        }

        val reloaded = DataStoreSettingsRepository(store).observe().first()
        assertEquals(FddbProductSyncMode.WithManualFddbSync, reloaded.fddbProductSyncMode)
        assertEquals(
            FddbProductSyncManualFrequency.EverySync,
            reloaded.fddbProductSyncManualFrequency,
        )
        assertEquals(2, reloaded.fddbProductSyncManualTriggerCount)
    }

    @Test
    fun invalidFddbProductSyncPolicyFallsBackAndLegacyCounterIsIgnored() = runTest {
        val preferences =
            mutablePreferencesOf(
                stringPreferencesKey("settings:fddbProductSyncMode") to "Unknown",
                stringPreferencesKey("settings:fddbProductSyncManualFrequency") to "Unknown",
                androidx.datastore.preferences.core.intPreferencesKey(
                    "settings:fddbProductSyncManualCount"
                ) to 2,
            )

        val settings =
            DataStoreSettingsRepository(InMemoryPreferencesDataStore(preferences)).observe().first()

        assertEquals(FddbProductSyncMode.WithManualFddbSync, settings.fddbProductSyncMode)
        assertEquals(
            FddbProductSyncManualFrequency.EveryThirdSync,
            settings.fddbProductSyncManualFrequency,
        )
        assertEquals(0, settings.fddbProductSyncManualTriggerCount)
    }

    @Test
    fun fddbProductSyncLastAttemptRoundTrips() = runTest {
        val store = InMemoryPreferencesDataStore()
        val repository = DataStoreSettingsRepository(store)
        assertNull(repository.observe().first().fddbProductSyncLastAttemptEpochSeconds)

        repository.update {
            copy(fddbProductSyncLastAttemptEpochSeconds = 1_800_000_000)
        }

        assertEquals(
            1_800_000_000,
            DataStoreSettingsRepository(store)
                .observe()
                .first()
                .fddbProductSyncLastAttemptEpochSeconds,
        )
    }

    @Test
    fun weightBackfillCursorAndCompletionRoundTrip() = runTest {
        val store = InMemoryPreferencesDataStore()
        val repository = DataStoreSettingsRepository(store)
        assertNull(repository.observe().first().healthConnectWeightBackfillBeforeEpochSeconds)
        assertEquals(false, repository.observe().first().healthConnectWeightBackfillComplete)

        repository.update {
            copy(
                healthConnectWeightBackfillBeforeEpochSeconds = 1_700_000_000,
                healthConnectWeightBackfillComplete = true,
            )
        }

        val reloaded = DataStoreSettingsRepository(store).observe().first()
        assertEquals(1_700_000_000, reloaded.healthConnectWeightBackfillBeforeEpochSeconds)
        assertEquals(true, reloaded.healthConnectWeightBackfillComplete)
    }

    @Test
    fun goalCardVisibilityDefaultsAndIndependentUpdatesRoundTrip() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val repository = DataStoreSettingsRepository(dataStore)
        assertEquals(true, repository.observe().first().goalCardModeSwitchingEnabled)
        assertEquals(true, repository.observe().first().supplementalGoalsEnabled)

        for ((modeSwitching, supplemental) in listOf(false to true, false to false, true to false, true to true)) {
            val previousSupplemental = repository.observe().first().supplementalGoalsEnabled
            repository.update { copy(goalCardModeSwitchingEnabled = modeSwitching) }
            assertEquals(previousSupplemental, repository.observe().first().supplementalGoalsEnabled)
            repository.update { copy(supplementalGoalsEnabled = supplemental) }
            val reloaded = DataStoreSettingsRepository(dataStore).observe().first()
            assertEquals(modeSwitching, reloaded.goalCardModeSwitchingEnabled)
            assertEquals(supplemental, reloaded.supplementalGoalsEnabled)
        }
    }

    @Test
    fun lockedDaysHaveSafeDefaults() = runTest {
        val settings =
            DataStoreSettingsRepository(InMemoryPreferencesDataStore()).observe().first()

        assertEquals(500.0, settings.defaultLockedDaySurplusKcal)
        assertEquals(emptyList(), settings.lockedDaySurpluses)
    }

    @Test
    fun dietCarryOversAndTheDroppedWeekRoundTripThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val monday = LocalDate(2026, 11, 16)
        val nextMonday = LocalDate(2026, 11, 23)
        assertEquals(emptyList(), repository.observe().first().dietCarryOvers)
        assertNull(repository.observe().first().droppedDietCarryOverWeekStart)

        repository.update {
            withDietCarryOver(monday, 1_500.5)
                .withDietCarryOver(nextMonday, 300.0)
                .copy(droppedDietCarryOverWeekStart = nextMonday)
        }
        val settings = repository.observe().first()
        assertEquals(1_500.5, settings.dietCarryOverKcal(LocalDate(2026, 11, 22)))
        assertEquals(300.0, settings.dietCarryOverKcal(nextMonday))
        assertEquals(nextMonday, settings.droppedDietCarryOverWeekStart)

        repository.update {
            withDietCarryOver(nextMonday, 0.0).copy(droppedDietCarryOverWeekStart = null)
        }
        assertEquals(
            listOf(WeekDietCarryOver(monday, 1_500.5)),
            repository.observe().first().dietCarryOvers,
        )
        assertNull(repository.observe().first().droppedDietCarryOverWeekStart)
    }

    @Test
    fun multipleLockedDaysIncludingZeroRoundTripAndCanBeReplacedOrUnlocked() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val monday = LocalDate(2026, 7, 27)
        val friday = LocalDate(2026, 7, 31)

        repository.update {
            copy(
                defaultLockedDaySurplusKcal = 650.0,
                lockedDaySurpluses =
                    listOf(LockedDaySurplus(monday, 0.0), LockedDaySurplus(friday, 500.0)),
            )
        }
        assertEquals(650.0, repository.observe().first().defaultLockedDaySurplusKcal)
        assertEquals(
            listOf(LockedDaySurplus(monday, 0.0), LockedDaySurplus(friday, 500.0)),
            repository.observe().first().lockedDaySurpluses,
        )

        repository.update {
            copy(
                lockedDaySurpluses =
                    lockedDaySurpluses
                        .filterNot { it.date == monday }
                        .plus(LockedDaySurplus(friday, 250.0))
            )
        }

        assertEquals(
            listOf(LockedDaySurplus(friday, 250.0)),
            repository.observe().first().lockedDaySurpluses,
        )
    }

    @Test
    fun malformedDuplicateAndInvalidLockedDaysAreSanitized() = runTest {
        val monday = LocalDate(2026, 7, 27)
        val tuesday = LocalDate(2026, 7, 28)
        val preferences =
            mutablePreferencesOf(
                stringPreferencesKey("settings:lockedDaySurpluses") to
                    "broken,${monday.toEpochDays()}:100,${monday.toEpochDays()}:250," +
                        "${tuesday.toEpochDays()}:-1,${tuesday.toEpochDays()}:NaN"
            )
        val settings =
            DataStoreSettingsRepository(InMemoryPreferencesDataStore(preferences)).observe().first()

        assertEquals(listOf(LockedDaySurplus(monday, 250.0)), settings.lockedDaySurpluses)
    }

    @Test
    fun invalidLockedDayValuesAreNotPersisted() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        repository.update {
            copy(
                defaultLockedDaySurplusKcal = Double.NaN,
                lockedDaySurpluses =
                    listOf(
                        LockedDaySurplus(LocalDate(2026, 7, 27), -1.0),
                        LockedDaySurplus(LocalDate(2026, 7, 28), Double.POSITIVE_INFINITY),
                    ),
            )
        }

        val settings = repository.observe().first()
        assertEquals(500.0, settings.defaultLockedDaySurplusKcal)
        assertEquals(emptyList(), settings.lockedDaySurpluses)
    }

    @Test
    fun todayEnergyGoalAdjustmentRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val adjustment =
            TodayEnergyGoalAdjustment(LocalDate(2026, 7, 17), reductionKcal = 500.0)

        repository.update { copy(todayEnergyGoalAdjustment = adjustment) }

        assertEquals(adjustment, repository.observe().first().todayEnergyGoalAdjustment)
    }

    @Test
    fun invalidOrPartialTodayEnergyGoalAdjustmentIsIgnored() = runTest {
        val invalidRepository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        invalidRepository.update {
            copy(
                todayEnergyGoalAdjustment =
                    TodayEnergyGoalAdjustment(LocalDate(2026, 7, 17), reductionKcal = 0.0)
            )
        }
        assertNull(invalidRepository.observe().first().todayEnergyGoalAdjustment)

        val partialPreferences =
            mutablePreferencesOf(
                longPreferencesKey("settings:todayEnergyGoalAdjustmentEpochDay") to
                    LocalDate(2026, 7, 17).toEpochDays()
            )
        val partialRepository =
            DataStoreSettingsRepository(InMemoryPreferencesDataStore(partialPreferences))
        assertNull(partialRepository.observe().first().todayEnergyGoalAdjustment)
    }

    @Test
    fun todayEnergyGoalAdjustmentOnlyAppliesToActualToday() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val today = LocalDate(2026, 7, 17)
        val settings =
            repository.observe().first().copy(
                todayEnergyGoalAdjustment = TodayEnergyGoalAdjustment(today, 500.0)
            )

        assertEquals(
            500.0,
            settings.effectiveTodayEnergyGoalAdjustment(today, today)?.reductionKcal,
        )
        assertNull(
            settings.effectiveTodayEnergyGoalAdjustment(LocalDate(2026, 7, 16), today)
        )
        assertNull(
            settings.effectiveTodayEnergyGoalAdjustment(
                LocalDate(2026, 7, 18),
                LocalDate(2026, 7, 18),
            )
        )
    }

    @Test
    fun pendingProductPhotoQualityDefaultsToBalanced() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        val settings = repository.observe().first()

        assertEquals(PendingProductPhotoQuality.Balanced, settings.pendingProductPhotoQuality)
    }

    @Test
    fun pendingProductPhotoQualityRoundTripsThroughDataStore() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val repository = DataStoreSettingsRepository(dataStore)

        PendingProductPhotoQuality.entries.forEach { quality ->
            repository.update { copy(pendingProductPhotoQuality = quality) }

            assertEquals(quality, repository.observe().first().pendingProductPhotoQuality)
        }
    }

    @Test
    fun foodEntryAmountPickerStyleDefaultsToPortionListAndIgnoresUnknownValues() = runTest {
        val defaultRepository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val unknownRepository =
            DataStoreSettingsRepository(
                InMemoryPreferencesDataStore(
                    mutablePreferencesOf(
                        stringPreferencesKey("settings:foodEntryAmountPickerStyle") to "Unknown"
                    )
                )
            )

        assertEquals(
            FoodEntryAmountPickerStyle.PortionList,
            defaultRepository.observe().first().foodEntryAmountPickerStyle,
        )
        assertEquals(
            FoodEntryAmountPickerStyle.PortionList,
            unknownRepository.observe().first().foodEntryAmountPickerStyle,
        )
    }

    @Test
    fun foodEntryAmountPickerStyleRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        FoodEntryAmountPickerStyle.entries.forEach { style ->
            repository.update { copy(foodEntryAmountPickerStyle = style) }

            assertEquals(style, repository.observe().first().foodEntryAmountPickerStyle)
        }
    }

    @Test
    fun weeklyDetailsStyleDefaultsToDifferenceBarsAndIgnoresUnknownValues() = runTest {
        val defaultRepository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val unknownRepository =
            DataStoreSettingsRepository(
                InMemoryPreferencesDataStore(
                    mutablePreferencesOf(stringPreferencesKey("settings:weeklyDetailsStyle") to "Unknown")
                )
            )

        assertEquals(
            WeeklyDetailsStyle.DifferenceBars,
            defaultRepository.observe().first().weeklyDetailsStyle,
        )
        assertEquals(
            WeeklyDetailsStyle.DifferenceBars,
            unknownRepository.observe().first().weeklyDetailsStyle,
        )
    }

    @Test
    fun weeklyDetailsStyleRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        WeeklyDetailsStyle.entries.forEach { style ->
            repository.update { copy(weeklyDetailsStyle = style) }

            assertEquals(style, repository.observe().first().weeklyDetailsStyle)
        }
    }

    @Test
    fun goalGaugeCapMarkerStyleDefaultsToTeardropIgnoresUnknownValuesAndRoundTrips() = runTest {
        val unknownRepository =
            DataStoreSettingsRepository(
                InMemoryPreferencesDataStore(
                    mutablePreferencesOf(
                        stringPreferencesKey("settings:goalGaugeCapMarkerStyle") to "Unknown"
                    )
                )
            )
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertEquals(
            GoalGaugeCapMarkerStyle.Teardrop,
            repository.observe().first().goalGaugeCapMarkerStyle,
        )
        assertEquals(
            GoalGaugeCapMarkerStyle.Teardrop,
            unknownRepository.observe().first().goalGaugeCapMarkerStyle,
        )
        GoalGaugeCapMarkerStyle.entries.forEach { style ->
            repository.update { copy(goalGaugeCapMarkerStyle = style) }

            assertEquals(style, repository.observe().first().goalGaugeCapMarkerStyle)
        }
    }

    @Test
    fun weeklyChartEnabledDefaultsToTrueAndRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertTrue(repository.observe().first().weeklyChartEnabled)

        repository.update { copy(weeklyChartEnabled = false) }
        assertFalse(repository.observe().first().weeklyChartEnabled)

        repository.update { copy(weeklyChartEnabled = true) }
        assertTrue(repository.observe().first().weeklyChartEnabled)
    }

    @Test
    fun optimizedGoalEnabledDefaultsToTrueAndRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertTrue(repository.observe().first().optimizedGoalEnabled)

        repository.update { copy(optimizedGoalEnabled = false) }
        assertFalse(repository.observe().first().optimizedGoalEnabled)

        repository.update { copy(optimizedGoalEnabled = true) }
        assertTrue(repository.observe().first().optimizedGoalEnabled)
    }

    @Test
    fun dietLabelSizesDefaultTo100AndRoundTripWithinTheirRange() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertEquals(100, repository.observe().first().goalGaugeDietLabelSizePercent)
        assertEquals(100, repository.observe().first().widgetGaugeDietLabelSizePercent)

        repository.update {
            copy(goalGaugeDietLabelSizePercent = 130, widgetGaugeDietLabelSizePercent = 500)
        }
        assertEquals(130, repository.observe().first().goalGaugeDietLabelSizePercent)
        assertEquals(150, repository.observe().first().widgetGaugeDietLabelSizePercent)
    }

    @Test
    fun weeklyGoalBalancingDefaultsToEnabledAndRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertEquals(WeeklyGoalBalancing.Enabled, repository.observe().first().weeklyGoalBalancing)

        listOf(
                WeeklyGoalBalancing.Disabled,
                WeeklyGoalBalancing.PausedForWeek(LocalDate(2026, 11, 16)),
                WeeklyGoalBalancing.Enabled,
            )
            .forEach { balancing ->
                repository.update { copy(weeklyGoalBalancing = balancing) }

                assertEquals(balancing, repository.observe().first().weeklyGoalBalancing)
            }
    }

    @Test
    fun weeklyGoalBalancingPauseAppliesOnlyToItsWeek() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        repository.update {
            copy(weeklyGoalBalancing = WeeklyGoalBalancing.pausedForWeekOf(LocalDate(2026, 11, 18)))
        }
        val settings = repository.observe().first()

        assertEquals(
            WeeklyGoalBalancing.PausedForWeek(LocalDate(2026, 11, 16)),
            settings.weeklyGoalBalancing,
        )
        assertTrue(settings.weeklyGoalBalancingEnabled(LocalDate(2026, 11, 15)))
        assertFalse(settings.weeklyGoalBalancingEnabled(LocalDate(2026, 11, 16)))
        assertFalse(settings.weeklyGoalBalancingEnabled(LocalDate(2026, 11, 22)))
        assertTrue(settings.weeklyGoalBalancingEnabled(LocalDate(2026, 11, 23)))
    }

    @Test
    fun crosstrainerCalorieDiscountPercentDefaultsToZero() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        val settings = repository.observe().first()

        assertEquals(0.0, settings.crosstrainerCalorieDiscountPercent)
    }

    @Test
    fun crosstrainerCalorieDiscountPercentRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        repository.update { copy(crosstrainerCalorieDiscountPercent = 12.5) }

        assertEquals(12.5, repository.observe().first().crosstrainerCalorieDiscountPercent)
    }

    @Test
    fun dailyStepGoalRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertNull(repository.observe().first().dailyStepGoal)

        repository.update { copy(dailyStepGoal = 8_000) }
        assertEquals(8_000, repository.observe().first().dailyStepGoal)

        repository.update { copy(dailyStepGoal = null) }
        assertNull(repository.observe().first().dailyStepGoal)
    }

    @Test
    fun maxEnergyDeficitDefaultsTo800RoundTripsAndCanBeTurnedOff() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertEquals(800.0, repository.observe().first().maxEnergyDeficitKcal)

        repository.update { copy(maxEnergyDeficitKcal = 950.0) }
        assertEquals(950.0, repository.observe().first().maxEnergyDeficitKcal)

        repository.update { copy(maxEnergyDeficitKcal = null) }
        assertNull(repository.observe().first().maxEnergyDeficitKcal)
    }

    @Test
    fun invalidStoredMaxEnergyDeficitTurnsTheCapOff() = runTest {
        val preferences =
            mutablePreferencesOf(doublePreferencesKey("settings:maxEnergyDeficitKcal") to -5.0)
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore(preferences))

        assertNull(repository.observe().first().maxEnergyDeficitKcal)
    }

    @Test
    fun minEnergyDeficitIsOffByDefaultRoundTripsAndCanBeTurnedOff() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        assertNull(repository.observe().first().minEnergyDeficitKcal)

        repository.update { copy(minEnergyDeficitKcal = 125.0) }
        assertEquals(125.0, repository.observe().first().minEnergyDeficitKcal)

        repository.update { copy(minEnergyDeficitKcal = null) }
        assertNull(repository.observe().first().minEnergyDeficitKcal)
    }

    @Test
    fun invalidStoredMinEnergyDeficitTurnsItOff() = runTest {
        val preferences =
            mutablePreferencesOf(doublePreferencesKey("settings:minEnergyDeficitKcal") to -5.0)
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore(preferences))

        assertNull(repository.observe().first().minEnergyDeficitKcal)
    }

    @Test
    fun dietEnergyDeficitOverrideDefaultsToNull() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        val settings = repository.observe().first()

        assertNull(settings.dietEnergyDeficitOverride)
    }

    @Test
    fun dietEnergyDeficitOverrideRoundTripsThroughDataStore() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val override =
            DietEnergyDeficitOverride(
                energyDeficitKcal = 350.0,
                startDate = LocalDate(2026, 7, 6),
                endDate = LocalDate(2026, 7, 12),
            )

        repository.update { copy(dietEnergyDeficitOverride = override) }

        assertEquals(override, repository.observe().first().dietEnergyDeficitOverride)
    }

    @Test
    fun invalidDietEnergyDeficitOverrideIsIgnored() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())

        repository.update {
            copy(
                dietEnergyDeficitOverride =
                    DietEnergyDeficitOverride(
                        energyDeficitKcal = 350.0,
                        startDate = LocalDate(2026, 7, 12),
                        endDate = LocalDate(2026, 7, 6),
                    )
            )
        }

        assertNull(repository.observe().first().dietEnergyDeficitOverride)
    }

    @Test
    fun partialStoredDietEnergyDeficitOverrideIsIgnored() = runTest {
        val preferences =
            mutablePreferencesOf(
                doublePreferencesKey("settings:dietEnergyDeficitOverrideKcal") to 350.0,
                longPreferencesKey("settings:dietEnergyDeficitOverrideStartEpochDay") to
                    LocalDate(2026, 7, 6).toEpochDays(),
            )
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore(preferences))

        assertNull(repository.observe().first().dietEnergyDeficitOverride)
    }

    @Test
    fun effectiveDietEnergyDeficitUsesOverrideInclusively() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val settings =
            repository
                .observe()
                .first()
                .copy(
                    dietEnergyDeficitKcal = 500.0,
                    dietEnergyDeficitOverride =
                        DietEnergyDeficitOverride(
                            energyDeficitKcal = 300.0,
                            startDate = LocalDate(2026, 7, 6),
                            endDate = LocalDate(2026, 7, 8),
                        ),
                )

        assertEquals(500.0, settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 5)))
        assertEquals(300.0, settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 6)))
        assertEquals(300.0, settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 7)))
        assertEquals(300.0, settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 8)))
        assertEquals(500.0, settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 9)))
    }

    @Test
    fun effectiveDietEnergyDeficitSupportsTemporaryOnlyDiet() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesDataStore())
        val settings =
            repository
                .observe()
                .first()
                .copy(
                    dietEnergyDeficitKcal = null,
                    dietEnergyDeficitOverride =
                        DietEnergyDeficitOverride(
                            energyDeficitKcal = 300.0,
                            startDate = LocalDate(2026, 7, 6),
                            endDate = LocalDate(2026, 7, 8),
                        ),
                )

        assertNull(settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 5)))
        assertEquals(300.0, settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 6)))
        assertNull(settings.effectiveDietEnergyDeficitKcal(LocalDate(2026, 7, 9)))
    }
}

private class InMemoryPreferencesDataStore(
    initialValue: Preferences = emptyPreferences()
) : DataStore<Preferences> {
    private val state = MutableStateFlow(initialValue)

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}
