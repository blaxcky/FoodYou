package com.maksimowiczm.foodyou.workout.domain

/** Demonstration GIFs and videos of workout exercises, stored as files owned by the app. */
interface WorkoutMediaStorage {
    /** Deletes the file named [mediaPath]; a missing file is ignored. */
    fun delete(mediaPath: String)

    /**
     * Downloads the GIF or video at [url] into the media directory. When [url] leads to a web
     * page instead, the videos that page shows are downloaded, at most [maxItems] of them.
     */
    suspend fun download(url: String, maxItems: Int): WorkoutLinkImport
}

/** Outcome of loading media from a link. */
sealed interface WorkoutLinkImport {
    /** Stored under the new file names [mediaPaths], in page order; never empty. */
    data class Success(val mediaPaths: List<String>) : WorkoutLinkImport

    /** Nothing could be added; [reason] is never [WorkoutMediaImport.Success]. */
    data class Failure(val reason: WorkoutMediaImport) : WorkoutLinkImport
}

/** Outcome of copying a GIF or video into the media directory. */
sealed interface WorkoutMediaImport {
    /** Stored under the new file name [mediaPath]. */
    data class Success(val mediaPath: String) : WorkoutMediaImport

    /** The file is neither a GIF nor a playable video, or a page shows none. */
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
