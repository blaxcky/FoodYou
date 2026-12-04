package com.maksimowiczm.foodyou.app.ui.weight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maksimowiczm.foodyou.activity.HealthConnectAvailability
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.goals.domain.entity.BasalMetabolicRateProfile
import com.maksimowiczm.foodyou.goals.domain.repository.BasalMetabolicRateProfileRepository
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import com.maksimowiczm.foodyou.weight.HealthConnectWeightSync
import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementEntry
import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementType
import com.maksimowiczm.foodyou.weight.domain.entity.DailyWeightEntry
import com.maksimowiczm.foodyou.weight.domain.entity.WeightGoal
import com.maksimowiczm.foodyou.weight.domain.repository.BodyMeasurementRepository
import com.maksimowiczm.foodyou.weight.domain.repository.WeightRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal class WeightReportViewModel(
    private val repository: WeightRepository,
    private val basalMetabolicRateProfileRepository: BasalMetabolicRateProfileRepository,
    private val healthConnectWeightSync: HealthConnectWeightSync,
    private val settingsRepository: UserPreferencesRepository<Settings>,
    private val bodyMeasurementRepository: BodyMeasurementRepository,
) : ViewModel() {
    private val healthConnectPermissionGranted = MutableStateFlow(false)
    private val availability = MutableStateFlow<HealthConnectAvailability?>(null)
    /** The custom body measurement shown in the report; null shows weight. */
    private val selectedTypeId = MutableStateFlow<Long?>(null)

    private val bodyMeasurements =
        combine(
            bodyMeasurementRepository.observeTypes(),
            bodyMeasurementRepository.observeEntries(),
            selectedTypeId,
        ) { types, entries, selectedId ->
            BodyMeasurementState(types = types, entries = entries, selectedTypeId = selectedId)
        }

    private val reportState =
        combine(
            repository.observeEntries(),
            repository.observeToday(),
            repository.observeMeasurements(),
            repository.observeGoal(),
            basalMetabolicRateProfileRepository.observeProfile(),
            ::createReportState,
        )

    val state =
        combine(
                reportState,
                healthConnectPermissionGranted,
                availability,
            ) { reportState, permissionGranted, availability ->
                reportState.copy(
                    healthConnectAvailable = availability == HealthConnectAvailability.Available,
                    healthConnectPermissionGranted = permissionGranted,
                )
            }
            .combine(bodyMeasurements) { reportState, bodyMeasurements ->
                reportState.withBodyMeasurements(bodyMeasurements)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightReportUiState())

    init {
        viewModelScope.launch {
            availability.value = healthConnectWeightSync.availability()
            healthConnectPermissionGranted.value = healthConnectWeightSync.hasWeightPermission()
        }
    }

    fun setWeight(weightKg: Double) {
        if (weightKg <= 0.0) return
        viewModelScope.launch {
            repository.upsertToday(weightKg)?.let { entry ->
                healthConnectWeightSync.writeFoodYouEntry(entry)
            }
        }
    }

    fun selectMeasurement(typeId: Long?) {
        selectedTypeId.value = typeId
    }

    fun createMeasurementType(name: String, unit: String) {
        viewModelScope.launch {
            bodyMeasurementRepository.createType(name, unit)?.let { selectedTypeId.value = it }
        }
    }

    fun updateMeasurementType(id: Long, name: String, unit: String) {
        viewModelScope.launch { bodyMeasurementRepository.updateType(id, name, unit) }
    }

    fun deleteMeasurementType(id: Long) {
        if (selectedTypeId.value == id) selectedTypeId.value = null
        viewModelScope.launch { bodyMeasurementRepository.deleteType(id) }
    }

    fun moveMeasurementType(id: Long, offset: Int) {
        viewModelScope.launch { bodyMeasurementRepository.moveType(id, offset) }
    }

    fun setMeasurementValue(typeId: Long, value: Double) {
        if (value <= 0.0) return
        viewModelScope.launch { bodyMeasurementRepository.upsertToday(typeId, value) }
    }

    fun deleteMeasurementEntry(typeId: Long, date: LocalDate) {
        viewModelScope.launch { bodyMeasurementRepository.deleteEntry(typeId, date) }
    }

    fun setTargetWeight(weightKg: Double?) {
        viewModelScope.launch { repository.updateGoal(WeightGoal(weightKg)) }
    }

    fun setHidden(id: String, hidden: Boolean) {
        viewModelScope.launch { repository.setHidden(id, hidden) }
    }

    fun onHealthConnectPermissionResult(granted: Boolean) {
        healthConnectPermissionGranted.value = granted
        if (granted) {
            viewModelScope.launch {
                settingsRepository.update { copy(healthConnectWeightEnabled = true) }
            }
        }
    }

    private fun createReportState(
        entries: List<DailyWeightEntry>,
        todayEntry: DailyWeightEntry?,
        measurements: List<DailyWeightEntry>,
        goal: WeightGoal,
        profile: BasalMetabolicRateProfile,
    ): WeightReportUiState {
        val current = todayEntry ?: entries.maxByOrNull { it.measuredAt }
        return WeightReportUiState(
            entries = entries,
            hiddenEntries = measurements.filter { it.isHidden }.sortedByDescending { it.measuredAt },
            today = today(),
            todayWeightKg = todayEntry?.weightKg,
            suggestedWeightKg = current?.weightKg,
            startWeightKg = entries.minByOrNull { it.date }?.weightKg,
            currentWeightKg = current?.weightKg,
            targetWeightKg = goal.targetWeightKg,
            heightCm = profile.heightCm,
        )
    }

    private fun today(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
}

internal data class WeightReportUiState(
    val entries: List<DailyWeightEntry> = emptyList(),
    val hiddenEntries: List<DailyWeightEntry> = emptyList(),
    val today: LocalDate? = null,
    val todayWeightKg: Double? = null,
    val suggestedWeightKg: Double? = null,
    val startWeightKg: Double? = null,
    val currentWeightKg: Double? = null,
    val targetWeightKg: Double? = null,
    val heightCm: Double? = null,
    val healthConnectAvailable: Boolean = false,
    val healthConnectPermissionGranted: Boolean = false,
    /** Weight first, then the user's own body measurements in their order. */
    val measurementOptions: List<MeasurementOption> = emptyList(),
    /** The custom body measurement on screen, or null while weight is shown. */
    val selectedMeasurement: MeasurementOption? = null,
    /** Values of [selectedMeasurement], newest first. */
    val measurementEntries: List<BodyMeasurementEntry> = emptyList(),
)

/** One entry of the body value picker; [typeId] is null for weight. */
internal data class MeasurementOption(
    val typeId: Long?,
    val name: String,
    val unit: String,
    val latestValue: Double?,
    val latestDate: LocalDate?,
    val entryCount: Int = 0,
)

private data class BodyMeasurementState(
    val types: List<BodyMeasurementType>,
    val entries: Map<Long, List<BodyMeasurementEntry>>,
    val selectedTypeId: Long?,
)

private fun WeightReportUiState.withBodyMeasurements(state: BodyMeasurementState): WeightReportUiState {
    val latestWeight = entries.maxByOrNull { it.measuredAt }
    val weightOption =
        MeasurementOption(
            typeId = null,
            name = WeightMeasurementName,
            unit = "kg",
            latestValue = latestWeight?.weightKg,
            latestDate = latestWeight?.date,
            entryCount = entries.size,
        )
    val customOptions =
        state.types.map { type ->
            val latest = state.entries[type.id]?.firstOrNull()
            MeasurementOption(
                typeId = type.id,
                name = type.name,
                unit = type.unit,
                latestValue = latest?.value,
                latestDate = latest?.date,
                entryCount = state.entries[type.id]?.size ?: 0,
            )
        }
    // A deleted or not yet loaded type falls back to weight instead of pointing at nothing.
    val selected = customOptions.firstOrNull { it.typeId == state.selectedTypeId }
    return copy(
        measurementOptions = listOf(weightOption) + customOptions,
        selectedMeasurement = selected,
        measurementEntries = selected?.typeId?.let { state.entries[it] }.orEmpty(),
    )
}

internal const val WeightMeasurementName = "Gewicht"
