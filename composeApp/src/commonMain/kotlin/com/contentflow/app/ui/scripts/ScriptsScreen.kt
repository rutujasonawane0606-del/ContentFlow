package com.contentflow.app.ui.scripts

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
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
import com.contentflow.app.ui.components.SentStatusBadge
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptsScreen(
    initialStatusFilter: ScriptStatus?,
    initialSentOnly: Boolean = false,
    onCreateNewScript: () -> Unit,
    onOpenScript: (String) -> Unit,
    onEditScript: (String) -> Unit = onOpenScript,
    onRecordScript: (String) -> Unit = {},
    viewModel: ScriptsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var scriptToDelete by remember { mutableStateOf<Script?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var snackbarJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(
        state.sortOption,
        state.sentFilter,
        state.selectedCategory,
        state.selectedStatus,
        state.selectedPlatform,
        state.favoritesOnly,
        state.searchQuery
    ) {
        if (state.scripts.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    fun showTimedSnackbar(
        message: String,
        actionLabel: String = "OK",
        durationMs: Long = 3500L,
        onAction: (() -> Unit)? = null
    ) {
        snackbarJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarJob = scope.launch {
            val showJob = launch {
                val res = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = SnackbarDuration.Indefinite
                )
                if (res == SnackbarResult.ActionPerformed) {
                    onAction?.invoke()
                }
            }
            delay(durationMs)
            snackbarHostState.currentSnackbarData?.dismiss()
            showJob.cancel()
        }
    }

    val hasActiveSheetFilter = state.selectedCategory != null ||
        state.selectedStatus != null ||
        state.selectedPlatform != null ||
        state.favoritesOnly

    LaunchedEffect(initialStatusFilter, initialSentOnly) {
        if (initialStatusFilter != null) {
            viewModel.selectStatus(initialStatusFilter)
        }
        if (initialSentOnly) {
            viewModel.selectSentFilter(SentFilter.SENT_USED)
        }
    }

    val fabPulseTransition = rememberInfiniteTransition(label = "newScriptFabPulse")
    val fabScale by fabPulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "newScriptFabScale"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .scale(fabScale)
                    .size(56.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = CreatorColors.BrandLogoStart,
                        spotColor = CreatorColors.BrandLogoEnd
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(CreatorColors.BrandLogoStart, CreatorColors.BrandLogoEnd)
                        )
                    )
                    .clickable(onClick = onCreateNewScript),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CreatorIcons.Add,
                    contentDescription = "New Script",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    containerColor = CreatorColors.SnackbarSurface,
                    contentColor = Color.White,
                    action = {
                        data.visuals.actionLabel?.let { actionText ->
                            TextButton(onClick = { data.performAction() }) {
                                Text(
                                    text = actionText,
                                    color = if (actionText.equals("Undo", ignoreCase = true)) {
                                        CreatorColors.AmberGold
                                    } else {
                                        CreatorColors.MintGreen
                                    },
                                    fontWeight = FontWeight.Bold
                                )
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
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Box {
                            Surface(
                                onClick = { showFilterSheet = true },
                                modifier = Modifier.size(40.dp),
                                color = CreatorColors.GlassSurface,
                                shape = RoundedCornerShape(12.dp),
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
                                        .padding(3.dp)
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
                            focusedBorderColor = CreatorColors.InputFocusOutline,
                            unfocusedBorderColor = CreatorColors.GlassBorder,
                            cursorColor = CreatorColors.InputFocusOutline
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
                    state.selectedCategory == null &&
                    state.sentFilter == SentFilter.ALL

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuickPill(
                        label = "Sort: ${state.sortOption.shortLabel} ▾",
                        selected = state.sortOption != ScriptSort.UPDATED_DESC,
                        useGradient = false,
                        onClick = { showSortMenu = true }
                    )
                    QuickPill(
                        label = "All",
                        selected = isAllSelected,
                        useGradient = true,
                        onClick = {
                            viewModel.selectPlatform(null)
                            viewModel.selectStatus(null)
                            viewModel.selectCategory(null)
                            viewModel.selectSentFilter(SentFilter.ALL)
                        }
                    )
                    QuickPill(
                        label = SentFilter.SENT_USED.label,
                        selected = state.sentFilter == SentFilter.SENT_USED,
                        onClick = {
                            viewModel.selectSentFilter(
                                if (state.sentFilter == SentFilter.SENT_USED) SentFilter.ALL else SentFilter.SENT_USED
                            )
                        }
                    )
                }
            }

            // 4. Spacious Dark Glass Script Cards
            LazyColumn(
                state = listState,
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
                            onEdit = { onEditScript(script.id) },
                            onRecord = { onRecordScript(script.id) },
                            onTogglePin = {
                                val willPin = !script.isPinned
                                viewModel.togglePin(script.id)
                                showTimedSnackbar(if (willPin) "Pinned to top" else "Unpinned script")
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(script.id) },
                            onChangeStatus = { newStatus ->
                                viewModel.updateScriptStatus(script, newStatus)
                                showTimedSnackbar("Stage updated to ${newStatus.label}")
                            },
                            onToggleSentUsed = {
                                val wasSent = script.sentAtMillis != null
                                viewModel.toggleSentUsed(script)
                                showTimedSnackbar(
                                    if (wasSent) "Unmarked Sent status" else "Marked as Sent ✓"
                                )
                            },
                            onDuplicate = {
                                viewModel.duplicateScript(script.id) {
                                    showTimedSnackbar("Script duplicated as Draft")
                                }
                            },
                            onDelete = { scriptToDelete = script }
                        )
                    }
                }
                item { Spacer(Modifier.height(84.dp)) }
            }
        }
    }

    if (showSortMenu) {
        val sortSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val closeSortSheet = {
            scope.launch { sortSheetState.hide() }.invokeOnCompletion {
                showSortMenu = false
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showSortMenu = false },
            sheetState = sortSheetState,
            containerColor = CreatorColors.ObsidianBg,
            contentColor = CreatorColors.TextPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Sort Scripts",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.TextPrimary
                        )
                        Text(
                            text = "Current: ${state.sortOption.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreatorColors.TextSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.sortOption != ScriptSort.UPDATED_DESC) {
                            TextButton(
                                onClick = {
                                    viewModel.selectSort(ScriptSort.UPDATED_DESC)
                                    closeSortSheet()
                                }
                            ) {
                                Text(
                                    text = "Reset",
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreatorColors.CoralAccent
                                )
                            }
                        }
                        Surface(
                            onClick = { closeSortSheet() },
                            shape = RoundedCornerShape(999.dp),
                            color = CreatorColors.ButtonPrimary
                        ) {
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                ScriptSort.entries.forEach { option ->
                    val selected = state.sortOption == option
                    val subtitle = when (option) {
                        ScriptSort.UPDATED_DESC -> "Newest edits & newly created drafts first"
                        ScriptSort.PUBLISH_SOONEST -> "Scripts scheduled soonest appear at the top"
                        ScriptSort.TITLE_ASC -> "Sort scripts alphabetically from A to Z"
                        ScriptSort.FAVORITES_FIRST -> "Starred favorites stay near the top"
                    }
                    Surface(
                        onClick = {
                            viewModel.selectSort(option)
                            closeSortSheet()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            CreatorColors.IndigoPrimary.copy(alpha = 0.16f)
                        } else {
                            CreatorColors.GlassSurface
                        },
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) CreatorColors.IndigoPrimary else CreatorColors.GlassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) CreatorColors.IndigoDeep else CreatorColors.TextPrimary
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreatorColors.TextSecondary
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(CreatorColors.IndigoPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CreatorIcons.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, CreatorColors.GlassBorder, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val closeSheet = {
            scope.launch { filterSheetState.hide() }.invokeOnCompletion {
                showFilterSheet = false
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = filterSheetState,
            containerColor = CreatorColors.ObsidianBg,
            contentColor = CreatorColors.TextPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Filter Scripts",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.TextPrimary
                        )
                        Text(
                            text = "${state.scripts.size} scripts match",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreatorColors.TextSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasActiveSheetFilter) {
                            TextButton(onClick = { viewModel.clearAllFilters() }) {
                                Text(
                                    text = "Reset",
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreatorColors.CoralAccent
                                )
                            }
                        }
                        Surface(
                            onClick = { closeSheet() },
                            shape = RoundedCornerShape(999.dp),
                            color = CreatorColors.ButtonPrimary
                        ) {
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val presetPlatforms = state.availablePlatforms.filter {
                        PlatformType.isPreset(it) || it == PlatformType.OTHER
                    }
                    val customPlatforms = state.availablePlatforms.filter {
                        !PlatformType.isPreset(it) && it != PlatformType.OTHER
                    }
                    var showCustomPlatformMenu by remember { mutableStateOf(false) }

                    FilterSectionCard(title = "Platform", useHorizontalScroll = true) {
                        FilterOptionPill(
                            label = "All",
                            selected = state.selectedPlatform == null,
                            onClick = { viewModel.selectPlatform(null) }
                        )
                        presetPlatforms.forEach { platform ->
                            val isSelected = state.selectedPlatform == platform
                            FilterOptionPill(
                                label = platform.label,
                                selected = isSelected,
                                dotColor = CreatorColors.platformColor(platform),
                                onClick = {
                                    viewModel.selectPlatform(if (isSelected) null else platform)
                                }
                            )
                        }
                        if (customPlatforms.isNotEmpty()) {
                            val activeCustom = customPlatforms.firstOrNull { it == state.selectedPlatform }
                            Box {
                                FilterOptionPill(
                                    label = activeCustom?.label?.let { "$it ▾" } ?: "Other (${customPlatforms.size}) ▾",
                                    selected = activeCustom != null,
                                    dotColor = activeCustom?.let { CreatorColors.platformColor(it) },
                                    onClick = { showCustomPlatformMenu = true }
                                )
                                DropdownMenu(
                                    expanded = showCustomPlatformMenu,
                                    onDismissRequest = { showCustomPlatformMenu = false },
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = CreatorColors.GlassElevated,
                                    border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                                    modifier = Modifier.heightIn(max = 240.dp)
                                ) {
                                    customPlatforms.forEach { customPlatform ->
                                        val isSelected = state.selectedPlatform == customPlatform
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(CreatorColors.platformColor(customPlatform))
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = customPlatform.label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) CreatorColors.IndigoDeep else CreatorColors.TextPrimary
                                                )
                                            },
                                            onClick = {
                                                showCustomPlatformMenu = false
                                                viewModel.selectPlatform(if (isSelected) null else customPlatform)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FilterSectionCard(title = "Workflow Stage") {
                        FilterOptionPill(
                            label = "All Stages",
                            selected = state.selectedStatus == null,
                            onClick = { viewModel.selectStatus(null) }
                        )
                        ScriptStatus.entries.forEach { status ->
                            val isSelected = state.selectedStatus == status
                            FilterOptionPill(
                                label = "${status.stepNumber}. ${status.shortLabel}",
                                selected = isSelected,
                                dotColor = CreatorColors.statusColor(status),
                                onClick = {
                                    viewModel.selectStatus(if (isSelected) null else status)
                                }
                            )
                        }
                    }

                    val presetCategories = state.availableCategories.filter {
                        ScriptCategory.isBuiltInNonOther(it) || it == ScriptCategory.OTHER
                    }
                    val customCategories = state.availableCategories.filter {
                        !ScriptCategory.isBuiltInNonOther(it) && it != ScriptCategory.OTHER
                    }
                    var showCustomCategoryMenu by remember { mutableStateOf(false) }

                    FilterSectionCard(title = "Category", useHorizontalScroll = true) {
                        FilterOptionPill(
                            label = "All",
                            selected = state.selectedCategory == null,
                            onClick = { viewModel.selectCategory(null) }
                        )
                        presetCategories.forEach { category ->
                            val isSelected = state.selectedCategory == category
                            FilterOptionPill(
                                label = category.label,
                                selected = isSelected,
                                onClick = {
                                    viewModel.selectCategory(if (isSelected) null else category)
                                }
                            )
                        }
                        if (customCategories.isNotEmpty()) {
                            val activeCustom = customCategories.firstOrNull { it == state.selectedCategory }
                            Box {
                                FilterOptionPill(
                                    label = activeCustom?.label?.let { "$it ▾" } ?: "Other (${customCategories.size}) ▾",
                                    selected = activeCustom != null,
                                    onClick = { showCustomCategoryMenu = true }
                                )
                                DropdownMenu(
                                    expanded = showCustomCategoryMenu,
                                    onDismissRequest = { showCustomCategoryMenu = false },
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = CreatorColors.GlassElevated,
                                    border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                                    modifier = Modifier.heightIn(max = 240.dp)
                                ) {
                                    customCategories.forEach { customCat ->
                                        val isSelected = state.selectedCategory == customCat
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = CreatorIcons.Check,
                                                    contentDescription = null,
                                                    tint = if (isSelected) CreatorColors.IndigoPrimary else Color.Transparent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = customCat.label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) CreatorColors.IndigoDeep else CreatorColors.TextPrimary
                                                )
                                            },
                                            onClick = {
                                                showCustomCategoryMenu = false
                                                viewModel.selectCategory(if (isSelected) null else customCat)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }

    scriptToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Script?",
            message = "Are you sure you want to delete '${target.title.ifBlank { "Untitled Script" }}'?",
            onConfirm = {
                val deletedCopy = target
                viewModel.deleteScript(target.id)
                scriptToDelete = null
                showTimedSnackbar(
                    message = "Deleted '${deletedCopy.title.ifBlank { "Untitled Script" }}'",
                    actionLabel = "Undo",
                    durationMs = 5000L,
                    onAction = { viewModel.restoreScript(deletedCopy) }
                )
            },
            onDismiss = { scriptToDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSectionCard(
    title: String,
    useHorizontalScroll: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CreatorColors.GlassSurface,
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CreatorColors.TextPrimary
            )
            if (useHorizontalScroll) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    content()
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun FilterOptionPill(
    label: String,
    selected: Boolean,
    dotColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) CreatorColors.IndigoPrimary else CreatorColors.ChipSurface,
        border = BorderStroke(
            1.dp,
            if (selected) CreatorColors.IndigoDeep else CreatorColors.GlassBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White else dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else CreatorColors.TextSecondary,
                maxLines = 1
            )
        }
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
    Surface(
        onClick = onClick,
        shape = shape,
        color = when {
            selected && useGradient -> Color.Transparent
            selected -> CreatorColors.IndigoPrimary.copy(alpha = 0.14f)
            else -> CreatorColors.GlassSurface
        },
        border = if (selected && useGradient) {
            null
        } else {
            BorderStroke(1.dp, if (selected) CreatorColors.IndigoPrimary else CreatorColors.GlassBorder)
        }
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (selected && useGradient) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                            )
                        )
                    } else {
                        Modifier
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassScriptCard(
    script: Script,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onRecord: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onChangeStatus: (ScriptStatus) -> Unit,
    onToggleSentUsed: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = CreatorColors.statusColor(script.status)
    val todayStart = remember { PlatformTime.startOfTodayMillis() }
    val isMissed = script.publishingDateMillis != null &&
        script.publishingDateMillis < todayStart &&
        !script.isSentOrUsed

    var menuExpanded by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isMissed) CreatorColors.MissedCardBg else CreatorColors.GlassSurface
        ),
        border = BorderStroke(
            if (isMissed || script.isPinned) 1.2.dp else 1.dp,
            when {
                isMissed -> CreatorColors.DangerRed.copy(alpha = 0.55f)
                script.isPinned -> CreatorColors.IndigoPrimary.copy(alpha = 0.55f)
                else -> CreatorColors.GlassBorder
            }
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
                FlowRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlatformBadge(script.platform)
                    Box {
                        Surface(
                            onClick = { statusMenuExpanded = true },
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
                                    text = "${script.status.shortLabel} ▾",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = statusMenuExpanded,
                            onDismissRequest = { statusMenuExpanded = false },
                            shape = RoundedCornerShape(14.dp),
                            containerColor = CreatorColors.GlassSurface,
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            ScriptStatus.entries.forEach { st ->
                                val isCurrent = st == script.status
                                val stColor = CreatorColors.statusColor(st)
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(stColor)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "${st.stepNumber}. ${st.label}",
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isCurrent) stColor else CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        statusMenuExpanded = false
                                        onChangeStatus(st)
                                    }
                                )
                            }
                        }
                    }
                    SentStatusBadge(
                        script = script,
                        compact = true
                    )

                    if (script.isPinned) {
                        Surface(
                            color = CreatorColors.IndigoPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.PinFilled,
                                    contentDescription = null,
                                    tint = CreatorColors.IndigoPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Pinned",
                                    color = CreatorColors.IndigoPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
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

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (script.isPinned) CreatorIcons.PinFilled else CreatorIcons.Pin,
                            contentDescription = if (script.isPinned) "Unpin Script" else "Pin Script",
                            tint = if (script.isPinned) CreatorColors.IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(script.category.label)
                                if (script.wordCount > 0) append(" • ${script.wordCount} words")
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Calendar,
                            contentDescription = null,
                            tint = if (script.publishingDateMillis != null) CreatorColors.IndigoPrimary else CreatorColors.TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = buildString {
                                val scheduledMillis = script.publishingDateMillis
                                if (scheduledMillis != null) {
                                    append("Scheduled ${DateFormatter.formatDate(scheduledMillis)}")
                                    append(" • ")
                                }
                                append("Updated ${DateFormatter.formatDate(script.updatedAtMillis)}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (script.publishingDateMillis != null) CreatorColors.TextSecondary else CreatorColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onRecord,
                        shape = RoundedCornerShape(10.dp),
                        color = CreatorColors.CoralAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CreatorColors.CoralAccent.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CreatorIcons.VideoCamera,
                                contentDescription = "Record Video",
                                tint = CreatorColors.CoralAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = { menuExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            color = CreatorColors.SpotlightStart,
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CreatorIcons.MoreHoriz,
                                    contentDescription = "Script Actions",
                                    tint = CreatorColors.IndigoDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = CreatorColors.GlassSurface,
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = CreatorIcons.VideoCamera,
                                        contentDescription = null,
                                        tint = CreatorColors.CoralAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = "Record Video",
                                        color = CreatorColors.TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRecord()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = CreatorIcons.Edit,
                                        contentDescription = null,
                                        tint = CreatorColors.IndigoDeep,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = "Edit Script",
                                        color = CreatorColors.TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (script.isPinned) CreatorIcons.PinFilled else CreatorIcons.Pin,
                                        contentDescription = null,
                                        tint = CreatorColors.IndigoPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (script.isPinned) "Unpin Script" else "Pin to Top",
                                        color = CreatorColors.TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = CreatorIcons.Check,
                                    contentDescription = null,
                                    tint = if (script.sentAtMillis != null) CreatorColors.AmberGold else CreatorColors.MintGreen,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = if (script.sentAtMillis != null) "Unmark Sent" else "Mark as Sent",
                                    color = CreatorColors.TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleSentUsed()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = CreatorIcons.Duplicate,
                                    contentDescription = null,
                                    tint = CreatorColors.SkyBlue,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = "Duplicate Script",
                                    color = CreatorColors.TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = CreatorColors.GlassBorder.copy(alpha = 0.7f)
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = CreatorIcons.Delete,
                                    contentDescription = null,
                                    tint = CreatorColors.DangerRed,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = "Delete",
                                    color = CreatorColors.DangerRed,
                                    fontWeight = FontWeight.Medium
                                )
                            },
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
}
