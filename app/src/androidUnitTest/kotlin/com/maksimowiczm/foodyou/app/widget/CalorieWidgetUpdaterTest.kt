package com.maksimowiczm.foodyou.app.widget

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.maksimowiczm.foodyou.activity.RecentSteps
import com.maksimowiczm.foodyou.activity.domain.entity.DailyActivitySummary
import com.maksimowiczm.foodyou.activity.domain.repository.ActivityRepository
import com.maksimowiczm.foodyou.common.domain.date.DateProvider
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.fooddiary.domain.repository.MealRepository
import com.maksimowiczm.foodyou.fooddiary.domain.usecase.ObserveDiaryMealsUseCase
import com.maksimowiczm.foodyou.goals.domain.entity.DailyGoal
import com.maksimowiczm.foodyou.goals.domain.repository.GoalsRepository
import com.maksimowiczm.foodyou.settings.domain.entity.AppLaunchInfo
import com.maksimowiczm.foodyou.settings.domain.entity.EnergyFormat
import com.maksimowiczm.foodyou.settings.domain.entity.GoalDisplayMode
import com.maksimowiczm.foodyou.settings.domain.entity.HomeCard
import com.maksimowiczm.foodyou.settings.domain.entity.NutrientsOrder
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import java.lang.reflect.Proxy
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import org.junit.Test

class CalorieWidgetUpdaterTest {
    @Test
    fun loadsTodayCountedStepsAfterExclusionsAndRefreshesThem() = runTest {
        var summary = DailyActivitySummary(10_000, 1_568, 8_432, 34.0, 10.0, 44.0)
        val observedDates = mutableListOf<LocalDate>()
        val updater = updater { date ->
            observedDates += date
            if (date == today) summary
            else DailyActivitySummary(99_999, 0, 99_999, 0.0, 0.0, 0.0)
        }

        assertEquals(8_432L, updater.loadModel().countedSteps)
        assertEquals(1, observedDates.count { it == today })
        summary = summary.copy(importedEnergyKcal = 330.0, totalEnergyKcal = 374.0)
        assertEquals(374, updater.loadModel().burnedKcal)
        summary = summary.copy(importedEnergyKcal = 0.0, totalEnergyKcal = 44.0)
        assertEquals(44, updater.loadModel().burnedKcal)
        summary = summary.copy(excludedSteps = 10_000, countedSteps = 0)
        assertEquals(0L, updater.loadModel().countedSteps)
        summary = DailyActivitySummary(0, 0, 0, 0.0, 0.0, 0.0)
        assertEquals(0L, updater.loadModel().countedSteps)
        summary = DailyActivitySummary(14_000, 1_655, 12_345, 0.0, 0.0, 0.0)
        assertEquals(12_345L, updater.loadModel().countedSteps)
    }

    @Test
    fun automaticStepsUpdateTheCaloriesInTheWidgetOnly() = runTest {
        var calculations = 0
        // 200 kcal from steps and 50 kcal from a workout.
        var summary =
            DailyActivitySummary(5_000, 0, 5_000, 200.0, 0.0, 250.0, workoutEnergyKcal = 50.0,
                stepsSyncedAt = at(1_000))
        val updater = updater(kcalPerStep = 0.04) { date ->
            if (date == today) summary.also { calculations++ } else noActivity
        }
        val synced = updater.loadModel()
        assertEquals(250, synced.burnedKcal)
        assertEquals(at(1_000), synced.stepsReadAt)

        updater.saveSteps(RecentSteps(today, 6_000, 0, at(2_000)))
        val automatic = updater.loadShownModel()
        assertEquals(6_000L, automatic.countedSteps)
        assertEquals(290, automatic.burnedKcal)
        assertEquals(synced.normalLeftKcal + 40, automatic.normalLeftKcal)
        assertEquals(at(2_000), automatic.stepsReadAt)

        // Without new steps only the time moves on.
        calculations = 0
        updater.saveSteps(RecentSteps(today, 6_000, 0, at(2_120)))
        assertEquals(automatic.copy(stepsReadAt = at(2_120)), updater.loadShownModel())
        assertEquals(0, calculations)

        // Another widget update, such as after logging food, keeps the newer steps.
        assertEquals(automatic.copy(stepsReadAt = at(2_120)), updater.loadModel())

        // A later sync wins, even if it counts fewer steps because of a new exclusion.
        summary =
            summary.copy(countedSteps = 5_500, stepEnergyKcal = 220.0, totalEnergyKcal = 270.0,
                stepsSyncedAt = at(3_000))
        val resynced = updater.loadModel()
        assertEquals(5_500L, resynced.countedSteps)
        assertEquals(270, resynced.burnedKcal)
        assertEquals(at(3_000), resynced.stepsReadAt)
        assertEquals(resynced, updater.loadShownModel())
    }

