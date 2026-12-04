package com.maksimowiczm.foodyou.workout.infrastructure

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.maksimowiczm.foodyou.workout.domain.MAX_WORKOUT_MEDIA_BYTES
import com.maksimowiczm.foodyou.workout.domain.WORKOUT_MEDIA_HEADER_SIZE
import com.maksimowiczm.foodyou.workout.domain.WorkoutLinkImport
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaImport
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaStorage
import com.maksimowiczm.foodyou.workout.domain.detectWorkoutMediaExtension
import com.maksimowiczm.foodyou.workout.domain.normalizeWorkoutMediaLink
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.jvm.javaio.toInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind

internal actual fun Module.workoutMediaStorageModule() {
    single { AndroidWorkoutMediaStorage(androidContext()) }.bind<WorkoutMediaStorage>()
}

private class AndroidWorkoutMediaStorage(private val context: Context) : WorkoutMediaStorage {
    // Dedicated client: no logging, no shared authentication, only plain file downloads.
    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 30_000
            }
        }
    }

    override fun delete(mediaPath: String) {
        workoutMediaFile(context, mediaPath)?.delete()
    }

    override suspend fun download(url: String, maxItems: Int): WorkoutLinkImport {
        val link = normalizeWorkoutMediaLink(url) ?: return WorkoutLinkImport.Failure(WorkoutMediaImport.InvalidLink)
        return when (val fetched = fetch(link, allowPage = true)) {
            is Fetched.File ->
                when (val result = fetched.result) {
                    is WorkoutMediaImport.Success -> WorkoutLinkImport.Success(listOf(result.mediaPath))
                    else -> WorkoutLinkImport.Failure(result)
                }
            is Fetched.Page -> downloadPageVideos(fetched.videoLinks.take(maxItems.coerceAtLeast(1)))
        }
    }

    /** Downloads each video a page showed; the page counts as failed only if none works. */
    private suspend fun downloadPageVideos(links: List<String>): WorkoutLinkImport {
        if (links.isEmpty()) return WorkoutLinkImport.Failure(WorkoutMediaImport.NotMedia)
        val added = mutableListOf<String>()
        var firstFailure: WorkoutMediaImport? = null
        for (videoLink in links) {
            val https = normalizeWorkoutMediaLink(videoLink) ?: continue
            when (val result = (fetch(https, allowPage = false) as Fetched.File).result) {
                is WorkoutMediaImport.Success -> added += result.mediaPath
                else -> if (firstFailure == null) firstFailure = result
            }
        }
        return if (added.isNotEmpty()) WorkoutLinkImport.Success(added)
        else WorkoutLinkImport.Failure(firstFailure ?: WorkoutMediaImport.NotMedia)
    }

    private sealed interface Fetched {
        data class File(val result: WorkoutMediaImport) : Fetched

        data class Page(val videoLinks: List<String>) : Fetched
    }

    /**
     * Stores the GIF or video at [link], or, when [allowPage] is set and it is an HTML page,
     * returns the videos the page shows instead.
     */
    private suspend fun fetch(link: String, allowPage: Boolean): Fetched =
        try {
            client.prepareGet(link).execute { response ->
                if (!response.status.isSuccess()) return@execute Fetched.File(WorkoutMediaImport.Failed)
                // The response closes when this block returns, so read it while it is still open.
                withContext(Dispatchers.IO) {
                    val input = BufferedInputStream(response.bodyAsChannel().toInputStream())
                    input.mark(WORKOUT_MEDIA_HEADER_SIZE)
                    val header = ByteArray(WORKOUT_MEDIA_HEADER_SIZE)
                    val headerSize = input.readNBytesCompat(header)
                    input.reset()
                    val isMedia = detectWorkoutMediaExtension(header.copyOf(headerSize)) != null
                    val isHtml = response.contentType()?.match(ContentType.Text.Html) == true
                    if (!isMedia && isHtml && allowPage) {
                        val html = input.readTextCapped(MAX_PAGE_BYTES)
                        Fetched.Page(extractWorkoutVideoLinks(html, response.request.url.toString()))
                    } else {
                        Fetched.File(importWorkoutMedia(context, input))
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // Ktor and OkHttp throw more than IOException for broken hosts and links.
            Fetched.File(WorkoutMediaImport.Failed)
        }
}

/** Longest part of a web page read when looking for its videos. */
private const val MAX_PAGE_BYTES = 5 * 1024 * 1024

private fun InputStream.readTextCapped(limit: Int): String {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (output.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - output.size()))
        if (read < 0) break
        output.write(buffer, 0, read)
    }
    return output.toString(Charsets.UTF_8.name())
}

