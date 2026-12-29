package com.pagebank.app.data.remote

import com.pagebank.app.data.model.LinkPlatform
import com.pagebank.app.data.model.PreviewStatus
import com.pagebank.app.data.util.UrlExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class LinkPreviewResult(
    val resolvedUrl: String,
    val title: String,
    val description: String = "",
    val author: String = "",
    val siteName: String = "",
    val contentType: String = "Link",
    val thumbnailUrl: String = "",
    val platform: LinkPlatform = LinkPlatform.WEB,
    val status: PreviewStatus = PreviewStatus.PARTIAL
)

class LinkPreviewFetcher(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun fetchPreview(rawUrl: String): LinkPreviewResult = withContext(Dispatchers.IO) {
        val initialPlatform = UrlExtractor.detectPlatform(rawUrl)
        val resolvedUrl = resolveRedirectIfNeeded(rawUrl, initialPlatform)
        val platform = UrlExtractor.detectPlatform(resolvedUrl)
        val contentType = UrlExtractor.detectContentType(resolvedUrl, platform)

        val fetched = when (platform) {
            LinkPlatform.YOUTUBE -> fetchYouTubePreview(resolvedUrl, contentType)
            LinkPlatform.TIKTOK -> fetchTikTokPreview(resolvedUrl, contentType)
            LinkPlatform.INSTAGRAM -> fetchSocialPreviewWithFallback(resolvedUrl, platform, contentType)
            LinkPlatform.WEB -> fetchWebPreviewWithFallback(resolvedUrl, contentType)
        }

        fetched ?: LinkPreviewResult(
            resolvedUrl = resolvedUrl,
            title = UrlExtractor.buildFallbackTitle(resolvedUrl, platform),
            author = when (platform) {
                LinkPlatform.TIKTOK -> UrlExtractor.extractTikTokHandleHint(resolvedUrl).orEmpty()
                LinkPlatform.INSTAGRAM -> UrlExtractor.extractInstagramHandleHint(resolvedUrl).orEmpty()
                else -> ""
            },
            siteName = when (platform) {
                LinkPlatform.WEB -> UrlExtractor.extractHost(resolvedUrl)
                else -> platform.displayName
            },
            contentType = contentType,
            thumbnailUrl = if (platform == LinkPlatform.YOUTUBE) {
                UrlExtractor.extractYouTubeVideoId(resolvedUrl)
                    ?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
                    .orEmpty()
            } else {
                ""
            },
            platform = platform,
            status = PreviewStatus.PARTIAL
        )
    }

    private fun resolveRedirectIfNeeded(url: String, platform: LinkPlatform): String {
        val lower = url.lowercase()
        val shouldResolve = lower.contains("vm.tiktok.com") ||
            lower.contains("vt.tiktok.com") ||
            lower.contains("youtu.be") ||
            lower.contains("instagr.am") ||
            lower.contains("fb.watch") ||
            lower.contains("t.co/") ||
            lower.contains("pin.it/") ||
            lower.contains("redd.it/") ||
            lower.contains("/share/") ||
            platform == LinkPlatform.TIKTOK

        if (!shouldResolve) return url

        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .build()
            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (finalUrl.startsWith("http")) finalUrl else url
            }
        }.getOrDefault(url)
    }

    private fun fetchYouTubePreview(url: String, contentType: String): LinkPreviewResult? {
        val videoId = UrlExtractor.extractYouTubeVideoId(url)
        val fallbackThumb = videoId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }.orEmpty()

        val encoded = URLEncoder.encode(url, StandardCharsets.UTF_8.name())
        val oembedUrl = "https://www.youtube.com/oembed?url=$encoded&format=json"
        val json = getJson(oembedUrl)
        if (json != null) {
            val title = json.optString("title").trim()
            val author = json.optString("author_name").trim()
            val thumb = normalizeImageUrl(json.optString("thumbnail_url").trim(), url)
                .ifBlank { fallbackThumb }
            if (title.isNotBlank()) {
                return LinkPreviewResult(
                    resolvedUrl = url,
                    title = title,
                    description = if (author.isNotBlank()) "$contentType by $author on YouTube" else "Saved YouTube $contentType",
                    author = author,
                    siteName = "YouTube",
                    contentType = contentType,
                    thumbnailUrl = thumb,
                    platform = LinkPlatform.YOUTUBE,
                    status = PreviewStatus.READY
                )
            }
        }

        val og = fetchWebPreviewWithFallback(url, contentType, LinkPlatform.YOUTUBE)
        if (og != null) {
            return og.copy(thumbnailUrl = og.thumbnailUrl.ifBlank { fallbackThumb })
        }

        return if (fallbackThumb.isNotBlank()) {
            LinkPreviewResult(
                resolvedUrl = url,
                title = UrlExtractor.buildFallbackTitle(url, LinkPlatform.YOUTUBE),
                siteName = "YouTube",
                contentType = contentType,
                thumbnailUrl = fallbackThumb,
                platform = LinkPlatform.YOUTUBE,
                status = PreviewStatus.PARTIAL
            )
        } else null
    }

    private fun fetchTikTokPreview(url: String, contentType: String): LinkPreviewResult? {
        val encoded = URLEncoder.encode(url, StandardCharsets.UTF_8.name())
        val oembedUrl = "https://www.tiktok.com/oembed?url=$encoded"
        val json = getJson(oembedUrl)
        if (json != null) {
            val title = json.optString("title").trim()
            val author = json.optString("author_unique_id").trim()
                .takeIf { it.isNotBlank() }?.let { "@$it" }
                ?: json.optString("author_name").trim()
            val thumb = normalizeImageUrl(json.optString("thumbnail_url").trim(), url)
            if (title.isNotBlank() || thumb.isNotBlank()) {
                val oembedResult = LinkPreviewResult(
                    resolvedUrl = url,
                    title = title.ifBlank { UrlExtractor.buildFallbackTitle(url, LinkPlatform.TIKTOK) },
                    description = if (author.isNotBlank()) "TikTok $contentType by $author" else "Saved TikTok $contentType",
                    author = author,
                    siteName = "TikTok",
                    contentType = contentType,
                    thumbnailUrl = thumb,
                    platform = LinkPlatform.TIKTOK,
                    status = if (thumb.isNotBlank()) PreviewStatus.READY else PreviewStatus.PARTIAL
                )
                if (thumb.isNotBlank()) return oembedResult
                val fallback = fetchSocialPreviewWithFallback(url, LinkPlatform.TIKTOK, contentType)
                return mergeResults(oembedResult, fallback)
            }
        }
        return fetchSocialPreviewWithFallback(url, LinkPlatform.TIKTOK, contentType)
    }

    /**
     * For social sites like Instagram, TikTok, Facebook, and X, standard preview-bot
     * User-Agents often receive public OpenGraph preview tags even when normal mobile
     * requests show a login prompt.
     */
    private fun fetchSocialPreviewWithFallback(
        url: String,
        platform: LinkPlatform,
        contentType: String
    ): LinkPreviewResult? {
        val previewBotAgents = listOf(
            LINK_PREVIEW_BOT_UA_FB,
            LINK_PREVIEW_BOT_UA_WA,
            MOBILE_USER_AGENT
        )
        var best: LinkPreviewResult? = null
        for (ua in previewBotAgents) {
            val attempt = fetchOpenGraphPreview(url, platform, contentType, ua) ?: continue
            best = mergeResults(best, attempt)
            if (best != null && best.thumbnailUrl.isNotBlank() && !isLoginWallTitle(best.title)) {
                return best
            }
        }
        return best
    }

    private fun fetchWebPreviewWithFallback(
        url: String,
        contentType: String,
        platform: LinkPlatform = LinkPlatform.WEB
    ): LinkPreviewResult? {
        val sourceKey = UrlExtractor.extractSourceKey(url)
        val prefersPreviewBot = sourceKey == "facebook.com" || sourceKey == "x.com" || sourceKey == "reddit.com"
        val agents = if (prefersPreviewBot) {
            listOf(LINK_PREVIEW_BOT_UA_FB, LINK_PREVIEW_BOT_UA_WA, MOBILE_USER_AGENT)
        } else {
            listOf(MOBILE_USER_AGENT, LINK_PREVIEW_BOT_UA_FB)
        }

        var best: LinkPreviewResult? = null
        for (ua in agents) {
            val attempt = fetchOpenGraphPreview(url, platform, contentType, ua) ?: continue
            best = mergeResults(best, attempt)
            if (best != null && best.thumbnailUrl.isNotBlank()) {
                return best
            }
        }
        return best
    }

    private fun mergeResults(
        primary: LinkPreviewResult?,
        secondary: LinkPreviewResult?
    ): LinkPreviewResult? {
        if (primary == null) return secondary
        if (secondary == null) return primary
        val bestTitle = when {
            primary.title.isNotBlank() && !isGenericOrLoginTitle(primary.title, primary.platform) -> primary.title
            secondary.title.isNotBlank() && !isGenericOrLoginTitle(secondary.title, secondary.platform) -> secondary.title
            else -> primary.title.ifBlank { secondary.title }
        }
        val bestThumb = primary.thumbnailUrl.ifBlank { secondary.thumbnailUrl }
        val bestDesc = primary.description.ifBlank { secondary.description }
        val bestAuthor = primary.author.ifBlank { secondary.author }
        val bestSite = primary.siteName.ifBlank { secondary.siteName }
        return primary.copy(
            title = bestTitle,
            description = bestDesc,
            author = bestAuthor,
            siteName = bestSite,
            thumbnailUrl = bestThumb,
            status = if (bestThumb.isNotBlank() && bestTitle.isNotBlank()) PreviewStatus.READY else PreviewStatus.PARTIAL
        )
    }

    private fun fetchOpenGraphPreview(
        url: String,
        platform: LinkPlatform,
        contentType: String,
        userAgent: String
    ): LinkPreviewResult? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val contentTypeHeader = response.header("Content-Type").orEmpty()
                if (contentTypeHeader.isNotBlank() &&
                    !contentTypeHeader.contains("html", ignoreCase = true) &&
                    !contentTypeHeader.contains("xml", ignoreCase = true)
                ) {
                    return@use null
                }
                val body = response.body?.string()?.take(500_000) ?: return@use null
                val finalUrl = response.request.url.toString()
                val doc = Jsoup.parse(body, finalUrl)

                fun metaContent(vararg selectors: String): String {
                    for (sel in selectors) {
                        val content = doc.selectFirst(sel)?.attr("content")?.trim().orEmpty()
                        if (content.isNotBlank()) return content
                    }
                    return ""
                }

                fun linkHref(vararg selectors: String): String {
                    for (sel in selectors) {
                        val href = doc.selectFirst(sel)?.attr("href")?.trim().orEmpty()
                        if (href.isNotBlank()) return href
                    }
                    return ""
                }

                val rawTitle = metaContent(
                    "meta[property=og:title]",
                    "meta[name=twitter:title]",
                    "meta[itemprop=name]"
                ).ifBlank { doc.title().trim() }

                val description = metaContent(
                    "meta[property=og:description]",
                    "meta[name=twitter:description]",
                    "meta[name=description]"
                )

                val rawImage = metaContent(
                    "meta[property=og:image:secure_url]",
                    "meta[property=og:image:url]",
                    "meta[property=og:image]",
                    "meta[name=twitter:image:src]",
                    "meta[name=twitter:image]",
                    "meta[itemprop=image]"
                ).ifBlank {
                    linkHref("link[rel=image_src]")
                }

                val image = normalizeImageUrl(rawImage, finalUrl)

                val siteName = metaContent("meta[property=og:site_name]")
                    .ifBlank {
                        when (platform) {
                            LinkPlatform.WEB -> UrlExtractor.formatSourceDisplayName(UrlExtractor.extractSourceKey(finalUrl))
                            else -> platform.displayName
                        }
                    }

                val author = metaContent("meta[name=author]", "meta[property=article:author]")
                    .ifBlank {
                        when (platform) {
                            LinkPlatform.INSTAGRAM -> parseInstagramAuthor(rawTitle)
                                ?: UrlExtractor.extractInstagramHandleHint(url).orEmpty()
                            LinkPlatform.TIKTOK -> UrlExtractor.extractTikTokHandleHint(url).orEmpty()
                            else -> ""
                        }
                    }

                val cleanTitle = cleanPlatformTitle(rawTitle, platform)
                    .ifBlank { UrlExtractor.buildFallbackTitle(url, platform) }

                if (isLoginWallTitle(cleanTitle) && image.isBlank()) {
                    return@use LinkPreviewResult(
                        resolvedUrl = url,
                        title = UrlExtractor.buildFallbackTitle(url, platform),
                        description = "Tap Open to view this $contentType directly in ${platform.displayName}.",
                        author = author,
                        siteName = platform.displayName,
                        contentType = contentType,
                        thumbnailUrl = "",
                        platform = platform,
                        status = PreviewStatus.PARTIAL
                    )
                }

                val status = if (image.isNotBlank() && cleanTitle.isNotBlank()) {
                    PreviewStatus.READY
                } else {
                    PreviewStatus.PARTIAL
                }

                LinkPreviewResult(
                    resolvedUrl = url,
                    title = cleanTitle.take(180),
                    description = description.take(320),
                    author = author.take(80),
                    siteName = siteName.take(60),
                    contentType = contentType,
                    thumbnailUrl = image,
                    platform = platform,
                    status = status
                )
            }
        }.getOrNull()
    }

    private fun isLoginWallTitle(title: String): Boolean {
        val lower = title.lowercase()
        return lower == "instagram" ||
            lower.contains("log in to instagram") ||
            lower.contains("login • instagram") ||
            lower.contains("log in to facebook") ||
            lower == "tiktok" ||
            lower == "x"
    }

    private fun isGenericOrLoginTitle(title: String, platform: LinkPlatform): Boolean {
        if (isLoginWallTitle(title)) return true
        return title.equals("${platform.displayName} Video", ignoreCase = true) ||
            title.equals("${platform.displayName} Reel", ignoreCase = true) ||
            title.equals("${platform.displayName} Post", ignoreCase = true) ||
            title.equals("${platform.displayName} Short", ignoreCase = true)
    }

    private fun parseInstagramAuthor(rawTitle: String): String? {
        val match = Regex("""^(.+?)\s+on Instagram:""").find(rawTitle)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun cleanPlatformTitle(raw: String, platform: LinkPlatform): String {
        var cleaned = raw.trim()
        if (platform == LinkPlatform.YOUTUBE) {
            cleaned = cleaned.removeSuffix(" - YouTube").trim()
        }
        if (platform == LinkPlatform.TIKTOK) {
            cleaned = cleaned.removeSuffix(" | TikTok").trim()
        }
        if (platform == LinkPlatform.INSTAGRAM) {
            cleaned = cleaned.removeSuffix(" • Instagram").trim()
            val igPrefix = Regex("""^.+? on Instagram:\s*["“]?""")
            if (igPrefix.containsMatchIn(cleaned)) {
                cleaned = cleaned.replaceFirst(igPrefix, "").trimEnd('"', '”', ' ').trim()
            }
        }
        return cleaned
    }

    private fun getJson(url: String): JSONObject? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                JSONObject(body)
            }
        }.getOrNull()
    }

    companion object {
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        private const val LINK_PREVIEW_BOT_UA_FB =
            "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"
        private const val LINK_PREVIEW_BOT_UA_WA =
            "WhatsApp/2.23.20.0 A"

        /**
         * Resolves protocol-relative or path-relative image URLs and upgrades http:// to https://
         * so Android's network security policy allows loading thumbnails.
         */
        fun normalizeImageUrl(rawImage: String, basePageUrl: String): String {
            val trimmed = rawImage.trim()
            if (trimmed.isBlank() || trimmed.startsWith("data:", ignoreCase = true)) return ""
            val resolved = when {
                trimmed.startsWith("//") -> "https:$trimmed"
                trimmed.startsWith("/") -> runCatching {
                    val uri = java.net.URI(basePageUrl)
                    "${uri.scheme ?: "https"}://${uri.host}$trimmed"
                }.getOrDefault(trimmed)
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                else -> runCatching {
                    java.net.URI(basePageUrl).resolve(trimmed).toString()
                }.getOrDefault(trimmed)
            }
            return if (resolved.startsWith("http://", ignoreCase = true)) {
                "https://" + resolved.removePrefix("http://").removePrefix("HTTP://")
            } else {
                resolved
            }
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}
