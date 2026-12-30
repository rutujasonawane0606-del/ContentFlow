package com.contentflow.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.ScriptStatus

@Immutable
data class CreatorPalette(
    val isDark: Boolean,
    val screenBgTop: Color,
    val obsidianBg: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val spotlightStart: Color,
    val spotlightEnd: Color,
    val chipSurface: Color,
    val pipelineInactive: Color,
    val snackbarSurface: Color,
    val indigoPrimary: Color,
    val indigoDeep: Color,
    val indigoLight: Color,
    val coralAccent: Color,
    val mintGreen: Color,
    val amberGold: Color,
    val skyBlue: Color,
    val dangerRed: Color,
    val instagramColor: Color,
    val youtubeColor: Color,
    val bothPlatformColor: Color,
    val buttonPrimary: Color,
    val buttonSecondary: Color,
    val inputFocusOutline: Color,
    val checkInCardBg: Color,
    val missedCardBg: Color,
    val brandLogoStart: Color,
    val brandLogoEnd: Color
)

/** Option 1: Deep Midnight Blue Creator Studio (Rich Navy/Blue backgrounds, Indigo/Coral accents) */
val DarkNeonStudioPalette = CreatorPalette(
    isDark = true,
    screenBgTop = Color(0xFF13254E),
    obsidianBg = Color(0xFF0C1836),
    glassSurface = Color(0xFF162752),
    glassElevated = Color(0xFF1E346A),
    glassBorder = Color(0xFF2F4B88),
    textPrimary = Color(0xFFF4F7FF),
    textSecondary = Color(0xFFADC0E6),
    textMuted = Color(0xFF8399C7),
    spotlightStart = Color(0xFF1D3166),
    spotlightEnd = Color(0xFF282B5E),
    chipSurface = Color(0xFF1A2E5E),
    pipelineInactive = Color(0xFF28417A),
    snackbarSurface = Color(0xFF1E356B),
    indigoPrimary = Color(0xFF766CFF),
    indigoDeep = Color(0xFFA9A1FF),
    indigoLight = Color(0xFFA9A1FF),
    coralAccent = Color(0xFFF86B8E),
    mintGreen = Color(0xFF22D39A),
    amberGold = Color(0xFFFBBF24),
    skyBlue = Color(0xFF38BDF8),
    dangerRed = Color(0xFFF87171),
    instagramColor = Color(0xFFF45C92),
    youtubeColor = Color(0xFFFF5A52),
    bothPlatformColor = Color(0xFFA78BFA),
    buttonPrimary = Color(0xFF766CFF),
    buttonSecondary = Color(0xFFF86B8E),
    inputFocusOutline = Color(0xFF766CFF),
    checkInCardBg = Color(0xFF212B4A),
    missedCardBg = Color(0xFF2C1F42),
    brandLogoStart = Color(0xFF766CFF),
    brandLogoEnd = Color(0xFFF86B8E)
)

/** Option 2: Vibrant Aurora Light */
val VibrantAuroraLightPalette = CreatorPalette(
    isDark = false,
    screenBgTop = Color(0xFFEEECFF),
    obsidianBg = Color(0xFFF7F8FE),
    glassSurface = Color(0xFFFFFFFF),
    glassElevated = Color(0xFFEEEBFC),
    glassBorder = Color(0xFFDEE2F2),
    textPrimary = Color(0xFF16192C),
    textSecondary = Color(0xFF5D667D),
    textMuted = Color(0xFF7B849B),
    spotlightStart = Color(0xFFF2EFFF),
    spotlightEnd = Color(0xFFFFEFF5),
    chipSurface = Color(0xFFF1F3FA),
    pipelineInactive = Color(0xFFE3E7F4),
    snackbarSurface = Color(0xFF1E2235),
    indigoPrimary = Color(0xFF665AF5),
    indigoDeep = Color(0xFF4F44D8),
    indigoLight = Color(0xFF5B4FE6),
    coralAccent = Color(0xFFF26488),
    mintGreen = Color(0xFF10B981),
    amberGold = Color(0xFFF59E0B),
    skyBlue = Color(0xFF0EA5E9),
    dangerRed = Color(0xFFEF4444),
    instagramColor = Color(0xFFE1306C),
    youtubeColor = Color(0xFFE52D27),
    bothPlatformColor = Color(0xFF8B5CF6),
    buttonPrimary = Color(0xFF665AF5),
    buttonSecondary = Color(0xFFF26488),
    inputFocusOutline = Color(0xFF665AF5),
    checkInCardBg = Color(0xFFFFF6E4),
    missedCardBg = Color(0xFFFFEEF1),
    brandLogoStart = Color(0xFF665AF5),
    brandLogoEnd = Color(0xFFF26488)
)