    @Test
    fun yesterdaysUnsyncedStepsChangeTheWeeklyGoalButNotTheNormalOne() = runTest {
        val yesterday = LocalDate(2026, 9, 7)
        // The deficit is large enough that yesterday's savings do not reach the cap at the normal goal.
        val updater = updater(kcalPerStep = 0.04, dietEnergyDeficitKcal = 1_500.0) { date ->
            if (date == yesterday) {
                DailyActivitySummary(5_000, 0, 5_000, 200.0, 0.0, 200.0, stepsSyncedAt = at(1_000))
            } else noActivity
        }
        updater.saveSteps(RecentSteps(today, 0, 5_000, at(2_000)))
        val before = updater.loadShownModel()

        updater.saveSteps(RecentSteps(today, 0, 20_000, at(3_000)))
        val after = updater.loadShownModel()

        assertEquals(before.normalLeftKcal, after.normalLeftKcal)
        assertTrue(after.dietLeftKcal!! > before.dietLeftKcal!!)
    }

    @Test
    fun automaticStepsOfANewDayLoadThatDay() = runTest {
        var now = today
        val updater = updater({ now }) { noActivity }
        updater.saveSteps(RecentSteps(today, 9_000, 0, at(1_000)))
        now = LocalDate(2026, 9, 9)

        val unread = updater.loadModel()
        assertEquals(0L, unread.countedSteps)
        assertNull(unread.stepsReadAt)
        updater.saveSteps(RecentSteps(now, 12, 9_500, at(2_000)))
        val shown = updater.loadShownModel()
        assertEquals(now, shown.date)
        assertEquals(12L, shown.countedSteps)
    }

    private val noActivity = DailyActivitySummary(0, 0, 0, 0.0, 0.0, 0.0)

    private val today = LocalDate(2026, 9, 8)

    private fun at(epochSeconds: Long) = Instant.fromEpochSeconds(epochSeconds)

    private fun updater(
        date: () -> LocalDate = { today },
        kcalPerStep: Double? = null,
        dietEnergyDeficitKcal: Double? = null,
        summary: (LocalDate) -> DailyActivitySummary,
    ): CalorieWidgetUpdater {
        val dateProvider = stub<DateProvider> { method, _ ->
            when (method) {
                "now" -> date().atTime(12, 0)
                else -> error("Unexpected date call: $method")
            }
        }
        val meals = stub<MealRepository> { method, _ ->
            check(method == "observeMeals")
            flowOf(emptyList<Nothing>())
        }
        return CalorieWidgetUpdater(
            observeDiaryMealsUseCase = ObserveDiaryMealsUseCase(
                meals, unused(), unused(), unused(), dateProvider,
            ),
            goalsRepository = stub<GoalsRepository> { method, _ ->
                check(method == "observeDailyGoals")
                flowOf(DailyGoal.defaultGoals)
            },
            activityRepository = stub<ActivityRepository> { method, arguments ->
                check(method == "observeDailySummary")
                flowOf(summary(arguments[0] as LocalDate))
            },
            settingsRepository = stub<UserPreferencesRepository<Settings>> { method, _ ->
                check(method == "observe")
                flowOf(
                    defaultSettings()
                        .copy(
                            stepsCaloriesPerStepKcal = kcalPerStep,
                            dietEnergyDeficitKcal = dietEnergyDeficitKcal,
                        )
                )
            },
            dateProvider = dateProvider,
            snapshotStore = CalorieWidgetSnapshotStore(MemoryDataStore()),
        )
    }

    private class MemoryDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }

    private fun defaultSettings(): Settings =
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
            appLaunchInfo =
                AppLaunchInfo(
                    firstLaunch = null,
                    firstLaunchCurrentVersion = null,
                    launchesCount = 0,
                ),
            stepsCaloriesPerStepKcal = null,
            healthConnectStepsEnabled = true,
            healthConnectStepsLastSyncedEpochSeconds = null,
        )

    private inline fun <reified T> unused(): T = stub { method, _ ->
        error("Unexpected dependency call: $method")
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T> stub(
        crossinline answer: (String, Array<out Any?>) -> Any?,
    ): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
        answer(method.name, args ?: emptyArray())
    } as T
}
