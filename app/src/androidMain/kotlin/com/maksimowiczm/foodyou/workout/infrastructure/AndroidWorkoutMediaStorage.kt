package com.maksimowiczm.foodyou.workout.infrastructure

import android.content.Context
import android.net.Uri
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaStorage
import java.io.File
import java.io.IOException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind

internal actual fun Module.workoutMediaStorageModule() {
    factory { AndroidWorkoutMediaStorage(androidContext()) }.bind<WorkoutMediaStorage>()
}

private class AndroidWorkoutMediaStorage(private val context: Context) : WorkoutMediaStorage {
    override fun delete(mediaPath: String) {
        workoutMediaFile(context, mediaPath)?.delete()
    }
}

internal const val WORKOUT_MEDIA_DIRECTORY = "workout-exercise-media"

private const val MAX_GIF_BYTES = 20L * 1024 * 1024

/** Resolves [mediaPath] inside the media directory; names that try to leave it resolve to null. */
internal fun workoutMediaFile(context: Context, mediaPath: String): File? {
    if (mediaPath.isBlank() || mediaPath.contains('/') || mediaPath.contains("..")) return null
    return context.filesDir.resolve(WORKOUT_MEDIA_DIRECTORY).resolve(mediaPath)
}

/**
 * Copies the GIF behind [uri] into the media directory and returns its new file name, or null
 * when it is not a GIF, is larger than 20 MB, or cannot be read.
 */
@OptIn(ExperimentalUuidApi::class)
internal suspend fun importWorkoutGif(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        val directory = context.filesDir.resolve(WORKOUT_MEDIA_DIRECTORY)
        val name = "${Uuid.random()}.gif"
        val target = directory.resolve(name)
        var complete = false
        try {
            directory.mkdirs()
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { stream ->
                val header = ByteArray(6)
                if (stream.readNBytesCompat(header) != header.size || !header.isGifHeader()) {
                    return@withContext null
                }
                target.outputStream().use { output ->
                    output.write(header)
                    var total = header.size.toLong()
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        ensureActive()
                        val read = stream.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_GIF_BYTES) return@withContext null
                        output.write(buffer, 0, read)
                    }
                }
            }
            complete = true
            name
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } finally {
            if (!complete) target.delete()
        }
    }

private fun java.io.InputStream.readNBytesCompat(buffer: ByteArray): Int {
    var offset = 0
    while (offset < buffer.size) {
        val read = read(buffer, offset, buffer.size - offset)
        if (read < 0) break
        offset += read
    }
    return offset
}

/** `GIF87a` or `GIF89a`. */
private fun ByteArray.isGifHeader(): Boolean =
    String(this, Charsets.US_ASCII).let { it == "GIF87a" || it == "GIF89a" }
