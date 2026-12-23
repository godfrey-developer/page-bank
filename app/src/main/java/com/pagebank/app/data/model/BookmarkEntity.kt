package com.pagebank.app.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [
        Index(value = ["url"]),
        Index(value = ["savedAt"]),
        Index(value = ["platform"])
    ]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val url: String,
    val normalizedUrl: String,
    val title: String,
    val description: String = "",
    val author: String = "",
    val siteName: String = "",
    val contentType: String = "Link", // Video, Short, Reel, Post, Article, Link
    val thumbnailUrl: String = "",
    val platform: String = LinkPlatform.WEB.name,
    val collection: String = DefaultCollections.WATCH_LATER,
    val note: String = "",
    val isFavorite: Boolean = false,
    val previewStatus: String = PreviewStatus.PENDING.name,
    val savedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null
) {
    val platformEnum: LinkPlatform
        get() = LinkPlatform.fromStored(platform)

    val previewStatusEnum: PreviewStatus
        get() = PreviewStatus.fromStored(previewStatus)
}

data class CollectionSummary(
    val name: String,
    val count: Int,
    val favoriteCount: Int,
    val coverThumbnailUrl: String,
    val topPlatform: LinkPlatform
)
