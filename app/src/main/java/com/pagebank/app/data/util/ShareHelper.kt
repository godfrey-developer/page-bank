package com.pagebank.app.data.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.pagebank.app.data.model.BookmarkEntity
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object ShareHelper {

    fun formatBookmarkMessage(
        bookmark: BookmarkEntity,
        includeNote: Boolean = true
    ): String = buildString {
        append(bookmark.title)
        if (bookmark.author.isNotBlank()) {
            append(" — ")
            append(bookmark.author)
        }
        append(" (")
        append(bookmark.platformEnum.displayName)
        append(")")
        if (includeNote && bookmark.note.isNotBlank()) {
            append("\n\n")
            append("Note: ")
            append(bookmark.note.trim())
        }
        append("\n\n")
        append(bookmark.url)
        append("\n\nShared from Pages Bank")
    }

    fun formatCollectionDigest(
        collectionName: String,
        bookmarks: List<BookmarkEntity>
    ): String = buildString {
        append("📚 ")
        append(collectionName)
        append(" — ")
        append(bookmarks.size)
        append(if (bookmarks.size == 1) " saved link" else " saved links")
        append("\n\n")
        bookmarks.forEachIndexed { index, item ->
            append("${index + 1}. ${item.title}")
            append(" [${item.platformEnum.displayName}]")
            if (item.author.isNotBlank()) append(" — ${item.author}")
            append("\n   ${item.url}\n")
            if (item.note.isNotBlank()) append("   Note: ${item.note.trim()}\n")
            if (index != bookmarks.lastIndex) append("\n")
        }
        append("\nShared from Pages Bank")
    }

    fun buildPageBankDeepLink(bookmark: BookmarkEntity): String {
        fun enc(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
        return buildString {
            append("pagebank://save?url=")
            append(enc(bookmark.url))
            append("&title=")
            append(enc(bookmark.title.take(120)))
            if (bookmark.note.isNotBlank()) {
                append("&note=")
                append(enc(bookmark.note.take(200)))
            }
            append("&collection=")
            append(enc(bookmark.collection))
        }
    }

    fun formatPageBankUserShare(bookmark: BookmarkEntity): String = buildString {
        append("Save this link in Pages Bank:\n")
        append(bookmark.title)
        append("\n\nDirect link: ")
        append(bookmark.url)
        append("\nOpen in Pages Bank: ")
        append(buildPageBankDeepLink(bookmark))
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Share link") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openExternalUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readUrlFromClipboard(context: Context): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        return UrlExtractor.extractUrl(clipText)
    }
}
