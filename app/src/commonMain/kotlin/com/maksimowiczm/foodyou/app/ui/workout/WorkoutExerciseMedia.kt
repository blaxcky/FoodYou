package com.maksimowiczm.foodyou.app.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaImport
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaKind

/**
 * Plays the demonstration GIF or video stored under [mediaPath], fitted into [modifier]'s bounds.
 * Both loop endlessly; videos play without sound.
 */
@Composable
internal expect fun WorkoutExerciseMedia(
    mediaPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
)

/**
 * Returns an action that lets the user pick a GIF or a video from the phone. [onPicked] receives
 * the stored file name; [onError] receives why the chosen file could not be added.
 */
@Composable
internal expect fun rememberPickWorkoutMedia(
    onPicked: (String) -> Unit,
    onError: (WorkoutMediaImport) -> Unit,
): (WorkoutMediaKind) -> Unit
