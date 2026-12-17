package com.contentflow.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.contentflow.app.ui.theme.CreatorColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CalendarScreen(
    onOpenScript: (String) -> Unit,
    onCreateScriptForDate: (Long) -> Unit,
    viewModel: CalendarViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CreatorColors.ScreenBgTop, CreatorColors.ObsidianBg)
                )
            ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Header + Summary Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
        }

        // 2. Platform Pills (All | Instagram | YouTube)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalendarPlatformPill(
                    label = "All",
                    selected = state.selectedPlatform == null,
                    useGradient = true,
                    onClick = { viewModel.selectPlatform(null) }
                )
                CalendarPlatformPill(
                    label = "Instagram",
                    selected = state.selectedPlatform == PlatformType.INSTAGRAM,
                    onClick = {
                        viewModel.selectPlatform(
                            if (state.selectedPlatform == PlatformType.INSTAGRAM) null else PlatformType.INSTAGRAM
                        )
                    }
                )
                CalendarPlatformPill(
                    label = "YouTube",
                    selected = state.selectedPlatform == PlatformType.YOUTUBE,
                    onClick = {
                        viewModel.selectPlatform(
                            if (state.selectedPlatform == PlatformType.YOUTUBE) null else PlatformType.YOUTUBE
                        )
                    }
                )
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
                    val tabs = listOf(
                        "Day (${state.selectedDayScripts.size})",
                        "Upcoming (${state.upcomingScripts.size})",
                        "Missed (${state.missedScripts.size})"
                    )
                    tabs.forEachIndexed { index, title ->
                        val selected = state.activeTab == index
                        val isMissedTab = index == 2 && state.missedScripts.isNotEmpty()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) CreatorColors.GlassElevated
                                    else Color.Transparent
                                )
                                .clickable { viewModel.selectTab(index) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isMissedTab -> CreatorColors.CoralAccent
                                    selected -> CreatorColors.TextPrimary
                                    else -> CreatorColors.TextSecondary
                                },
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
                    Text(
                        text = when (state.activeTab) {
                            0 -> "No content planned for ${DateFormatter.formatDate(state.selectedDateMillis)}."
                            1 -> "No upcoming scheduled content."
                            else -> "Great job! No missed content."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(activeList, key = { "${state.activeTab}_${it.id}" }) { script ->
                ScheduledScriptCard(
                    script = script,
                    isMissed = state.activeTab == 2,
                    showFullDate = state.activeTab != 0,
                    onClick = { onOpenScript(script.id) },
                    onToggleReminder = { viewModel.toggleReminder(script) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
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
                                val dayScripts = scriptsByDayKey[dayKey].orEmpty()
                                val isSelected = dayNum == selectedDay
                                val isToday = year == todayParts.year && month == todayParts.month && dayNum == todayParts.day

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
                                                        else -> Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> Color.White
                                                    isToday -> CreatorColors.IndigoDeep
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

@Composable
private fun ScheduledScriptCard(
    script: Script,
    isMissed: Boolean,
    showFullDate: Boolean,
    onClick: () -> Unit,
    onToggleReminder: () -> Unit
) {
    val statusColor = CreatorColors.statusColor(script.status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(
            1.dp,
            if (isMissed) CreatorColors.DangerRed.copy(alpha = 0.5f)
            else CreatorColors.GlassBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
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

            if (script.status != ScriptStatus.PUBLISHED) {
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
                        onCheckedChange = { onToggleReminder() }
                    )
                }
            }
        }
    }
}
