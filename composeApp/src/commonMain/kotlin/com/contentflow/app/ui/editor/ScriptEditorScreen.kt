package com.contentflow.app.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.Dp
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
import com.contentflow.app.ui.components.SimpleDatePickerDialog
import com.contentflow.app.ui.components.SimpleTimePickerDialog
import com.contentflow.app.ui.components.StatusBadge
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptEditorScreen(
    scriptId: String?,
    initialPublishingDateMillis: Long?,
    initialNotice: String? = null,
    onBack: () -> Unit,
    onOpenScript: (String) -> Unit,
    viewModel: ScriptEditorViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }

    LaunchedEffect(scriptId, initialPublishingDateMillis) {
        viewModel.load(scriptId, initialPublishingDateMillis)
    }

    LaunchedEffect(initialNotice) {
        if (!initialNotice.isNullOrBlank()) {
            val showJob = launch {
                snackbarHostState.showSnackbar(
                    message = initialNotice,
                    actionLabel = "OK",
                    duration = SnackbarDuration.Indefinite
                )
            }
            delay(3500L)
            snackbarHostState.currentSnackbarData?.dismiss()
            showJob.cancel()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.saveImmediately()
        }
    }

    Scaffold(
        containerColor = CreatorColors.ObsidianBg,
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
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CreatorColors.GlassSurface,
                    titleContentColor = CreatorColors.TextPrimary
                ),
                title = {
                    Column {
                        Text(
                            text = if (scriptId == null) "New Script" else "Script Editor",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreatorColors.TextPrimary
                        )
                        Text(
                            text = state.autoSaveStatusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isSaving) CreatorColors.AmberGold else CreatorColors.MintGreen
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.saveImmediately(onBack) }) {
                        Icon(
                            CreatorIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = CreatorColors.TextPrimary
                        )
                    }
                },
                actions = {
                    val script = state.script
                    if (script != null) {
                        Box {
                            IconButton(onClick = { showShareMenu = true }) {
                                Icon(
                                    imageVector = CreatorIcons.Share,
                                    contentDescription = "Share Script",
                                    tint = CreatorColors.TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showShareMenu,
                                onDismissRequest = { showShareMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Share as PDF") },
                                    onClick = {
                                        showShareMenu = false
                                        viewModel.shareCurrentAsPdf()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share as Text") },
                                    onClick = {
                                        showShareMenu = false
                                        viewModel.shareCurrentAsText()
                                    }
                                )
                            }
                        }
                        IconButton(onClick = {
                            viewModel.updateScript { it.copy(isFavorite = !it.isFavorite) }
                        }) {
                            Icon(
                                imageVector = if (script.isFavorite) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                                contentDescription = "Favorite",
                                tint = if (script.isFavorite) CreatorColors.AmberGold else CreatorColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = {
                            viewModel.duplicateCurrent { newId ->
                                onOpenScript(newId)
                            }
                        }) {
                            Icon(
                                CreatorIcons.Copy,
                                contentDescription = "Duplicate Script",
                                tint = CreatorColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                CreatorIcons.Delete,
                                contentDescription = "Delete Script",
                                tint = CreatorColors.DangerRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val script = state.script
        if (!state.isLoaded || script == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(CreatorColors.ScreenBgTop, CreatorColors.ObsidianBg)
                    )
                )
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            // Segmented Soft Pill Tab Switcher
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    listOf("Script Editor", "Workflow & Date", "Captions & Notes").forEachIndexed { index, title ->
                        val selected = state.activeSectionTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (selected) {
                                        Modifier.background(
                                            Brush.horizontalGradient(
                                                listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                            )
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { viewModel.selectTab(index) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else CreatorColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (state.activeSectionTab) {
                    0 -> ScriptWritingSection(
                        script = script,
                        onUpdate = viewModel::updateScript
                    )
                    1 -> WorkflowAndScheduleSection(
                        script = script,
                        onUpdate = viewModel::updateScript,
                        onPickDate = { showDatePicker = true },
                        onPickTime = { showTimePicker = true }
                    )
                    2 -> CaptionsAndProductionNotesSection(
                        script = script,
                        onUpdate = viewModel::updateScript
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = "Delete Script?",
            message = "This will permanently delete this script and cancel any scheduled reminder.",
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteCurrent(onBack)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showDatePicker) {
        SimpleDatePickerDialog(
            initialDateMillis = state.script?.publishingDateMillis,
            onDateSelected = { pickedMillis ->
                viewModel.updateScript {
                    it.copy(publishingDateMillis = pickedMillis)
                }
                showDatePicker = false
            },
            onClearDate = {
                viewModel.updateScript {
                    it.copy(publishingDateMillis = null, reminderEnabled = false)
                }
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        val currentMillis = state.script?.publishingDateMillis ?: PlatformTime.currentTimeMillis()
        SimpleTimePickerDialog(
            initialMillis = currentMillis,
            onTimeSelected = { hour24, minute ->
                val dateParts = PlatformTime.toDateParts(currentMillis)
                val updatedMillis = PlatformTime.toEpochMillis(
                    year = dateParts.year,
                    month = dateParts.month,
                    day = dateParts.day,
                    hour = hour24,
                    minute = minute
                )
                viewModel.updateScript {
                    it.copy(publishingDateMillis = updatedMillis)
                }
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CreatorColors.GlassSurface,
    unfocusedContainerColor = CreatorColors.GlassSurface,
    focusedBorderColor = CreatorColors.IndigoPrimary,
    unfocusedBorderColor = CreatorColors.GlassBorder
)

@Composable
private fun ScrollableEditorBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    boxHeight: Dp
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = false,
        maxLines = Int.MAX_VALUE,
        modifier = Modifier
            .fillMaxWidth()
            .height(boxHeight),
        shape = RoundedCornerShape(14.dp),
        colors = editorFieldColors()
    )
}

@Composable
private fun ScriptWritingSection(
    script: Script,
    onUpdate: ((Script) -> Script) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusBadge(script.status)
        Text(
            text = "${script.wordCount} words • ~${script.estimatedMinutes} min read",
            style = MaterialTheme.typography.labelMedium,
            color = CreatorColors.TextSecondary
        )
    }

    OutlinedTextField(
        value = script.title,
        onValueChange = { value -> onUpdate { it.copy(title = value) } },
        label = { Text("Script Title") },
        placeholder = { Text("उदा. 5 AI Tools जे तुमचा वेळ वाचवतील") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = editorFieldColors()
    )

    ScrollableEditorBox(
        value = script.description,
        onValueChange = { value -> onUpdate { it.copy(description = value) } },
        label = "Script Description / Hook Summary",
        placeholder = "Short summary of video goal & target audience",
        boxHeight = 96.dp
    )

    ScrollableEditorBox(
        value = script.body,
        onValueChange = { value -> onUpdate { it.copy(body = value) } },
        label = "Full Script Writing Editor (Scroll inside box)",
        placeholder = "[HOOK - 0:00]\n...\n\n[MAIN CONTENT]\n...\n\n[CALL TO ACTION]\n...",
        boxHeight = 260.dp
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkflowAndScheduleSection(
    script: Script,
    onUpdate: ((Script) -> Script) -> Unit,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit
) {
    // 1. Editor Name first
    OutlinedTextField(
        value = script.editorName,
        onValueChange = { value -> onUpdate { it.copy(editorName = value) } },
        label = { Text("Editor Name") },
        placeholder = { Text("Video editor चे नाव (उदा. Rohan Patil)") },
        leadingIcon = { Icon(CreatorIcons.Person, contentDescription = null) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = editorFieldColors()
    )

    // 2. 7-Stage Workflow Tracker
    Text(
        text = "Content Workflow Status (1 to 7)",
        style = MaterialTheme.typography.titleMedium,
        color = CreatorColors.TextPrimary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ScriptStatus.entries.forEach { status ->
            val selected = script.status == status
            FilterChip(
                selected = selected,
                onClick = { onUpdate { it.copy(status = status) } },
                label = { Text("${status.stepNumber}. ${status.label}") },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            CreatorIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null
            )
        }
    }

    // 3. Platform Selection (Instagram / YouTube / Both)
    Text(
        text = "Platform Selection",
        style = MaterialTheme.typography.titleMedium,
        color = CreatorColors.TextPrimary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlatformType.entries.forEach { platform ->
            FilterChip(
                selected = script.platform == platform,
                onClick = { onUpdate { it.copy(platform = platform) } },
                label = { Text(platform.label) }
            )
        }
    }

    // 4. Category Selection
    Text(
        text = "Category",
        style = MaterialTheme.typography.titleMedium,
        color = CreatorColors.TextPrimary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ScriptCategory.entries.forEach { category ->
            FilterChip(
                selected = script.category == category,
                onClick = { onUpdate { it.copy(category = category) } },
                label = { Text(category.label) }
            )
        }
    }

    // 5. Publishing Date, Custom Time & Reminder Notification
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Publishing Schedule & Reminder",
                style = MaterialTheme.typography.titleMedium,
                color = CreatorColors.TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickDate,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(CreatorIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = script.publishingDateMillis?.let {
                            DateFormatter.formatDate(it)
                        } ?: "Select Date",
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onPickTime,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(CreatorIcons.Bell, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = script.publishingDateMillis?.let {
                            DateFormatter.formatTime12Hour(it)
                        } ?: "Select Time",
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = script.publishingDateMillis != null) {
                        onUpdate { it.copy(reminderEnabled = !it.reminderEnabled) }
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reminder Notification",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = script.publishingDateMillis?.let { millis ->
                            "Notify on ${DateFormatter.formatDate(millis)} at ${DateFormatter.formatTime12Hour(millis)}"
                        } ?: "Pick a date or time first to enable reminder",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreatorColors.TextSecondary
                    )
                }
                Switch(
                    checked = script.reminderEnabled && script.publishingDateMillis != null,
                    enabled = script.publishingDateMillis != null,
                    onCheckedChange = { enabled ->
                        onUpdate { it.copy(reminderEnabled = enabled) }
                    }
                )
            }
        }
    }
}

@Composable
private fun CaptionsAndProductionNotesSection(
    script: Script,
    onUpdate: ((Script) -> Script) -> Unit
) {
    ScrollableEditorBox(
        value = script.instagramCaption,
        onValueChange = { value -> onUpdate { it.copy(instagramCaption = value) } },
        label = "Instagram Caption",
        placeholder = "Write your Instagram Reel / Post caption...",
        boxHeight = 120.dp
    )

    ScrollableEditorBox(
        value = script.youtubeDescription,
        onValueChange = { value -> onUpdate { it.copy(youtubeDescription = value) } },
        label = "YouTube Description",
        placeholder = "Video summary, timestamps, links...",
        boxHeight = 140.dp
    )

    ScrollableEditorBox(
        value = script.hashtags,
        onValueChange = { value -> onUpdate { it.copy(hashtags = value) } },
        label = "Hashtags",
        placeholder = "#MarathiCreator #Reels #YouTubeIndia",
        boxHeight = 88.dp
    )

    ScrollableEditorBox(
        value = script.thumbnailIdea,
        onValueChange = { value -> onUpdate { it.copy(thumbnailIdea = value) } },
        label = "Thumbnail Idea",
        placeholder = "Thumbnail hook text, expression, colors...",
        boxHeight = 110.dp
    )

    ScrollableEditorBox(
        value = script.voiceOverNotes,
        onValueChange = { value -> onUpdate { it.copy(voiceOverNotes = value) } },
        label = "Voice-Over Notes",
        placeholder = "Tone, pauses, B-roll cues, music mood...",
        boxHeight = 110.dp
    )
}
