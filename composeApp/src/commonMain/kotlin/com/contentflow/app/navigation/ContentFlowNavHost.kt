package com.contentflow.app.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.platform.ReminderDeepLinkBus
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.ui.account.AccountSyncScreen
import com.contentflow.app.ui.auth.LoginScreen
import com.contentflow.app.ui.auth.SplashScreen
import com.contentflow.app.ui.calendar.CalendarScreen
import com.contentflow.app.ui.captions.CaptionHashtagScreen
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.dashboard.DashboardScreen
import com.contentflow.app.ui.editor.ScriptEditorScreen
import com.contentflow.app.ui.notes.NotesScreen
import com.contentflow.app.ui.scripts.ScriptsScreen
import com.contentflow.app.ui.studio.StudioVaultScreen
import com.contentflow.app.ui.teleprompter.TeleprompterScreen
import com.contentflow.app.ui.teleprompter.VideoPreviewScreen
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object LoginRoute

@Serializable
data object DashboardRoute

@Serializable
data class ScriptsRoute(
    val statusName: String? = null,
    val sentOnly: Boolean = false
)

@Serializable
data object CalendarRoute

@Serializable
data object StudioRoute

@Serializable
data object CaptionsRoute

@Serializable
data object NotesRoute

@Serializable
data object AccountRoute

@Serializable
data class ScriptEditorRoute(
    val scriptId: String? = null,
    val initialPublishingDateMillis: Long? = null,
    val initialNotice: String? = null,
    val startInEditMode: Boolean = false
)

@Serializable
data class TeleprompterRoute(val scriptId: String? = null)

@Serializable
data class VideoPreviewRoute(
    val videoUri: String,
    val scriptId: String = "",
    val fromOverview: Boolean = false
)

