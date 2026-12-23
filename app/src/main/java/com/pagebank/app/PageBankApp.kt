package com.pagebank.app

import android.app.Application
import com.pagebank.app.data.local.PageBankDatabase
import com.pagebank.app.data.remote.LinkPreviewFetcher
import com.pagebank.app.data.repository.BookmarkRepository

class PageBankApp : Application() {
    val database: PageBankDatabase by lazy {
        PageBankDatabase.getInstance(this)
    }

    val repository: BookmarkRepository by lazy {
        BookmarkRepository(
            dao = database.bookmarkDao(),
            previewFetcher = LinkPreviewFetcher(),
            appContext = this
        )
    }
}
