package com.maksimowiczm.foodyou.app.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Plays the demonstration GIF stored under [mediaPath], fitted into [modifier]'s bounds. */
@Composable
internal expect fun WorkoutExerciseGif(
    mediaPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
)

/**
 * Returns an action that lets the user pick a GIF. [onPicked] receives the stored file name;
 * [onError] runs when the chosen file is not a GIF, is too large, or cannot be copied.
 */
@Composable
internal expect fun rememberPickWorkoutGif(onPicked: (String) -> Unit, onError: () -> Unit): () -> Unit
