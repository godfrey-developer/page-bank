package com.pagebank.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.pagebank.app.data.local.PageBankDatabase
import com.pagebank.app.data.remote.LinkPreviewFetcher
import com.pagebank.app.data.repository.BookmarkRepository
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class PageBankApp : Application(), ImageLoaderFactory {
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

    override fun newImageLoader(): ImageLoader {
        val imageHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request()
                val host = req.url.host.lowercase()
                val referer = when {
                    host.contains("tiktokcdn") || host.contains("tiktok") -> "https://www.tiktok.com/"
                    host.contains("cdninstagram") || host.contains("fbcdn") || host.contains("instagram") -> "https://www.instagram.com/"
                    host.contains("ytimg") || host.contains("ggpht") || host.contains("youtube") -> "https://www.youtube.com/"
                    else -> "https://$host/"
                }
                val updated = req.newBuilder()
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    )
                    .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                    .header("Referer", referer)
                    .build()
                chain.proceed(updated)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L) // 100 MB offline thumbnail cache
                    .build()
            }
            // Keep cached thumbnails visible even after signed TikTok/Instagram CDN URLs expire
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }
}
