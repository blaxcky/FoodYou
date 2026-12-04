package com.maksimowiczm.foodyou.workout.domain

enum class WorkoutMediaKind {
    Gif,
    Video,
}

/** The kind of a stored media file, from the extension the app gave it on import. */
fun workoutMediaKind(mediaPath: String): WorkoutMediaKind =
    if (mediaPath.endsWith(".gif", ignoreCase = true)) WorkoutMediaKind.Gif else WorkoutMediaKind.Video

/** Bytes [detectWorkoutMediaExtension] needs to recognise a file. */
const val WORKOUT_MEDIA_HEADER_SIZE = 12

/**
 * The file extension for a file starting with [header], judged by its signature rather than by
 * a name or MIME type that could be wrong: `gif` for GIF87a/GIF89a, `mp4` for ISO base media
 * files (MP4, MOV, 3GP), `webm` for Matroska/WebM, and null for anything else.
 */
fun detectWorkoutMediaExtension(header: ByteArray): String? {
    if (header.size >= 6) {
        val gif = header.copyOfRange(0, 6).decodeToString()
        if (gif == "GIF87a" || gif == "GIF89a") return "gif"
    }
    if (header.size >= 8 && header.copyOfRange(4, 8).decodeToString() == "ftyp") return "mp4"
    if (
        header.size >= 4 &&
            header[0] == 0x1A.toByte() &&
            header[1] == 0x45.toByte() &&
            header[2] == 0xDF.toByte() &&
            header[3] == 0xA3.toByte()
    ) {
        return "webm"
    }
    return null
}

/**
 * The https link in [text], or null when it is not a web link with a host. `http://` is upgraded
 * because the app allows no cleartext traffic.
 */
fun normalizeWorkoutMediaLink(text: String): String? {
    val trimmed = text.trim()
    val rest =
        when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed.substring(8)
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed.substring(7)
            else -> return null
        }
    val host = rest.substringBefore('/').substringBefore('?').substringBefore('#')
    if (host.isBlank() || rest.any(Char::isWhitespace)) return null
    return "https://$rest"
}