object CreatorColors {
    internal var activePalette by mutableStateOf(DarkNeonStudioPalette)

    val isDarkTheme: Boolean get() = activePalette.isDark
    val ScreenBgTop: Color get() = activePalette.screenBgTop
    val ObsidianBg: Color get() = activePalette.obsidianBg
    val GlassSurface: Color get() = activePalette.glassSurface
    val GlassElevated: Color get() = activePalette.glassElevated
    val GlassBorder: Color get() = activePalette.glassBorder

    val TextPrimary: Color get() = activePalette.textPrimary
    val TextSecondary: Color get() = activePalette.textSecondary
    val TextMuted: Color get() = activePalette.textMuted

    val SpotlightStart: Color get() = activePalette.spotlightStart
    val SpotlightEnd: Color get() = activePalette.spotlightEnd
    val ChipSurface: Color get() = activePalette.chipSurface
    val PipelineInactive: Color get() = activePalette.pipelineInactive
    val SnackbarSurface: Color get() = activePalette.snackbarSurface

    val IndigoPrimary: Color get() = activePalette.indigoPrimary
    val IndigoDeep: Color get() = activePalette.indigoDeep
    val IndigoLight: Color get() = activePalette.indigoLight
    val CoralAccent: Color get() = activePalette.coralAccent
    val MintGreen: Color get() = activePalette.mintGreen
    val AmberGold: Color get() = activePalette.amberGold
    val SkyBlue: Color get() = activePalette.skyBlue
    val DangerRed: Color get() = activePalette.dangerRed

    val InstagramColor: Color get() = activePalette.instagramColor
    val YouTubeColor: Color get() = activePalette.youtubeColor
    val BothPlatformColor: Color get() = activePalette.bothPlatformColor

    val ButtonPrimary: Color get() = activePalette.buttonPrimary
    val ButtonSecondary: Color get() = activePalette.buttonSecondary
    val InputFocusOutline: Color get() = activePalette.inputFocusOutline
    val CheckInCardBg: Color get() = activePalette.checkInCardBg
    val MissedCardBg: Color get() = activePalette.missedCardBg
    val BrandLogoStart: Color get() = activePalette.brandLogoStart
    val BrandLogoEnd: Color get() = activePalette.brandLogoEnd

    fun statusColor(status: ScriptStatus): Color = if (activePalette.isDark) {
        when (status) {
            ScriptStatus.IDEA -> Color(0xFFA78BFA)
            ScriptStatus.DRAFT -> Color(0xFFFBBF24)
            ScriptStatus.READY_TO_RECORD -> Color(0xFF38BDF8)
            ScriptStatus.RECORDED -> Color(0xFF22D3EE)
            ScriptStatus.EDITING -> Color(0xFFFB7185)
            ScriptStatus.SCHEDULED -> Color(0xFF818CF8)
            ScriptStatus.PUBLISHED -> Color(0xFF34D399)
        }
    } else {
        when (status) {
            ScriptStatus.IDEA -> Color(0xFF7C3AED)
            ScriptStatus.DRAFT -> Color(0xFFD97706)
            ScriptStatus.READY_TO_RECORD -> Color(0xFF0284C7)
            ScriptStatus.RECORDED -> Color(0xFF0891B2)
            ScriptStatus.EDITING -> Color(0xFFE11D48)
            ScriptStatus.SCHEDULED -> Color(0xFF4F46E5)
            ScriptStatus.PUBLISHED -> Color(0xFF059669)
        }
    }

