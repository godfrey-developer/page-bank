package com.pagebank.app

import com.pagebank.app.data.model.BookmarkEntity
import com.pagebank.app.data.model.DefaultCollections
import com.pagebank.app.data.model.LinkPlatform
import com.pagebank.app.data.util.ShareHelper
import com.pagebank.app.data.util.UrlExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlExtractorAndShareTest {

    @Test
    fun extractsUrlFromMessyShareText() {
        val tiktokShare = "Look at this cool recipe! https://vm.tiktok.com/ZM6abc123/."
        assertEquals("https://vm.tiktok.com/ZM6abc123/", UrlExtractor.extractUrl(tiktokShare))

        val igShare = "Watch this reel: https://www.instagram.com/reel/C8xYz123/?igsh=abc)"
        assertEquals("https://www.instagram.com/reel/C8xYz123/?igsh=abc", UrlExtractor.extractUrl(igShare))
    }

    @Test
    fun detectsPlatformsAndContentTypes() {
        assertEquals(LinkPlatform.YOUTUBE, UrlExtractor.detectPlatform("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals("Short", UrlExtractor.detectContentType("https://www.youtube.com/shorts/abc123def"))
        assertEquals(LinkPlatform.TIKTOK, UrlExtractor.detectPlatform("https://www.tiktok.com/@chef/video/123456"))
        assertEquals("Video", UrlExtractor.detectContentType("https://www.tiktok.com/@chef/video/123456"))
        assertEquals(LinkPlatform.INSTAGRAM, UrlExtractor.detectPlatform("https://www.instagram.com/reel/XYZ/"))
        assertEquals("Reel", UrlExtractor.detectContentType("https://www.instagram.com/reel/XYZ/"))
        assertEquals("Post", UrlExtractor.detectContentType("https://www.instagram.com/p/ABC/"))
        assertEquals(LinkPlatform.WEB, UrlExtractor.detectPlatform("https://developer.android.com/compose"))
    }

    @Test
    fun extractsYouTubeVideoIdAcrossFormats() {
        assertEquals("dQw4w9WgXcQ", UrlExtractor.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=12s"))
        assertEquals("dQw4w9WgXcQ", UrlExtractor.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=track123"))
        assertEquals("abc123def45", UrlExtractor.extractYouTubeVideoId("https://www.youtube.com/shorts/abc123def45"))
        assertNull(UrlExtractor.extractYouTubeVideoId("https://example.com/article"))
    }

    @Test
    fun canonicalKeyStripsTrackingParams() {
        val a = UrlExtractor.canonicalKey("https://www.instagram.com/reel/C8xYz123/?igsh=AAA&utm_source=ig")
        val b = UrlExtractor.canonicalKey("https://instagram.com/reel/C8xYz123/")
        assertEquals(a, b)
    }

    @Test
    fun normalizeInputAddsHttpsWhenMissing() {
        assertEquals("https://youtube.com/watch?v=abc12345", UrlExtractor.normalizeInputUrl("youtube.com/watch?v=abc12345"))
        assertNull(UrlExtractor.normalizeInputUrl("not a link"))
    }

    @Test
    fun shareHelperFormatsMessageAndDeepLink() {
        val bookmark = BookmarkEntity(
            id = 1,
            url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            normalizedUrl = "youtube.com/watch?v=dQw4w9WgXcQ",
            title = "Great Tutorial",
            author = "Creator",
            platform = LinkPlatform.YOUTUBE.name,
            collection = DefaultCollections.TECH,
            note = "Watch at 4:20"
        )
        val msg = ShareHelper.formatBookmarkMessage(bookmark, includeNote = true)
        assertTrue(msg.contains("Great Tutorial"))
        assertTrue(msg.contains("Watch at 4:20"))
        assertTrue(msg.contains("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(msg.contains("Shared from Pages Bank"))

        val deepLink = ShareHelper.buildPageBankDeepLink(bookmark)
        assertTrue(deepLink.startsWith("pagebank://save?url="))
        assertTrue(deepLink.contains("collection=Tech"))
    }

    @Test
    fun groupsWebsitesAcrossSubdomainsAndAliases() {
        assertEquals("youtube", UrlExtractor.extractSourceKey("https://youtu.be/abc123"))
        assertEquals("youtube", UrlExtractor.extractSourceKey("https://m.youtube.com/shorts/abc123"))
        assertEquals("tiktok", UrlExtractor.extractSourceKey("https://vm.tiktok.com/ZM6abc/"))
        assertEquals("instagram", UrlExtractor.extractSourceKey("https://www.instagram.com/reel/XYZ/"))

        assertEquals("reddit.com", UrlExtractor.extractSourceKey("https://old.reddit.com/r/androiddev/"))
        assertEquals("reddit.com", UrlExtractor.extractSourceKey("https://www.reddit.com/r/kotlin/"))
        assertEquals("Reddit", UrlExtractor.formatSourceDisplayName("reddit.com"))

        assertEquals("x.com", UrlExtractor.extractSourceKey("https://twitter.com/androiddev/status/123"))
        assertEquals("x.com", UrlExtractor.extractSourceKey("https://x.com/androiddev/status/456"))
        assertEquals("X", UrlExtractor.formatSourceDisplayName("x.com"))

        assertEquals("facebook.com", UrlExtractor.extractSourceKey("https://fb.watch/xyz/"))
        assertEquals("facebook.com", UrlExtractor.extractSourceKey("https://m.facebook.com/story/"))

        assertEquals("android.com", UrlExtractor.extractSourceKey("https://developer.android.com/compose"))
        assertEquals("Android", UrlExtractor.formatSourceDisplayName("android.com"))

        assertEquals("example.co.tz", UrlExtractor.extractSourceKey("https://news.example.co.tz/article"))
    }

    @Test
    fun normalizesImageUrlsForAndroidLoading() {
        assertEquals(
            "https://cdn.example.com/pic.jpg",
            com.pagebank.app.data.remote.LinkPreviewFetcher.normalizeImageUrl("//cdn.example.com/pic.jpg", "https://example.com/post")
        )
        assertEquals(
            "https://example.com/images/thumb.png",
            com.pagebank.app.data.remote.LinkPreviewFetcher.normalizeImageUrl("/images/thumb.png", "https://example.com/blog/123")
        )
        assertEquals(
            "https://insecure.example.com/cover.jpg",
            com.pagebank.app.data.remote.LinkPreviewFetcher.normalizeImageUrl("http://insecure.example.com/cover.jpg", "https://insecure.example.com/")
        )
        assertEquals(
            "",
            com.pagebank.app.data.remote.LinkPreviewFetcher.normalizeImageUrl("data:image/png;base64,abc", "https://example.com/")
        )
    }

    @Test
    fun validatesSixDigitNumericPinOnly() {
        assertTrue(com.pagebank.app.data.security.SecurityManager.isValidPin("123456"))
        assertTrue(com.pagebank.app.data.security.SecurityManager.isValidPin("000009"))
        assertTrue(!com.pagebank.app.data.security.SecurityManager.isValidPin("1234"))
        assertTrue(!com.pagebank.app.data.security.SecurityManager.isValidPin("1234567"))
        assertTrue(!com.pagebank.app.data.security.SecurityManager.isValidPin("12a456"))
        assertTrue(!com.pagebank.app.data.security.SecurityManager.isValidPin("abcdef"))
        assertEquals("481516", com.pagebank.app.data.security.SecurityManager.filterPinDigits("48a1-5!169"))
    }

    @Test
    fun encodesScannableQrMatrixForLinks() {
        val matrix = com.pagebank.app.data.util.QrCodeGenerator.encodeQrMatrix(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            size = 256
        )
        assertEquals(256, matrix.width)
        assertEquals(256, matrix.height)
        var darkPixels = 0
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) darkPixels++
            }
        }
        assertTrue("QR code should contain dark modules", darkPixels > 500)
    }

    @Test
    fun verifiesAutoLockGraceTimerLogic() {
        val base = 1_000_000L
        // Immediate lock (delay = 0)
        assertTrue(
            com.pagebank.app.data.security.SecurityManager.shouldRelock(
                lockEnabled = true, lockOnResume = true, delayMinutes = 0, lastBackgroundAtMs = base, nowMs = base + 500L
            )
        )
        // Within 5-minute grace window -> stay unlocked
        assertTrue(
            !com.pagebank.app.data.security.SecurityManager.shouldRelock(
                lockEnabled = true, lockOnResume = true, delayMinutes = 5, lastBackgroundAtMs = base, nowMs = base + 4 * 60_000L
            )
        )
        // Past 5-minute grace window -> relock
        assertTrue(
            com.pagebank.app.data.security.SecurityManager.shouldRelock(
                lockEnabled = true, lockOnResume = true, delayMinutes = 5, lastBackgroundAtMs = base, nowMs = base + 5 * 60_000L + 1
            )
        )
        // Disabled lock -> never relock
        assertTrue(
            !com.pagebank.app.data.security.SecurityManager.shouldRelock(
                lockEnabled = false, lockOnResume = true, delayMinutes = 0, lastBackgroundAtMs = base, nowMs = base + 999_999L
            )
        )
    }

    @Test
    fun parsesScannedQrPayloads() {
        val deepLink = "pagebank://save?url=https%3A%2F%2Fyoutu.be%2FdQw4w9WgXcQ&title=Music+Video&note=Watch+later&collection=Favorites"
        val parsedDeep = com.pagebank.app.data.util.QrCodeGenerator.parseScannedPayload(deepLink)
        assertEquals("https://youtu.be/dQw4w9WgXcQ", parsedDeep?.url)
        assertEquals("Music Video", parsedDeep?.suggestedTitle)
        assertEquals("Watch later", parsedDeep?.suggestedNote)
        assertEquals("Favorites", parsedDeep?.suggestedCollection)

        val direct = com.pagebank.app.data.util.QrCodeGenerator.parseScannedPayload("https://www.tiktok.com/@chef/video/123")
        assertEquals("https://www.tiktok.com/@chef/video/123", direct?.url)

        assertNull(com.pagebank.app.data.util.QrCodeGenerator.parseScannedPayload("just plain text without a url"))
    }

    @Test
    fun extractsUrlsFromOcrTextWithRepairsAndFiltering() {
        val sampleOcr = """
            Follow our recipe! Hello world. Next line.
            Email us at hello@example.com for questions.
            Watch now: https : //www.youtube . com/watch?v=dQw4w9WgXcQ
            Also check youtu.be/abc12345 and tiktok.com/@chef/video/987
            Visit instagram . com/reel/C8xYz/ today.
            Duplicate: HTTPS://youtube.com/watch?v=dQw4w9WgXcQ&si=tracking
            Local news: daily.co.tz/story/123
        """.trimIndent()

        val found = UrlExtractor.extractUrlsFromOcrText(sampleOcr)
        assertTrue(found.contains("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(found.contains("https://youtu.be/abc12345"))
        assertTrue(found.contains("https://tiktok.com/@chef/video/987"))
        assertTrue(found.contains("https://instagram.com/reel/C8xYz/"))
        assertTrue(found.contains("https://daily.co.tz/story/123"))
        // Should not treat prose or email addresses as URLs
        assertTrue(found.none { it.contains("world.next", ignoreCase = true) })
        assertTrue(found.none { it.contains("hello@example.com", ignoreCase = true) })
        // Duplicate YouTube watch URL should be deduplicated
        assertEquals(1, found.count { it.contains("dQw4w9WgXcQ") })
    }
}
