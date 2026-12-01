package com.maksimowiczm.foodyou.app.ui.workout

import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maksimowiczm.foodyou.workout.infrastructure.importWorkoutGif
import com.maksimowiczm.foodyou.workout.infrastructure.workoutMediaFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Longest decoded side; larger GIFs are scaled down to keep every frame small in memory. */
private const val MAX_GIF_SIDE_PX = 720

private sealed interface GifState {
    data object Loading : GifState

    data object Failed : GifState

    data class Loaded(val drawable: Drawable) : GifState
}

@Composable
internal actual fun WorkoutExerciseGif(
    mediaPath: String,
    contentDescription: String?,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val state by
        produceState<GifState>(GifState.Loading, mediaPath) {
            value =
                withContext(Dispatchers.IO) {
                    val file = workoutMediaFile(context, mediaPath)
                    if (file == null || !file.isFile) return@withContext GifState.Failed
                    try {
                        GifState.Loaded(
                            ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { decoder, info, _ ->
                                val longest = maxOf(info.size.width, info.size.height)
                                if (longest > MAX_GIF_SIDE_PX) {
                                    val scale = MAX_GIF_SIDE_PX.toFloat() / longest
                                    decoder.setTargetSize(
                                        (info.size.width * scale).toInt().coerceAtLeast(1),
                                        (info.size.height * scale).toInt().coerceAtLeast(1),
                                    )
                                }
                            }
                        )
                    } catch (_: Exception) {
                        GifState.Failed
                    }
                }
        }

    val semanticsModifier =
        if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
        else Modifier
    Box(modifier = modifier.then(semanticsModifier), contentAlignment = Alignment.Center) {
        when (val current = state) {
            GifState.Loading -> Unit
            GifState.Failed ->
                Icon(
                    Icons.Outlined.BrokenImage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            is GifState.Loaded -> {
                val drawable = current.drawable
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(drawable, lifecycleOwner) {
                    val animation = drawable as? Animatable
                    (drawable as? AnimatedImageDrawable)?.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    // Frames are only scheduled while the view draws, so a GIF loaded behind the
                    // photo picker would stay still; restart it whenever the screen resumes.
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> {
                                animation?.stop()
                                animation?.start()
                                drawable.invalidateSelf()
                            }
                            Lifecycle.Event.ON_PAUSE -> animation?.stop()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        animation?.stop()
                    }
                }
                AndroidView(
                    factory = { viewContext ->
                        ImageView(viewContext).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
                        }
                    },
                    update = { view ->
                        if (view.drawable !== drawable) {
                            view.setImageDrawable(drawable)
                            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                                (drawable as? Animatable)?.start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
internal actual fun rememberPickWorkoutGif(onPicked: (String) -> Unit, onError: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val currentOnError by rememberUpdatedState(onError)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val name = importWorkoutGif(context.applicationContext, uri)
                if (name != null) currentOnPicked(name) else currentOnError()
            }
        }
    return remember(launcher) {
        {
            launcher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif"))
            )
        }
    }
}
