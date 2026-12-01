package com.maksimowiczm.foodyou.app.ui.workout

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
            mediaPath = "push-ups.gif",
            createdAt = Instant.fromEpochSeconds(1_000),
        )

    @Test
    fun editorFormKeepsTheGif() {
        val form = pushUps.toForm()
        assertEquals("push-ups.gif", form.mediaPath)
        assertEquals("push-ups.gif", form.toExercise(pushUps.createdAt).mediaPath)
        assertNull(form.copy(mediaPath = null).toExercise(pushUps.createdAt).mediaPath)
    }

    @Test
    fun databaseRowKeepsTheGif() {
        assertEquals(pushUps, pushUps.toEntity().toModel())
        assertNull(pushUps.copy(mediaPath = null).toEntity().mediaPath)
    }
}
