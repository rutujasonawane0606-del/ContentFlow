package com.contentflow.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.ScriptStatus

object CreatorColors {
    // Soft Pastel Light Studio Tokens
    val ScreenBgTop = Color(0xFFF2F1FE)
    val ObsidianBg = Color(0xFFF8F9FC) // Soft Pearl Canvas
    val GlassSurface = Color(0xFFFFFFFF) // Clean Soft Card
    val GlassElevated = Color(0xFFEEEDF9) // Soft Lavender Tint
    val GlassBorder = Color(0xFFE2E6F2) // Soft Hairline Border

    val TextPrimary = Color(0xFF16192C)
    val TextSecondary = Color(0xFF5D667D)
    val TextMuted = Color(0xFF7B849B)

    val SpotlightStart = Color(0xFFF3F1FF)
    val SpotlightEnd = Color(0xFFFFF1F5)
    val ChipSurface = Color(0xFFF3F5FA)
    val PipelineInactive = Color(0xFFE5E8F4)
    val SnackbarSurface = Color(0xFF1E2235)

    val IndigoPrimary = Color(0xFF6C60F5)
    val IndigoDeep = Color(0xFF554AE0)
    val IndigoLight = Color(0xFF554AE0)
    val CoralAccent = Color(0xFFF26B8A)
    val MintGreen = Color(0xFF10B981)
    val AmberGold = Color(0xFFF59E0B)
    val SkyBlue = Color(0xFF0EA5E9)
    val DangerRed = Color(0xFFEF4444)

    val InstagramColor = Color(0xFFE1306C)
    val YouTubeColor = Color(0xFFE52D27)
    val BothPlatformColor = Color(0xFF8B5CF6)

    fun statusColor(status: ScriptStatus): Color = when (status) {
        ScriptStatus.IDEA -> Color(0xFF7C3AED)
        ScriptStatus.DRAFT -> Color(0xFFD97706)
        ScriptStatus.READY_TO_RECORD -> Color(0xFF0284C7)
        ScriptStatus.RECORDED -> Color(0xFF0891B2)
        ScriptStatus.EDITING -> Color(0xFFE11D48)
        ScriptStatus.SCHEDULED -> Color(0xFF4F46E5)
        ScriptStatus.PUBLISHED -> Color(0xFF059669)
    }

    fun platformColor(platform: PlatformType): Color = when (platform) {
        PlatformType.INSTAGRAM -> InstagramColor
        PlatformType.YOUTUBE -> YouTubeColor
        PlatformType.BOTH -> BothPlatformColor
    }
}

private val SoftLightColorScheme = lightColorScheme(
    primary = CreatorColors.IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFECEAFE),
    onPrimaryContainer = Color(0xFF1D156E),
    secondary = CreatorColors.CoralAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE8EE),
    onSecondaryContainer = Color(0xFF70142E),
    tertiary = CreatorColors.MintGreen,
    background = CreatorColors.ObsidianBg,
    onBackground = CreatorColors.TextPrimary,
    surface = CreatorColors.GlassSurface,
    onSurface = CreatorColors.TextPrimary,
    surfaceVariant = CreatorColors.GlassElevated,
    onSurfaceVariant = CreatorColors.TextSecondary,
    outline = CreatorColors.GlassBorder,
    error = CreatorColors.DangerRed
)

private val DarkFallbackColorScheme = darkColorScheme(
    primary = CreatorColors.IndigoPrimary,
    onPrimary = Color.White,
    background = Color(0xFF0E1018),
    onBackground = Color(0xFFF3F4F8),
    surface = Color(0xFF161A27),
    onSurface = Color(0xFFF3F4F8)
)

private val CreatorTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun ContentFlowTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkFallbackColorScheme else SoftLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CreatorTypography,
        content = content
    )
}
