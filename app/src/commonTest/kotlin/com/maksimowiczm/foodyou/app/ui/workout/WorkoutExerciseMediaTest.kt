package com.maksimowiczm.foodyou.app.ui.workout

import com.maksimowiczm.foodyou.workout.domain.MAX_WORKOUT_MEDIA
import com.maksimowiczm.foodyou.workout.domain.WorkoutExercise
import com.maksimowiczm.foodyou.workout.domain.WorkoutExerciseId
import com.maksimowiczm.foodyou.workout.domain.WorkoutKind
import com.maksimowiczm.foodyou.workout.infrastructure.toEntity
import com.maksimowiczm.foodyou.workout.infrastructure.toModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class WorkoutExerciseMediaTest {
    private val pushUps =
        WorkoutExercise(
            id = WorkoutExerciseId(3),
            name = "Liegestütz",
            kind = WorkoutKind.Strength,
            media = listOf("push-ups.gif", "push-ups-side.mp4"),
            createdAt = Instant.fromEpochSeconds(1_000),
        )

    @Test
    fun editorFormKeepsTheMediaInOrder() {
        val form = pushUps.toForm()
        assertEquals(listOf("push-ups.gif", "push-ups-side.mp4"), form.media)
        assertEquals(pushUps.media, form.toExercise(pushUps.createdAt).media)
        assertEquals(emptyList(), form.copy(media = emptyList()).toExercise(pushUps.createdAt).media)
    }

    @Test
    fun editorFormNeverSavesMoreThanTheLimit() {
        val many = List(MAX_WORKOUT_MEDIA + 1) { "clip-$it.mp4" }
        assertEquals(MAX_WORKOUT_MEDIA, pushUps.toForm().copy(media = many).toExercise(pushUps.createdAt).media.size)
    }

    @Test
    fun databaseRowKeepsTheMedia() {
        assertEquals(pushUps, pushUps.toEntity().toModel())
        assertEquals("push-ups.gif\npush-ups-side.mp4", pushUps.toEntity().mediaPath)
        val single = pushUps.copy(media = listOf("push-ups.gif"))
        assertEquals(single, single.toEntity().toModel())
        assertNull(pushUps.copy(media = emptyList()).toEntity().mediaPath)
    }

    @Test
    fun databaseRowFromBeforeListsReadsAsOneMedium() {
        val row = pushUps.toEntity().copy(mediaPath = "old.gif")
        assertEquals(listOf("old.gif"), row.toModel().media)
    }
}
