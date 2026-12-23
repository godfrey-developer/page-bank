package com.pagebank.app.data.util

import com.pagebank.app.data.model.LinkPlatform
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object UrlExtractor {
    private val urlRegex = Regex("""https?://[^\s<>"'\)\]]+""", RegexOption.IGNORE_CASE)
    private val trailingPunctuation = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '"', '\'')

    /**
     * Extracts the first valid HTTP/HTTPS URL from free-form text such as a share sheet message.
     */
    fun extractUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val match = urlRegex.find(rawText.trim()) ?: return null
        var candidate = match.value.trimEnd(*trailingPunctuation)
        if (!candidate.startsWith("http://", ignoreCase = true) &&
            !candidate.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        return runCatching {
            val uri = URI(candidate)
            if (uri.host.isNullOrBlank()) null else candidate
        }.getOrNull()
    }

    /**
     * Ensures a user-typed link has an https:// prefix if omitted.
     */
    fun normalizeInputUrl(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        extractUrl(trimmed)?.let { return it }
        if (!trimmed.contains(" ") && trimmed.contains(".")) {
            return extractUrl("https://$trimmed")
        }
        return null
    }

    /**
     * Canonicalizes a URL for duplicate detection (strips tracking params and trailing slash).
     */
    fun canonicalKey(url: String): String {
        return runCatching {
            val uri = URI(url.trim())
            val host = (uri.host ?: "").lowercase().removePrefix("www.").removePrefix("m.")
            val path = (uri.rawPath ?: "").trimEnd('/')
            val keptQuery = uri.rawQuery
                ?.split("&")
                ?.filter { pair ->
                    val key = pair.substringBefore("=").lowercase()
                    key !in trackingParams && key.isNotEmpty()
                }
                ?.sorted()
                ?.joinToString("&")
                .orEmpty()
            buildString {
                append(host)
                append(path)
                if (keptQuery.isNotEmpty()) {
                    append("?")
                    append(keptQuery)
                }
            }
        }.getOrElse { url.trim().lowercase() }
    }

    fun detectPlatform(url: String): LinkPlatform {
        val host = extractHost(url).lowercase()
        return when {
            host.contains("youtube.com") || host == "youtu.be" || host.endsWith(".youtu.be") -> LinkPlatform.YOUTUBE
            host.contains("tiktok.com") -> LinkPlatform.TIKTOK
            host.contains("instagram.com") || host == "instagr.am" || host.endsWith(".instagr.am") -> LinkPlatform.INSTAGRAM
            else -> LinkPlatform.WEB
        }
    }

    fun detectContentType(url: String, platform: LinkPlatform = detectPlatform(url)): String {
        val lower = url.lowercase()
        return when (platform) {
            LinkPlatform.YOUTUBE -> when {
                "/shorts/" in lower -> "Short"
                "/live/" in lower -> "Live"
                "/playlist" in lower -> "Playlist"
                else -> "Video"
            }
            LinkPlatform.TIKTOK -> when {
                "/photo/" in lower -> "Photo"
                else -> "Video"
            }
            LinkPlatform.INSTAGRAM -> when {
                "/reel/" in lower || "/reels/" in lower -> "Reel"
                "/stories/" in lower -> "Story"
                "/p/" in lower -> "Post"
                "/tv/" in lower -> "Video"
                else -> "Post"
            }
            LinkPlatform.WEB -> "Article"
        }
    }

    fun extractYouTubeVideoId(url: String): String? {
        return runCatching {
            val uri = URI(url.trim())
            val host = (uri.host ?: "").lowercase()
            val path = uri.rawPath ?: ""
            when {
                host == "youtu.be" || host.endsWith(".youtu.be") ->
                    path.trim('/').substringBefore('/').takeIf { it.length >= 6 }
                "/shorts/" in path ->
                    path.substringAfter("/shorts/").substringBefore('/').substringBefore('?').takeIf { it.length >= 6 }
                "/embed/" in path ->
                    path.substringAfter("/embed/").substringBefore('/').substringBefore('?').takeIf { it.length >= 6 }
                "/live/" in path ->
                    path.substringAfter("/live/").substringBefore('/').substringBefore('?').takeIf { it.length >= 6 }
                else -> {
                    val params = uri.rawQuery?.split("&").orEmpty()
                    params.firstOrNull { it.startsWith("v=") }
                        ?.substringAfter("v=")
                        ?.let { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
                        ?.takeIf { it.length >= 6 }
                }
            }
        }.getOrNull()
    }

    fun extractInstagramHandleHint(url: String): String? {
        return runCatching {
            val segments = URI(url).rawPath.orEmpty().trim('/').split('/').filter { it.isNotBlank() }
            if (segments.isEmpty()) return@runCatching null
            val first = segments[0].lowercase()
            if (first in setOf("reel", "reels", "p", "tv", "stories", "share", "explore")) {
                if (first == "stories" && segments.size >= 2) "@${segments[1]}" else null
            } else {
                "@${segments[0]}"
            }
        }.getOrNull()
    }

    fun extractTikTokHandleHint(url: String): String? {
        return runCatching {
            val path = URI(url).rawPath.orEmpty()
            val match = Regex("""/@([A-Za-z0-9._]+)""").find(path)
            match?.groupValues?.getOrNull(1)?.let { "@$it" }
        }.getOrNull()
    }

    fun extractHost(url: String): String {
        return runCatching {
            (URI(url.trim()).host ?: url).removePrefix("www.").removePrefix("m.")
        }.getOrElse { url }
    }

    fun buildFallbackTitle(url: String, platform: LinkPlatform = detectPlatform(url)): String {
        val type = detectContentType(url, platform)
        return when (platform) {
            LinkPlatform.YOUTUBE -> "YouTube $type"
            LinkPlatform.TIKTOK -> extractTikTokHandleHint(url)?.let { "TikTok $type by $it" } ?: "TikTok $type"
            LinkPlatform.INSTAGRAM -> extractInstagramHandleHint(url)?.let { "Instagram $type by $it" } ?: "Instagram $type"
            LinkPlatform.WEB -> extractHost(url).replaceFirstChar { it.uppercase() }
        }
    }

    private val trackingParams = setOf(
        "si", "igsh", "igshid", "utm_source", "utm_medium", "utm_campaign",
        "utm_term", "utm_content", "fbclid", "gclid", "ref", "ref_src",
        "_r", "_t", "is_from_webapp", "sender_device", "share_id", "feature"
    )
}
