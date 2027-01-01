package com.maksimowiczm.foodyou.app.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maksimowiczm.foodyou.activity.BackgroundStepsAccess
import com.maksimowiczm.foodyou.activity.HealthConnectActivitySync
import com.maksimowiczm.foodyou.activity.HealthConnectAvailability
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class ActivitySettingsModel(
    val kcalPerStep: String,
    val dailyStepGoal: String = "",
    val healthConnectEnabled: Boolean,
    val lastSyncedEpochSeconds: Long?,
    val healthConnectStatus: ActivityHealthConnectStatus,
    val backgroundStepsAccess: BackgroundStepsAccess = BackgroundStepsAccess.Unsupported,
)

internal enum class ActivityHealthConnectStatus {
    Checking,
    Available,
    Unavailable,
    UpdateRequired,
    PermissionMissing,
    PermissionDenied,
    SyncFailed,
    Synced,
}

internal class ActivitySettingsViewModel(
    private val settingsRepository: UserPreferencesRepository<Settings>,
    private val healthConnectActivitySync: HealthConnectActivitySync,
) : ViewModel() {
    private val healthConnectStatus = MutableStateFlow(ActivityHealthConnectStatus.Checking)
    private val backgroundStepsAccess = MutableStateFlow(BackgroundStepsAccess.Unsupported)
    private val kcalPerStepInput = MutableStateFlow<String?>(null)
    private val dailyStepGoalInput = MutableStateFlow<String?>(null)

    val model: StateFlow<ActivitySettingsModel?> =
        combine(
                settingsRepository.observe(),
                healthConnectStatus,
                backgroundStepsAccess,
                kcalPerStepInput,
                dailyStepGoalInput,
            ) { settings, status, backgroundAccess, kcalPerStepInput, dailyStepGoalInput ->
                ActivitySettingsModel(
                    kcalPerStep =
                        kcalPerStepText(
                            input = kcalPerStepInput,
                            persisted = settings.stepsCaloriesPerStepKcal,
                        ),
                    dailyStepGoal =
                        dailyStepGoalText(
                            input = dailyStepGoalInput,
                            persisted = settings.dailyStepGoal,
                        ),
                    healthConnectEnabled =
                        settings.healthConnectStepsEnabled &&
                            status != ActivityHealthConnectStatus.PermissionMissing &&
                            status != ActivityHealthConnectStatus.Unavailable &&
                            status != ActivityHealthConnectStatus.UpdateRequired,
                    lastSyncedEpochSeconds = settings.healthConnectStepsLastSyncedEpochSeconds,
                    healthConnectStatus = status,
                    backgroundStepsAccess = backgroundAccess,
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2_000), null)

    init {
        refreshHealthConnectStatus()
    }

    fun setKcalPerStep(value: String) {
        kcalPerStepInput.value = value
        val parsed = value.toCompleteKcalPerStepOrNull()
        if (value.isNotBlank() && parsed == null) return

        viewModelScope.launch {
            settingsRepository.update { copy(stepsCaloriesPerStepKcal = parsed) }
        }
    }

    fun setDailyStepGoal(value: String) {
        val digits = value.filter(Char::isDigit)
        dailyStepGoalInput.value = digits
        val parsed = digits.toDailyStepGoalOrNull()
        if (digits.isNotEmpty() && parsed == null) return

        viewModelScope.launch { settingsRepository.update { copy(dailyStepGoal = parsed) } }
    }

    fun refreshHealthConnectStatus() {
        viewModelScope.launch {
            val settings = settingsRepository.observe().first()
            backgroundStepsAccess.value = healthConnectActivitySync.backgroundStepsAccess()
            when (healthConnectActivitySync.availability()) {
                HealthConnectAvailability.Unavailable -> {
                    disableHealthConnectIfNeeded(settings)
                    healthConnectStatus.value = ActivityHealthConnectStatus.Unavailable
                }
                HealthConnectAvailability.UpdateRequired -> {
                    disableHealthConnectIfNeeded(settings)
                    healthConnectStatus.value = ActivityHealthConnectStatus.UpdateRequired
                }
                HealthConnectAvailability.Available -> {
                    val hasPermission = healthConnectActivitySync.hasReadStepsPermission()
                    if (!hasPermission) {
                        disableHealthConnectIfNeeded(settings)
                        healthConnectStatus.value = ActivityHealthConnectStatus.PermissionMissing
                    } else {
                        healthConnectStatus.value =
                            if (settings.healthConnectStepsLastSyncedEpochSeconds == null) {
                                ActivityHealthConnectStatus.Available
                            } else {
                                ActivityHealthConnectStatus.Synced
                            }
                    }
                }
            }
        }
    }

    fun setHealthConnectEnabled(enabled: Boolean, requestPermission: () -> Unit) {
        if (enabled) {
            enableHealthConnect(requestPermission)
        } else {
            disableHealthConnect()
        }
    }

    fun onHealthConnectPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            if (!granted) {
                settingsRepository.update { copy(healthConnectStepsEnabled = false) }
                healthConnectStatus.value = ActivityHealthConnectStatus.PermissionDenied
                return@launch
            }

            settingsRepository.update { enableStepSync() }
            healthConnectStatus.value = ActivityHealthConnectStatus.Available
        }
    }

    private fun enableHealthConnect(requestPermission: () -> Unit) {
        viewModelScope.launch {
            healthConnectStatus.value = ActivityHealthConnectStatus.Checking
            when (healthConnectActivitySync.availability()) {
                HealthConnectAvailability.Unavailable -> {
                    settingsRepository.update { copy(healthConnectStepsEnabled = false) }
                    healthConnectStatus.value = ActivityHealthConnectStatus.Unavailable
                }
                HealthConnectAvailability.UpdateRequired -> {
                    settingsRepository.update { copy(healthConnectStepsEnabled = false) }
                    healthConnectStatus.value = ActivityHealthConnectStatus.UpdateRequired
                }
                HealthConnectAvailability.Available -> {
                    if (healthConnectActivitySync.hasReadStepsPermission()) {
                        settingsRepository.update { enableStepSync() }
                        healthConnectStatus.value = ActivityHealthConnectStatus.Available
                    } else {
                        healthConnectStatus.value = ActivityHealthConnectStatus.PermissionMissing
                        requestPermission()
                    }
                }
            }
        }
    }

    private fun disableHealthConnect() {
        viewModelScope.launch {
            settingsRepository.update { copy(healthConnectStepsEnabled = false) }
            refreshHealthConnectStatus()
        }
    }

    private suspend fun disableHealthConnectIfNeeded(settings: Settings) {
        if (settings.healthConnectStepsEnabled) {
            settingsRepository.update { copy(healthConnectStepsEnabled = false) }
        }
    }
}

internal fun kcalPerStepText(input: String?, persisted: Double?): String =
    input ?: persisted?.toString() ?: ""

internal fun String.toCompleteKcalPerStepOrNull(): Double? {
    val normalized = trim().replace(',', '.')
    if (normalized.endsWith(".")) return null
    return normalized.toDoubleOrNull()?.takeIf { it >= 0.0 }
}

internal fun dailyStepGoalText(input: String?, persisted: Int?): String =
    input ?: persisted?.toString() ?: ""

/** Empty input turns the goal off; only positive whole step counts are valid. */
internal fun String.toDailyStepGoalOrNull(): Int? = trim().toIntOrNull()?.takeIf { it > 0 }

/** Re-enabling must refresh history even if a full sync already ran today. */
internal fun Settings.enableStepSync(): Settings = copy(
    healthConnectStepsEnabled = true,
    healthConnectStepsLastFullSyncEpochDay =
        if (healthConnectStepsEnabled) healthConnectStepsLastFullSyncEpochDay else null,
    healthConnectStepsLastFullSyncTimeZoneId =
        if (healthConnectStepsEnabled) healthConnectStepsLastFullSyncTimeZoneId else null,
)
