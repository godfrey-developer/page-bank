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
            (URI(url.trim()).host ?: url).lowercase().removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
        }.getOrElse { url.lowercase() }
    }

    /**
     * Groups links from the same website together (including common short/alias domains
     * and subdomains like m.reddit.com / old.reddit.com -> reddit.com).
     */
    fun extractSourceKey(url: String): String {
        val platform = detectPlatform(url)
        return when (platform) {
            LinkPlatform.YOUTUBE -> "youtube"
            LinkPlatform.TIKTOK -> "tiktok"
            LinkPlatform.INSTAGRAM -> "instagram"
            LinkPlatform.WEB -> {
                val host = extractHost(url)
                when {
                    host == "x.com" || host == "twitter.com" || host == "t.co" || host.endsWith(".x.com") || host.endsWith(".twitter.com") -> "x.com"
                    host == "fb.watch" || host == "fb.com" || host == "facebook.com" || host.endsWith(".facebook.com") -> "facebook.com"
                    host == "lnkd.in" || host == "linkedin.com" || host.endsWith(".linkedin.com") -> "linkedin.com"
                    host == "pin.it" || host == "pinterest.com" || host.endsWith(".pinterest.com") -> "pinterest.com"
                    host == "redd.it" || host == "reddit.com" || host.endsWith(".reddit.com") -> "reddit.com"
                    host == "youtu.be" -> "youtube"
                    else -> extractRegistrableDomain(host)
                }
            }
        }
    }

    private fun extractRegistrableDomain(cleanHost: String): String {
        val parts = cleanHost.split(".").filter { it.isNotBlank() }
        if (parts.size <= 2) return cleanHost
        val multiPartSuffixes = setOf(
            "co.uk", "org.uk", "ac.uk", "gov.uk",
            "co.tz", "or.tz", "ac.tz", "go.tz",
            "co.ke", "or.ke", "ac.ke",
            "co.za", "org.za", "com.au", "net.au", "org.au",
            "co.in", "co.jp", "com.br", "com.ng", "co.nz"
        )
        val lastTwo = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
        return if (lastTwo in multiPartSuffixes && parts.size >= 3) {
            "${parts[parts.size - 3]}.$lastTwo"
        } else {
            lastTwo
        }
    }

    fun formatSourceDisplayName(sourceKey: String): String {
        return when (sourceKey) {
            "youtube" -> "YouTube"
            "tiktok" -> "TikTok"
            "instagram" -> "Instagram"
            "x.com" -> "X"
            "facebook.com" -> "Facebook"
            "linkedin.com" -> "LinkedIn"
            "pinterest.com" -> "Pinterest"
            "reddit.com" -> "Reddit"
            "github.com" -> "GitHub"
            "medium.com" -> "Medium"
            "spotify.com" -> "Spotify"
            "netflix.com" -> "Netflix"
            "twitch.tv" -> "Twitch"
            "whatsapp.com" -> "WhatsApp"
            "t.me" -> "Telegram"
            "android.com" -> "Android"
            "google.com" -> "Google"
            "wikipedia.org" -> "Wikipedia"
            else -> {
                val base = sourceKey.substringBefore(".")
                if (base.length in 2..20) base.replaceFirstChar { it.uppercase() } else sourceKey
            }
        }
    }

    fun buildFallbackTitle(url: String, platform: LinkPlatform = detectPlatform(url)): String {
        val type = detectContentType(url, platform)
        return when (platform) {
            LinkPlatform.YOUTUBE -> "YouTube $type"
            LinkPlatform.TIKTOK -> extractTikTokHandleHint(url)?.let { "TikTok $type by $it" } ?: "TikTok $type"
            LinkPlatform.INSTAGRAM -> extractInstagramHandleHint(url)?.let { "Instagram $type by $it" } ?: "Instagram $type"
            LinkPlatform.WEB -> formatSourceDisplayName(extractSourceKey(url))
        }
    }

    private val trackingParams = setOf(
        "si", "igsh", "igshid", "utm_source", "utm_medium", "utm_campaign",
        "utm_term", "utm_content", "fbclid", "gclid", "ref", "ref_src",
        "_r", "_t", "is_from_webapp", "sender_device", "share_id", "feature"
    )
}
