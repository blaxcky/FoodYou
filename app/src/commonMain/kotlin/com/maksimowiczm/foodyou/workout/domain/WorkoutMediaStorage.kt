package com.maksimowiczm.foodyou.workout.domain

/** Demonstration GIFs of workout exercises, stored as files owned by the app. */
interface WorkoutMediaStorage {
    /** Deletes the file named [mediaPath]; a missing file is ignored. */
    fun delete(mediaPath: String)
}
