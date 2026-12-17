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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.theme.CreatorColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardScreen(
    onCreateNewScript: () -> Unit,
    onOpenScript: (String) -> Unit,
    onNavigateToScripts: (ScriptStatus?) -> Unit,
    onNavigateToCalendar: () -> Unit,
    onOpenAccount: () -> Unit = {},
    viewModel: DashboardViewModel = koinViewModel()
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val activeStagesCount = summary.statusCounts.count { it.value > 0 }
    val nextScript = summary.upcomingScripts.firstOrNull()

    LazyColumn(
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
            ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Minimal Sleek Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                                    listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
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

                    // Account / Cloud Sync Pill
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
        }

        // 2. Unified Glassmorphism Overview Card (3 KPIs + 7-Stage Pipeline Bar)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CreatorColors.GlassSurface.copy(alpha = 0.9f)
                ),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OverviewMetricCell(
                            count = summary.totalScripts,
                            label = "Scripts",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToScripts(null) }
                        )
                        VerticalDivider(
                            modifier = Modifier.height(34.dp),
                            color = CreatorColors.GlassBorder
                        )
                        OverviewMetricCell(
                            count = summary.readyToRecordScripts,
                            label = "Ready",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToScripts(ScriptStatus.READY_TO_RECORD) }
                        )
                        VerticalDivider(
                            modifier = Modifier.height(34.dp),
                            color = CreatorColors.GlassBorder
                        )
                        OverviewMetricCell(
                            count = summary.publishedScripts,
                            label = "Published",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToScripts(ScriptStatus.PUBLISHED) }
                        )
                    }

                    HorizontalDivider(color = CreatorColors.GlassBorder.copy(alpha = 0.8f))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Text(
                                text = "$activeStagesCount/7 Active",
                                style = MaterialTheme.typography.labelMedium,
                                color = CreatorColors.TextSecondary
                            )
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
                                        if (status != ScriptStatus.PUBLISHED) {
                                            VerticalDivider(
                                                modifier = Modifier.height(28.dp),
                                                color = CreatorColors.GlassBorder
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyRow(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    items(ScriptStatus.entries) { status ->
                                        WorkflowStageCell(
                                            status = status,
                                            count = summary.statusCounts[status] ?: 0,
                                            onClick = { onNavigateToScripts(status) }
                                        )
                                        if (status != ScriptStatus.PUBLISHED) {
                                            VerticalDivider(
                                                modifier = Modifier.height(28.dp),
                                                color = CreatorColors.GlassBorder
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. "Up Next" Spotlight Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Up Next",
                        style = MaterialTheme.typography.titleLarge,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = if (summary.missedContentCount > 0) {
                            "${summary.missedContentCount} Missed  •  Schedule >"
                        } else {
                            "View Schedule >"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (summary.missedContentCount > 0) CreatorColors.CoralAccent else CreatorColors.IndigoLight,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateToCalendar)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                if (nextScript != null) {
                    UpNextSpotlightCard(
                        script = nextScript,
                        onClick = { onOpenScript(nextScript.id) }
                    )
                } else {
                    EmptyUpNextCard(
                        onPlanClick = onNavigateToCalendar,
                        onNewScriptClick = onCreateNewScript
                    )
                }
            }
        }

        // 4. "Continue Writing" Horizontal Swipeable Carousel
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

@Composable
private fun WorkflowStageCell(
    status: ScriptStatus,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val stageColor = CreatorColors.statusColor(status)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = count.toString(),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = if (count > 0) stageColor else CreatorColors.TextMuted
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(
                        if (count > 0) stageColor else CreatorColors.PipelineInactive
                    )
            )
            Text(
                text = status.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (count > 0) CreatorColors.TextPrimary else CreatorColors.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OverviewMetricCell(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = count.toString(),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = CreatorColors.TextPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UpNextSpotlightCard(
    script: Script,
    onClick: () -> Unit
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
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformBadge(script.platform)
                Surface(
                    color = Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                ) {
                    Text(
                        text = script.status.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = CreatorColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = CreatorIcons.Calendar,
                        contentDescription = null,
                        tint = CreatorColors.TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = script.publishingDateMillis?.let {
                            DateFormatter.formatDateTime(it)
                        } ?: "Date not set",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreatorColors.TextSecondary
                    )
                }

                if (script.editorName.isNotBlank()) {
                    Surface(
                        color = Color.White.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = CreatorIcons.Person,
                                contentDescription = null,
                                tint = CreatorColors.IndigoPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = script.editorName,
                                style = MaterialTheme.typography.labelMedium,
                                color = CreatorColors.TextPrimary
                            )
                        }
                    }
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
                color = CreatorColors.IndigoPrimary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.clickable(onClick = onNewScriptClick)
            ) {
                Text(
                    text = "+ Plan",
                    color = CreatorColors.IndigoLight,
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
    val previewText = script.description.ifBlank {
        script.body.replace("\n", " ").trim()
    }

    Card(
        modifier = Modifier
            .width(240.dp)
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
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                Text(
                    text = "${script.wordCount} words",
                    style = MaterialTheme.typography.labelMedium,
                    color = CreatorColors.TextMuted
                )
                Text(
                    text = DateFormatter.formatDate(script.updatedAtMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = CreatorColors.TextMuted
                )
            }
        }
    }
}
