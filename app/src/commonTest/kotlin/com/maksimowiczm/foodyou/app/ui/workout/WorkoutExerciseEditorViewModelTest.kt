package com.maksimowiczm.foodyou.app.ui.workout

import androidx.lifecycle.viewModelScope
import com.maksimowiczm.foodyou.common.domain.date.DateProvider
import com.maksimowiczm.foodyou.weight.domain.entity.DailyWeightEntry
import com.maksimowiczm.foodyou.weight.domain.entity.WeightGoal
import com.maksimowiczm.foodyou.weight.domain.repository.WeightRepository
import com.maksimowiczm.foodyou.workout.FakeWorkoutRepository
import com.maksimowiczm.foodyou.workout.domain.MAX_WORKOUT_MEDIA
import com.maksimowiczm.foodyou.workout.domain.WorkoutExercise
import com.maksimowiczm.foodyou.workout.domain.WorkoutExerciseId
import com.maksimowiczm.foodyou.workout.domain.WorkoutKind
import com.maksimowiczm.foodyou.workout.domain.WorkoutLinkImport
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaImport
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

class WorkoutExerciseEditorViewModelTest {
    private val saved =
        WorkoutExercise(
            id = WorkoutExerciseId(7),
            name = "Rudern",
            kind = WorkoutKind.Strength,
            media = listOf("saved.gif"),
            createdAt = Instant.fromEpochSeconds(1_000),
        )
    private val repository = FakeWorkoutRepository(exercises = listOf(saved))
    private val storage = FakeMediaStorage()
    private var viewModel: WorkoutExerciseEditorViewModel? = null

    @Test
    fun linkDownloadAppendsTheMedium() = runViewModelTest {
        val vm = editor(saved.id.value)
        storage.nextDownload.complete(WorkoutLinkImport.Success(listOf("new.mp4")))
        vm.downloadFromLink("https://example.com/new.mp4")
        assertEquals(listOf("saved.gif", "new.mp4"), vm.form.value.media)
        assertEquals(LinkDownloadState.Idle, vm.linkState.value)
    }

    @Test
    fun pageDownloadAddsEveryVideoThatFits() = runViewModelTest {
        val vm = editor(saved.id.value)
        storage.nextDownload.complete(WorkoutLinkImport.Success(listOf("front.mp4", "side.mp4")))
        vm.downloadFromLink("https://example.com/exercise")
        assertEquals(MAX_WORKOUT_MEDIA - 1, storage.lastMaxItems)
        assertEquals(listOf("saved.gif", "front.mp4", "side.mp4"), vm.form.value.media)
    }

    @Test
    fun failedDownloadReportsWhy() = runViewModelTest {
        val vm = editor(saved.id.value)
        vm.downloadFromLink("https://example.com/page")
        assertEquals(LinkDownloadState.Loading, vm.linkState.value)
        storage.nextDownload.complete(WorkoutLinkImport.Failure(WorkoutMediaImport.NotMedia))
        assertEquals(LinkDownloadState.Error(WorkoutMediaImport.NotMedia), vm.linkState.value)
        assertEquals(listOf("saved.gif"), vm.form.value.media)
        vm.cancelDownload()
        assertEquals(LinkDownloadState.Idle, vm.linkState.value)
    }

    @Test
    fun removingAnUnsavedMediumDeletesItButASavedOneOnlyOnSave() = runViewModelTest {
        val vm = editor(saved.id.value)
        vm.addMedia("picked.mp4")
        vm.removeMedia("picked.mp4")
        assertEquals(listOf("picked.mp4"), storage.deleted)

        vm.removeMedia("saved.gif")
        assertEquals(listOf("picked.mp4"), storage.deleted)
        var done = false
        vm.save { done = true }
        assertTrue(done)
        assertEquals(listOf("picked.mp4", "saved.gif"), storage.deleted)
        assertEquals(emptyList(), repository.exercises.value.single().media)
    }

    @Test
    fun aMediumBeyondTheLimitIsNotKept() = runViewModelTest {
        val vm = editor(saved.id.value)
        repeat(MAX_WORKOUT_MEDIA - 1) { vm.addMedia("clip-$it.mp4") }
        assertEquals(MAX_WORKOUT_MEDIA, vm.form.value.media.size)
        assertTrue(!vm.form.value.canAddMedia)
        vm.addMedia("extra.mp4")
        assertEquals(MAX_WORKOUT_MEDIA, vm.form.value.media.size)
        assertEquals(listOf("extra.mp4"), storage.deleted)
    }

    @Test
    fun savingKeepsNewMedia() = runViewModelTest {
        val vm = editor(saved.id.value)
        vm.addMedia("kept.mp4")
        vm.save {}
        assertEquals(listOf("saved.gif", "kept.mp4"), repository.exercises.value.single().media)
        assertEquals(emptyList(), storage.deleted)
    }

    private fun TestScope.editor(id: Long): WorkoutExerciseEditorViewModel {
        val vm =
            WorkoutExerciseEditorViewModel(
                repository = repository,
                dateProvider = FixedDateProvider,
                weightRepository = EmptyWeightRepository,
                mediaStorage = storage,
            )
        vm.load(id, null)
        advanceUntilIdle()
        viewModel = vm
        return vm
    }

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            viewModel?.viewModelScope?.cancel()
            viewModel = null
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    private class FakeMediaStorage : WorkoutMediaStorage {
        val deleted = mutableListOf<String>()
        val nextDownload = CompletableDeferred<WorkoutLinkImport>()
        var lastMaxItems: Int? = null

        override fun delete(mediaPath: String) {
            deleted += mediaPath
        }

        override suspend fun download(url: String, maxItems: Int): WorkoutLinkImport {
            lastMaxItems = maxItems
            return nextDownload.await()
        }
    }

    private object FixedDateProvider : DateProvider {
        override fun nowInstant(): Instant = Instant.fromEpochSeconds(2_000)

        override fun observeInstant(interval: kotlin.time.Duration): Flow<Instant> = flowOf(nowInstant())

        override fun observeDate(timeZone: kotlinx.datetime.TimeZone): Flow<LocalDate> =
            flowOf(LocalDate(2026, 12, 4))
    }

    private object EmptyWeightRepository : WeightRepository {
        override fun observeEntries(): Flow<List<DailyWeightEntry>> = flowOf(emptyList())

        override fun observeMeasurements(): Flow<List<DailyWeightEntry>> = flowOf(emptyList())

        override fun observeToday(): Flow<DailyWeightEntry?> = flowOf(null)

        override fun observeGoal(): Flow<WeightGoal> = error("unused")

        override suspend fun upsertToday(weightKg: Double): DailyWeightEntry? = null

        override suspend fun upsert(entry: DailyWeightEntry) = Unit

        override suspend fun upsertAll(entries: List<DailyWeightEntry>) = Unit

        override suspend fun entry(date: LocalDate): DailyWeightEntry? = null

        override suspend fun setHidden(id: String, hidden: Boolean) = Unit

        override suspend fun updateGoal(goal: WeightGoal) = Unit
    }
}
