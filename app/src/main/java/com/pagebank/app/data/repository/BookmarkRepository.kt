package com.pagebank.app.data.repository

import android.content.Context
import com.pagebank.app.data.local.BookmarkDao
import com.pagebank.app.data.model.BookmarkEntity
import com.pagebank.app.data.model.DefaultCollections
import com.pagebank.app.data.model.LinkPlatform
import com.pagebank.app.data.model.PreviewStatus
import com.pagebank.app.data.remote.LinkPreviewFetcher
import com.pagebank.app.data.util.UrlExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class BookmarkRepository(
    private val dao: BookmarkDao,
    private val previewFetcher: LinkPreviewFetcher = LinkPreviewFetcher(),
    private val appContext: Context? = null
) {
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeAll()

    suspend fun ensureStarterDataIfFirstLaunch() {
        val prefs = appContext?.getSharedPreferences("page_bank_prefs", Context.MODE_PRIVATE)
        if (prefs?.getBoolean(KEY_SEEDED, false) == true) return
        if (dao.count() == 0) {
            val now = System.currentTimeMillis()
            val starters = listOf(
                BookmarkEntity(
                    url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                    normalizedUrl = UrlExtractor.canonicalKey("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
                    title = "Never Gonna Give You Up (4K Remaster)",
                    description = "Classic music video saved as a sample YouTube preview in your Pages Bank.",
                    author = "Rick Astley",
                    siteName = "YouTube",
                    contentType = "Video",
                    thumbnailUrl = "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
                    platform = LinkPlatform.YOUTUBE.name,
                    collection = DefaultCollections.WATCH_LATER,
                    note = "Sample YouTube card — tap Share to send to a friend!",
                    isFavorite = true,
                    previewStatus = PreviewStatus.READY.name,
                    savedAt = now - 1000L * 60 * 18
                ),
                BookmarkEntity(
                    url = "https://www.tiktok.com/@tiktok/video/7106594312292453675",
                    normalizedUrl = UrlExtractor.canonicalKey("https://www.tiktok.com/@tiktok/video/7106594312292453675"),
                    title = "Quick morning routine & workspace setup ideas",
                    description = "Sample TikTok bookmark showing how short-form videos are organized inside Pages Bank.",
                    author = "@tiktok",
                    siteName = "TikTok",
                    contentType = "Video",
                    thumbnailUrl = "",
                    platform = LinkPlatform.TIKTOK.name,
                    collection = DefaultCollections.INSPIRATION,
                    note = "Recreate this desk lighting over the weekend",
                    isFavorite = false,
                    previewStatus = PreviewStatus.PARTIAL.name,
                    savedAt = now - 1000L * 60 * 140
                ),
                BookmarkEntity(
                    url = "https://www.instagram.com/reel/CxExampleReel/",
                    normalizedUrl = UrlExtractor.canonicalKey("https://www.instagram.com/reel/CxExampleReel/"),
                    title = "15-minute creamy garlic pasta reel",
                    description = "Sample Instagram Reel card — share any real Reel from Instagram to Pages Bank to fetch its preview automatically.",
                    author = "@homekitchen",
                    siteName = "Instagram",
                    contentType = "Reel",
                    thumbnailUrl = "",
                    platform = LinkPlatform.INSTAGRAM.name,
                    collection = DefaultCollections.RECIPES,
                    note = "Buy fresh basil and parmesan",
                    isFavorite = true,
                    previewStatus = PreviewStatus.PARTIAL.name,
                    savedAt = now - 1000L * 60 * 60 * 19
                ),
                BookmarkEntity(
                    url = "https://developer.android.com/compose",
                    normalizedUrl = UrlExtractor.canonicalKey("https://developer.android.com/compose"),
                    title = "Jetpack Compose — Modern Android UI Toolkit",
                    description = "Save articles, tutorials, and documentation links alongside your social videos.",
                    author = "Android Developers",
                    siteName = "developer.android.com",
                    contentType = "Article",
                    thumbnailUrl = "",
                    platform = LinkPlatform.WEB.name,
                    collection = DefaultCollections.TECH,
                    note = "Reference guide for Material 3 components",
                    isFavorite = false,
                    previewStatus = PreviewStatus.PARTIAL.name,
                    savedAt = now - 1000L * 60 * 60 * 48
                )
            )
            dao.insertAll(starters)
        }
        prefs?.edit()?.putBoolean(KEY_SEEDED, true)?.apply()
    }

    suspend fun saveLink(
        rawUrl: String,
        collection: String = DefaultCollections.WATCH_LATER,
        note: String = "",
        suggestedTitle: String? = null,
        isFavorite: Boolean = false
    ): BookmarkEntity {
        val cleanUrl = UrlExtractor.normalizeInputUrl(rawUrl)
            ?: throw IllegalArgumentException("Please enter a valid web link (e.g. https://...)")
        val normalizedKey = UrlExtractor.canonicalKey(cleanUrl)
        val existing = dao.findByNormalizedUrl(normalizedKey)
        if (existing != null) {
            val updated = existing.copy(
                collection = collection.ifBlank { existing.collection },
                note = note.ifBlank { existing.note },
                isFavorite = existing.isFavorite || isFavorite,
                savedAt = System.currentTimeMillis()
            )
            dao.update(updated)
            triggerPreviewFetch(updated)
            return updated
        }

        val platform = UrlExtractor.detectPlatform(cleanUrl)
        val contentType = UrlExtractor.detectContentType(cleanUrl, platform)
        val instantThumb = if (platform == LinkPlatform.YOUTUBE) {
            UrlExtractor.extractYouTubeVideoId(cleanUrl)
                ?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
                .orEmpty()
        } else {
            ""
        }

        val initialEntity = BookmarkEntity(
            url = cleanUrl,
            normalizedUrl = normalizedKey,
            title = suggestedTitle?.takeIf { it.isNotBlank() }
                ?: UrlExtractor.buildFallbackTitle(cleanUrl, platform),
            siteName = if (platform == LinkPlatform.WEB) UrlExtractor.extractHost(cleanUrl) else platform.displayName,
            contentType = contentType,
            thumbnailUrl = instantThumb,
            platform = platform.name,
            collection = collection.ifBlank { DefaultCollections.WATCH_LATER },
            note = note.trim(),
            isFavorite = isFavorite,
            previewStatus = PreviewStatus.PENDING.name,
            savedAt = System.currentTimeMillis()
        )
        val newId = dao.insert(initialEntity)
        val saved = initialEntity.copy(id = newId)
        triggerPreviewFetch(saved)
        return saved
    }

    fun triggerPreviewFetch(bookmark: BookmarkEntity) {
        backgroundScope.launch {
            refreshPreview(bookmark.id)
        }
    }

    suspend fun refreshPreview(id: Long): BookmarkEntity? {
        val current = dao.getById(id) ?: return null
        val preview = previewFetcher.fetchPreview(current.url)
        val updated = current.copy(
            url = preview.resolvedUrl.ifBlank { current.url },
            normalizedUrl = UrlExtractor.canonicalKey(preview.resolvedUrl.ifBlank { current.url }),
            title = preview.title.ifBlank { current.title },
            description = preview.description.ifBlank { current.description },
            author = preview.author.ifBlank { current.author },
            siteName = preview.siteName.ifBlank { current.siteName },
            contentType = preview.contentType.ifBlank { current.contentType },
            thumbnailUrl = preview.thumbnailUrl.ifBlank { current.thumbnailUrl },
            platform = preview.platform.name,
            previewStatus = preview.status.name
        )
        dao.update(updated)
        return updated
    }

    suspend fun toggleFavorite(bookmark: BookmarkEntity) {
        dao.setFavorite(bookmark.id, !bookmark.isFavorite)
    }

    suspend fun updateDetails(
        id: Long,
        title: String,
        note: String,
        collection: String,
        isFavorite: Boolean
    ) {
        val current = dao.getById(id) ?: return
        dao.update(
            current.copy(
                title = title.trim().ifBlank { current.title },
                note = note.trim(),
                collection = collection.trim().ifBlank { DefaultCollections.WATCH_LATER },
                isFavorite = isFavorite
            )
        )
    }

    suspend fun delete(bookmark: BookmarkEntity) {
        dao.delete(bookmark)
    }

    suspend fun restore(bookmark: BookmarkEntity) {
        dao.insert(bookmark)
    }

    suspend fun markOpened(id: Long) {
        dao.markOpened(id, System.currentTimeMillis())
    }

    suspend fun exportJson(): String {
        val items = dao.getAllSnapshot()
        val array = JSONArray()
        items.forEach { b ->
            array.put(
                JSONObject().apply {
                    put("url", b.url)
                    put("title", b.title)
                    put("description", b.description)
                    put("author", b.author)
                    put("siteName", b.siteName)
                    put("contentType", b.contentType)
                    put("thumbnailUrl", b.thumbnailUrl)
                    put("platform", b.platform)
                    put("collection", b.collection)
                    put("note", b.note)
                    put("isFavorite", b.isFavorite)
                    put("savedAt", b.savedAt)
                }
            )
        }
        return JSONObject().apply {
            put("app", "Pages Bank")
            put("version", 1)
            put("bookmarks", array)
        }.toString(2)
    }

    suspend fun importJson(rawJson: String): Int {
        val array = if (rawJson.trim().startsWith("[")) {
            JSONArray(rawJson)
        } else {
            JSONObject(rawJson).optJSONArray("bookmarks") ?: JSONArray()
        }
        var imported = 0
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val url = UrlExtractor.normalizeInputUrl(obj.optString("url")) ?: continue
            val key = UrlExtractor.canonicalKey(url)
            if (dao.findByNormalizedUrl(key) != null) continue
            val platform = UrlExtractor.detectPlatform(url)
            val entity = BookmarkEntity(
                url = url,
                normalizedUrl = key,
                title = obj.optString("title").ifBlank { UrlExtractor.buildFallbackTitle(url, platform) },
                description = obj.optString("description"),
                author = obj.optString("author"),
                siteName = obj.optString("siteName").ifBlank { platform.displayName },
                contentType = obj.optString("contentType").ifBlank { UrlExtractor.detectContentType(url, platform) },
                thumbnailUrl = obj.optString("thumbnailUrl"),
                platform = platform.name,
                collection = obj.optString("collection").ifBlank { DefaultCollections.WATCH_LATER },
                note = obj.optString("note"),
                isFavorite = obj.optBoolean("isFavorite", false),
                previewStatus = if (obj.optString("thumbnailUrl").isNotBlank()) PreviewStatus.READY.name else PreviewStatus.PARTIAL.name,
                savedAt = obj.optLong("savedAt", System.currentTimeMillis())
            )
            val id = dao.insert(entity)
            if (entity.thumbnailUrl.isBlank()) {
                triggerPreviewFetch(entity.copy(id = id))
            }
            imported++
        }
        return imported
    }

    companion object {
        private const val KEY_SEEDED = "starter_bookmarks_seeded_v1"
    }
}
