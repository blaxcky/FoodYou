package com.maksimowiczm.foodyou.app.ui.workout

import android.graphics.ImageDecoder
import android.graphics.SurfaceTexture
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaImport
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaKind
import com.maksimowiczm.foodyou.workout.domain.workoutMediaKind
import com.maksimowiczm.foodyou.workout.infrastructure.importWorkoutMedia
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
internal actual fun WorkoutExerciseMedia(
    mediaPath: String,
    contentDescription: String?,
    modifier: Modifier,
) {
    val semanticsModifier =
        if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
        else Modifier
    when (workoutMediaKind(mediaPath)) {
        WorkoutMediaKind.Gif -> WorkoutExerciseGif(mediaPath, modifier.then(semanticsModifier))
        WorkoutMediaKind.Video -> WorkoutExerciseVideo(mediaPath, modifier.then(semanticsModifier))
    }
}

@Composable
private fun BrokenMedia() {
    Icon(
        Icons.Outlined.BrokenImage,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun WorkoutExerciseGif(mediaPath: String, modifier: Modifier) {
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

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (val current = state) {
            GifState.Loading -> Unit
            GifState.Failed -> BrokenMedia()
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

/**
 * Loops a muted video on a [TextureView]. MediaPlayer requests no audio focus, so music from
 * other apps keeps playing.
 */
@Composable
private fun WorkoutExerciseVideo(mediaPath: String, modifier: Modifier) {
    val context = LocalContext.current
    val file = remember(mediaPath) { workoutMediaFile(context, mediaPath) }
    var failed by remember(mediaPath) { mutableStateOf(false) }
    var aspectRatio by remember(mediaPath) { mutableStateOf<Float?>(null) }
    val loop =
        remember(mediaPath) {
            VideoLoop(
                path = file?.path,
                onSize = { width, height -> if (width > 0 && height > 0) aspectRatio = width.toFloat() / height },
                onError = { failed = true },
            )
        }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(loop, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> loop.resume()
                Lifecycle.Event.ON_PAUSE -> loop.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            loop.release()
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (failed || file == null || !file.isFile) {
            BrokenMedia()
        } else {
            val ratio = aspectRatio
            AndroidView(
                factory = { viewContext ->
                    TextureView(viewContext).apply {
                        importantForAccessibility = TextureView.IMPORTANT_FOR_ACCESSIBILITY_NO
                        surfaceTextureListener = loop
                    }
                },
                // Hidden until the video size is known, so the first frame is never stretched.
                modifier = if (ratio != null) Modifier.aspectRatio(ratio) else Modifier.fillMaxSize().alpha(0f),
            )
        }
    }
}

/**
 * Owns the [MediaPlayer] of one video. The player exists while the view's surface does; it is
 * created again when the surface comes back, and plays only while the screen is resumed.
 */
private class VideoLoop(
    private val path: String?,
    private val onSize: (Int, Int) -> Unit,
    private val onError: () -> Unit,
) : TextureView.SurfaceTextureListener {
    private var player: MediaPlayer? = null
    private var surface: Surface? = null
    private var prepared = false
    private var resumed = false

    fun resume() {
        resumed = true
        if (prepared) player?.start()
    }

    fun pause() {
        resumed = false
        val current = player ?: return
        if (prepared && current.isPlaying) current.pause()
    }

    fun release() {
        prepared = false
        player?.release()
        player = null
        surface?.release()
        surface = null
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        release()
        if (path == null) return onError()
        val newSurface = Surface(texture).also { surface = it }
        val newPlayer = MediaPlayer().also { player = it }
        try {
            newPlayer.setSurface(newSurface)
            newPlayer.setDataSource(path)
            newPlayer.isLooping = true
            newPlayer.setVolume(0f, 0f)
            newPlayer.setOnVideoSizeChangedListener { _, videoWidth, videoHeight -> onSize(videoWidth, videoHeight) }
            newPlayer.setOnErrorListener { _, _, _ ->
                release()
                onError()
                true
            }
            newPlayer.setOnPreparedListener { readyPlayer ->
                if (readyPlayer !== player) return@setOnPreparedListener
                prepared = true
                if (resumed) readyPlayer.start()
            }
            newPlayer.prepareAsync()
        } catch (_: Exception) {
            release()
            onError()
        }
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        release()
        return true
    }

    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
}

@Composable
internal actual fun rememberPickWorkoutMedia(
    maxItems: Int,
    onPicked: (String) -> Unit,
    onError: (WorkoutMediaImport) -> Unit,
): (WorkoutMediaKind) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val currentOnError by rememberUpdatedState(onError)
    // Imports one after another so the media keep the order they were picked in; the first
    // failure is reported once, the files that worked are still added.
    val import: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                var firstError: WorkoutMediaImport? = null
                uris.forEach { uri ->
                    when (val result = importWorkoutMedia(context.applicationContext, uri)) {
                        is WorkoutMediaImport.Success -> currentOnPicked(result.mediaPath)
                        else -> if (firstError == null) firstError = result
                    }
                }
                firstError?.let(currentOnError)
            }
        }
    }
    val single =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            import(listOfNotNull(uri))
        }
    // The multiple picker needs room for at least two; its limit follows the free slots.
    val multiple =
        rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(maxItems.coerceAtLeast(2))
        ) { uris -> import(uris) }
    val currentMaxItems by rememberUpdatedState(maxItems)
    return remember(single, multiple) {
        { kind ->
            val type =
                when (kind) {
                    WorkoutMediaKind.Gif -> ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif")
                    WorkoutMediaKind.Video -> ActivityResultContracts.PickVisualMedia.VideoOnly
                }
            val request = PickVisualMediaRequest(type)
            if (currentMaxItems >= 2) multiple.launch(request) else single.launch(request)
        }
    }
}
