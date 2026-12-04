package com.maksimowiczm.foodyou.workout

import com.maksimowiczm.foodyou.workout.infrastructure.extractWorkoutVideoLinks
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkoutVideoLinksTest {
    @Test
    fun findsTheVideosOfAnExercisePage() {
        // Shaped like an exercise page: two rendered players, plus more videos in script data.
        val html =
            """<img src="/api-next/images/a.jpg&amp;w=3840"/><video src="/api-next/videos/male-bench-front.mp4" autoPlay="" muted="" loop=""></video>""" +
                """<div><video src="/api-next/videos/male-bench-side.mp4" muted loop></video></div>""" +
                """<script>{\"branded_video\":\"/api-next/videos/female-bench-front.mp4\"}</script>"""
        assertEquals(
            listOf(
                "https://musclewiki.com/api-next/videos/male-bench-front.mp4",
                "https://musclewiki.com/api-next/videos/male-bench-side.mp4",
            ),
            extractWorkoutVideoLinks(html, "https://musclewiki.com/de-de/exercise/dumbbell-bench-press?model=m"),
        )
    }

    @Test
    fun readsSourceTagsAndOpenGraphAndResolvesRelativeLinks() {
        val html =
            """<meta property="og:video:secure_url" content="https://cdn.example.com/og.mp4?a=1&amp;b=2">""" +
                """<video controls><source src='clip.webm' type="video/webm"><source src="//cdn.example.com/clip.mp4"></video>""" +
                """<video src="data:video/mp4;base64,AAAA"></video><video src="clip.webm"></video>"""
        assertEquals(
            listOf(
                "https://example.com/exercises/clip.webm",
                "https://cdn.example.com/clip.mp4",
                "https://cdn.example.com/og.mp4?a=1&b=2",
            ),
            extractWorkoutVideoLinks(html, "https://example.com/exercises/push-up"),
        )
    }

    @Test
    fun aPageWithoutVideosHasNone() {
        assertEquals(emptyList(), extractWorkoutVideoLinks("<html><img src=\"a.gif\"></html>", "https://example.com/"))
    }
}
