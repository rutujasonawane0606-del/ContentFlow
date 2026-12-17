package com.contentflow.app.ui.scripts

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.ui.components.ConfirmDeleteDialog
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptsScreen(
    initialStatusFilter: ScriptStatus?,
    onCreateNewScript: () -> Unit,
    onOpenScript: (String) -> Unit,
    viewModel: ScriptsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var scriptToDelete by remember { mutableStateOf<Script?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var snackbarJob by remember { mutableStateOf<Job?>(null) }

    fun showTimedSnackbar(message: String) {
        snackbarJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarJob = scope.launch {
            val showJob = launch {
                snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "OK",
                    duration = SnackbarDuration.Indefinite
                )
            }
            delay(3500L)
            snackbarHostState.currentSnackbarData?.dismiss()
            showJob.cancel()
        }
    }

    val hasActiveSheetFilter = state.selectedCategory != null ||
        state.selectedStatus != null ||
        state.selectedPlatform != null ||
        state.favoritesOnly

    LaunchedEffect(initialStatusFilter) {
        if (initialStatusFilter != null) {
            viewModel.selectStatus(initialStatusFilter)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    containerColor = CreatorColors.SnackbarSurface,
                    contentColor = Color.White,
                    action = {
                        data.visuals.actionLabel?.let { actionText ->
                            TextButton(onClick = { data.dismiss() }) {
                                Text(actionText, color = CreatorColors.MintGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Check,
                            contentDescription = null,
                            tint = CreatorColors.MintGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(data.visuals.message, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(CreatorColors.ScreenBgTop, CreatorColors.ObsidianBg)
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Clean Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Scripts",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CreatorColors.TextPrimary
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = CreatorColors.GlassSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Text(
                                text = "${state.scripts.size} scripts",
                                style = MaterialTheme.typography.labelMedium,
                                color = CreatorColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Box {
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { showFilterSheet = true },
                                color = CreatorColors.GlassSurface,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasActiveSheetFilter) CreatorColors.IndigoPrimary
                                    else CreatorColors.GlassBorder
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = CreatorIcons.FilterSliders,
                                        contentDescription = "All Filters",
                                        tint = CreatorColors.TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (hasActiveSheetFilter) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CreatorColors.CoralAccent)
                                )
                            }
                        }
                    }
                }

                // 2. Search Bar + Favorites Star Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = "Search scripts, editor, #tags...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = CreatorIcons.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CreatorColors.GlassSurface,
                            unfocusedContainerColor = CreatorColors.GlassSurface,
                            focusedBorderColor = CreatorColors.IndigoPrimary,
                            unfocusedBorderColor = CreatorColors.GlassBorder
                        )
                    )

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.toggleFavoritesOnly() },
                        color = if (state.favoritesOnly) CreatorColors.AmberGold.copy(alpha = 0.16f)
                        else CreatorColors.GlassSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.favoritesOnly) CreatorColors.AmberGold.copy(alpha = 0.6f)
                            else CreatorColors.GlassBorder
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.favoritesOnly) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                                contentDescription = "Favorites Filter",
                                tint = if (state.favoritesOnly) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 3. Single Compact Quick-Filter Pill Row
                val isAllSelected = state.selectedPlatform == null &&
                    state.selectedStatus == null &&
                    state.selectedCategory == null

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        QuickPill(
                            label = "All",
                            selected = isAllSelected,
                            useGradient = true,
                            onClick = {
                                viewModel.selectPlatform(null)
                                viewModel.selectStatus(null)
                                viewModel.selectCategory(null)
                            }
                        )
                    }
                    item {
                        QuickPill(
                            label = "Instagram",
                            selected = state.selectedPlatform == PlatformType.INSTAGRAM,
                            onClick = {
                                viewModel.selectPlatform(
                                    if (state.selectedPlatform == PlatformType.INSTAGRAM) null else PlatformType.INSTAGRAM
                                )
                            }
                        )
                    }
                    item {
                        QuickPill(
                            label = "YouTube",
                            selected = state.selectedPlatform == PlatformType.YOUTUBE,
                            onClick = {
                                viewModel.selectPlatform(
                                    if (state.selectedPlatform == PlatformType.YOUTUBE) null else PlatformType.YOUTUBE
                                )
                            }
                        )
                    }
                    items(
                        listOf(
                            ScriptStatus.READY_TO_RECORD,
                            ScriptStatus.EDITING,
                            ScriptStatus.DRAFT,
                            ScriptStatus.PUBLISHED
                        )
                    ) { status ->
                        QuickPill(
                            label = status.shortLabel,
                            selected = state.selectedStatus == status,
                            onClick = {
                                viewModel.selectStatus(
                                    if (state.selectedStatus == status) null else status
                                )
                            }
                        )
                    }
                }
            }

            // 4. Spacious Dark Glass Script Cards
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.scripts.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onCreateNewScript),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No matching scripts found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreatorColors.TextPrimary
                                )
                                Text(
                                    text = "Clear filters or tap + below to create a new script.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.scripts, key = { it.id }) { script ->
                        GlassScriptCard(
                            script = script,
                            onClick = { onOpenScript(script.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(script.id) },
                            onDuplicate = {
                                viewModel.duplicateScript(script.id) {
                                    showTimedSnackbar("Script duplicated as Draft")
                                }
                            },
                            onDelete = { scriptToDelete = script }
                        )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = CreatorColors.GlassSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter Scripts",
                        style = MaterialTheme.typography.titleLarge,
                        color = CreatorColors.TextPrimary
                    )
                    TextButton(onClick = {
                        viewModel.clearAllFilters()
                        showFilterSheet = false
                    }) {
                        Text("Reset All", color = CreatorColors.CoralAccent)
                    }
                }

                Text("Category", style = MaterialTheme.typography.titleMedium, color = CreatorColors.TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { viewModel.selectCategory(null) },
                        label = { Text("All") }
                    )
                    ScriptCategory.entries.forEach { category ->
                        FilterChip(
                            selected = state.selectedCategory == category,
                            onClick = {
                                viewModel.selectCategory(
                                    if (state.selectedCategory == category) null else category
                                )
                            },
                            label = { Text(category.label) }
                        )
                    }
                }

                Text("Workflow Stage (1–7)", style = MaterialTheme.typography.titleMedium, color = CreatorColors.TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.selectedStatus == null,
                        onClick = { viewModel.selectStatus(null) },
                        label = { Text("All Stages") }
                    )
                    ScriptStatus.entries.forEach { status ->
                        FilterChip(
                            selected = state.selectedStatus == status,
                            onClick = {
                                viewModel.selectStatus(
                                    if (state.selectedStatus == status) null else status
                                )
                            },
                            label = { Text("${status.stepNumber}. ${status.label}") }
                        )
                    }
                }

                Text("Platform", style = MaterialTheme.typography.titleMedium, color = CreatorColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.selectedPlatform == null,
                        onClick = { viewModel.selectPlatform(null) },
                        label = { Text("All") }
                    )
                    PlatformType.entries.forEach { platform ->
                        FilterChip(
                            selected = state.selectedPlatform == platform,
                            onClick = {
                                viewModel.selectPlatform(
                                    if (state.selectedPlatform == platform) null else platform
                                )
                            },
                            label = { Text(platform.shortLabel) }
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
            }
        }
    }

    scriptToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Script?",
            message = "Are you sure you want to delete '${target.title.ifBlank { "Untitled Script" }}'?",
            onConfirm = {
                viewModel.deleteScript(target.id)
                scriptToDelete = null
                showTimedSnackbar("Script deleted")
            },
            onDismiss = { scriptToDelete = null }
        )
    }
}

