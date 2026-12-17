package com.contentflow.app.navigation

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.ui.account.AccountSyncScreen
import com.contentflow.app.ui.calendar.CalendarScreen
import com.contentflow.app.ui.captions.CaptionHashtagScreen
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.dashboard.DashboardScreen
import com.contentflow.app.ui.editor.ScriptEditorScreen
import com.contentflow.app.ui.notes.NotesScreen
import com.contentflow.app.ui.scripts.ScriptsScreen
import com.contentflow.app.ui.studio.StudioVaultScreen
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data class ScriptsRoute(val statusName: String? = null)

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
    val initialNotice: String? = null
)

@Composable
fun ContentFlowNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isBottomBarHidden = currentDestination?.hasRoute<ScriptEditorRoute>() == true ||
        currentDestination?.hasRoute<AccountRoute>() == true

    fun navigateTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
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

                            // Center Gradient '+' Quick Add Button
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        ambientColor = CreatorColors.CoralAccent,
                                        spotColor = CreatorColors.IndigoPrimary
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                CreatorColors.IndigoPrimary,
                                                CreatorColors.CoralAccent
                                            )
                                        )
                                    )
                                    .clickable {
                                        navController.navigate(ScriptEditorRoute())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.Add,
                                    contentDescription = "Quick Add Script",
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = DashboardRoute,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
            ) {
            composable<DashboardRoute> {
                DashboardScreen(
                    onCreateNewScript = {
                        navController.navigate(ScriptEditorRoute())
                    },
                    onOpenScript = { id ->
                        navController.navigate(ScriptEditorRoute(scriptId = id))
                    },
                    onNavigateToScripts = { statusFilter ->
                        navController.navigate(ScriptsRoute(statusName = statusFilter?.name)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToCalendar = {
                        navigateTab(CalendarRoute)
                    },
                    onOpenAccount = {
                        navController.navigate(AccountRoute)
                    }
                )
            }

            composable<ScriptsRoute> { entry ->
                val args = entry.toRoute<ScriptsRoute>()
                val initialStatus = args.statusName?.let { ScriptStatus.fromName(it) }
                ScriptsScreen(
                    initialStatusFilter = initialStatus,
                    onCreateNewScript = {
                        navController.navigate(ScriptEditorRoute())
                    },
                    onOpenScript = { id ->
                        navController.navigate(ScriptEditorRoute(scriptId = id))
                    }
                )
            }

            composable<CalendarRoute> {
                CalendarScreen(
                    onOpenScript = { id ->
                        navController.navigate(ScriptEditorRoute(scriptId = id))
                    },
                    onCreateScriptForDate = { dateMillis ->
                        navController.navigate(ScriptEditorRoute(initialPublishingDateMillis = dateMillis))
                    }
                )
            }

            composable<StudioRoute> {
                StudioVaultScreen(
                    onOpenScript = { id ->
                        navController.navigate(ScriptEditorRoute(scriptId = id))
                    }
                )
            }

            composable<CaptionsRoute> {
                CaptionHashtagScreen()
            }

            composable<NotesRoute> {
                NotesScreen(
                    onOpenScript = { id ->
                        navController.navigate(ScriptEditorRoute(scriptId = id))
                    }
                )
            }

            composable<AccountRoute> {
                AccountSyncScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ScriptEditorRoute> { entry ->
                val args = entry.toRoute<ScriptEditorRoute>()
                ScriptEditorScreen(
                    scriptId = args.scriptId,
                    initialPublishingDateMillis = args.initialPublishingDateMillis,
                    initialNotice = args.initialNotice,
                    onBack = { navController.popBackStack() },
                    onOpenScript = { newId ->
                        navController.navigate(
                            ScriptEditorRoute(
                                scriptId = newId,
                                initialNotice = "Duplicated! Opened copy"
                            )
                        ) {
                            popUpTo(ScriptEditorRoute(scriptId = args.scriptId)) { inclusive = true }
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
