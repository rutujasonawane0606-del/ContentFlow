package com.contentflow.app.ui.captions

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.OutlinedButton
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
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CaptionHashtagScreen(
    viewModel: CaptionHashtagViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingCaption by remember { mutableStateOf<CaptionTemplate?>(null) }
    var showCaptionDialog by remember { mutableStateOf(false) }

    var editingHashtagGroup by remember { mutableStateOf<HashtagGroup?>(null) }
    var showHashtagDialog by remember { mutableStateOf(false) }

    var copiedItemId by remember { mutableStateOf<String?>(null) }
    var snackbarJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(copiedItemId) {
        if (copiedItemId != null) {
            delay(2500L)
            copiedItemId = null
        }
    }

    fun triggerCopy(itemId: String, label: String, text: String, message: String) {
        viewModel.copyToClipboard(label, text)
        copiedItemId = itemId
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

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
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
                                Text(
                                    text = actionText,
                                    color = CreatorColors.MintGreen,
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
                        Text(
                            text = data.visuals.message,
                            fontWeight = FontWeight.SemiBold
                        )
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
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header + Gradient '+ Add' Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Captions & Tags",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CreatorColors.TextPrimary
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
                                if (state.activeTab == 2) {
                                    editingHashtagGroup = null
                                    showHashtagDialog = true
                                } else {
                                    editingCaption = null
                                    showCaptionDialog = true
                                }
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
                                text = "Add",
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
                            text = "Search captions & hashtag groups...",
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
                        focusedBorderColor = CreatorColors.IndigoPrimary,
                        unfocusedBorderColor = CreatorColors.GlassBorder
                    )
                )

                // Segmented Sub-Tabs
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
                        listOf("IG Captions", "YT Desc", "Hashtags").forEachIndexed { index, title ->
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.activeTab) {
                    0 -> {
                        items(state.instagramCaptions, key = { it.id }) { item ->
                            CaptionTemplateCard(
                                template = item,
                                isCopied = copiedItemId == item.id,
                                onCopy = {
                                    triggerCopy(item.id, item.title, item.content, "Instagram caption copied!")
                                },
                                onToggleFavorite = { viewModel.toggleCaptionFavorite(item) },
                                onEdit = {
                                    editingCaption = item
                                    showCaptionDialog = true
                                },
                                onDelete = { viewModel.deleteCaption(item.id) }
                            )
                        }
                    }
                    1 -> {
                        items(state.youtubeDescriptions, key = { it.id }) { item ->
                            CaptionTemplateCard(
                                template = item,
                                isCopied = copiedItemId == item.id,
                                onCopy = {
                                    triggerCopy(item.id, item.title, item.content, "YouTube description copied!")
                                },
                                onToggleFavorite = { viewModel.toggleCaptionFavorite(item) },
                                onEdit = {
                                    editingCaption = item
                                    showCaptionDialog = true
                                },
                                onDelete = { viewModel.deleteCaption(item.id) }
                            )
                        }
                    }
                    else -> {
                        items(state.hashtagGroups, key = { it.id }) { group ->
                            HashtagGroupCard(
                                group = group,
                                isCopied = copiedItemId == group.id,
                                onCopy = {
                                    triggerCopy(group.id, group.name, group.hashtags, "Hashtags copied!")
                                },
                                onEdit = {
                                    editingHashtagGroup = group
                                    showHashtagDialog = true
                                },
                                onDelete = { viewModel.deleteHashtagGroup(group.id) }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showCaptionDialog) {
        CaptionEditorDialog(
            initial = editingCaption,
            defaultPlatform = if (state.activeTab == 1) PlatformType.YOUTUBE else PlatformType.INSTAGRAM,
            onSave = { title, content, platform ->
                viewModel.saveCaption(editingCaption?.id, title, content, platform)
                showCaptionDialog = false
            },
            onDismiss = { showCaptionDialog = false }
        )
    }

    if (showHashtagDialog) {
        HashtagGroupDialog(
            initial = editingHashtagGroup,
            onSave = { name, category, tags ->
                viewModel.saveHashtagGroup(editingHashtagGroup?.id, name, category, tags)
                showHashtagDialog = false
            },
            onDismiss = { showHashtagDialog = false }
        )
    }
}

@Composable
private fun CaptionTemplateCard(
    template: CaptionTemplate,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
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
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformBadge(template.platform)
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CreatorColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (template.isFavorite) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (template.isFavorite) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = template.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onCopy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCopied) CreatorColors.MintGreen else CreatorColors.IndigoPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isCopied) CreatorIcons.Check else CreatorIcons.Copy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCopied) "Copied!" else "Copy Caption")
                }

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

@Composable
private fun HashtagGroupCard(
    group: HashtagGroup,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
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
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = CreatorColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = CreatorColors.IndigoPrimary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = group.category.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = CreatorColors.IndigoDeep,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = group.hashtags,
                style = MaterialTheme.typography.bodyMedium,
                color = CreatorColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isCopied) CreatorColors.MintGreen.copy(alpha = 0.18f) else Color.Transparent,
                        contentColor = if (isCopied) CreatorColors.MintGreen else CreatorColors.IndigoLight
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isCopied) CreatorColors.MintGreen else CreatorColors.IndigoPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isCopied) CreatorIcons.Check else CreatorIcons.Copy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCopied) "Copied!" else "Copy Hashtags")
                }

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

@Composable
private fun CaptionEditorDialog(
    initial: CaptionTemplate?,
    defaultPlatform: PlatformType,
    onSave: (String, String, PlatformType) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var platform by remember { mutableStateOf(initial?.platform ?: defaultPlatform) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Save Caption / Description" else "Edit Template") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PlatformType.INSTAGRAM, PlatformType.YOUTUBE).forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Template Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (platform == PlatformType.YOUTUBE) "YouTube Description" else "Instagram Caption") },
                    singleLine = false,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && content.isNotBlank(),
                onClick = { onSave(title, content, platform) }
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HashtagGroupDialog(
    initial: HashtagGroup?,
    onSave: (String, ScriptCategory, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: ScriptCategory.TECH) }
    var hashtags by remember { mutableStateOf(initial?.hashtags ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Hashtag Group" else "Edit Hashtag Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name (उदा. Tech Reels)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ScriptCategory.TECH,
                        ScriptCategory.EDUCATION,
                        ScriptCategory.ENTERTAINMENT,
                        ScriptCategory.TRENDING,
                        ScriptCategory.VLOG
                    ).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = hashtags,
                    onValueChange = { hashtags = it },
                    label = { Text("Hashtags") },
                    placeholder = { Text("#MarathiTech #Reels #Trending") },
                    singleLine = false,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && hashtags.isNotBlank(),
                onClick = { onSave(name, category, hashtags) }
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
