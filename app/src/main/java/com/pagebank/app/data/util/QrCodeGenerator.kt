package com.pagebank.app.data.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.pagebank.app.data.model.BookmarkEntity
import com.pagebank.app.data.model.LinkPlatform
import java.io.File
import java.io.FileOutputStream

object QrCodeGenerator {

    /**
     * Encodes any link string into a boolean matrix for testing and Bitmap rendering.
     */
    fun encodeQrMatrix(content: String, size: Int = 512): com.google.zxing.common.BitMatrix {
        require(content.isNotBlank()) { "QR code content cannot be empty" }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        return QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    }

    /**
     * Generates a crisp, high-contrast black-on-white QR code Bitmap.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 840): Bitmap {
        val matrix = encodeQrMatrix(content, sizePx)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.parseColor("#111629") else Color.WHITE
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    /**
     * Renders a share-ready branded PNG card with the QR code, title, source pill, and URL.
     */
    fun generateShareableQrCardBitmap(
        bookmark: BookmarkEntity,
        qrContent: String,
        isDirectSaveLink: Boolean = false
    ): Bitmap {
        val width = 1080
        val height = 1420
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Soft warm background
        canvas.drawColor(Color.parseColor("#F5F4EF"))

        // Outer elevated white card
        val cardRect = RectF(64f, 64f, width - 64f, height - 64f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14000000")
        }
        canvas.drawRoundRect(
            RectF(cardRect.left, cardRect.top + 10f, cardRect.right, cardRect.bottom + 14f),
            56f, 56f, shadowPaint
        )

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#E5E2D9")
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

        // Brand badge at top
        val brandBadgeColor = Color.parseColor("#2B3A8C")
        val badgeRect = RectF(126f, 128f, 206f, 208f)
        canvas.drawRoundRect(badgeRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandBadgeColor })

        val bookmarkPath = android.graphics.Path().apply {
            moveTo(148f, 146f)
            lineTo(184f, 146f)
            lineTo(184f, 192f)
            lineTo(166f, 181f)
            lineTo(148f, 192f)
            close()
        }
        canvas.drawPath(bookmarkPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        val playPath = android.graphics.Path().apply {
            moveTo(161f, 156f)
            lineTo(175f, 165f)
            lineTo(161f, 174f)
            close()
        }
        canvas.drawPath(playPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF5A5F") })

        val brandTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#161822")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Pages Bank", 230f, 180f, brandTitlePaint)

        // Platform / source pill on top right
        val sourceLabel = UrlExtractor.formatSourceDisplayName(UrlExtractor.extractSourceKey(bookmark.url))
        val pillColor = when (bookmark.platformEnum) {
            LinkPlatform.YOUTUBE -> Color.parseColor("#FF2438")
            LinkPlatform.TIKTOK -> Color.parseColor("#141923")
            LinkPlatform.INSTAGRAM -> Color.parseColor("#DD2A7B")
            LinkPlatform.WEB -> Color.parseColor("#334785")
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillTextWidth = pillTextPaint.measureText(sourceLabel)
        val pillRight = width - 126f
        val pillLeft = pillRight - pillTextWidth - 52f
        val pillRect = RectF(pillLeft, 138f, pillRight, 198f)
        canvas.drawRoundRect(pillRect, 30f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillColor })
        canvas.drawText(sourceLabel, pillLeft + 26f, 178f, pillTextPaint)

        // QR code frame
        val qrSize = 720
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 266f
        val qrFrameRect = RectF(qrLeft - 28f, qrTop - 28f, qrLeft + qrSize + 28f, qrTop + qrSize + 28f)
        canvas.drawRoundRect(qrFrameRect, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8F8FB") })
        canvas.drawRoundRect(qrFrameRect, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#E3E5EE")
        })

        val qrBitmap = generateQrBitmap(qrContent, qrSize)
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)

        // Title (up to 2 lines)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#161822")
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textMaxWidth = width - 252
        val titleLayout = StaticLayout.Builder.obtain(
            bookmark.title, 0, bookmark.title.length, titlePaint, textMaxWidth
        )
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        canvas.save()
        canvas.translate(126f, 1068f)
        titleLayout.draw(canvas)
        canvas.restore()

        // URL snippet
        val urlText = TextUtils.ellipsize(
            bookmark.url,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 26f },
            textMaxWidth.toFloat(),
            TextUtils.TruncateAt.END
        ).toString()
        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A5F72")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(urlText, width / 2f, 1218f, urlPaint)

