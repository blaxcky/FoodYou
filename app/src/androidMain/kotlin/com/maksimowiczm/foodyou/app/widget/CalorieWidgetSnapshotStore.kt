package com.maksimowiczm.foodyou.app.widget

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maksimowiczm.foodyou.activity.TodaySteps
import com.maksimowiczm.foodyou.app.widget.ring.CalorieRingWidgetState
import com.maksimowiczm.foodyou.app.widget.ring.toCalorieWidgetModel
import com.maksimowiczm.foodyou.app.widget.ring.write
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * What the widgets currently show, so that the automatic step refresh can replace the step count
 * without calculating any calories. The automatically read steps are kept apart from the synced
 * ones in the database: a widget update for another reason must not fall back to older steps.
 */
internal class CalorieWidgetSnapshotStore(private val dataStore: DataStore<Preferences>) {

    suspend fun model(): CalorieWidgetModel? = dataStore.data.first().toCalorieWidgetModel()

    suspend fun saveModel(model: CalorieWidgetModel) {
        dataStore.edit { it.write(model) }
    }

    suspend fun steps(): TodaySteps? {
        val preferences = dataStore.data.first()
        return TodaySteps(
            date =
                preferences[stepsDate]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?: return null,
            countedSteps = preferences[stepsCount] ?: return null,
            readAt = Instant.fromEpochSeconds(preferences[stepsReadAt] ?: return null),
        )
    }

    /** Returns whether the widgets have to be updated to show [steps]. */
    suspend fun saveSteps(steps: TodaySteps): Boolean {
        var changed = true
        dataStore.edit { preferences ->
            preferences[stepsDate] = steps.date.toString()
            preferences[stepsCount] = steps.countedSteps
            preferences[stepsReadAt] = steps.readAt.epochSeconds
            val shown = preferences.toCalorieWidgetModel()
            if (shown?.date == steps.date) {
                changed = shown.countedSteps != steps.countedSteps
                preferences[CalorieRingWidgetState.countedSteps] = steps.countedSteps
            }
        }
        return changed
    }

    private companion object {
        val stepsDate = stringPreferencesKey("automatic_steps_date")
        val stepsCount = longPreferencesKey("automatic_steps_count")
        val stepsReadAt = longPreferencesKey("automatic_steps_read_at")
    }
}
