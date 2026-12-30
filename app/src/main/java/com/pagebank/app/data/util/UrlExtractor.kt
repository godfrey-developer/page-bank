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
        val candidate = match.value.trimEnd(*trailingPunctuation)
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

    private val ocrDomainRegex = Regex(
        """(?<![@\w])(?:https?://|www\.)?[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.(?:com|org|net|edu|gov|io|co|ai|app|dev|me|tv|be|ly|gg|to|uk|tz|ke|za|ng|in|de|fr|jp|au|br|ca|us|info|news|blog|shop|site|online|tech|link|bio|fm|yt)(?:\.[a-zA-Z]{2})?(?:/[^\s<>"'\)\]]*)?""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Extracts unique, normalized HTTP/HTTPS URLs from camera OCR output, repairing
     * minor OCR spacing glitches around scheme separators and dots.
     */
    fun extractUrlsFromOcrText(rawText: String?): List<String> {
        if (rawText.isNullOrBlank()) return emptyList()
        val repaired = rawText
            .replace('\u2014', '-')
            .replace('\u2013', '-')
            .replace(Regex("""(?i)\b(https?)\s*:\s*/\s*/\s*"""), "$1://")
            .replace(Regex("""(?i)\b(www)\s*\.\s*"""), "$1.")
            .replace(
                Regex("""(?i)(?<=[a-z0-9-])\s*\.\s*(?=(?:com|org|net|edu|gov|io|co|ai|app|dev|me|tv|be|ly|gg|to|uk|tz|ke|za|ng|in|de|fr|jp|au|br|ca|us|info|news|blog|shop|site|online|tech|link|bio|fm|yt)(?:/|\b))"""),
                "."
            )

        val results = LinkedHashMap<String, String>()
        for (match in ocrDomainRegex.findAll(repaired)) {
            val raw = match.value.trimEnd(*trailingPunctuation)
            if (raw.length < 5) continue
            // Skip plain emails (already excluded by lookbehind, double-check local@domain)
            val start = match.range.first
            if (start > 0 && repaired[start - 1] == '@') continue

            val withScheme = if (raw.startsWith("http://", ignoreCase = true) ||
                raw.startsWith("https://", ignoreCase = true)
            ) {
                raw
            } else {
                "https://$raw"
            }

            val validated = runCatching {
                val uri = URI(withScheme)
                val host = uri.host?.lowercase().orEmpty()
                if (host.isBlank() || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) {
                    null
                } else {
                    // Normalize only the scheme prefix to lowercase while preserving path/query case
                    val schemeEnd = withScheme.indexOf("://")
                    if (schemeEnd > 0) {
                        withScheme.substring(0, schemeEnd).lowercase() + withScheme.substring(schemeEnd)
                    } else {
                        withScheme
                    }
                }
            }.getOrNull() ?: continue

            val dedupeKey = canonicalKey(validated)
            if (dedupeKey !in results) {
                results[dedupeKey] = validated
            }
        }
        return results.values.toList()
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
