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
 * Returns an action that lets the user pick up to [maxItems] GIFs or videos from the phone at
 * once. [onPicked] receives each stored file name in the picked order; [onError] receives why
 * the first file that failed could not be added.
 */
@Composable
internal expect fun rememberPickWorkoutMedia(
    maxItems: Int,
    onPicked: (String) -> Unit,
    onError: (WorkoutMediaImport) -> Unit,
): (WorkoutMediaKind) -> Unit
