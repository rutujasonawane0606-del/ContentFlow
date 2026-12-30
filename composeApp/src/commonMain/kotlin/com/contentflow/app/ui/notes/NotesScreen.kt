package com.contentflow.app.ui.notes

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.components.PlatformSelector
import com.contentflow.app.ui.theme.CreatorColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NotesScreen(
    onOpenScript: (String) -> Unit,
    viewModel: NotesViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingNote by remember { mutableStateOf<CreatorNote?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent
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
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Action Bar + Purpose Hint
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Capture rough ideas & trending topics",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreatorColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                )
                            )
                            .clickable {
                                editingNote = null
                                showNoteDialog = true
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = CreatorIcons.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New Idea",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Search ideas, trending topics, thumbnails...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            CreatorIcons.Search,
                            contentDescription = null,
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

                // Single Horizontal Filter Pill Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        NoteFilterPill(
                            label = "All",
                            selected = state.selectedType == null,
                            useGradient = true,
                            onClick = { viewModel.selectType(null) }
                        )
                    }
                    items(NoteType.entries) { type ->
                        NoteFilterPill(
                            label = type.label,
                            selected = state.selectedType == type,
                            onClick = {
                                viewModel.selectType(if (state.selectedType == type) null else type)
                            }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.notes.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
                            border = BorderStroke(1.dp, CreatorColors.GlassBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Capture Ideas Before Scripting",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CreatorColors.TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Save trending topics, video hooks, thumbnail ideas & voice-over notes here — then turn any note into a Script with 1 tap.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreatorColors.TextMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        editingNote = null
                                        showNoteDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CreatorColors.ButtonPrimary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("+ Add First Idea", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    items(state.notes, key = { it.id }) { note ->
                        CreatorNoteCard(
                            note = note,
                            onTogglePin = { viewModel.togglePin(note) },
                            onEdit = {
                                editingNote = note
                                showNoteDialog = true
                            },
                            onDelete = { viewModel.deleteNote(note.id) },
                            onConvertOrOpenScript = {
                                val linkedId = note.linkedScriptId
                                if (linkedId != null) {
                                    onOpenScript(linkedId)
                                } else {
                                    viewModel.convertToScript(note, onOpenScript)
                                }
                            }
                        )
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            initial = editingNote,
            onSave = { title, content, type, platform ->
                viewModel.saveNote(editingNote, title, content, type, platform)
                showNoteDialog = false
            },
            onDismiss = { showNoteDialog = false }
        )
    }
}

@Composable
private fun NoteFilterPill(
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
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
private fun CreatorNoteCard(
    note: CreatorNote,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConvertOrOpenScript: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(
            1.dp,
            if (note.isPinned) CreatorColors.IndigoPrimary.copy(alpha = 0.55f)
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
                    PlatformBadge(note.platform)
                    Surface(
                        color = CreatorColors.CoralAccent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CreatorColors.CoralAccent.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = note.type.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = CreatorColors.CoralAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (note.isPinned) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                        contentDescription = "Pin Note",
                        tint = if (note.isPinned) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                color = CreatorColors.TextPrimary
            )

            if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ctaShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .clip(ctaShape)
                        .background(CreatorColors.SpotlightStart)
                        .border(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                            ),
                            ctaShape
                        )
                        .clickable(onClick = onConvertOrOpenScript)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (note.linkedScriptId != null) "Open Linked Script" else "Convert to Script",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreatorColors.TextPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = DateFormatter.formatDate(note.updatedAtMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = CreatorColors.TextMuted
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = CreatorIcons.MoreHoriz,
                                contentDescription = "More Actions",
                                tint = CreatorColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteEditorDialog(
    initial: CreatorNote?,
    onSave: (String, String, NoteType, PlatformType) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: NoteType.CONTENT_IDEA) }
    var platform by remember { mutableStateOf(initial?.platform ?: PlatformType.INSTAGRAM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Save New Idea / Note" else "Edit Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteType.entries.forEach { noteType ->
                        FilterChip(
                            selected = type == noteType,
                            onClick = { type = noteType },
                            label = { Text(noteType.label) }
                        )
                    }
                }
                PlatformSelector(
                    selectedPlatform = platform,
                    onPlatformSelected = { platform = it },
                    compact = true
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title / Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Details (Concept / Thumbnail / Voice-over)") },
                    singleLine = false,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title, content, type, platform) }
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
