package com.contentflow.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.ui.theme.CreatorColors

@Composable
fun StatusBadge(
    status: ScriptStatus,
    modifier: Modifier = Modifier
) {
    val color = CreatorColors.statusColor(status)
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = "${status.stepNumber}. ${status.label}",
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PlatformBadge(
    platform: PlatformType,
    modifier: Modifier = Modifier
) {
    val color = CreatorColors.platformColor(platform)
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = platform.label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SentStatusBadge(
    script: Script,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showPending: Boolean = false
) {
    val sentAt = script.sentAtMillis
    val label = when {
        sentAt != null -> if (compact) {
            "✓ Sent • ${DateFormatter.formatDate(sentAt)}"
        } else {
            "✓ Sent • ${DateFormatter.formatDate(sentAt)} (${DateFormatter.formatTime12Hour(sentAt)})"
        }
        script.status == ScriptStatus.PUBLISHED -> "✓ Published"
        showPending -> "⏳ Not Sent Yet"
        else -> null
    } ?: return

    val isDone = script.isSentOrUsed
    val badgeColor = if (isDone) CreatorColors.MintGreen else CreatorColors.AmberGold
    Surface(
        modifier = modifier,
        color = badgeColor.copy(alpha = 0.13f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            color = badgeColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlatformSelector(
    selectedPlatform: PlatformType,
    onPlatformSelected: (PlatformType) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var isCustomExpanded by remember {
        mutableStateOf(
            selectedPlatform == PlatformType.OTHER || !PlatformType.isPreset(selectedPlatform)
        )
    }
    var customText by remember {
        mutableStateOf(
            if (selectedPlatform != PlatformType.OTHER && !PlatformType.isPreset(selectedPlatform)) {
                selectedPlatform.label
            } else {
                ""
            }
        )
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = CreatorColors.GlassSurface,
        labelColor = CreatorColors.TextSecondary,
        selectedContainerColor = CreatorColors.SpotlightStart,
        selectedLabelColor = CreatorColors.IndigoDeep
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = CreatorColors.GlassBorder,
        selectedBorderColor = CreatorColors.IndigoPrimary
    )

    val otherSelected = isCustomExpanded || selectedPlatform == PlatformType.OTHER || !PlatformType.isPreset(selectedPlatform)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (compact) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PlatformType.entries) { preset ->
                    FilterChip(
                        selected = !otherSelected && selectedPlatform == preset,
                        onClick = {
                            isCustomExpanded = false
                            onPlatformSelected(preset)
                        },
                        colors = chipColors,
                        border = chipBorder,
                        label = { Text(preset.label, fontWeight = FontWeight.Medium) }
                    )
                }
                item {
                    FilterChip(
                        selected = otherSelected,
                        onClick = {
                            isCustomExpanded = true
                            onPlatformSelected(
                                if (customText.isNotBlank()) PlatformType.custom(customText)
                                else PlatformType.OTHER
                            )
                        },
                        colors = chipColors,
                        border = chipBorder,
                        label = { Text("Other", fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlatformType.entries.forEach { preset ->
                    FilterChip(
                        selected = !otherSelected && selectedPlatform == preset,
                        onClick = {
                            isCustomExpanded = false
                            onPlatformSelected(preset)
                        },
                        colors = chipColors,
                        border = chipBorder,
                        label = { Text(preset.label, fontWeight = FontWeight.Medium) }
                    )
                }
                FilterChip(
                    selected = otherSelected,
                    onClick = {
                        isCustomExpanded = true
                        onPlatformSelected(
                            if (customText.isNotBlank()) PlatformType.custom(customText)
                            else PlatformType.OTHER
                        )
                    },
                    colors = chipColors,
                    border = chipBorder,
                    label = { Text("Other", fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        if (otherSelected) {
            OutlinedTextField(
                value = customText,
                onValueChange = { value ->
                    customText = value
                    onPlatformSelected(
                        if (value.isNotBlank()) PlatformType.custom(value) else PlatformType.OTHER
                    )
                },
                label = { Text("Custom Platform Name (Optional)") },
                placeholder = { Text("उदा. Moj, WhatsApp, Spotify (किंवा Other ठेवा)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CreatorColors.GlassSurface,
                    unfocusedContainerColor = CreatorColors.GlassSurface,
                    focusedBorderColor = CreatorColors.InputFocusOutline,
                    unfocusedBorderColor = CreatorColors.GlassBorder,
                    focusedLabelColor = CreatorColors.InputFocusOutline,
                    cursorColor = CreatorColors.InputFocusOutline
                )
            )
        }
    }
}

@Composable
fun StatCard(
    title: String,
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ScriptSummaryCard(
    script: Script,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val todayStart = remember { PlatformTime.startOfTodayMillis() }
    val isMissed = script.publishingDateMillis != null &&
        script.publishingDateMillis < todayStart &&
        script.status != ScriptStatus.PUBLISHED

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isMissed) CreatorColors.DangerRed.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformBadge(platform = script.platform)
                    StatusBadge(status = script.status)
                    if (isMissed) {
                        Surface(
                            color = CreatorColors.DangerRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Missed",
                                color = CreatorColors.DangerRed,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (script.isFavorite) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                            contentDescription = "Favorite",
                            tint = if (script.isFavorite) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                text = script.title.ifBlank { "Untitled Script" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (script.description.isNotBlank()) {
                Text(
                    text = script.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = buildString {
                            append(script.category.label)
                            if (script.wordCount > 0) append(" • ${script.wordCount} words")
                            if (script.publishingDateMillis != null) {
                                append(" • ${DateFormatter.formatDate(script.publishingDateMillis)}")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (script.editorName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = CreatorIcons.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Editor: ${script.editorName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (onDuplicate != null || onDelete != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (onDuplicate != null) {
                            IconButton(
                                onClick = onDuplicate,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.Copy,
                                    contentDescription = "Duplicate Script",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.Delete,
                                    contentDescription = "Delete Script",
                                    tint = CreatorColors.DangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = CreatorColors.DangerRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SimpleDatePickerDialog(
    initialDateMillis: Long?,
    onDateSelected: (Long) -> Unit,
    onClearDate: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val baseParts = PlatformTime.toDateParts(initialDateMillis ?: PlatformTime.currentTimeMillis())
    var displayYear by remember { mutableStateOf(baseParts.year) }
    var displayMonth by remember { mutableStateOf(baseParts.month) }
    var selectedDay by remember { mutableStateOf(baseParts.day) }

    val daysInMonth = PlatformTime.daysInMonth(displayYear, displayMonth)
    val firstDow = PlatformTime.firstDayOfWeekOfMonth(displayYear, displayMonth) // 1..7

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (displayMonth == 1) {
                        displayMonth = 12
                        displayYear -= 1
                    } else {
                        displayMonth -= 1
                    }
                    selectedDay = selectedDay.coerceAtMost(PlatformTime.daysInMonth(displayYear, displayMonth))
                }) {
                    Icon(CreatorIcons.ChevronLeft, contentDescription = "Previous Month")
                }
                Text(
                    text = DateFormatter.formatMonthYear(displayYear, displayMonth),
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = {
                    if (displayMonth == 12) {
                        displayMonth = 1
                        displayYear += 1
                    } else {
                        displayMonth += 1
                    }
                    selectedDay = selectedDay.coerceAtMost(PlatformTime.daysInMonth(displayYear, displayMonth))
                }) {
                    Icon(CreatorIcons.ChevronRight, contentDescription = "Next Month")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(
                            text = d,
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
                                    val isSelected = dayNum == selectedDay
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable { selectedDay = dayNum },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val existingHour = initialDateMillis?.let { PlatformTime.toDateParts(it).hour } ?: 9
                val existingMinute = initialDateMillis?.let { PlatformTime.toDateParts(it).minute } ?: 0
                onDateSelected(
                    PlatformTime.toEpochMillis(displayYear, displayMonth, selectedDay, existingHour, existingMinute)
                )
            }) {
                Text("Select", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (onClearDate != null) {
                    TextButton(onClick = onClearDate) {
                        Text("Clear", color = CreatorColors.DangerRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SimpleTimePickerDialog(
    initialMillis: Long?,
    onTimeSelected: (hour24: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val baseParts = PlatformTime.toDateParts(initialMillis ?: PlatformTime.currentTimeMillis())
    val initialIsPm = baseParts.hour >= 12
    val initialHour12 = when {
        baseParts.hour == 0 -> 12
        baseParts.hour > 12 -> baseParts.hour - 12
        else -> baseParts.hour
    }

    var hour12 by remember { mutableStateOf(initialHour12) }
    var minute by remember { mutableStateOf(baseParts.minute) }
    var isPm by remember { mutableStateOf(initialIsPm) }

    val formattedTime = "${hour12.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')} ${if (isPm) "PM" else "AM"}"
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreatorColors.ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Soft Pastel Header Banner + Live Selected Time Badge
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.28f)),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(CreatorColors.SpotlightStart, CreatorColors.SpotlightEnd)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CreatorIcons.Bell,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Reminder Time",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.TextPrimary
                            )
                            Text(
                                text = "Pick when to get notified",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreatorColors.TextSecondary
                            )
                        }
                    }

                    Surface(
                        color = CreatorColors.IndigoPrimary,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Quick 1-Tap Creator Schedule Times
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quick Presets",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CreatorColors.TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickTimes = listOf(
                        Triple(9, 0, false) to "9:00 AM",
                        Triple(12, 0, true) to "12:00 PM",
                        Triple(5, 0, true) to "5:00 PM",
                        Triple(7, 0, true) to "7:00 PM",
                        Triple(9, 0, true) to "9:00 PM"
                    )
                    quickTimes.forEach { (triple, label) ->
                        val active = hour12 == triple.first && minute == triple.second && isPm == triple.third
                        FilterChip(
                            selected = active,
                            onClick = {
                                hour12 = triple.first
                                minute = triple.second
                                isPm = triple.third
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CreatorColors.GlassSurface,
                                labelColor = CreatorColors.TextSecondary,
                                selectedContainerColor = CreatorColors.SpotlightStart,
                                selectedLabelColor = CreatorColors.IndigoDeep
                            ),
                            label = { Text(label, fontWeight = FontWeight.Medium) }
                        )
                    }
                }
            }

            // Sleek Interactive Time Dial Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CreatorColors.GlassSurface,
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TimeStepperColumn(
                            value = hour12.toString().padStart(2, '0'),
                            label = "HOUR",
                            onIncrement = { hour12 = if (hour12 == 12) 1 else hour12 + 1 },
                            onDecrement = { hour12 = if (hour12 == 1) 12 else hour12 - 1 }
                        )

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.IndigoPrimary
                        )

                        TimeStepperColumn(
                            value = minute.toString().padStart(2, '0'),
                            label = "MIN",
                            onIncrement = { minute = (minute + 5) % 60 },
                            onDecrement = { minute = if (minute < 5) (60 + minute - 5) else minute - 5 }
                        )

                        // Sleek AM / PM Switcher
                        Surface(
                            color = CreatorColors.ChipSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(false to "AM", true to "PM").forEach { (pmValue, label) ->
                                    val selected = isPm == pmValue
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .then(
                                                if (selected) {
                                                    Modifier.background(
                                                        Brush.linearGradient(
                                                            listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                                        )
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { isPm = pmValue }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else CreatorColors.TextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons (Equal Width & Height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        text = "Cancel",
                        color = CreatorColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        val hour24 = when {
                            !isPm && hour12 == 12 -> 0
                            isPm && hour12 == 12 -> 12
                            isPm -> hour12 + 12
                            else -> hour12
                        }
                        onTimeSelected(hour24, minute)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreatorColors.ButtonPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        text = "Set $formattedTime",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    value: String,
    label: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable(onClick = onIncrement),
            color = CreatorColors.SpotlightStart,
            shape = CircleShape,
            border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.25f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.IndigoDeep
                )
            }
        }

        Surface(
            color = CreatorColors.GlassElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = CreatorColors.TextMuted
                )
            }
        }

        Surface(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable(onClick = onDecrement),
            color = CreatorColors.SpotlightStart,
            shape = CircleShape,
            border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.25f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.IndigoDeep
                )
            }
        }
    }
}