@Composable
fun ContentFlowNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val pendingDeepLinkScriptId by ReminderDeepLinkBus.pendingScriptId.collectAsStateWithLifecycle()

    LaunchedEffect(pendingDeepLinkScriptId, currentDestination) {
        val targetId = pendingDeepLinkScriptId
        val ready = currentDestination != null &&
            !currentDestination.hasRoute<SplashRoute>() &&
            !currentDestination.hasRoute<LoginRoute>()
        if (!targetId.isNullOrBlank() && ready) {
            ReminderDeepLinkBus.consume()
            navController.navigate(ScriptEditorRoute(scriptId = targetId))
        }
    }

    val isFullBleedRoute =
        currentDestination?.hasRoute<TeleprompterRoute>() == true ||
            currentDestination?.hasRoute<VideoPreviewRoute>() == true

    val isBottomBarHidden = currentDestination == null ||
        currentDestination.hasRoute<SplashRoute>() ||
        currentDestination.hasRoute<LoginRoute>() ||
        currentDestination.hasRoute<ScriptEditorRoute>() ||
        currentDestination.hasRoute<AccountRoute>() ||
        isFullBleedRoute

    fun navigateTab(route: Any) {
        navController.navigate(route) {
            popUpTo<DashboardRoute> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateOnce(route: Any) {
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    fun popOnce() {
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
            navController.popBackStack()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!isBottomBarHidden) {
                Surface(
                    color = CreatorColors.GlassSurface.copy(alpha = 0.96f),
                    tonalElevation = 0.dp
                ) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = CreatorColors.GlassBorder.copy(alpha = 0.7f)
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 860.dp)
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            StudioNavItem(
                                label = "Home",
                                icon = CreatorIcons.Home,
                                selected = currentDestination?.hasRoute<DashboardRoute>() == true,
                                onClick = { navigateTab(DashboardRoute) }
                            )
                            StudioNavItem(
                                label = "Scripts",
                                icon = CreatorIcons.Scripts,
                                selected = currentDestination?.hasRoute<ScriptsRoute>() == true,
                                onClick = { navigateTab(ScriptsRoute()) }
                            )

                            // Center Gradient Video Teleprompter Button with gentle pulse animation
                            val pulseTransition = rememberInfiniteTransition(label = "videoButtonPulse")
                            val videoButtonScale by pulseTransition.animateFloat(
                                initialValue = 1.0f,
                                targetValue = 1.07f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "videoScale"
                            )
                            Box(
                                modifier = Modifier
                                    .scale(videoButtonScale)
                                    .size(50.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        ambientColor = CreatorColors.BrandLogoStart,
                                        spotColor = CreatorColors.BrandLogoEnd
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                CreatorColors.BrandLogoStart,
                                                CreatorColors.BrandLogoEnd
                                            )
                                        )
                                    )
                                    .clickable {
                                        navigateOnce(TeleprompterRoute())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.VideoCamera,
                                    contentDescription = "Teleprompter Studio",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            StudioNavItem(
                                label = "Calendar",
                                icon = CreatorIcons.Calendar,
                                selected = currentDestination?.hasRoute<CalendarRoute>() == true,
                                onClick = { navigateTab(CalendarRoute) }
                            )
                            StudioNavItem(
                                label = "Studio",
                                icon = CreatorIcons.Studio,
                                selected = currentDestination?.hasRoute<StudioRoute>() == true ||
                                    currentDestination?.hasRoute<CaptionsRoute>() == true ||
                                    currentDestination?.hasRoute<NotesRoute>() == true,
                                onClick = { navigateTab(StudioRoute) }
                            )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(CreatorColors.ScreenBgTop, CreatorColors.ObsidianBg)
                    )
                )
                .then(
                    if (isFullBleedRoute) Modifier else Modifier.padding(innerPadding)
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = SplashRoute,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
            ) {
            composable<SplashRoute> {
                SplashScreen(
                    onNavigateHome = {
                        navController.navigate(DashboardRoute) {
                            popUpTo<SplashRoute> { inclusive = true }
                        }
                    },
                    onNavigateLogin = {
                        navController.navigate(LoginRoute) {
                            popUpTo<SplashRoute> { inclusive = true }
                        }
                    }
                )
            }

            composable<LoginRoute> {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(DashboardRoute) {
                            popUpTo<LoginRoute> { inclusive = true }
                        }
                    },
                    onContinueOffline = {
                        navController.navigate(DashboardRoute) {
                            popUpTo<LoginRoute> { inclusive = true }
                        }
                    }
                )
            }

            composable<DashboardRoute> {
                DashboardScreen(
                    onCreateNewScript = {
                        navigateOnce(ScriptEditorRoute())
                    },
                    onOpenScript = { id ->
                        navigateOnce(ScriptEditorRoute(scriptId = id))
                    },
                    onNavigateToScripts = { statusFilter ->
                        navController.navigate(ScriptsRoute(statusName = statusFilter?.name)) {
                            popUpTo<DashboardRoute> {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSentScripts = {
                        navController.navigate(ScriptsRoute(sentOnly = true)) {
                            popUpTo<DashboardRoute> {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToCalendar = {
                        navigateTab(CalendarRoute)
                    },
                    onOpenAccount = {
                        navigateOnce(AccountRoute)
                    }
                )
            }

            composable<ScriptsRoute> { entry ->
                val args = entry.toRoute<ScriptsRoute>()
                val initialStatus = args.statusName?.let { ScriptStatus.fromName(it) }
                ScriptsScreen(
                    initialStatusFilter = initialStatus,
                    initialSentOnly = args.sentOnly,
                    onCreateNewScript = {
                        navigateOnce(ScriptEditorRoute())
                    },
                    onOpenScript = { id ->
                        navigateOnce(ScriptEditorRoute(scriptId = id))
                    },
                    onEditScript = { id ->
                        navigateOnce(ScriptEditorRoute(scriptId = id, startInEditMode = true))
                    },
                    onRecordScript = { id ->
                        navigateOnce(TeleprompterRoute(scriptId = id))
                    }
                )
            }

            composable<CalendarRoute> {
                CalendarScreen(
                    onOpenScript = { id ->
                        navigateOnce(ScriptEditorRoute(scriptId = id))
                    },
                    onCreateScriptForDate = { dateMillis ->
                        navigateOnce(ScriptEditorRoute(initialPublishingDateMillis = dateMillis))
                    }
                )
            }

            composable<StudioRoute> {
                StudioVaultScreen(
                    onOpenScript = { id ->
                        navigateOnce(ScriptEditorRoute(scriptId = id))
                    }
                )
            }

            composable<CaptionsRoute> {
                CaptionHashtagScreen()
            }

            composable<NotesRoute> {
                NotesScreen(
                    onOpenScript = { id ->
                        navigateOnce(ScriptEditorRoute(scriptId = id))
                    }
                )
            }

            composable<AccountRoute> {
                AccountSyncScreen(
                    onBack = { popOnce() }
                )
            }

            composable<ScriptEditorRoute> { entry ->
                val args = entry.toRoute<ScriptEditorRoute>()
                ScriptEditorScreen(
                    scriptId = args.scriptId,
                    initialPublishingDateMillis = args.initialPublishingDateMillis,
                    initialNotice = args.initialNotice,
                    startInEditMode = args.startInEditMode,
                    onBack = { popOnce() },
                    onOpenScript = { newId ->
                        navController.navigate(
                            ScriptEditorRoute(
                                scriptId = newId,
                                initialNotice = "Duplicated! Opened copy"
                            )
                        ) {
                            popUpTo<ScriptEditorRoute> { inclusive = true }
                        }
                    },
                    onOpenTeleprompter = { id ->
                        navigateOnce(TeleprompterRoute(scriptId = id))
                    },
                    onWatchRecordedVideo = { uri, sid ->
                        navigateOnce(VideoPreviewRoute(videoUri = uri, scriptId = sid, fromOverview = true))
                    }
                )
            }

            composable<TeleprompterRoute> { entry ->
                val args = entry.toRoute<TeleprompterRoute>()
                TeleprompterScreen(
                    scriptId = args.scriptId,
                    onBack = { popOnce() },
                    onEditScript = { id ->
                        navigateOnce(
                            ScriptEditorRoute(scriptId = id, startInEditMode = true)
                        )
                    },
                    onCreateNewScript = {
                        navigateOnce(ScriptEditorRoute())
                    },
                    onVideoSaved = { videoUriString, sid ->
                        navigateOnce(
                            VideoPreviewRoute(videoUri = videoUriString, scriptId = sid, fromOverview = false)
                        )
                    }
                )
            }

            composable<VideoPreviewRoute> { entry ->
                val args = entry.toRoute<VideoPreviewRoute>()
                VideoPreviewScreen(
                    videoUriString = args.videoUri,
                    scriptId = args.scriptId,
                    onRecordAgain = {
                        if (args.fromOverview) {
                            navController.navigate(TeleprompterRoute(scriptId = args.scriptId.ifBlank { null })) {
                                popUpTo<VideoPreviewRoute> { inclusive = true }
                            }
                        } else {
                            popOnce()
                        }
                    },
                    onDoneBack = {
                        if (args.fromOverview) {
                            popOnce()
                        } else if (!navController.popBackStack<ScriptsRoute>(inclusive = false)) {
                            navController.popBackStack<TeleprompterRoute>(inclusive = true)
                        }
                    }
                )
            }
        }
        }
    }
}

@Composable
private fun StudioNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (selected) CreatorColors.IndigoPrimary.copy(alpha = 0.22f)
                    else Color.Transparent
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) CreatorColors.IndigoLight else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) CreatorColors.TextPrimary else CreatorColors.TextSecondary
        )
    }
}
