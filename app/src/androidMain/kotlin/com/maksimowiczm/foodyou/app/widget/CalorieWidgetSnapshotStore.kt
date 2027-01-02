package com.maksimowiczm.foodyou.app.widget

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maksimowiczm.foodyou.activity.RecentSteps
import com.maksimowiczm.foodyou.app.widget.ring.CalorieRingWidgetState
import com.maksimowiczm.foodyou.app.widget.ring.toCalorieWidgetModel
import com.maksimowiczm.foodyou.app.widget.ring.write
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate

/**
 * What the widgets currently show, so that the automatic step refresh only calculates the calories
 * again when the steps changed. The automatically read steps are kept apart from the synced ones in
 * the database: the app itself must not show them before the next sync, while a widget update for
 * another reason must not fall back to older steps.
 */
internal class CalorieWidgetSnapshotStore(private val dataStore: DataStore<Preferences>) {

    private val calculation = Mutex()

    suspend fun model(): CalorieWidgetModel? = dataStore.data.first().toCalorieWidgetModel()

    /**
     * Saves what [calculate] returns. Only one calculation runs at a time, so one that started
     * before a change, such as logged food, cannot replace the result of a later one.
     */
    suspend fun saveModel(calculate: suspend () -> CalorieWidgetModel): CalorieWidgetModel =
        calculation.withLock { calculate().also { model -> dataStore.edit { it.write(model) } } }

    suspend fun steps(): RecentSteps? = dataStore.data.first().steps()

    /**
     * Returns whether the shown calories already include [steps]. Then only the time of the reading
     * changes, otherwise the model has to be calculated anew.
     */
    suspend fun saveSteps(steps: RecentSteps): Boolean {
        var upToDate = false
        dataStore.edit { preferences ->
            val sameSteps = preferences.steps()?.copy(readAt = steps.readAt) == steps
            preferences[stepsDate] = steps.date.toString()
            preferences[stepsCount] = steps.countedSteps
            preferences[stepsPreviousDayCount] = steps.previousDayCountedSteps
            preferences[stepsReadAt] = steps.readAt.epochSeconds
            val shown = preferences.toCalorieWidgetModel()
            upToDate =
                sameSteps && shown?.date == steps.date && shown.countedSteps == steps.countedSteps
            if (upToDate) {
                preferences[CalorieRingWidgetState.stepsReadAt] = steps.readAt.epochSeconds
            }
        }
        return upToDate
    }

    private fun Preferences.steps(): RecentSteps? {
        return RecentSteps(
            date =
                this[stepsDate]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?: return null,
            countedSteps = this[stepsCount] ?: return null,
            previousDayCountedSteps = this[stepsPreviousDayCount] ?: return null,
            readAt = Instant.fromEpochSeconds(this[stepsReadAt] ?: return null),
        )
    }

    private companion object {
        val stepsDate = stringPreferencesKey("automatic_steps_date")
        val stepsCount = longPreferencesKey("automatic_steps_count")
        val stepsPreviousDayCount = longPreferencesKey("automatic_steps_previous_day_count")
        val stepsReadAt = longPreferencesKey("automatic_steps_read_at")
    }
}
