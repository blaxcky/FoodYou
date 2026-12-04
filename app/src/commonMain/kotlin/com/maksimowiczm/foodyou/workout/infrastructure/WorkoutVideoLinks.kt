package com.maksimowiczm.foodyou.workout.infrastructure

import io.ktor.http.URLBuilder
import io.ktor.http.takeFrom

private val VIDEO_TAG = Regex("""<(video|source)\b[^>]*>""", RegexOption.IGNORE_CASE)
private val SRC_ATTRIBUTE = Regex("""\bsrc\s*=\s*(["'])(.*?)\1""", RegexOption.IGNORE_CASE)
private val META_TAG = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
private val OG_VIDEO = Regex("""\bproperty\s*=\s*(["'])og:video(:url|:secure_url)?\1""", RegexOption.IGNORE_CASE)
private val CONTENT_ATTRIBUTE = Regex("""\bcontent\s*=\s*(["'])(.*?)\1""", RegexOption.IGNORE_CASE)

/**
 * The videos a web page at [pageUrl] shows: the `src` of its `<video>` and `<source>` tags,
 * then its `og:video` meta tags, resolved against [pageUrl], in page order, without duplicates
 * and limited to http(s) links.
 */
internal fun extractWorkoutVideoLinks(html: String, pageUrl: String): List<String> {
    val tagSources = VIDEO_TAG.findAll(html).mapNotNull { SRC_ATTRIBUTE.find(it.value)?.groupValues?.get(2) }
    val metaSources =
        META_TAG.findAll(html)
            .filter { OG_VIDEO.containsMatchIn(it.value) }
            .mapNotNull { CONTENT_ATTRIBUTE.find(it.value)?.groupValues?.get(2) }
    return (tagSources + metaSources)
        .map { it.decodeHtmlEntities().trim() }
        .filter { it.isNotEmpty() && !it.startsWith("data:") && !it.startsWith("blob:") }
        .mapNotNull { resolveLink(pageUrl, it) }
        .distinct()
        .toList()
}

private fun resolveLink(base: String, link: String): String? =
    runCatching {
            // takeFrom keeps the page's query and fragment for a relative path; a link never wants them.
            URLBuilder(base)
                .apply {
                    parameters.clear()
                    fragment = ""
                }
                .takeFrom(link)
                .buildString()
        }
        .getOrNull()
        ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }

private fun String.decodeHtmlEntities(): String =
    replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&#x2F;", "/")
