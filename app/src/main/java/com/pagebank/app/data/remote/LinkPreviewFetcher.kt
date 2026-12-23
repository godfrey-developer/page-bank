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
            LinkPlatform.INSTAGRAM -> fetchOpenGraphPreview(resolvedUrl, platform, contentType)
            LinkPlatform.WEB -> fetchOpenGraphPreview(resolvedUrl, platform, contentType)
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
            lower.contains("/share/") ||
            platform == LinkPlatform.TIKTOK

        if (!shouldResolve) return url

        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_USER_AGENT)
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
            val thumb = json.optString("thumbnail_url").trim().ifBlank { fallbackThumb }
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

        // Fallback to HTML OpenGraph tags
        val og = fetchOpenGraphPreview(url, LinkPlatform.YOUTUBE, contentType)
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
            val thumb = json.optString("thumbnail_url").trim()
            if (title.isNotBlank() || thumb.isNotBlank()) {
                return LinkPreviewResult(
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
            }
        }
        return fetchOpenGraphPreview(url, LinkPlatform.TIKTOK, contentType)
    }

    private fun fetchOpenGraphPreview(
        url: String,
        platform: LinkPlatform,
        contentType: String
    ): LinkPreviewResult? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val contentTypeHeader = response.header("Content-Type").orEmpty()
                if (contentTypeHeader.isNotBlank() && !contentTypeHeader.contains("html", ignoreCase = true)) {
                    return@use null
                }
                val body = response.body?.string()?.take(250_000) ?: return@use null
                val doc = Jsoup.parse(body, url)

                fun meta(vararg selectors: String): String {
                    for (sel in selectors) {
                        val content = doc.selectFirst(sel)?.attr("content")?.trim().orEmpty()
                        if (content.isNotBlank()) return content
                    }
                    return ""
                }

                val rawTitle = meta(
                    "meta[property=og:title]",
                    "meta[name=twitter:title]",
                    "meta[itemprop=name]"
                ).ifBlank { doc.title().trim() }

                val description = meta(
                    "meta[property=og:description]",
                    "meta[name=twitter:description]",
                    "meta[name=description]"
                )

                val image = meta(
                    "meta[property=og:image:secure_url]",
                    "meta[property=og:image]",
                    "meta[name=twitter:image]"
                ).let { rawImg ->
                    when {
                        rawImg.startsWith("//") -> "https:$rawImg"
                        rawImg.startsWith("/") -> runCatching {
                            val base = response.request.url
                            "${base.scheme}://${base.host}$rawImg"
                        }.getOrDefault(rawImg)
                        else -> rawImg
                    }
                }

                val siteName = meta("meta[property=og:site_name]")
                    .ifBlank {
                        when (platform) {
                            LinkPlatform.WEB -> UrlExtractor.extractHost(url)
                            else -> platform.displayName
                        }
                    }

                val author = meta("meta[name=author]", "meta[property=article:author]")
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

                // Instagram sometimes returns a bare "Login • Instagram" title when blocked
                val looksLikeLoginWall = cleanTitle.equals("Instagram", ignoreCase = true) ||
                    cleanTitle.contains("Log in to Instagram", ignoreCase = true) ||
                    cleanTitle.contains("Login • Instagram", ignoreCase = true)

                if (looksLikeLoginWall && image.isBlank()) {
                    return@use LinkPreviewResult(
                        resolvedUrl = url,
                        title = UrlExtractor.buildFallbackTitle(url, platform),
                        description = "Tap Open to view this $contentType directly in Instagram.",
                        author = author,
                        siteName = "Instagram",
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
                .header("User-Agent", DESKTOP_USER_AGENT)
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
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}
