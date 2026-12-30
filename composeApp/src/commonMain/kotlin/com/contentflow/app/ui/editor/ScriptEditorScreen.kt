package com.contentflow.app.ui.editor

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.domain.model.isValidWebUrl
import com.contentflow.app.domain.model.normalizeWebUrl
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.platform.VoiceInputState
import com.contentflow.app.platform.VoiceLanguage
import com.contentflow.app.ui.components.ConfirmDeleteDialog
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.components.PlatformSelector
import com.contentflow.app.ui.components.SentStatusBadge
import com.contentflow.app.ui.components.SimpleDatePickerDialog
import com.contentflow.app.ui.components.SimpleTimePickerDialog
import com.contentflow.app.ui.components.StatusBadge
import com.contentflow.app.ui.theme.CreatorColors
import com.contentflow.app.ui.theme.creatorSwitchColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptEditorScreen(
    scriptId: String?,
    initialPublishingDateMillis: Long?,
    initialNotice: String? = null,
    startInEditMode: Boolean = false,
    onBack: () -> Unit,
    onOpenScript: (String) -> Unit,
    onOpenTeleprompter: (String) -> Unit = {},
    onWatchRecordedVideo: (videoUri: String, scriptId: String) -> Unit = { _, _ -> },
    viewModel: ScriptEditorViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }
    var showStudioPicker by remember { mutableStateOf(false) }

    fun showNotice(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val job = launch {
                snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "OK",
                    duration = SnackbarDuration.Indefinite
                )
            }
            delay(2500L)
            snackbarHostState.currentSnackbarData?.dismiss()
            job.cancel()
        }
    }

    fun runContentAction(block: () -> Unit) {
        if (!viewModel.canSaveOrShare()) {
            showNotice("Write Title or Script content first")
        } else {
            block()
        }
    }

    LaunchedEffect(scriptId, initialPublishingDateMillis, startInEditMode) {
        viewModel.load(scriptId, initialPublishingDateMillis, startInEditMode)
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

    LaunchedEffect(voiceState.errorMessage) {
        val error = voiceState.errorMessage
        if (!error.isNullOrBlank()) {
            showNotice(error)
            viewModel.clearVoiceError()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.saveImmediately()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = CreatorColors.ObsidianBg,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.imePadding()
            ) { data ->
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
            Column {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CreatorColors.ScreenBgTop,
                        titleContentColor = CreatorColors.TextPrimary
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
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
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = when {
                                        !state.isEditMode -> "Script Overview"
                                        scriptId == null -> "New Script"
                                        else -> "Edit Script"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CreatorColors.TextPrimary
                                )
                                Text(
                                    text = if (state.isEditMode) {
                                        state.autoSaveStatusText
                                    } else {
                                        "${state.script?.wordCount ?: 0} words • Read mode"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        !state.isEditMode -> CreatorColors.IndigoDeep
                                        state.isSaving -> CreatorColors.AmberGold
                                        state.autoSaveStatusText == "Saved ✓" -> CreatorColors.MintGreen
                                        else -> CreatorColors.TextMuted
                                    }
                                )
                            }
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
                        Box(modifier = Modifier.padding(end = 6.dp)) {
                            Surface(
                                onClick = { showActionsMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = CreatorColors.SpotlightStart,
                                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                            ) {
                                Box(
                                    modifier = Modifier.size(38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CreatorIcons.MoreHoriz,
                                        contentDescription = "Script Actions",
                                        tint = CreatorColors.IndigoDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showActionsMenu,
                                onDismissRequest = { showActionsMenu = false },
                                shape = RoundedCornerShape(16.dp),
                                containerColor = CreatorColors.GlassSurface,
                                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (script.isPinned) CreatorIcons.PinFilled else CreatorIcons.Pin,
                                            contentDescription = null,
                                            tint = if (script.isPinned) CreatorColors.IndigoPrimary else CreatorColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = if (script.isPinned) "Unpin Script" else "Pin to Top",
                                            color = CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        val willPin = !script.isPinned
                                        viewModel.updateScript { it.copy(isPinned = willPin) }
                                        showNotice(if (willPin) "Pinned to top" else "Unpinned script")
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (script.isFavorite) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                                            contentDescription = null,
                                            tint = if (script.isFavorite) CreatorColors.AmberGold else CreatorColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = if (script.isFavorite) "Remove Favorite" else "Add to Favorites",
                                            color = CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        viewModel.updateScript { it.copy(isFavorite = !it.isFavorite) }
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CreatorIcons.Duplicate,
                                            contentDescription = null,
                                            tint = CreatorColors.IndigoDeep,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Duplicate Script",
                                            color = CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        runContentAction {
                                            viewModel.duplicateCurrent { newId ->
                                                onOpenScript(newId)
                                            }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CreatorIcons.VideoCamera,
                                            contentDescription = null,
                                            tint = CreatorColors.CoralAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Record Video",
                                            color = CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        runContentAction {
                                            viewModel.saveImmediately {
                                                onOpenTeleprompter(script.id)
                                            }
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = CreatorColors.GlassBorder.copy(alpha = 0.7f)
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CreatorIcons.Share,
                                            contentDescription = null,
                                            tint = CreatorColors.SkyBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Share as PDF",
                                            color = CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        runContentAction {
                                            viewModel.shareCurrentAsPdf()
                                            showNotice("Shared PDF & marked as Sent ✓")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CreatorIcons.Copy,
                                            contentDescription = null,
                                            tint = CreatorColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Share as Text",
                                            color = CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        runContentAction {
                                            viewModel.shareCurrentAsText()
                                            showNotice("Shared Text & marked as Sent ✓")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CreatorIcons.Check,
                                            contentDescription = null,
                                            tint = if (script.sentAtMillis != null) CreatorColors.AmberGold else CreatorColors.MintGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = if (script.sentAtMillis != null) "Unmark Sent" else "Mark as Sent",
                                            color = CreatorColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        runContentAction {
                                            val wasSent = script.sentAtMillis != null
                                            viewModel.toggleSentUsed()
                                            showNotice(if (wasSent) "Unmarked Sent status" else "Marked as Sent ✓")
                                        }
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
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Delete Script",
                                            color = CreatorColors.DangerRed,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    onClick = {
                                        showActionsMenu = false
                                        showDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = CreatorColors.GlassBorder.copy(alpha = 0.7f)
                )
            }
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
            if (!state.isEditMode) {
                ScriptOverviewContent(
                    script = script,
                    onEdit = viewModel::enterEditMode,
                    onOpenTeleprompter = { onOpenTeleprompter(script.id) },
                    onWatchRecordedVideo = { uri -> onWatchRecordedVideo(uri, script.id) },
                    onToggleSentUsed = {
                        val wasSent = script.sentAtMillis != null
                        viewModel.toggleSentUsed()
                        showNotice(if (wasSent) "Unmarked Sent status" else "Marked as Sent ✓")
                    },
                    onCopySection = { label, text ->
                        viewModel.copySectionText(label, text)
                        showNotice("$label copied")
                    }
                )
            } else {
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
                            isSaving = state.isSaving,
                            voiceState = voiceState,
                            activeVoiceField = state.voiceTargetField,
                            voiceLanguage = state.voiceLanguage,
                            onSelectVoiceLanguage = viewModel::selectVoiceLanguage,
                            onToggleVoiceInput = viewModel::toggleVoiceInput,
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
                            voiceState = voiceState,
                            activeVoiceField = state.voiceTargetField,
                            voiceLanguage = state.voiceLanguage,
                            onSelectVoiceLanguage = viewModel::selectVoiceLanguage,
                            onToggleVoiceInput = viewModel::toggleVoiceInput,
                            onUpdate = viewModel::updateScript,
                            onOpenStudioPicker = { showStudioPicker = true }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.exitEditModeToOverview {
                                    showNotice("Write Title or Script content before saving")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CreatorColors.ButtonPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = CreatorIcons.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Overview",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                runContentAction {
                                    viewModel.saveImmediately {
                                        onOpenTeleprompter(script.id)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, CreatorColors.ButtonSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = CreatorColors.ButtonSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = CreatorIcons.VideoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Record Video",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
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
                    it.copy(publishingDateMillis = pickedMillis, reminderSentAtMillis = null)
                }
                showDatePicker = false
            },
            onClearDate = {
                viewModel.updateScript {
                    it.copy(publishingDateMillis = null, reminderEnabled = false, reminderSentAtMillis = null)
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
                    it.copy(publishingDateMillis = updatedMillis, reminderSentAtMillis = null)
                }
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showStudioPicker) {
        StudioInsertBottomSheet(
            captions = state.studioCaptions,
            links = state.studioLinks,
            hashtags = state.studioHashtags,
            onInsertCaption = { text ->
                viewModel.insertToCaption(text)
                showStudioPicker = false
                showNotice("Inserted into Caption / Post")
            },
            onInsertDescription = { text ->
                viewModel.insertToDescription(text)
                showStudioPicker = false
                showNotice("Inserted into Description")
            },
            onInsertLinks = { text ->
                viewModel.insertToLinks(text)
                showStudioPicker = false
                showNotice("Inserted into Links & References")
            },
            onInsertHashtags = { tags ->
                viewModel.insertToHashtags(tags)
                showStudioPicker = false
                showNotice("Hashtags inserted")
            },
            onDismiss = { showStudioPicker = false }
        )
    }
}

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CreatorColors.GlassSurface,
    unfocusedContainerColor = CreatorColors.GlassSurface,
    focusedBorderColor = CreatorColors.InputFocusOutline,
    unfocusedBorderColor = CreatorColors.GlassBorder,
    focusedLabelColor = CreatorColors.InputFocusOutline,
    cursorColor = CreatorColors.InputFocusOutline
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceLanguageBar(
    selectedLanguage: VoiceLanguage,
    onSelectLanguage: (VoiceLanguage) -> Unit
) {
    Surface(
        color = CreatorColors.GlassSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = CreatorIcons.Mic,
                    contentDescription = null,
                    tint = CreatorColors.IndigoDeep,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Voice Type",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = CreatorColors.TextPrimary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    val selected = lang == selectedLanguage
                    Surface(
                        onClick = { onSelectLanguage(lang) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) CreatorColors.IndigoPrimary else CreatorColors.ChipSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) CreatorColors.IndigoDeep else CreatorColors.GlassBorder
                        )
                    ) {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else CreatorColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVoicePreviewBanner(liveVoiceText: String) {
    Surface(
        color = CreatorColors.SpotlightStart,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CreatorColors.CoralAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = liveVoiceText.ifBlank { "Speak now..." },
            style = MaterialTheme.typography.bodySmall,
            color = CreatorColors.IndigoDeep,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ScrollableEditorBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    boxHeight: Dp,
    isVoiceSupported: Boolean = false,
    isListening: Boolean = false,
    liveVoiceText: String = "",
    onMicClick: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (onMicClick != null && isVoiceSupported) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isListening) "Listening... speak clearly" else "Tap Mic to speak & type",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isListening) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isListening) CreatorColors.CoralAccent else CreatorColors.TextMuted
                )
                Surface(
                    onClick = onMicClick,
                    shape = RoundedCornerShape(999.dp),
                    color = if (isListening) CreatorColors.CoralAccent else CreatorColors.SpotlightStart,
                    border = BorderStroke(
                        1.dp,
                        if (isListening) CreatorColors.CoralAccent else CreatorColors.InputFocusOutline.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Mic,
                            contentDescription = if (isListening) "Stop voice input" else "Start voice input",
                            tint = if (isListening) Color.White else CreatorColors.IndigoDeep,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isListening) "Stop" else "Mic",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isListening) Color.White else CreatorColors.IndigoDeep
                        )
                    }
                }
            }

            if (isListening) {
                LiveVoicePreviewBanner(liveVoiceText = liveVoiceText)
            }
        }

        val shouldTrapInnerScroll = value.count { it == '\n' } >= 2 || value.length > 70
        val innerScrollIsolation = remember(shouldTrapInnerScroll) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    return if (shouldTrapInnerScroll) {
                        Offset(0f, available.y)
                    } else {
                        Offset.Zero
                    }
                }
            }
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = false,
            maxLines = Int.MAX_VALUE,
            modifier = Modifier
                .fillMaxWidth()
                .height(boxHeight)
                .nestedScroll(innerScrollIsolation),
            shape = RoundedCornerShape(14.dp),
            colors = editorFieldColors()
        )
    }
}

