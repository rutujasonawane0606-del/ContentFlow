package com.contentflow.app.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.components.SentStatusBadge
import com.contentflow.app.ui.theme.CreatorColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardScreen(
    onCreateNewScript: () -> Unit,
    onOpenScript: (String) -> Unit,
    onNavigateToScripts: (ScriptStatus?) -> Unit,
    onNavigateToSentScripts: () -> Unit = { onNavigateToScripts(null) },
    onNavigateToCalendar: () -> Unit,
    onOpenAccount: () -> Unit = {},
    viewModel: DashboardViewModel = koinViewModel()
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val continueWritingRowState = rememberLazyListState()
    val activeStagesCount = summary.statusCounts.count { it.value > 0 }
    val nextScript = summary.upcomingScripts.firstOrNull()
    val todayLabel = remember { DateFormatter.formatDate(PlatformTime.currentTimeMillis()) }

    val latestScript = summary.recentScripts.firstOrNull()
    LaunchedEffect(latestScript?.id, latestScript?.updatedAtMillis) {
        if (summary.recentScripts.isNotEmpty()) {
            continueWritingRowState.scrollToItem(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CreatorColors.ScreenBgTop,
                        CreatorColors.ObsidianBg,
                        CreatorColors.ObsidianBg
                    )
                )
            )
    ) {
        // 1. Pinned Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(CreatorColors.BrandLogoStart, CreatorColors.BrandLogoEnd)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CreatorIcons.PlayMark,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "ContentFlow",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreatorColors.TextPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { onNavigateToScripts(null) }) {
                    Icon(
                        imageVector = CreatorIcons.Search,
                        contentDescription = "Search Scripts",
                        tint = CreatorColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box {
                    IconButton(onClick = onNavigateToCalendar) {
                        Icon(
                            imageVector = CreatorIcons.Bell,
                            contentDescription = "Upcoming & Missed",
                            tint = CreatorColors.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (summary.upcomingContentCount > 0 || summary.missedContentCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CreatorColors.CoralAccent)
                        )
                    }
                }

                Spacer(Modifier.width(2.dp))

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .then(
                            if (currentUser != null) {
                                Modifier.background(
                                    Brush.linearGradient(
                                        listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                    )
                                )
                            } else {
                                Modifier
                                    .background(CreatorColors.GlassSurface)
                                    .border(1.dp, CreatorColors.GlassBorder, CircleShape)
                            }
                        )
                        .clickable(onClick = onOpenAccount),
                    contentAlignment = Alignment.Center
                ) {
                    val signedInUser = currentUser
                    if (signedInUser != null) {
                        Text(
                            text = signedInUser.initials,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = CreatorIcons.Person,
                            contentDescription = "Sign In & Cloud Sync",
                            tint = CreatorColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CreatorColors.GlassBorder.copy(alpha = 0.55f))
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

        // 2. Today's Focus Header + Date Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Focus",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary
                )
                Surface(
                    onClick = onNavigateToCalendar,
                    color = CreatorColors.SpotlightStart,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                ) {
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreatorColors.IndigoDeep,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 3. Hero "Up Next" Card at the Top (or Check-in / Empty state without duplicate cards)
        if (nextScript != null) {
            item {
                UpNextSpotlightCard(
                    script = nextScript,
                    onClick = { onOpenScript(nextScript.id) },
                    onMarkSent = { viewModel.markSentUsed(nextScript.id) }
                )
            }
        } else if (summary.overdueCheckInScript == null) {
            item {
                EmptyUpNextCard(
                    onPlanClick = onNavigateToCalendar,
                    onNewScriptClick = onCreateNewScript
                )
            }
        }

        // 4. Slim Overdue Confirmation Check-In Banner (only when distinct from Up Next)
        summary.overdueCheckInScript?.takeIf { it.id != nextScript?.id }?.let { checkIn ->
            item {
                OverdueCheckInBanner(
                    script = checkIn,
                    onClick = { onOpenScript(checkIn.id) },
                    onConfirmSent = { viewModel.markSentUsed(checkIn.id) }
                )
            }
        }

        // 5. 2x2 Pastel Icon Metric Tiles (Option 3 Style Icons)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricTile(
                        count = summary.totalScripts,
                        label = "Total Scripts",
                        icon = CreatorIcons.Scripts,
                        iconContainerColor = CreatorColors.SpotlightStart,
                        iconTint = CreatorColors.IndigoDeep,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToScripts(null) }
                    )
                    DashboardMetricTile(
                        count = summary.readyToRecordScripts,
                        label = "Ready",
                        icon = CreatorIcons.CheckCircle,
                        iconContainerColor = CreatorColors.SkyBlue.copy(alpha = 0.14f),
                        iconTint = CreatorColors.SkyBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToScripts(ScriptStatus.READY_TO_RECORD) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricTile(
                        count = summary.scheduledScriptsCount,
                        label = "Scheduled",
                        icon = CreatorIcons.Calendar,
                        iconContainerColor = CreatorColors.AmberGold.copy(alpha = 0.16f),
                        iconTint = CreatorColors.AmberGold,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToCalendar
                    )
                    DashboardMetricTile(
                        count = summary.sentUsedScripts,
                        label = "Sent",
                        icon = CreatorIcons.Send,
                        iconContainerColor = CreatorColors.MintGreen.copy(alpha = 0.15f),
                        iconTint = CreatorColors.MintGreen,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToSentScripts
                    )
                }
            }
        }

        // 6. 7-Stage Workflow Pipeline Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CreatorColors.GlassSurface.copy(alpha = 0.94f)
                ),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Workflow Pipeline",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreatorColors.TextPrimary
                        )
                        val activeCountColor = when {
                            activeStagesCount == 0 -> CreatorColors.DangerRed
                            activeStagesCount <= 2 -> CreatorColors.AmberGold
                            activeStagesCount <= 4 -> CreatorColors.SkyBlue
                            else -> CreatorColors.MintGreen
                        }
                        Surface(
                            color = CreatorColors.ChipSurface,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = activeCountColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("$activeStagesCount")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = CreatorColors.TextSecondary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    ) {
                                        append("/7 Active")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth >= 520.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ScriptStatus.entries.forEach { status ->
                                    WorkflowStageCell(
                                        status = status,
                                        count = summary.statusCounts[status] ?: 0,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onNavigateToScripts(status) }
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(ScriptStatus.entries) { status ->
                                    WorkflowStageCell(
                                        status = status,
                                        count = summary.statusCounts[status] ?: 0,
                                        onClick = { onNavigateToScripts(status) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. "Continue Writing" Horizontal Swipeable Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Continue Writing",
                        style = MaterialTheme.typography.titleLarge,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreatorColors.IndigoLight,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigateToScripts(null) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                if (summary.recentScripts.isEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCreateNewScript),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Start your first script",
                                style = MaterialTheme.typography.titleMedium,
                                color = CreatorColors.TextPrimary
                            )
                            Text(
                                text = "Tap + below to write your Reel or YouTube script.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyRow(
                        state = continueWritingRowState,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(summary.recentScripts, key = { it.id }) { script ->
                            ContinueWritingCard(
                                script = script,
                                onClick = { onOpenScript(script.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(script.id) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun DashboardMetricTile(
    count: Int,
    label: String,
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = count.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = CreatorColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WorkflowStageCell(
    status: ScriptStatus,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val stageColor = CreatorColors.statusColor(status)
    val isActive = count > 0
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isActive) stageColor else CreatorColors.ChipSurface)
                .then(
                    if (!isActive) Modifier.border(1.dp, CreatorColors.GlassBorder, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isActive) Color.White else CreatorColors.TextMuted
            )
        }
        Text(
            text = status.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) CreatorColors.TextPrimary else CreatorColors.TextSecondary,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun UpNextSpotlightCard(
    script: Script,
    onClick: () -> Unit,
    onMarkSent: () -> Unit
) {
    val gradientBorder = Brush.linearGradient(
        colors = listOf(
            CreatorColors.IndigoPrimary.copy(alpha = 0.45f),
            CreatorColors.CoralAccent.copy(alpha = 0.45f)
        )
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(CreatorColors.SpotlightStart, CreatorColors.SpotlightEnd)
                )
            )
            .border(1.2.dp, gradientBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CreatorColors.GlassSurface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "UP NEXT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.IndigoDeep,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                PlatformBadge(script.platform)
            }

            Text(
                text = script.title.ifBlank { "Untitled Script" },
                style = MaterialTheme.typography.titleLarge,
                color = CreatorColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Calendar,
                            contentDescription = null,
                            tint = CreatorColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = script.publishingDateMillis?.let {
                                "${DateFormatter.formatDate(it)} • ${DateFormatter.formatTime12Hour(it)}"
                            } ?: "Date not set",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreatorColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (script.editorName.isNotBlank()) {
                        Surface(
                            color = CreatorColors.GlassSurface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Text(
                                text = script.editorName,
                                style = MaterialTheme.typography.labelSmall,
                                color = CreatorColors.TextPrimary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onMarkSent,
                    shape = RoundedCornerShape(999.dp),
                    color = CreatorColors.MintGreen
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Mark Sent",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverdueCheckInBanner(
    script: Script,
    onClick: () -> Unit,
    onConfirmSent: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Did you send \"${script.title.ifBlank { "Untitled Script" }}\"?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = CreatorColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                script.publishingDateMillis?.let { pubMillis ->
                    Text(
                        text = "Scheduled ${DateFormatter.formatDate(pubMillis)} at ${DateFormatter.formatTime12Hour(pubMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreatorColors.TextSecondary
                    )
                }
            }

            Surface(
                onClick = onConfirmSent,
                shape = RoundedCornerShape(999.dp),
                color = CreatorColors.MintGreen.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CreatorColors.MintGreen.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = CreatorIcons.Check,
                        contentDescription = null,
                        tint = CreatorColors.MintGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Yes, Sent",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.MintGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyUpNextCard(
    onPlanClick: () -> Unit,
    onNewScriptClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlanClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "No upcoming shoot scheduled",
                    style = MaterialTheme.typography.titleMedium,
                    color = CreatorColors.TextPrimary
                )
                Text(
                    text = "Tap to pick a publishing date on Calendar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                onClick = onNewScriptClick,
                color = CreatorColors.ButtonPrimary,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "+ Plan",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ContinueWritingCard(
    script: Script,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val statusColor = CreatorColors.statusColor(script.status)
    val previewText = listOf(
        script.body,
        script.description,
        script.instagramCaption,
        script.youtubeDescription,
        script.voiceOverNotes,
        script.links
    ).firstOrNull { it.isNotBlank() }?.replace("\n", " ")?.trim().orEmpty()

    Card(
        modifier = Modifier
            .width(264.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = script.status.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    SentStatusBadge(
                        script = script,
                        compact = true
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = if (script.isFavorite) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (script.isFavorite) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Text(
                text = script.title.ifBlank { "Untitled Script" },
                style = MaterialTheme.typography.titleMedium,
                color = CreatorColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = previewText.ifBlank { "Tap to start writing script..." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformBadge(platform = script.platform)
                Text(
                    text = DateFormatter.formatDate(script.updatedAtMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = CreatorColors.TextMuted
                )
            }
        }
    }
}
