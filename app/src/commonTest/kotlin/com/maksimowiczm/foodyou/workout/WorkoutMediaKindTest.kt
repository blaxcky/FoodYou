package com.maksimowiczm.foodyou.workout

import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaKind
import com.maksimowiczm.foodyou.workout.domain.detectWorkoutMediaExtension
import com.maksimowiczm.foodyou.workout.domain.normalizeWorkoutMediaLink
import com.maksimowiczm.foodyou.workout.domain.workoutMediaKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorkoutMediaKindTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun recognisesGifs() {
        assertEquals("gif", detectWorkoutMediaExtension("GIF89a\u0001\u0000".encodeToByteArray()))
        assertEquals("gif", detectWorkoutMediaExtension("GIF87a".encodeToByteArray()))
    }

    @Test
    fun recognisesMp4AndMov() {
        // An MP4 starts with a box size followed by "ftyp" and the brand.
        assertEquals("mp4", detectWorkoutMediaExtension(bytes(0, 0, 0, 0x20) + "ftypisom".encodeToByteArray()))
        assertEquals("mp4", detectWorkoutMediaExtension(bytes(0, 0, 0, 0x14) + "ftypqt  ".encodeToByteArray()))
    }

    @Test
    fun recognisesWebm() {
        assertEquals("webm", detectWorkoutMediaExtension(bytes(0x1A, 0x45, 0xDF, 0xA3, 0x9F, 0x42)))
    }

    @Test
    fun rejectsOtherFiles() {
        assertNull(detectWorkoutMediaExtension("<!DOCTYPE html>".encodeToByteArray()))
        assertNull(detectWorkoutMediaExtension(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0x10, 0x4A, 0x46)))
        assertNull(detectWorkoutMediaExtension(bytes(0x47, 0x49)))
        assertNull(detectWorkoutMediaExtension(ByteArray(0)))
    }

    @Test
    fun kindFollowsTheStoredExtension() {
        assertEquals(WorkoutMediaKind.Gif, workoutMediaKind("a.gif"))
        assertEquals(WorkoutMediaKind.Video, workoutMediaKind("a.mp4"))
        assertEquals(WorkoutMediaKind.Video, workoutMediaKind("a.webm"))
    }

    @Test
    fun linksAreHttpsWithAHost() {
        assertEquals("https://example.com/a.mp4", normalizeWorkoutMediaLink("  https://example.com/a.mp4 \n"))
        assertEquals("https://example.com/a.gif", normalizeWorkoutMediaLink("http://example.com/a.gif"))
        assertNull(normalizeWorkoutMediaLink("example.com/a.gif"))
        assertNull(normalizeWorkoutMediaLink("ftp://example.com/a.gif"))
        assertNull(normalizeWorkoutMediaLink("https:///a.gif"))
        assertNull(normalizeWorkoutMediaLink("https://exa mple.com/a.gif"))
    }
}
