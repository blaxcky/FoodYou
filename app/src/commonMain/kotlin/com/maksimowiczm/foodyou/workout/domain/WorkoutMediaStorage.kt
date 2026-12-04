package com.maksimowiczm.foodyou.workout.domain

/** Demonstration GIFs and videos of workout exercises, stored as files owned by the app. */
interface WorkoutMediaStorage {
    /** Deletes the file named [mediaPath]; a missing file is ignored. */
    fun delete(mediaPath: String)

    /**
     * Downloads the GIF or video at [url] into the media directory. Only direct links to the file
     * work; a link to a web page that shows it yields [WorkoutMediaImport.NotMedia].
     */
    suspend fun download(url: String): WorkoutMediaImport
}

/** Outcome of copying a GIF or video into the media directory. */
sealed interface WorkoutMediaImport {
    /** Stored under the new file name [mediaPath]. */
    data class Success(val mediaPath: String) : WorkoutMediaImport

    /** The file is neither a GIF nor a playable video. */
    data object NotMedia : WorkoutMediaImport

    /** The file is larger than [MAX_WORKOUT_MEDIA_BYTES]. */
    data object TooLarge : WorkoutMediaImport

    /** The text is not an https link. */
    data object InvalidLink : WorkoutMediaImport

    /** Reading, downloading, or writing failed. */
    data object Failed : WorkoutMediaImport
}

/** Largest GIF or video one exercise may store. */
const val MAX_WORKOUT_MEDIA_BYTES = 50L * 1024 * 1024
