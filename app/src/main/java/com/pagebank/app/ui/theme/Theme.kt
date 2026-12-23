package com.pagebank.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BrandIndigo = Color(0xFF2B3A8C)
val BrandIndigoLight = Color(0xFF8FA0FF)
val BrandCoral = Color(0xFFFF5A5F)
val BrandCoralDark = Color(0xFFFF7D82)

val YouTubeRed = Color(0xFFFF2438)
val YouTubeDarkRed = Color(0xFFB80F24)
val TikTokCyan = Color(0xFF00D2C6)
val TikTokPink = Color(0xFFFE2C55)
val TikTokDark = Color(0xFF141923)
val InstagramStart = Color(0xFFF58529)
val InstagramMid = Color(0xFFDD2A7B)
val InstagramEnd = Color(0xFF8134AF)
val WebSlate = Color(0xFF334785)
val WebSlateDark = Color(0xFF1B2444)

private val LightColorScheme = lightColorScheme(
    primary = BrandIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E7FF),
    onPrimaryContainer = Color(0xFF161E54),
    secondary = BrandCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4E5),
    onSecondaryContainer = Color(0xFF6B1418),
    tertiary = Color(0xFF0E7C7B),
    onTertiary = Color.White,
    background = Color(0xFFF7F6F2),
    onBackground = Color(0xFF161822),
    surface = Color(0xFFF7F6F2),
    onSurface = Color(0xFF161822),
    surfaceVariant = Color(0xFFECEAE2),
    onSurfaceVariant = Color(0xFF5A5F72),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFBF8),
    surfaceContainer = Color(0xFFF2F0EA),
    surfaceContainerHigh = Color(0xFFEBE8E0),
    outline = Color(0xFFCFCBC0),
    outlineVariant = Color(0xFFE4E1D7)
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandIndigoLight,
    onPrimary = Color(0xFF131B4F),
    primaryContainer = Color(0xFF283473),
    onPrimaryContainer = Color(0xFFDDE2FF),
    secondary = BrandCoralDark,
    onSecondary = Color(0xFF570C10),
    secondaryContainer = Color(0xFF5F1D23),
    onSecondaryContainer = Color(0xFFFFDAD9),
    tertiary = Color(0xFF5AD6CE),
    onTertiary = Color(0xFF003735),
    background = Color(0xFF0F121C),
    onBackground = Color(0xFFEDEEF4),
    surface = Color(0xFF0F121C),
    onSurface = Color(0xFFEDEEF4),
    surfaceVariant = Color(0xFF1E2334),
    onSurfaceVariant = Color(0xFFA0A7BD),
    surfaceContainerLowest = Color(0xFF161A29),
    surfaceContainerLow = Color(0xFF191E2F),
    surfaceContainer = Color(0xFF1E2438),
    surfaceContainerHigh = Color(0xFF252C43),
    outline = Color(0xFF3E4661),
    outlineVariant = Color(0xFF2A3148)
)

private val PageBankTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

private val PageBankShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PageBankTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PageBankTypography,
        shapes = PageBankShapes,
        content = content
    )
}