internal const val WORKOUT_MEDIA_DIRECTORY = "workout-exercise-media"

/** Resolves [mediaPath] inside the media directory; names that try to leave it resolve to null. */
internal fun workoutMediaFile(context: Context, mediaPath: String): File? {
    if (mediaPath.isBlank() || mediaPath.contains('/') || mediaPath.contains("..")) return null
    return context.filesDir.resolve(WORKOUT_MEDIA_DIRECTORY).resolve(mediaPath)
}

/** Copies the GIF or video behind [uri] into the media directory. */
internal suspend fun importWorkoutMedia(context: Context, uri: Uri): WorkoutMediaImport =
    withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext WorkoutMediaImport.Failed
            input.use { importWorkoutMedia(context, it) }
        } catch (_: IOException) {
            WorkoutMediaImport.Failed
        } catch (_: SecurityException) {
            WorkoutMediaImport.Failed
        }
    }

/**
 * Copies the GIF or video read from the open [input] into the media directory under a new file
 * name. Only GIFs, MP4/MOV/3GP and WebM files up to [MAX_WORKOUT_MEDIA_BYTES] are kept; a video
 * must also contain a picture track. The caller closes [input].
 */
@OptIn(ExperimentalUuidApi::class)
internal suspend fun importWorkoutMedia(context: Context, input: InputStream): WorkoutMediaImport =
    withContext(Dispatchers.IO) {
        val directory = context.filesDir.resolve(WORKOUT_MEDIA_DIRECTORY)
        var target: File? = null
        var complete = false
        try {
            val header = ByteArray(WORKOUT_MEDIA_HEADER_SIZE)
            val headerSize = input.readNBytesCompat(header)
            val extension =
                detectWorkoutMediaExtension(header.copyOf(headerSize))
                    ?: return@withContext WorkoutMediaImport.NotMedia
            directory.mkdirs()
            val file = directory.resolve("${Uuid.random()}.$extension").also { target = it }
            file.outputStream().use { output ->
                output.write(header, 0, headerSize)
                var total = headerSize.toLong()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_WORKOUT_MEDIA_BYTES) return@withContext WorkoutMediaImport.TooLarge
                    output.write(buffer, 0, read)
                }
            }
            if (extension != "gif" && !file.hasVideoTrack()) return@withContext WorkoutMediaImport.NotMedia
            // A cancelled caller drops the result, so the finished file would be left orphaned.
            ensureActive()
            complete = true
            WorkoutMediaImport.Success(file.name)
        } catch (_: IOException) {
            WorkoutMediaImport.Failed
        } catch (_: SecurityException) {
            WorkoutMediaImport.Failed
        } finally {
            if (!complete) target?.delete()
        }
    }

private fun File.hasVideoTrack(): Boolean {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(path)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
    } catch (_: RuntimeException) {
        false
    } finally {
        runCatching { retriever.release() }
    }
}

private fun InputStream.readNBytesCompat(buffer: ByteArray): Int {
    var offset = 0
    while (offset < buffer.size) {
        val read = read(buffer, offset, buffer.size - offset)
        if (read < 0) break
        offset += read
    }
    return offset
}
