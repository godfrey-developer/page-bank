package com.pagebank.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.pagebank.app.data.model.BookmarkEntity
import com.pagebank.app.data.model.LinkPlatform
import com.pagebank.app.data.model.PreviewStatus
import com.pagebank.app.ui.theme.InstagramEnd
import com.pagebank.app.ui.theme.InstagramMid
import com.pagebank.app.ui.theme.InstagramStart
import com.pagebank.app.ui.theme.TikTokCyan
import com.pagebank.app.ui.theme.TikTokDark
import com.pagebank.app.ui.theme.TikTokPink
import com.pagebank.app.ui.theme.WebSlate
import com.pagebank.app.ui.theme.WebSlateDark
import com.pagebank.app.ui.theme.YouTubeDarkRed
import com.pagebank.app.ui.theme.YouTubeRed

fun platformGradient(platform: LinkPlatform): Brush = when (platform) {
    LinkPlatform.YOUTUBE -> Brush.linearGradient(listOf(YouTubeRed, YouTubeDarkRed))
    LinkPlatform.TIKTOK -> Brush.linearGradient(listOf(Color(0xFF1A1F2C), TikTokDark, Color(0xFF231824)))
    LinkPlatform.INSTAGRAM -> Brush.linearGradient(listOf(InstagramStart, InstagramMid, InstagramEnd))
    LinkPlatform.WEB -> Brush.linearGradient(listOf(WebSlate, WebSlateDark))
}

fun platformBadgeColor(platform: LinkPlatform): Color = when (platform) {
    LinkPlatform.YOUTUBE -> YouTubeRed
    LinkPlatform.TIKTOK -> Color(0xFF111827)
    LinkPlatform.INSTAGRAM -> InstagramMid
    LinkPlatform.WEB -> WebSlate
}

fun platformIcon(platform: LinkPlatform): ImageVector = when (platform) {
    LinkPlatform.YOUTUBE -> Icons.Rounded.SmartDisplay
    LinkPlatform.TIKTOK -> Icons.Rounded.MusicNote
    LinkPlatform.INSTAGRAM -> Icons.Rounded.PhotoCamera
    LinkPlatform.WEB -> Icons.Rounded.Language
}

@Composable
fun PlatformBadgePill(
    platform: LinkPlatform,
    contentType: String? = null,
    modifier: Modifier = Modifier
) {
    val label = if (!contentType.isNullOrBlank() && contentType != "Link" && contentType != "Article") {
        "${platform.displayName} • $contentType"
    } else {
        platform.displayName
    }
    Surface(
        modifier = modifier,
        color = platformBadgeColor(platform).copy(alpha = 0.92f),
        contentColor = Color.White,
        shape = RoundedCornerShape(50),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = platformIcon(platform),
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = if (platform == LinkPlatform.TIKTOK) TikTokCyan else Color.White
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LinkPreviewMedia(
    bookmark: BookmarkEntity,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showBadges: Boolean = true,
    isRefreshing: Boolean = false,
    onImageLoadError: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val platform = bookmark.platformEnum
    val isVideoLike = platform == LinkPlatform.YOUTUBE ||
        platform == LinkPlatform.TIKTOK ||
        bookmark.contentType.equals("Reel", ignoreCase = true) ||
        bookmark.contentType.equals("Short", ignoreCase = true)
    val safeThumbUrl = if (bookmark.thumbnailUrl.startsWith("http://", ignoreCase = true)) {
        "https://" + bookmark.thumbnailUrl.removePrefix("http://").removePrefix("HTTP://")
    } else {
        bookmark.thumbnailUrl
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 16.dp else 18.dp))
            .background(platformGradient(platform))
    ) {
        if (safeThumbUrl.isNotBlank()) {
            val imageRequest = androidx.compose.runtime.remember(safeThumbUrl, context) {
                coil.request.ImageRequest.Builder(context)
                    .data(safeThumbUrl)
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = bookmark.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    onImageLoadError?.invoke()
                },
                loading = {
                    StylizedPlatformFallback(
                        platform = platform,
                        authorHint = bookmark.author.ifBlank { bookmark.siteName },
                        compact = compact,
                        showSpinner = true
                    )
                },
                error = {
                    StylizedPlatformFallback(
                        platform = platform,
                        authorHint = bookmark.author.ifBlank { bookmark.siteName },
                        compact = compact,
                        showSpinner = isRefreshing
                    )
                }
            )
            // Soft bottom scrim so overlays stay legible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.5f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.42f)
                        )
                    )
            )
        } else {
            StylizedPlatformFallback(
                platform = platform,
                authorHint = bookmark.author.ifBlank { bookmark.siteName },
                compact = compact,
                showSpinner = isRefreshing || bookmark.previewStatusEnum == PreviewStatus.PENDING
            )
        }

        if (isVideoLike && bookmark.thumbnailUrl.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (compact) 38.dp else 52.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f),
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 24.dp else 32.dp)
                    )
                }
            }
        }

        if (showBadges) {
            PlatformBadgePill(
                platform = platform,
                contentType = if (compact) null else bookmark.contentType,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(if (compact) 8.dp else 10.dp)
            )
        }

        if (isRefreshing && bookmark.thumbnailUrl.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(6.dp)
                        .size(16.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            }
        }
    }
}

@Composable
fun StylizedPlatformFallback(
    platform: LinkPlatform,
    authorHint: String,
    compact: Boolean = false,
    showSpinner: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(platformGradient(platform))
    ) {
        // Decorative translucent circles for an editorial card look
        Canvas(modifier = Modifier.fillMaxSize()) {
            val accentA = if (platform == LinkPlatform.TIKTOK) TikTokCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f)
            val accentB = if (platform == LinkPlatform.TIKTOK) TikTokPink.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.09f)
            drawCircle(
                color = accentA,
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.88f, size.height * 0.18f)
            )
            drawCircle(
                color = accentB,
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.12f, size.height * 0.88f)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(if (compact) 40.dp else 54.dp),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.20f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (showSpinner) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(if (compact) 20.dp else 24.dp),
                            color = Color.White,
                            strokeWidth = 2.2.dp
                        )
                    } else {
                        Icon(
                            imageVector = platformIcon(platform),
                            contentDescription = platform.displayName,
                            tint = Color.White,
                            modifier = Modifier.size(if (compact) 22.dp else 28.dp)
                        )
                    }
                }
            }
            if (!compact && authorHint.isNotBlank()) {
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = authorHint,
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PageBankLogoMark(size: Dp = 36.dp) {
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(size * 0.30f),
        color = MaterialTheme.colorScheme.primary
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val backPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.33f, h * 0.22f)
                lineTo(w * 0.72f, h * 0.22f)
                lineTo(w * 0.72f, h * 0.72f)
                lineTo(w * 0.525f, h * 0.61f)
                lineTo(w * 0.33f, h * 0.72f)
                close()
            }
            drawPath(backPath, color = Color.White.copy(alpha = 0.42f))

            val frontPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.26f, h * 0.30f)
                lineTo(w * 0.65f, h * 0.30f)
                lineTo(w * 0.65f, h * 0.80f)
                lineTo(w * 0.455f, h * 0.68f)
                lineTo(w * 0.26f, h * 0.80f)
                close()
            }
            drawPath(frontPath, color = Color.White)

            val playPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.40f, h * 0.40f)
                lineTo(w * 0.54f, h * 0.49f)
                lineTo(w * 0.40f, h * 0.58f)
                close()
            }
            drawPath(playPath, color = Color(0xFFFF5A5F))
        }
    }
}
