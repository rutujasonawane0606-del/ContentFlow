package com.contentflow.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.components.SentStatusBadge
import com.contentflow.app.ui.theme.CreatorColors
import com.contentflow.app.ui.theme.creatorSwitchColors
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onOpenScript: (String) -> Unit,
    onCreateScriptForDate: (Long) -> Unit,
    viewModel: CalendarViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showTrackSheet by remember { mutableStateOf(false) }
    var rescheduleTarget by remember { mutableStateOf<Script?>(null) }
    var showMarkAllMissedDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CreatorColors.ScreenBgTop, CreatorColors.ObsidianBg)
                )
            )
    ) {
        // 1. Pinned Header + Summary Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Calendar",
                style = MaterialTheme.typography.headlineMedium,
                color = CreatorColors.TextPrimary
            )

            Surface(
                color = CreatorColors.GlassSurface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Text(
                    text = "${state.upcomingScripts.size} Upcoming • ${state.missedScripts.size} Missed",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.missedScripts.isNotEmpty()) CreatorColors.CoralAccent else CreatorColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        // 2. Dynamic Platform Pills (Track | All | Presets | User Custom Platforms)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showTrackSheet = true },
                        color = CreatorColors.MintGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CreatorColors.MintGreen.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Canvas(modifier = Modifier.size(13.dp)) {
                                drawArc(
                                    color = CreatorColors.MintGreen,
                                    startAngle = -90f,
                                    sweepAngle = 250f,
                                    useCenter = false,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "Track",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.MintGreen
                            )
                        }
                    }
                }
                item {
                    CalendarPlatformPill(
                        label = "All",
                        selected = state.selectedPlatform == null,
                        useGradient = true,
                        onClick = { viewModel.selectPlatform(null) }
                    )
                }
                items(state.availablePlatforms) { platform ->
                    CalendarPlatformPill(
                        label = platform.label,
                        selected = state.selectedPlatform == platform,
                        onClick = {
                            viewModel.selectPlatform(
                                if (state.selectedPlatform == platform) null else platform
                            )
                        }
                    )
                }
            }
        }

        // 3. Dark Glass Monthly Calendar Card
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                MonthlyCalendarCard(
                    year = state.displayYear,
                    month = state.displayMonth,
                    selectedDay = state.selectedDay,
                    scriptsByDayKey = state.scriptsByDayKey,
                    onPrevMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onSelectDay = viewModel::selectDay
                )
            }
        }

        // 4. Segmented Glass Tabs (Day | Upcoming | Missed)
        item {
            Surface(
                color = CreatorColors.GlassSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val dayLabel = if (state.isTodaySelected) {
                        "Today (${state.selectedDayScripts.size})"
                    } else {
                        "Day (${state.selectedDayScripts.size})"
                    }
                    val tabs = listOf(
                        dayLabel,
                        "Upcoming (${state.upcomingScripts.size})",
                        "Missed (${state.missedScripts.size})"
                    )
                    tabs.forEachIndexed { index, title ->
                        val selected = state.activeTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) CreatorColors.GlassElevated else Color.Transparent
                                )
                                .clickable { viewModel.selectTab(index) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) CreatorColors.TextPrimary else CreatorColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 5. Sleek Gradient-Bordered Plan CTA on Day Tab
        if (state.activeTab == 0) {
            item {
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(CreatorColors.GlassSurface)
                        .border(
                            1.2.dp,
                            Brush.horizontalGradient(
                                listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                            ),
                            shape
                        )
                        .clickable { onCreateScriptForDate(state.selectedDateMillis) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Add,
                            contentDescription = null,
                            tint = CreatorColors.IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Plan Content for ${DateFormatter.formatDate(state.selectedDateMillis)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreatorColors.TextPrimary
                        )
                    }
                }
            }
        }

        // 5b. Compact Missed Summary Bar (bulk manage when multiple missed scripts exist)
        if (state.activeTab == 2 && state.missedScripts.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CreatorColors.GlassSurface,
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${state.missedScripts.size} Missed ${if (state.missedScripts.size == 1) "Script" else "Scripts"}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.TextPrimary
                            )
                            Text(
                                text = "Tap Yes, Sent or Reschedule inside any card",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreatorColors.TextSecondary
                            )
                        }
                        if (state.missedScripts.size > 1) {
                            Surface(
                                onClick = { showMarkAllMissedDialog = true },
                                shape = RoundedCornerShape(999.dp),
                                color = CreatorColors.MintGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CreatorColors.MintGreen.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Mark All Sent",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CreatorColors.MintGreen,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Active Schedule List
        val activeList = when (state.activeTab) {
            0 -> state.selectedDayScripts
            1 -> state.upcomingScripts
            else -> state.missedScripts
        }

        if (activeList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (state.activeTab) {
                                0 -> "No content planned for ${DateFormatter.formatDate(state.selectedDateMillis)}."
                                1 -> "No upcoming scheduled content."
                                else -> "Great job! No missed content."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        state.selectedPlatform?.let { activeFilter ->
                            Text(
                                text = "Filtered by ${activeFilter.label} • Tap here to show All platforms",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CreatorColors.IndigoPrimary,
                                modifier = Modifier.clickable { viewModel.selectPlatform(null) }
                            )
                        }
                    }
                }
            }
        } else {
            items(activeList, key = { "${state.activeTab}_${it.id}" }) { script ->
                ScheduledScriptCard(
                    script = script,
                    isMissed = state.activeTab == 2,
                    showFullDate = state.activeTab != 0,
                    onClick = { onOpenScript(script.id) },
                    onToggleReminder = { viewModel.toggleReminder(script) },
                    onToggleSentUsed = { viewModel.toggleSentUsed(script) },
                    onReschedule = { rescheduleTarget = script }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showTrackSheet) {
        ContentTrackBottomSheet(
            state = state,
            onOpenReadyScript = { scriptId ->
                showTrackSheet = false
                onOpenScript(scriptId)
            },
            onDismiss = { showTrackSheet = false }
        )
    }

    rescheduleTarget?.let { target ->
        QuickRescheduleBottomSheet(
            script = target,
            onRescheduleTo = { newMillis ->
                viewModel.rescheduleScript(target, newMillis)
                rescheduleTarget = null
            },
            onOpenFullEditor = {
                val id = target.id
                rescheduleTarget = null
                onOpenScript(id)
            },
            onDismiss = { rescheduleTarget = null }
        )
    }

    if (showMarkAllMissedDialog) {
        AlertDialog(
            onDismissRequest = { showMarkAllMissedDialog = false },
            containerColor = CreatorColors.GlassElevated,
            titleContentColor = CreatorColors.TextPrimary,
            textContentColor = CreatorColors.TextSecondary,
            title = {
                Text(
                    text = "Mark All ${state.missedScripts.size} Missed as Sent?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "All currently listed missed scripts will be marked as Sent and cleared from the Missed tab."
                )
            },
            dismissButton = {
                TextButton(onClick = { showMarkAllMissedDialog = false }) {
                    Text("Cancel", color = CreatorColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.markAllMissedAsSent(state.missedScripts)
                        showMarkAllMissedDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreatorColors.MintGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("Yes, Mark All Sent", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContentTrackBottomSheet(
    state: CalendarUiState,
    onOpenReadyScript: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var useAllTime by remember { mutableStateOf(true) }
    val summary = if (useAllTime) state.allTimeTrackSummary else state.monthTrackSummary
    val monthLabel = DateFormatter.formatMonthYear(state.displayYear, state.displayMonth)
    val scopeSubtitle = buildString {
        append(if (useAllTime) "All Time" else monthLabel)
        append(" • ")
        append(state.selectedPlatform?.label ?: "All Platforms")
    }
    val completionPct = if (summary.totalScripts == 0) 0
    else ((summary.sentCount * 100f) / summary.totalScripts).toInt().coerceIn(0, 100)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreatorColors.ObsidianBg,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Platform Script Track",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = scopeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreatorColors.TextSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(true to "All Time", false to "This Month").forEach { (allTimeOpt, label) ->
                        val selected = useAllTime == allTimeOpt
                        Surface(
                            onClick = { useAllTime = allTimeOpt },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) CreatorColors.ButtonPrimary else CreatorColors.GlassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CreatorColors.ButtonPrimary else CreatorColors.GlassBorder
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else CreatorColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Overall Script Publish Progress Circle
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(156.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val inactiveTrack = CreatorColors.PipelineInactive
                        val sentColor = CreatorColors.MintGreen
                        val scheduledColor = CreatorColors.SkyBlue
                        val draftReadyColor = CreatorColors.IndigoPrimary

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 17.dp.toPx()
                            drawArc(
                                color = inactiveTrack,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            val total = summary.totalScripts.toFloat()
                            if (total > 0f) {
                                val gapDeg = 5f
                                val segments = listOf(
                                    summary.sentCount to sentColor,
                                    summary.scheduledPendingCount to scheduledColor,
                                    summary.readyOrDraftCount to draftReadyColor
                                ).filter { it.first > 0 }
                                val totalGap = if (segments.size > 1) gapDeg * segments.size else 0f
                                val availableDeg = (360f - totalGap).coerceAtLeast(0f)
                                var currentStart = -90f
                                segments.forEach { (count, segColor) ->
                                    val sweep = (count / total) * availableDeg
                                    if (sweep > 0.5f) {
                                        drawArc(
                                            color = segColor,
                                            startAngle = currentStart,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                    }
                                    currentStart += sweep + (if (segments.size > 1) gapDeg else 0f)
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$completionPct%",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = CreatorColors.TextPrimary
                            )
                            Text(
                                text = if (summary.totalScripts == 0) {
                                    "No Scripts"
                                } else {
                                    "${summary.sentCount} / ${summary.totalScripts} Sent"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CreatorColors.MintGreen
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TrackInsightTile(
                            label = "Total Scripts",
                            value = "${summary.totalScripts}",
                            accentColor = CreatorColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TrackInsightTile(
                            label = "Sent",
                            value = "${summary.sentCount}",
                            accentColor = CreatorColors.MintGreen,
                            modifier = Modifier.weight(1f)
                        )
                        TrackInsightTile(
                            label = "Scheduled",
                            value = "${summary.scheduledPendingCount}",
                            accentColor = CreatorColors.SkyBlue,
                            modifier = Modifier.weight(1f)
                        )
                        TrackInsightTile(
                            label = "Draft / Ready",
                            value = "${summary.readyOrDraftCount}",
                            accentColor = CreatorColors.IndigoDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Platform-Wise Script Count & Sent Tracker
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Scripts by Platform",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.TextPrimary
                    )

                    if (summary.platformBreakdown.isEmpty()) {
                        Text(
                            text = "No scripts found for this filter yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreatorColors.TextSecondary
                        )
                    } else {
                        summary.platformBreakdown.forEach { stat ->
                            val ratio = if (stat.totalCount == 0) 0f
                            else (stat.sentCount.toFloat() / stat.totalCount).coerceIn(0f, 1f)
                            val pct = (ratio * 100f).toInt().coerceIn(0, 100)
                            val pColor = CreatorColors.platformColor(stat.platform)
                            val pending = (stat.totalCount - stat.sentCount).coerceAtLeast(0)

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CreatorColors.ChipSurface,
                                border = BorderStroke(1.dp, pColor.copy(alpha = 0.28f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(pColor)
                                            )
                                            Text(
                                                text = stat.platform.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CreatorColors.TextPrimary
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = pColor.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "$pct% Sent",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = pColor,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Total: ${stat.totalCount}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CreatorColors.TextPrimary
                                        )
                                        Text(
                                            text = "Sent: ${stat.sentCount}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = CreatorColors.MintGreen
                                        )
                                        Text(
                                            text = "Pending: $pending",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CreatorColors.TextSecondary
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(CreatorColors.PipelineInactive)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(
                                                    if (stat.sentCount > 0) ratio.coerceAtLeast(0.05f) else 0f
                                                )
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(pColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Extra Creator Insight: Top Category & Ready Scripts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrackInsightTile(
                    label = "Top Category",
                    value = summary.topCategoryLabel?.let { "$it (${summary.topCategoryCount})" } ?: "—",
                    accentColor = CreatorColors.IndigoDeep,
                    modifier = Modifier.weight(1f)
                )
                TrackInsightTile(
                    label = "Ready to Schedule",
                    value = "${summary.readyToScheduleCount}",
                    accentColor = CreatorColors.AmberGold,
                    modifier = Modifier.weight(1f)
                )
            }

            // Ready-to-Schedule Nudge
            if (state.unscheduledReadyScripts.isNotEmpty()) {
                val firstReady = state.unscheduledReadyScripts.first()
                Surface(
                    onClick = { onOpenReadyScript(firstReady.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = CreatorColors.CheckInCardBg,
                    border = BorderStroke(1.dp, CreatorColors.AmberGold.copy(alpha = 0.5f))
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
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${state.unscheduledReadyScripts.size} Ready script(s) have no date",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.AmberGold
                            )
                            Text(
                                text = "Tap to schedule \"${firstReady.title.ifBlank { "Untitled Script" }}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreatorColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Plan >",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.AmberGold
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatorColors.ButtonPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TrackInsightTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CreatorColors.ChipSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CreatorColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalendarPlatformPill(
    label: String,
    selected: Boolean,
    useGradient: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .then(
                when {
                    selected && useGradient -> Modifier.background(
                        Brush.horizontalGradient(
                            listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                        )
                    )
                    selected -> Modifier
                        .background(CreatorColors.IndigoPrimary.copy(alpha = 0.14f))
                        .border(1.dp, CreatorColors.IndigoPrimary, shape)
                    else -> Modifier
                        .background(CreatorColors.GlassSurface)
                        .border(1.dp, CreatorColors.GlassBorder, shape)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                selected && useGradient -> Color.White
                selected -> CreatorColors.IndigoDeep
                else -> CreatorColors.TextSecondary
            }
        )
    }
}

@Composable
private fun MonthlyCalendarCard(
    year: Int,
    month: Int,
    selectedDay: Int,
    scriptsByDayKey: Map<Int, List<Script>>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (Int) -> Unit
) {
    val daysInMonth = PlatformTime.daysInMonth(year, month)
    val firstDow = PlatformTime.firstDayOfWeekOfMonth(year, month)
    val todayParts = PlatformTime.toDateParts(PlatformTime.currentTimeMillis())

    Card(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(
                        CreatorIcons.ChevronLeft,
                        contentDescription = "Previous Month",
                        tint = CreatorColors.TextSecondary
                    )
                }
                Text(
                    text = DateFormatter.formatMonthYear(year, month),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        CreatorIcons.ChevronRight,
                        contentDescription = "Next Month",
                        tint = CreatorColors.TextSecondary
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val leadingEmpty = firstDow - 1
            val totalCells = leadingEmpty + daysInMonth
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - leadingEmpty + 1
                            if (dayNum in 1..daysInMonth) {
                                val dayKey = year * 10000 + month * 100 + dayNum
                                val todayKey = todayParts.year * 10000 + todayParts.month * 100 + todayParts.day
                                val dayScripts = scriptsByDayKey[dayKey].orEmpty()
                                val isSelected = dayNum == selectedDay
                                val isToday = dayKey == todayKey
                                val hasMissed = dayKey < todayKey && dayScripts.any { !it.isSentOrUsed }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectDay(dayNum) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    when {
                                                        isSelected -> Modifier.background(
                                                            Brush.linearGradient(
                                                                listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                                            )
                                                        )
                                                        isToday -> Modifier
                                                            .background(CreatorColors.IndigoPrimary.copy(alpha = 0.16f))
                                                            .border(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.6f), CircleShape)
                                                        hasMissed -> Modifier
                                                            .background(CreatorColors.DangerRed.copy(alpha = 0.15f))
                                                            .border(1.dp, CreatorColors.DangerRed.copy(alpha = 0.4f), CircleShape)
                                                        else -> Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday || hasMissed) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> Color.White
                                                    isToday -> CreatorColors.IndigoDeep
                                                    hasMissed -> CreatorColors.DangerRed
                                                    else -> CreatorColors.TextPrimary
                                                }
                                            )
                                        }
                                        if (dayScripts.isNotEmpty()) {
                                            Spacer(Modifier.height(2.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                dayScripts.take(3).forEach { script ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(CreatorColors.platformColor(script.platform))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduledScriptCard(
    script: Script,
    isMissed: Boolean,
    showFullDate: Boolean,
    onClick: () -> Unit,
    onToggleReminder: () -> Unit,
    onToggleSentUsed: () -> Unit,
    onReschedule: () -> Unit = onClick
) {
    val statusColor = CreatorColors.statusColor(script.status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isMissed) CreatorColors.MissedCardBg else CreatorColors.GlassSurface
        ),
        border = BorderStroke(
            if (isMissed) 1.2.dp else 1.dp,
            if (isMissed) CreatorColors.DangerRed.copy(alpha = 0.55f)
            else CreatorColors.GlassBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = if (isMissed) 0.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlatformBadge(script.platform)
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
                        if (!isMissed) {
                            SentStatusBadge(script = script, compact = true)
                        }
                        if (isMissed) {
                            Surface(
                                color = CreatorColors.DangerRed.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, CreatorColors.DangerRed.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Missed",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CreatorColors.DangerRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (script.reminderSentAtMillis != null && !script.isSentOrUsed) {
                            Surface(
                                color = CreatorColors.SkyBlue.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, CreatorColors.SkyBlue.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "Reminder Sent",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreatorColors.SkyBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = script.title.ifBlank { "Untitled Script" },
                        style = MaterialTheme.typography.titleMedium,
                        color = CreatorColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        script.publishingDateMillis?.let { millis ->
                            Text(
                                text = if (showFullDate) {
                                    "${DateFormatter.formatDate(millis)} • ${DateFormatter.formatTime12Hour(millis)}"
                                } else {
                                    DateFormatter.formatTime12Hour(millis)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isMissed) CreatorColors.DangerRed else CreatorColors.TextMuted
                            )
                        }

                        if (script.editorName.isNotBlank()) {
                            Surface(
                                color = CreatorColors.ChipSurface,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = CreatorIcons.Person,
                                        contentDescription = null,
                                        tint = CreatorColors.IndigoPrimary,
                                        modifier = Modifier.size(12.dp)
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

                if (!isMissed) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onToggleSentUsed,
                            shape = RoundedCornerShape(999.dp),
                            color = if (script.sentAtMillis != null) {
                                CreatorColors.MintGreen.copy(alpha = 0.14f)
                            } else {
                                CreatorColors.SpotlightStart
                            },
                            border = BorderStroke(
                                1.dp,
                                if (script.sentAtMillis != null) {
                                    CreatorColors.MintGreen.copy(alpha = 0.4f)
                                } else {
                                    CreatorColors.IndigoPrimary.copy(alpha = 0.25f)
                                }
                            )
                        ) {
                            Text(
                                text = if (script.sentAtMillis != null) "✓ Sent" else "Mark Sent",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (script.sentAtMillis != null) CreatorColors.MintGreen else CreatorColors.IndigoDeep,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        if (!script.isSentOrUsed) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.Bell,
                                    contentDescription = null,
                                    tint = if (script.reminderEnabled) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Switch(
                                    checked = script.reminderEnabled,
                                    onCheckedChange = { onToggleReminder() },
                                    colors = creatorSwitchColors()
                                )
                            }
                        }
                    }
                }
            }

            if (isMissed) {
                HorizontalDivider(color = CreatorColors.GlassBorder.copy(alpha = 0.65f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleSentUsed,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CreatorColors.MintGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Yes, Sent",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onReschedule,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CreatorColors.GlassSurface,
                            contentColor = CreatorColors.TextPrimary
                        ),
                        border = BorderStroke(1.dp, CreatorColors.AmberGold.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Text(
                            text = "Reschedule",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreatorColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickRescheduleBottomSheet(
    script: Script,
    onRescheduleTo: (Long?) -> Unit,
    onOpenFullEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val now = PlatformTime.currentTimeMillis()
    val twoHoursLater = now + 2L * 60L * 60L * 1000L
    val tomorrowParts = PlatformTime.toDateParts(now + 24L * 60L * 60L * 1000L)
    val tomorrowMillis = PlatformTime.toEpochMillis(tomorrowParts.year, tomorrowParts.month, tomorrowParts.day, 10, 0)
    val nextWeekParts = PlatformTime.toDateParts(now + 7L * 24L * 60L * 60L * 1000L)
    val nextWeekMillis = PlatformTime.toEpochMillis(nextWeekParts.year, nextWeekParts.month, nextWeekParts.day, 10, 0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreatorColors.ObsidianBg,
        contentColor = CreatorColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Reschedule Missed Script",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CreatorColors.TextPrimary
            )
            Text(
                text = script.title.ifBlank { "Untitled Script" },
                style = MaterialTheme.typography.bodyMedium,
                color = CreatorColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(2.dp))

            val options = listOf(
                Triple("Today (+2 hrs)", "${DateFormatter.formatDate(twoHoursLater)} • ${DateFormatter.formatTime12Hour(twoHoursLater)}", twoHoursLater),
                Triple("Tomorrow (10:00 AM)", DateFormatter.formatDate(tomorrowMillis), tomorrowMillis),
                Triple("Next Week (+7 Days)", "${DateFormatter.formatDate(nextWeekMillis)} • 10:00 AM", nextWeekMillis),
                Triple("Clear Schedule Date", "Remove date and keep script in library", null)
            )

            options.forEach { (title, sub, targetMillis) ->
                Surface(
                    onClick = { onRescheduleTo(targetMillis) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CreatorColors.GlassSurface,
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.TextPrimary
                            )
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = CreatorColors.TextSecondary
                            )
                        }
                        Text(
                            text = "Set →",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.IndigoPrimary
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenFullEditor,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Text(
                    text = "Pick Custom Date & Time in Editor",
                    color = CreatorColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