    private fun customPlatformPalette(): List<Color> = listOf(
        ButtonPrimary,
        Color(0xFF3B82F6),
        MintGreen,
        SkyBlue,
        AmberGold,
        CoralAccent,
        Color(0xFF14B8A6),
        Color(0xFFA855F7)
    )

    fun platformColor(platform: PlatformType): Color = when (platform) {
        PlatformType.INSTAGRAM -> InstagramColor
        PlatformType.YOUTUBE -> YouTubeColor
        PlatformType.LINKEDIN -> if (activePalette.isDark) Color(0xFF38BDF8) else Color(0xFF0A66C2)
        PlatformType.FACEBOOK -> if (activePalette.isDark) Color(0xFF60A5FA) else Color(0xFF1877F2)
        PlatformType.X_TWITTER -> if (activePalette.isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
        PlatformType.THREADS -> if (activePalette.isDark) Color(0xFFD8B4FE) else Color(0xFF1E293B)
        PlatformType.PODCAST -> if (activePalette.isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        PlatformType.BLOG -> if (activePalette.isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
        PlatformType.BOTH -> BothPlatformColor
        else -> {
            val palette = customPlatformPalette()
            val index = kotlin.math.abs(platform.label.lowercase().hashCode()) % palette.size
            palette[index]
        }
    }
}

@Composable
fun creatorSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = CreatorColors.ButtonPrimary,
    checkedBorderColor = CreatorColors.ButtonPrimary,
    uncheckedThumbColor = if (CreatorColors.isDarkTheme) Color(0xFFCBD5E1) else Color.White,
    uncheckedTrackColor = if (CreatorColors.isDarkTheme) Color(0xFF2A3452) else Color(0xFFCBD5E1),
    uncheckedBorderColor = if (CreatorColors.isDarkTheme) Color(0xFF47557C) else Color(0xFF94A3B8),
    disabledCheckedThumbColor = Color.White.copy(alpha = 0.7f),
    disabledCheckedTrackColor = CreatorColors.ButtonPrimary.copy(alpha = 0.45f),
    disabledUncheckedThumbColor = CreatorColors.TextMuted.copy(alpha = 0.6f),
    disabledUncheckedTrackColor = CreatorColors.PipelineInactive.copy(alpha = 0.6f),
    disabledUncheckedBorderColor = CreatorColors.GlassBorder.copy(alpha = 0.5f)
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
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val target = if (darkTheme) DarkNeonStudioPalette else VibrantAuroraLightPalette
    if (CreatorColors.activePalette != target) {
        CreatorColors.activePalette = target
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = target.buttonPrimary,
            onPrimary = Color.White,
            primaryContainer = target.glassElevated,
            onPrimaryContainer = target.coralAccent,
            secondary = target.buttonSecondary,
            onSecondary = Color.White,
            secondaryContainer = target.spotlightEnd,
            onSecondaryContainer = target.coralAccent,
            tertiary = target.mintGreen,
            background = target.obsidianBg,
            onBackground = target.textPrimary,
            surface = target.glassSurface,
            onSurface = target.textPrimary,
            surfaceVariant = target.glassElevated,
            onSurfaceVariant = target.textSecondary,
            outline = target.glassBorder,
            error = target.dangerRed
        )
    } else {
        lightColorScheme(
            primary = target.buttonPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE6EE),
            onPrimaryContainer = Color(0xFF70142E),
            secondary = target.buttonSecondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE0F9F0),
            onSecondaryContainer = Color(0xFF065F46),
            tertiary = target.mintGreen,
            background = target.obsidianBg,
            onBackground = target.textPrimary,
            surface = target.glassSurface,
            onSurface = target.textPrimary,
            surfaceVariant = target.glassElevated,
            onSurfaceVariant = target.textSecondary,
            outline = target.glassBorder,
            error = target.dangerRed
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CreatorTypography,
        content = content
    )
}
