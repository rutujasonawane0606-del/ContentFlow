package com.contentflow.app.ui.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.ui.account.AccountSyncViewModel
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private data class OnboardingSlide(
    val title: String,
    val description: String,
    val tags: List<String>,
    val leftIcon: ImageVector,
    val centerIcon: ImageVector,
    val rightIcon: ImageVector,
    val primaryGlow: Color,
    val secondaryGlow: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplashScreen(
    onNavigateHome: () -> Unit,
    onNavigateLogin: () -> Unit = {},
    viewModel: AccountSyncViewModel = koinViewModel()
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val hasSeenOnboarding by viewModel.hasSeenOnboarding.collectAsStateWithLifecycle()
    val logoScale = remember { Animatable(0.84f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420)
            )
        }
    }

    LaunchedEffect(hasSeenOnboarding) {
        if (hasSeenOnboarding == true) {
            delay(1100L)
            onNavigateHome()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        CreatorColors.ScreenBgTop,
                        CreatorColors.ObsidianBg,
                        CreatorColors.ObsidianBg
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        when (hasSeenOnboarding) {
            null, true -> {
                // Option 2 Regular Splash: Aurora Glow + ContentFlow Logo + CREATOR STUDIO pill + 3-dot loader
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(contentAlpha.value)
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(Modifier.height(12.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.size(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Soft Aurora Radial Halo
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                CreatorColors.BrandLogoStart.copy(alpha = 0.34f),
                                                CreatorColors.BrandLogoEnd.copy(alpha = 0.16f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .scale(logoScale.value)
                                    .size(92.dp)
                                    .shadow(
                                        elevation = 16.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = CreatorColors.BrandLogoStart,
                                        spotColor = CreatorColors.BrandLogoEnd
                                    )
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(CreatorColors.BrandLogoStart, CreatorColors.BrandLogoEnd)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.PlayMark,
                                    contentDescription = "ContentFlow Logo",
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "ContentFlow",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = CreatorColors.TextPrimary
                        )

                        Spacer(Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = CreatorColors.GlassSurface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Text(
                                text = "CREATOR STUDIO",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = CreatorColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }

                    SplashThreeDotLoader()
                }
            }

            false -> {
                // Option 2 Swipeable Onboarding: Open Airy Layout + Aurora Ring + Floating Glass Emblem
                val slides = listOf(
                    OnboardingSlide(
                        title = "Script, Voice & Plan",
                        description = "Write Reel & YouTube scripts faster with multi-language voice typing and 7-stage progress tracking.",
                        tags = listOf("EN / मराठी / हिन्दी Mic", "PDF Export & Stages"),
                        leftIcon = CreatorIcons.Scripts,
                        centerIcon = CreatorIcons.Mic,
                        rightIcon = CreatorIcons.Edit,
                        primaryGlow = CreatorColors.IndigoPrimary,
                        secondaryGlow = CreatorColors.CoralAccent
                    ),
                    OnboardingSlide(
                        title = "Record with\nTeleprompter",
                        description = "Film 1080p takes directly while your script auto-scrolls smoothly right beside the camera lens.",
                        tags = listOf("Zoom & Brightness", "Script Text Colors"),
                        leftIcon = CreatorIcons.Visibility,
                        centerIcon = CreatorIcons.VideoCamera,
                        rightIcon = CreatorIcons.Tune,
                        primaryGlow = CreatorColors.CoralAccent,
                        secondaryGlow = CreatorColors.IndigoPrimary
                    ),
                    OnboardingSlide(
                        title = "Schedule & Never\nMiss a Post",
                        description = "Set publish reminders, check Today vs Missed uploads, and track monthly consistency per platform.",
                        tags = listOf("Exact Publish Alerts", "Platform Track View"),
                        leftIcon = CreatorIcons.Bell,
                        centerIcon = CreatorIcons.Calendar,
                        rightIcon = CreatorIcons.CheckCircle,
                        primaryGlow = CreatorColors.AmberGold,
                        secondaryGlow = CreatorColors.CoralAccent
                    ),
                    OnboardingSlide(
                        title = "Your Creator Bank\nEverywhere",
                        description = "Reuse captions, hashtags & reference links with 1-tap insert — works offline and syncs with Google.",
                        tags = listOf("Offline-First Studio", "Firebase Cloud Sync"),
                        leftIcon = CreatorIcons.Captions,
                        centerIcon = CreatorIcons.Studio,
                        rightIcon = CreatorIcons.StarFilled,
                        primaryGlow = CreatorColors.MintGreen,
                        secondaryGlow = CreatorColors.IndigoPrimary
                    )
                )

                val pagerState = rememberPagerState(pageCount = { slides.size })
                val scope = rememberCoroutineScope()
                val isLastPage = pagerState.currentPage == slides.lastIndex

                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .alpha(contentAlpha.value)
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Row: "01 / 04" pill on left, "Skip" on right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = CreatorColors.ChipSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Text(
                                text = "0${pagerState.currentPage + 1} / 0${slides.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        if (!isLastPage) {
                            TextButton(
                                onClick = {
                                    viewModel.markOnboardingSeen()
                                    onNavigateHome()
                                }
                            ) {
                                Text(
                                    text = "Skip",
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreatorColors.TextSecondary
                                )
                            }
                        } else {
                            Spacer(Modifier.height(40.dp))
                        }
                    }

                    // Open Airy Swipeable Pages (No outer boxes!)
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { page ->
                        EditorialOnboardingPage(slide = slides[page])
                    }

                    Spacer(Modifier.height(10.dp))

                    // Sleek Page Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(slides.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(if (selected) 24.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) {
                                            Brush.horizontalGradient(
                                                listOf(CreatorColors.CoralAccent, CreatorColors.IndigoPrimary)
                                            )
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(CreatorColors.GlassBorder, CreatorColors.GlassBorder)
                                            )
                                        }
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Full-Width Gradient Pill CTA Button (Coral -> Indigo like Option 2)
                    val ctaText = if (isLastPage) "Start Creating  →" else "Next  →"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(999.dp),
                                ambientColor = CreatorColors.CoralAccent,
                                spotColor = CreatorColors.IndigoPrimary
                            )
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CreatorColors.CoralAccent, CreatorColors.IndigoPrimary)
                                )
                            )
                            .clickable {
                                if (!isLastPage) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                } else {
                                    viewModel.markOnboardingSeen()
                                    onNavigateHome()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ctaText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    if (isLastPage) {
                        val signedInUser = currentUser
                        if (signedInUser != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Synced as ${signedInUser.displayName.ifBlank { signedInUser.email }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CreatorColors.MintGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            TextButton(
                                onClick = {
                                    viewModel.markOnboardingSeen()
                                    onNavigateLogin()
                                }
                            ) {
                                Text(
                                    text = "Sign In / Sync Cloud Backup",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreatorColors.IndigoDeep
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialOnboardingPage(slide: OnboardingSlide) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Glowing Aurora Ring + Floating Translucent Glass Icon Dock (Option 2 Hero)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                slide.primaryGlow.copy(alpha = 0.28f),
                                slide.secondaryGlow.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Canvas(modifier = Modifier.size(168.dp)) {
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(slide.primaryGlow, slide.secondaryGlow)
                    ),
                    style = Stroke(width = 3.2.dp.toPx())
                )
            }

            // Floating Glass Emblem Pill across the Ring
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CreatorColors.GlassSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.18f)),
                shadowElevation = 14.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = slide.leftIcon,
                        contentDescription = null,
                        tint = slide.primaryGlow.copy(alpha = 0.9f),
                        modifier = Modifier.size(30.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(slide.primaryGlow, slide.secondaryGlow)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = slide.centerIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Icon(
                        imageVector = slide.rightIcon,
                        contentDescription = null,
                        tint = slide.secondaryGlow.copy(alpha = 0.9f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 32.sp
            ),
            color = CreatorColors.TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = slide.description,
            style = MaterialTheme.typography.bodyMedium,
            color = CreatorColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )

        Spacer(Modifier.height(18.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slide.tags.forEach { tag ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CreatorColors.ChipSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = CreatorColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SplashThreeDotLoader() {
    val transition = rememberInfiniteTransition(label = "splashDots")
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(0, 180, 360).forEach { delayMs ->
            val alpha by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 550, delayMillis = delayMs, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dotAlpha_$delayMs"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(
                        if (delayMs == 180) CreatorColors.CoralAccent else CreatorColors.TextPrimary
                    )
            )
        }
    }
}