@Composable
private fun QuickPill(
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
                    selected -> Modifier.background(CreatorColors.IndigoPrimary.copy(alpha = 0.14f))
                    else -> Modifier.background(CreatorColors.GlassSurface)
                }
            )
            .clickable(onClick = onClick)
            .then(
                if (selected && useGradient) {
                    Modifier
                } else {
                    val borderColor = if (selected) CreatorColors.IndigoPrimary else CreatorColors.GlassBorder
                    Modifier.border(1.dp, borderColor, shape)
                }
            )
            .padding(horizontal = 15.dp, vertical = 8.dp),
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
private fun GlassScriptCard(
    script: Script,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = CreatorColors.statusColor(script.status)
    val todayStart = remember { PlatformTime.startOfTodayMillis() }
    val isMissed = script.publishingDateMillis != null &&
        script.publishingDateMillis < todayStart &&
        script.status != ScriptStatus.PUBLISHED

    var menuExpanded by remember { mutableStateOf(false) }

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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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

                    if (isMissed) {
                        Surface(
                            color = CreatorColors.DangerRed.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Missed",
                                color = CreatorColors.DangerRed,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (script.isFavorite) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (script.isFavorite) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = script.title.ifBlank { "Untitled Script" },
                    style = MaterialTheme.typography.titleMedium,
                    color = CreatorColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val preview = script.description.ifBlank {
                    script.body.replace("\n", " ").trim()
                }
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(script.category.label)
                            if (script.wordCount > 0) append(" • ${script.wordCount} words")
                            script.publishingDateMillis?.let {
                                append(" • ${DateFormatter.formatDate(it)}")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = CreatorColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (script.editorName.isNotBlank()) {
                        Surface(
                            color = CreatorColors.ChipSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Text(
                                text = script.editorName,
                                style = MaterialTheme.typography.labelMedium,
                                color = CreatorColors.TextPrimary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.MoreHoriz,
                            contentDescription = "Script Actions",
                            tint = CreatorColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Script") },
                            onClick = {
                                menuExpanded = false
                                onClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate Script") },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = CreatorColors.DangerRed) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
