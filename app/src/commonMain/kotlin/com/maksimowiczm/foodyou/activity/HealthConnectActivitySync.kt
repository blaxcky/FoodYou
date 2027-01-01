package com.maksimowiczm.foodyou.activity

import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.koin.core.module.Module

interface HealthConnectActivitySync {
    suspend fun availability(): HealthConnectAvailability

    suspend fun hasReadStepsPermission(): Boolean

    suspend fun syncStepsForHome(selectedDate: LocalDate): HealthConnectSyncResult

    suspend fun syncSteps(dates: List<LocalDate>): HealthConnectSyncResult

    /**
     * Today's counted steps right now, for display only: saves nothing, so neither the synced steps
     * nor the calories derived from them change, and leaves no sync log entry. Works in the
     * background, which needs [BackgroundStepsAccess.Granted].
     */
    suspend fun readTodaySteps(): TodayStepsResult = TodayStepsResult.NoAccess

    suspend fun backgroundStepsAccess(): BackgroundStepsAccess = BackgroundStepsAccess.Unsupported

    fun cancelPeriodicSync()
}

/** Steps of [date] after exclusions, as counted when they were read at [readAt]. */
data class TodaySteps(val date: LocalDate, val countedSteps: Long, val readAt: Instant)

sealed interface TodayStepsResult {
    data class Read(val steps: TodaySteps) : TodayStepsResult

    /** Steps are turned off or not permitted, which does not change by trying again soon. */
    data object NoAccess : TodayStepsResult

    data object Failed : TodayStepsResult
}

enum class BackgroundStepsAccess {
    Granted,
    Missing,
    Unsupported,
}

enum class HealthConnectAvailability {
    Available,
    Unavailable,
    UpdateRequired,
}

enum class HealthConnectSyncResult {
    Synced,
    Disabled,
    Unavailable,
    UpdateRequired,
    MissingPermission,
    Failed,
}

expect fun Module.healthConnectActivitySync()