@Composable
private fun ScriptWritingSection(
    script: Script,
    isSaving: Boolean,
    voiceState: VoiceInputState,
    activeVoiceField: VoiceTargetField?,
    voiceLanguage: VoiceLanguage,
    onSelectVoiceLanguage: (VoiceLanguage) -> Unit,
    onToggleVoiceInput: (VoiceTargetField) -> Unit,
    onUpdate: ((Script) -> Script) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusBadge(script.status)
        PlatformBadge(script.platform)
    }

    if (voiceState.isSupported) {
        VoiceLanguageBar(
            selectedLanguage = voiceLanguage,
            onSelectLanguage = onSelectVoiceLanguage
        )
    }

    val isTitleListening = voiceState.isListening && activeVoiceField == VoiceTargetField.TITLE
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = script.title,
            onValueChange = { value -> onUpdate { it.copy(title = value) } },
            label = { Text("Script Title") },
            placeholder = { Text("उदा. 5 AI Tools जे तुमचा वेळ वाचवतील") },
            trailingIcon = if (voiceState.isSupported) {
                {
                    IconButton(onClick = { onToggleVoiceInput(VoiceTargetField.TITLE) }) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isTitleListening) CreatorColors.CoralAccent else CreatorColors.SpotlightStart,
                            border = BorderStroke(
                                1.dp,
                                if (isTitleListening) CreatorColors.CoralAccent else CreatorColors.InputFocusOutline.copy(alpha = 0.35f)
                            )
                        ) {
                            Icon(
                                imageVector = CreatorIcons.Mic,
                                contentDescription = if (isTitleListening) "Stop voice input" else "Start voice input for title",
                                tint = if (isTitleListening) Color.White else CreatorColors.IndigoDeep,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = editorFieldColors()
        )
        if (isTitleListening) {
            LiveVoicePreviewBanner(liveVoiceText = voiceState.partialText)
        }
    }

    ScrollableEditorBox(
        value = script.description,
        onValueChange = { value -> onUpdate { it.copy(description = value) } },
        label = "Script Description / Hook Summary (Scroll inside box)",
        placeholder = "Short summary of video goal & target audience",
        boxHeight = 144.dp,
        isVoiceSupported = voiceState.isSupported,
        isListening = voiceState.isListening && activeVoiceField == VoiceTargetField.DESCRIPTION,
        liveVoiceText = if (activeVoiceField == VoiceTargetField.DESCRIPTION) voiceState.partialText else "",
        onMicClick = { onToggleVoiceInput(VoiceTargetField.DESCRIPTION) }
    )

    ScrollableEditorBox(
        value = script.body,
        onValueChange = { value -> onUpdate { it.copy(body = value) } },
        label = "Full Script Writing Editor (Scroll inside box)",
        placeholder = "[HOOK - 0:00]\n...\n\n[MAIN CONTENT]\n...\n\n[CALL TO ACTION]\n...",
        boxHeight = 260.dp,
        isVoiceSupported = voiceState.isSupported,
        isListening = voiceState.isListening && activeVoiceField == VoiceTargetField.BODY,
        liveVoiceText = if (activeVoiceField == VoiceTargetField.BODY) voiceState.partialText else "",
        onMicClick = { onToggleVoiceInput(VoiceTargetField.BODY) }
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isSaving) {
                "Saving changes..."
            } else {
                "Last saved • ${DateFormatter.formatTime12Hour(script.updatedAtMillis)}"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (isSaving) CreatorColors.AmberGold else CreatorColors.TextMuted
        )
        Text(
            text = "${script.wordCount} words • ${script.estimatedReadLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = CreatorColors.TextSecondary
        )
    }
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
                onClick = {
                    onUpdate { it.copy(status = status) }
                    if (status == ScriptStatus.SCHEDULED && script.publishingDateMillis == null) {
                        onPickDate()
                    }
                },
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

    // 3. Platform Selection (Any preset or Other custom platform)
    Text(
        text = "Platform",
        style = MaterialTheme.typography.titleMedium,
        color = CreatorColors.TextPrimary
    )
    PlatformSelector(
        selectedPlatform = script.platform,
        onPlatformSelected = { platform -> onUpdate { it.copy(platform = platform) } }
    )

    // 4. Category Selection (with optional custom box on Other)
    var isCategoryOtherExpanded by remember(script.id) {
        mutableStateOf(!ScriptCategory.isBuiltInNonOther(script.category))
    }
    var customCategoryText by remember(script.id) {
        mutableStateOf(
            if (script.category != ScriptCategory.OTHER && !ScriptCategory.isBuiltInNonOther(script.category)) {
                script.category.label
            } else {
                ""
            }
        )
    }
    val categoryChipColors = FilterChipDefaults.filterChipColors(
        containerColor = CreatorColors.GlassSurface,
        labelColor = CreatorColors.TextSecondary,
        selectedContainerColor = CreatorColors.SpotlightStart,
        selectedLabelColor = CreatorColors.IndigoDeep
    )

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
            val selected = if (category == ScriptCategory.OTHER) {
                isCategoryOtherExpanded || !ScriptCategory.isBuiltInNonOther(script.category)
            } else {
                !isCategoryOtherExpanded && script.category == category
            }
            FilterChip(
                selected = selected,
                colors = categoryChipColors,
                onClick = {
                    if (category == ScriptCategory.OTHER) {
                        isCategoryOtherExpanded = true
                        onUpdate {
                            it.copy(
                                category = if (customCategoryText.isNotBlank()) ScriptCategory.custom(customCategoryText)
                                else ScriptCategory.OTHER
                            )
                        }
                    } else {
                        isCategoryOtherExpanded = false
                        onUpdate { it.copy(category = category) }
                    }
                },
                label = { Text(category.label) }
            )
        }
    }
    if (isCategoryOtherExpanded || !ScriptCategory.isBuiltInNonOther(script.category)) {
        OutlinedTextField(
            value = customCategoryText,
            onValueChange = { value ->
                customCategoryText = value
                onUpdate {
                    it.copy(
                        category = if (value.isNotBlank()) ScriptCategory.custom(value)
                        else ScriptCategory.OTHER
                    )
                }
            },
            label = { Text("Custom Category Name (Optional)") },
            placeholder = { Text("उदा. Fashion, Cooking, Gaming (किंवा Other ठेवा)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = editorFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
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

            script.publishingDateMillis?.let { millis ->
                Surface(
                    color = CreatorColors.MintGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CreatorColors.MintGreen.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "✓ Synced to Calendar • ${DateFormatter.formatDate(millis)} (${DateFormatter.formatTime12Hour(millis)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreatorColors.MintGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                script.reminderSentAtMillis?.let { deliveredAt ->
                    Surface(
                        color = CreatorColors.SkyBlue.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CreatorColors.SkyBlue.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Reminder Notification Sent • ${DateFormatter.formatDate(deliveredAt)} (${DateFormatter.formatTime12Hour(deliveredAt)})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreatorColors.SkyBlue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            } ?: if (script.status == ScriptStatus.SCHEDULED) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPickDate),
                    color = CreatorColors.AmberGold.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CreatorColors.AmberGold.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Pick a Publishing Date below so this script shows on Calendar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreatorColors.AmberGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            } else {
                Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPickDate,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Icon(CreatorIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = script.publishingDateMillis?.let {
                            DateFormatter.formatDate(it)
                        } ?: "Select Date",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onPickTime,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Icon(CreatorIcons.Bell, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = script.publishingDateMillis?.let {
                            DateFormatter.formatTime12Hour(it)
                        } ?: "Select Time",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                    },
                    colors = creatorSwitchColors()
                )
            }
        }
    }
}

@Composable
private fun CaptionsAndProductionNotesSection(
    script: Script,
    voiceState: VoiceInputState,
    activeVoiceField: VoiceTargetField?,
    voiceLanguage: VoiceLanguage,
    onSelectVoiceLanguage: (VoiceLanguage) -> Unit,
    onToggleVoiceInput: (VoiceTargetField) -> Unit,
    onUpdate: ((Script) -> Script) -> Unit,
    onOpenStudioPicker: () -> Unit
) {
    if (voiceState.isSupported) {
        VoiceLanguageBar(
            selectedLanguage = voiceLanguage,
            onSelectLanguage = onSelectVoiceLanguage
        )
    }

    AssetSectionCard(
        title = "${script.platform.label} Caption / Post",
        subtitle = "Short hook, call-to-action & caption posted below your video",
        actionLabel = "+ From Studio",
        onActionClick = onOpenStudioPicker
    ) {
        ScrollableEditorBox(
            value = script.instagramCaption,
            onValueChange = { value -> onUpdate { it.copy(instagramCaption = value) } },
            label = "Write ${script.platform.label} Caption",
            placeholder = "e.g. Save this reel! 3 AI tools every creator needs 👇",
            boxHeight = 118.dp,
            isVoiceSupported = voiceState.isSupported,
            isListening = voiceState.isListening && activeVoiceField == VoiceTargetField.CAPTION,
            liveVoiceText = if (activeVoiceField == VoiceTargetField.CAPTION) voiceState.partialText else "",
            onMicClick = { onToggleVoiceInput(VoiceTargetField.CAPTION) }
        )
    }

    AssetSectionCard(
        title = "Detailed Description & Show Notes",
        subtitle = "Full video summary, timestamps, chapters, credits & sponsor notes"
    ) {
        ScrollableEditorBox(
            value = script.youtubeDescription,
            onValueChange = { value -> onUpdate { it.copy(youtubeDescription = value) } },
            label = "Write Details & Show Notes",
            placeholder = "e.g. 00:00 Intro • 00:45 Tool 1 • Resources mentioned...",
            boxHeight = 156.dp,
            isVoiceSupported = voiceState.isSupported,
            isListening = voiceState.isListening && activeVoiceField == VoiceTargetField.YOUTUBE_DESCRIPTION,
            liveVoiceText = if (activeVoiceField == VoiceTargetField.YOUTUBE_DESCRIPTION) voiceState.partialText else "",
            onMicClick = { onToggleVoiceInput(VoiceTargetField.YOUTUBE_DESCRIPTION) }
        )
    }

    LinksOnlyEditorCard(
        linksText = script.links,
        onUpdateLinks = { updated -> onUpdate { it.copy(links = updated) } },
        onOpenStudioPicker = onOpenStudioPicker
    )

    AssetSectionCard(
        title = "Hashtags",
        subtitle = "Searchable topic & niche tags to boost reel / video reach",
        actionLabel = "+ From Studio",
        onActionClick = onOpenStudioPicker
    ) {
        ScrollableEditorBox(
            value = script.hashtags,
            onValueChange = { value -> onUpdate { it.copy(hashtags = value) } },
            label = "Write or Paste Hashtags",
            placeholder = "e.g. #MarathiCreator #ContentTips #ReelsIndia",
            boxHeight = 86.dp
        )
    }

    AssetSectionCard(
        title = "Thumbnail Idea",
        subtitle = "Cover text hook, facial expression, props & background colors"
    ) {
        ScrollableEditorBox(
            value = script.thumbnailIdea,
            onValueChange = { value -> onUpdate { it.copy(thumbnailIdea = value) } },
            label = "Describe Thumbnail Visual",
            placeholder = "e.g. Bold yellow text 'STOP DOING THIS' + shocked look",
            boxHeight = 104.dp
        )
    }

    AssetSectionCard(
        title = "Voice-Over & Production Notes",
        subtitle = "Speaking speed, camera pauses, B-roll shots, lighting & music mood"
    ) {
        ScrollableEditorBox(
            value = script.voiceOverNotes,
            onValueChange = { value -> onUpdate { it.copy(voiceOverNotes = value) } },
            label = "Write Voice-Over & B-Roll Cues",
            placeholder = "e.g. High energy hook, zoom in on screen at 0:10, lo-fi beat",
            boxHeight = 108.dp,
            isVoiceSupported = voiceState.isSupported,
            isListening = voiceState.isListening && activeVoiceField == VoiceTargetField.VOICE_OVER,
            liveVoiceText = if (activeVoiceField == VoiceTargetField.VOICE_OVER) voiceState.partialText else "",
            onMicClick = { onToggleVoiceInput(VoiceTargetField.VOICE_OVER) }
        )
    }
}

@Composable
private fun AssetSectionCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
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
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreatorColors.TextSecondary
                    )
                }
                if (actionLabel != null && onActionClick != null) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.IndigoPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onActionClick)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun LinksOnlyEditorCard(
    linksText: String,
    onUpdateLinks: (String) -> Unit,
    onOpenStudioPicker: () -> Unit
) {
    var draftUrl by remember { mutableStateOf("") }
    val trimmed = draftUrl.trim()
    val urlValid = isValidWebUrl(trimmed)
    val showError = trimmed.isNotEmpty() && !urlValid
    val savedLinks = remember(linksText) {
        linksText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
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
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Links & References (URLs only)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = "Reference URLs, affiliate links, tools & sources mentioned in video",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreatorColors.TextSecondary
                    )
                }
                Text(
                    text = "+ From Studio",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.IndigoPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenStudioPicker)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = draftUrl,
                    onValueChange = { draftUrl = it },
                    label = { Text("Paste URL / Link") },
                    placeholder = { Text("https://...") },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Only valid links allowed (e.g. https://...)") }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = editorFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val normalized = normalizeWebUrl(trimmed)
                        if (normalized.isNotEmpty()) {
                            val updated = (savedLinks + normalized).distinct()
                            onUpdateLinks(updated.joinToString("\n"))
                            draftUrl = ""
                        }
                    },
                    enabled = urlValid,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreatorColors.ButtonPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text("+ Add", fontWeight = FontWeight.Bold)
                }
            }

            if (savedLinks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    savedLinks.forEachIndexed { index, url ->
                        Surface(
                            color = CreatorColors.SpotlightStart,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreatorColors.SkyBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Remove",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreatorColors.DangerRed,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            val remaining = savedLinks.filterIndexed { i, _ -> i != index }
                                            onUpdateLinks(remaining.joinToString("\n"))
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioInsertBottomSheet(
    captions: List<CaptionTemplate>,
    links: List<CreatorLink>,
    hashtags: List<HashtagGroup>,
    onInsertCaption: (String) -> Unit,
    onInsertDescription: (String) -> Unit,
    onInsertLinks: (String) -> Unit,
    onInsertHashtags: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(1.takeIf { links.isNotEmpty() && captions.isEmpty() } ?: 0) }
    var selectedLinkIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreatorColors.ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Insert from Studio",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CreatorColors.TextPrimary
            )

            Surface(
                color = CreatorColors.GlassSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "Captions (${captions.size})",
                        "Links (${links.size})",
                        "Hashtags (${hashtags.size})"
                    ).forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) CreatorColors.GlassElevated else Color.Transparent)
                                .clickable { activeTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) CreatorColors.IndigoDeep else CreatorColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (activeTab == 1 && selectedLinkIds.isNotEmpty()) {
                Button(
                    onClick = {
                        val bundleText = links
                            .filter { it.id in selectedLinkIds }
                            .joinToString("\n") { it.url }
                        onInsertLinks(bundleText)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreatorColors.ButtonPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Insert ${selectedLinkIds.size} Selected Links", fontWeight = FontWeight.Bold)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        if (captions.isEmpty()) {
                            item {
                                Text(
                                    text = "No saved captions in Studio yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreatorColors.TextMuted,
                                    modifier = Modifier.padding(vertical = 18.dp)
                                )
                            }
                        } else {
                            items(captions, key = { it.id }) { cap ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PlatformBadge(cap.platform)
                                            Text(
                                                text = cap.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CreatorColors.TextPrimary
                                            )
                                        }
                                        Text(
                                            text = cap.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreatorColors.TextSecondary,
                                            maxLines = 2
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onInsertCaption(cap.content) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("+ Caption", style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                onClick = { onInsertDescription(cap.content) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("+ Description", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (links.isEmpty()) {
                            item {
                                Text(
                                    text = "No saved links in Studio yet. Add outfit/product links in the Studio tab!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreatorColors.TextMuted,
                                    modifier = Modifier.padding(vertical = 18.dp)
                                )
                            }
                        } else {
                            items(links, key = { it.id }) { link ->
                                val picked = link.id in selectedLinkIds
                                Card(
                                    modifier = Modifier.clickable {
                                        selectedLinkIds = if (picked) selectedLinkIds - link.id else selectedLinkIds + link.id
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (picked) CreatorColors.SpotlightStart else CreatorColors.GlassSurface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (picked) CreatorColors.IndigoPrimary else CreatorColors.GlassBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = link.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CreatorColors.TextPrimary
                                            )
                                            Text(
                                                text = if (picked) "✓ Selected" else link.category.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (picked) CreatorColors.IndigoPrimary else CreatorColors.TextMuted,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = link.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreatorColors.SkyBlue,
                                            maxLines = 1
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onInsertLinks(link.url) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("+ Links", style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                onClick = { onInsertDescription(link.formatForCopy()) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("+ Description", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (hashtags.isEmpty()) {
                            item {
                                Text(
                                    text = "No saved hashtag groups in Studio yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreatorColors.TextMuted,
                                    modifier = Modifier.padding(vertical = 18.dp)
                                )
                            }
                        } else {
                            items(hashtags, key = { it.id }) { group ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                                    border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = CreatorColors.TextPrimary
                                        )
                                        Text(
                                            text = group.hashtags,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreatorColors.IndigoDeep
                                        )
                                        OutlinedButton(
                                            onClick = { onInsertHashtags(group.hashtags) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("+ Insert Hashtags", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean read-only overview of the saved script and all production details.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptOverviewContent(
    script: Script,
    onEdit: () -> Unit,
    onOpenTeleprompter: () -> Unit,
    onWatchRecordedVideo: (String) -> Unit,
    onToggleSentUsed: () -> Unit,
    onCopySection: (label: String, text: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Quick Record & Edit Action CTAs at Top
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenTeleprompter,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, CreatorColors.ButtonSecondary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = CreatorColors.ButtonSecondary
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = CreatorIcons.VideoCamera,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Record Video",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatorColors.ButtonPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = CreatorIcons.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Edit Script",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 1. Hero Header Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(CreatorColors.SpotlightStart, CreatorColors.GlassSurface)
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlatformBadge(script.platform)
                        StatusBadge(script.status)
                        SentStatusBadge(
                            script = script,
                            showPending = script.publishingDateMillis != null
                        )
                        Surface(
                            color = CreatorColors.ChipSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Text(
                                text = script.category.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = CreatorColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (script.isPinned || script.isFavorite) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (script.isPinned) {
                                Icon(
                                    imageVector = CreatorIcons.PinFilled,
                                    contentDescription = "Pinned Script",
                                    tint = CreatorColors.IndigoPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (script.isFavorite) {
                                Icon(
                                    imageVector = CreatorIcons.StarFilled,
                                    contentDescription = "Favorite Script",
                                    tint = CreatorColors.AmberGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = script.title.ifBlank { "Untitled Script" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (script.editorName.isNotBlank()) {
                        Text(
                            text = "Editor: ${script.editorName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreatorColors.TextSecondary
                        )
                    }
                    script.publishingDateMillis?.let { millis ->
                        Text(
                            text = "Scheduled: ${DateFormatter.formatDate(millis)} at ${DateFormatter.formatTime12Hour(millis)}" +
                                if (script.reminderEnabled) " • Reminder On" else "",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreatorColors.TextSecondary
                        )
                    }
                    script.reminderSentAtMillis?.let { deliveredAt ->
                        Text(
                            text = "Reminder Notification Sent: ${DateFormatter.formatDate(deliveredAt)} at ${DateFormatter.formatTime12Hour(deliveredAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreatorColors.SkyBlue
                        )
                    }
                    Text(
                        text = "${script.wordCount} words • ${script.estimatedReadLabel} • Saved ${DateFormatter.formatDate(script.updatedAtMillis)}, ${DateFormatter.formatTime12Hour(script.updatedAtMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreatorColors.TextMuted
                    )
                }

                if (script.recordedVideoUri.isNotBlank()) {
                    Surface(
                        onClick = { onWatchRecordedVideo(script.recordedVideoUri) },
                        shape = RoundedCornerShape(12.dp),
                        color = CreatorColors.CoralAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CreatorColors.CoralAccent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CreatorIcons.PlayArrow,
                                contentDescription = null,
                                tint = CreatorColors.CoralAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Watch Recorded Take",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.CoralAccent
                            )
                        }
                    }
                }

                Surface(
                    onClick = onToggleSentUsed,
                    shape = RoundedCornerShape(12.dp),
                    color = if (script.sentAtMillis != null) {
                        CreatorColors.MintGreen.copy(alpha = 0.14f)
                    } else {
                        CreatorColors.GlassSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (script.sentAtMillis != null) {
                            CreatorColors.MintGreen.copy(alpha = 0.45f)
                        } else {
                            CreatorColors.IndigoPrimary.copy(alpha = 0.35f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Check,
                            contentDescription = null,
                            tint = if (script.sentAtMillis != null) CreatorColors.MintGreen else CreatorColors.IndigoDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (script.sentAtMillis != null) {
                                "Marked as Sent (Tap to undo)"
                            } else {
                                "Mark as Sent"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (script.sentAtMillis != null) CreatorColors.MintGreen else CreatorColors.IndigoDeep
                        )
                    }
                }
            }
        }

        // 2. Hook / Summary
        if (script.description.isNotBlank()) {
            OverviewSectionCard(
                title = "Hook / Summary",
                content = script.description,
                containerColor = CreatorColors.SpotlightStart.copy(alpha = 0.65f)
            )
        }

        // 3. Full Script Body (Always visible in Overview)
        if (script.body.isNotBlank()) {
            OverviewSectionCard(
                title = "Full Script",
                content = script.body,
                onCopy = { onCopySection("Full Script", script.body) }
            )
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEdit),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Full Script",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.IndigoDeep
                    )
                    Text(
                        text = "No script written yet. Tap Edit to start writing your script.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreatorColors.TextMuted
                    )
                }
            }
        }

        // 4. Optional Production Assets & Notes
        if (script.instagramCaption.isNotBlank()) {
            OverviewSectionCard(
                title = "${script.platform.label} Caption / Post",
                content = script.instagramCaption,
                onCopy = { onCopySection("Caption", script.instagramCaption) }
            )
        }

        if (script.youtubeDescription.isNotBlank()) {
            OverviewSectionCard(
                title = "Detailed Description / Show Notes",
                content = script.youtubeDescription,
                onCopy = { onCopySection("Description", script.youtubeDescription) }
            )
        }

        if (script.links.isNotBlank()) {
            OverviewSectionCard(
                title = "Links & References",
                content = script.links,
                textColor = CreatorColors.SkyBlue,
                onCopy = { onCopySection("Links", script.links) }
            )
        }

        if (script.hashtags.isNotBlank()) {
            OverviewSectionCard(
                title = "Hashtags",
                content = script.hashtags,
                textColor = CreatorColors.IndigoDeep,
                onCopy = { onCopySection("Hashtags", script.hashtags) }
            )
        }

        if (script.thumbnailIdea.isNotBlank()) {
            OverviewSectionCard(
                title = "Thumbnail Idea",
                content = script.thumbnailIdea,
                onCopy = { onCopySection("Thumbnail Idea", script.thumbnailIdea) }
            )
        }

        if (script.voiceOverNotes.isNotBlank()) {
            OverviewSectionCard(
                title = "Voice-Over Notes",
                content = script.voiceOverNotes,
                onCopy = { onCopySection("Voice-Over Notes", script.voiceOverNotes) }
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OverviewSectionCard(
    title: String,
    content: String,
    containerColor: Color = CreatorColors.GlassSurface,
    textColor: Color = CreatorColors.TextPrimary,
    onCopy: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.IndigoDeep
                )
                if (onCopy != null) {
                    Surface(
                        onClick = onCopy,
                        shape = RoundedCornerShape(999.dp),
                        color = CreatorColors.SpotlightStart,
                        border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = CreatorIcons.Copy,
                                contentDescription = "Copy $title",
                                tint = CreatorColors.IndigoDeep,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Copy",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = CreatorColors.IndigoDeep
                            )
                        }
                    }
                }
            }
            SelectionContainer {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                    color = textColor
                )
            }
        }
    }
}