        // Footer instruction
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B3A8C")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val footerText = if (isDirectSaveLink) {
            "Scan to save directly into Pages Bank"
        } else {
            "Scan with any phone camera to open link"
        }
        canvas.drawText(footerText, width / 2f, 1296f, footerPaint)

        return bitmap
    }

    /**
     * Saves the shareable QR card PNG to cache and opens Android's image Share Sheet.
     */
    fun shareQrCodeImage(
        context: Context,
        bookmark: BookmarkEntity,
        qrContent: String,
        isDirectSaveLink: Boolean = false
    ) {
        val cardBitmap = generateShareableQrCardBitmap(bookmark, qrContent, isDirectSaveLink)
        val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(dir, "pages_bank_qr_${bookmark.id}.png")
        FileOutputStream(file).use { out ->
            cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${bookmark.title}\n${bookmark.url}\n\nScan the QR code to open • Shared from Pages Bank"
            )
            clipData = ClipData.newUri(context.contentResolver, "Pages Bank QR Code", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Share QR Code Image").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * Saves the branded QR card PNG into Pictures/Pages Bank using MediaStore (no storage
     * permission needed on Android 10+).
     */
    fun saveQrCardToGallery(
        context: Context,
        bookmark: BookmarkEntity,
        qrContent: String,
        isDirectSaveLink: Boolean = false
    ): Result<String> = runCatching {
        val cardBitmap = generateShareableQrCardBitmap(bookmark, qrContent, isDirectSaveLink)
        val safeName = bookmark.title
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "link_${bookmark.id}" }
        val fileName = "PagesBank_${safeName}_${System.currentTimeMillis() % 10000}.png"

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                    "${android.os.Environment.DIRECTORY_PICTURES}/Pages Bank"
                )
                put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: error("Could not create Gallery entry")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    check(cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        "Failed to write QR image"
                    }
                } ?: error("Could not open Gallery output stream")

                values.clear()
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            "Saved to Pictures/Pages Bank"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES),
                "Pages Bank"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                check(cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    "Failed to write QR image"
                }
            }
            android.media.MediaScannerConnection.scanFile(
                context,
                arrayOf(outFile.absolutePath),
                arrayOf("image/png"),
                null
            )
            "Saved to Pictures/Pages Bank"
        }
    }

    /**
     * Decodes a QR code string from a camera Y-plane luminance buffer.
     */
    fun decodeQrFromYPlane(
        yBytes: ByteArray,
        width: Int,
        height: Int
    ): String? {
        val source = com.google.zxing.PlanarYUVLuminanceSource(
            yBytes,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        return decodeBinaryBitmap(
            com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))
        )
    }

    /**
     * Decodes a QR code string from a gallery image Bitmap.
     */
    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val scaled = if (bitmap.width > 1200 || bitmap.height > 1200) {
            val ratio = minOf(1200f / bitmap.width, 1200f / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val pixels = IntArray(scaled.width * scaled.height)
        scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        val source = com.google.zxing.RGBLuminanceSource(scaled.width, scaled.height, pixels)
        return decodeBinaryBitmap(
            com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))
        ) ?: decodeBinaryBitmap(
            com.google.zxing.BinaryBitmap(com.google.zxing.common.GlobalHistogramBinarizer(source))
        )
    }

    private fun decodeBinaryBitmap(binaryBitmap: com.google.zxing.BinaryBitmap): String? {
        val reader = com.google.zxing.MultiFormatReader().apply {
            setHints(
                mapOf(
                    com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    com.google.zxing.DecodeHintType.TRY_HARDER to true,
                    com.google.zxing.DecodeHintType.CHARACTER_SET to "UTF-8"
                )
            )
        }
        return runCatching { reader.decode(binaryBitmap).text }.getOrNull()
    }

    /**
     * Parses either a `pagebank://save?...` deep link or any standard web URL from a QR scan.
     */
    fun parseScannedPayload(raw: String): com.pagebank.app.ui.PendingIncomingLink? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        if (trimmed.startsWith("pagebank://save", ignoreCase = true)) {
            return runCatching {
                val uri = java.net.URI(trimmed)
                val params = uri.rawQuery.orEmpty()
                    .split("&")
                    .mapNotNull { pair ->
                        val idx = pair.indexOf('=')
                        if (idx <= 0) null
                        else {
                            val k = java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                            val v = java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                            k to v
                        }
                    }
                    .toMap()
                val targetUrl = params["url"]?.let { UrlExtractor.normalizeInputUrl(it) } ?: return@runCatching null
                com.pagebank.app.ui.PendingIncomingLink(
                    url = targetUrl,
                    suggestedTitle = params["title"].orEmpty(),
                    suggestedNote = params["note"].orEmpty(),
                    suggestedCollection = params["collection"]?.takeIf { it.isNotBlank() }
                        ?: com.pagebank.app.data.model.DefaultCollections.WATCH_LATER
                )
            }.getOrNull()
        }

        val normalized = UrlExtractor.extractUrl(trimmed) ?: UrlExtractor.normalizeInputUrl(trimmed)
        return normalized?.let {
            com.pagebank.app.ui.PendingIncomingLink(url = it)
        }
    }
}
