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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.LinkCategory
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.isValidWebUrl
import com.contentflow.app.domain.model.normalizeWebUrl
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.components.PlatformSelector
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

    var editingLink by remember { mutableStateOf<CreatorLink?>(null) }
    var showLinkDialog by remember { mutableStateOf(false) }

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
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Unified Creator Studio Header + Dynamic Gradient Add CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Creator Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.TextPrimary
                        )
                        Text(
                            text = "Quick-copy bank for Captions, Product/Outfit Links & Hashtags",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreatorColors.TextSecondary
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                )
                            )
                            .clickable {
                                when (state.activeTab) {
                                    0 -> {
                                        editingCaption = null
                                        showCaptionDialog = true
                                    }
                                    1 -> {
                                        editingLink = null
                                        showLinkDialog = true
                                    }
                                    else -> {
                                        editingHashtagGroup = null
                                        showHashtagDialog = true
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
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
                                text = when (state.activeTab) {
                                    0 -> "Caption"
                                    1 -> "Link"
                                    else -> "Hashtags"
                                },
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
                            text = when (state.activeTab) {
                                0 -> "Search captions & post templates..."
                                1 -> "Search outfit, affiliate or social links..."
                                else -> "Search hashtag groups..."
                            },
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

                // Clean Single 3-Tab Switcher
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
                        listOf("Captions", "Links", "Hashtags").forEachIndexed { index, title ->
                            val selected = state.activeTab == index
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

                if (state.activeTab == 0) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedPlatform == null,
                                onClick = { viewModel.selectPlatform(null) },
                                label = { Text("All Platforms") }
                            )
                        }
                        items(state.availablePlatforms) { platform ->
                            FilterChip(
                                selected = state.selectedPlatform == platform,
                                onClick = {
                                    viewModel.selectPlatform(
                                        if (state.selectedPlatform == platform) null else platform
                                    )
                                },
                                label = { Text(platform.label) }
                            )
                        }
                    }
                } else if (state.activeTab == 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedLinkCategory == null,
                                onClick = { viewModel.selectLinkCategory(null) },
                                label = { Text("All Links") }
                            )
                        }
                        items(state.availableLinkCategories) { category ->
                            FilterChip(
                                selected = state.selectedLinkCategory == category,
                                onClick = {
                                    viewModel.selectLinkCategory(
                                        if (state.selectedLinkCategory == category) null else category
                                    )
                                },
                                label = { Text(category.label) }
                            )
                        }
                    }

                    if (state.selectedBundleLinkIds.isNotEmpty()) {
                        Surface(
                            color = CreatorColors.SpotlightStart,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${state.selectedBundleLinkIds.size} link(s) selected",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = CreatorColors.IndigoDeep
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = viewModel::clearBundleSelection) {
                                        Text("Clear", color = CreatorColors.TextSecondary)
                                    }
                                    Button(
                                        onClick = {
                                            val count = viewModel.copySelectedBundle()
                                            if (count > 0) {
                                                triggerCopy(
                                                    itemId = "bundle",
                                                    label = "Links Bundle",
                                                    text = "",
                                                    message = "Copied $count links bundle!"
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CreatorColors.ButtonPrimary,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Copy Bundle", fontWeight = FontWeight.Bold)
                                    }
                                }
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
                        if (state.captions.isEmpty()) {
                            val platformLabel = state.selectedPlatform?.label ?: "Your Apps"
                            item {
                                EmptyVaultCard(
                                    title = "Save Reusable Captions & Posts",
                                    subtitle = "Store hooks, CTAs, bio links, or descriptions for $platformLabel — copy anytime in 1 tap.",
                                    actionLabel = "+ Add Caption Template",
                                    onActionClick = {
                                        editingCaption = null
                                        showCaptionDialog = true
                                    }
                                )
                            }
                        } else {
                            items(state.captions, key = { it.id }) { item ->
                                CaptionTemplateCard(
                                    template = item,
                                    isCopied = copiedItemId == item.id,
                                    onCopy = {
                                        triggerCopy(item.id, item.title, item.content, "${item.platform.label} caption copied!")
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
                    }
                    1 -> {
                        if (state.links.isEmpty()) {
                            item {
                                EmptyVaultCard(
                                    title = "Save Product, Outfit & Social Links",
                                    subtitle = "Keep clothes/outfit URLs, affiliate links, promo codes & socials ready — copy 1 link or select multiple links together!",
                                    actionLabel = "+ Add First Link",
                                    onActionClick = {
                                        editingLink = null
                                        showLinkDialog = true
                                    }
                                )
                            }
                        } else {
                            items(state.links, key = { it.id }) { link ->
                                CreatorLinkCard(
                                    link = link,
                                    isSelectedForBundle = link.id in state.selectedBundleLinkIds,
                                    isCopied = copiedItemId == link.id,
                                    onToggleBundle = { viewModel.toggleBundleSelection(link.id) },
                                    onCopyUrl = {
                                        triggerCopy(link.id, link.title, link.url, "Link URL copied!")
                                    },
                                    onCopyFormatted = {
                                        triggerCopy(link.id, link.title, link.formatForCopy(), "Copied ${link.title} + Link!")
                                    },
                                    onOpenUrl = { viewModel.openUrl(link.url) },
                                    onToggleFavorite = { viewModel.toggleLinkFavorite(link) },
                                    onEdit = {
                                        editingLink = link
                                        showLinkDialog = true
                                    },
                                    onDelete = { viewModel.deleteLink(link.id) }
                                )
                            }
                        }
                    }
                    else -> {
                        if (state.hashtagGroups.isEmpty()) {
                            item {
                                EmptyVaultCard(
                                    title = "Organize Hashtag Groups",
                                    subtitle = "Create niche packs (like #TechReels or #DailyVlog) and copy the whole set in one tap.",
                                    actionLabel = "+ Add Hashtag Group",
                                    onActionClick = {
                                        editingHashtagGroup = null
                                        showHashtagDialog = true
                                    }
                                )
                            }
                        } else {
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
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showCaptionDialog) {
        CaptionEditorDialog(
            initial = editingCaption,
            defaultPlatform = state.selectedPlatform ?: PlatformType.INSTAGRAM,
            onSave = { title, content, platform ->
                viewModel.saveCaption(editingCaption?.id, title, content, platform)
                showCaptionDialog = false
            },
            onDismiss = { showCaptionDialog = false }
        )
    }

    if (showLinkDialog) {
        LinkEditorDialog(
            initial = editingLink,
            defaultCategory = state.selectedLinkCategory ?: LinkCategory.FASHION,
            onSave = { title, url, note, category ->
                viewModel.saveLink(
                    existingId = editingLink?.id,
                    title = title,
                    url = url,
                    note = note,
                    category = category,
                    isFavorite = editingLink?.isFavorite ?: false
                )
                showLinkDialog = false
            },
            onDismiss = { showLinkDialog = false }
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
private fun EmptyVaultCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CreatorColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CreatorColors.TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatorColors.ButtonPrimary,
                    contentColor = Color.White
                )
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Soft-pastel icon pill used in Studio card footers (Open link, Edit, Delete).
 */
@Composable
private fun StudioActionPill(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    borderColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun StudioCardActionRow(
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenUrl: (() -> Unit)? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onOpenUrl != null) {
            StudioActionPill(
                icon = CreatorIcons.OpenInNew,
                contentDescription = "Open in Browser",
                containerColor = CreatorColors.SkyBlue.copy(alpha = 0.12f),
                borderColor = CreatorColors.SkyBlue.copy(alpha = 0.28f),
                iconTint = CreatorColors.SkyBlue,
                onClick = onOpenUrl
            )
        }
        StudioActionPill(
            icon = CreatorIcons.Edit,
            contentDescription = "Edit",
            containerColor = CreatorColors.SpotlightStart,
            borderColor = CreatorColors.IndigoPrimary.copy(alpha = 0.25f),
            iconTint = CreatorColors.IndigoDeep,
            onClick = onEdit
        )
        StudioActionPill(
            icon = CreatorIcons.Delete,
            contentDescription = "Delete",
            containerColor = CreatorColors.DangerRed.copy(alpha = 0.10f),
            borderColor = CreatorColors.DangerRed.copy(alpha = 0.25f),
            iconTint = CreatorColors.DangerRed,
            onClick = onDelete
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
                        containerColor = if (isCopied) CreatorColors.MintGreen else CreatorColors.ButtonPrimary,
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

                StudioCardActionRow(
                    onEdit = onEdit,
                    onDelete = onDelete
                )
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

                StudioCardActionRow(
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun studioInputColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CreatorColors.GlassSurface,
    unfocusedContainerColor = CreatorColors.GlassSurface,
    focusedBorderColor = CreatorColors.InputFocusOutline,
    unfocusedBorderColor = CreatorColors.GlassBorder,
    focusedLabelColor = CreatorColors.InputFocusOutline,
    unfocusedLabelColor = CreatorColors.TextSecondary,
    cursorColor = CreatorColors.InputFocusOutline
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioSheetShell(
    title: String,
    subtitle: String,
    accentColor: Color = CreatorColors.ButtonPrimary,
    saveLabel: String,
    saveEnabled: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreatorColors.ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Soft Colored Gradient Banner Header
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.14f),
                                    CreatorColors.SpotlightEnd
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(accentColor, CreatorColors.CoralAccent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Captions,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.TextPrimary
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreatorColors.TextSecondary
                        )
                    }
                }
            }

            content()

            // Action Buttons Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                    modifier = Modifier
                        .weight(0.4f)
                        .height(48.dp)
                ) {
                    Text("Cancel", color = CreatorColors.TextSecondary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onSave,
                    enabled = saveEnabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                        disabledContainerColor = CreatorColors.PipelineInactive,
                        disabledContentColor = CreatorColors.TextMuted
                    ),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(48.dp)
                ) {
                    Text(saveLabel, fontWeight = FontWeight.Bold)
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
    val platformColor = CreatorColors.platformColor(platform)

    StudioSheetShell(
        title = if (initial == null) "Create Caption / Post Template" else "Edit Caption Template",
        subtitle = "Save reusable hooks, CTAs or descriptions for ${platform.label}",
        accentColor = platformColor,
        saveLabel = if (initial == null) "Save Template" else "Update Template",
        saveEnabled = title.isNotBlank() && content.isNotBlank(),
        onSave = { onSave(title, content, platform) },
        onDismiss = onDismiss
    ) {
        Text(
            text = "Choose App / Platform",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = CreatorColors.TextPrimary
        )

        PlatformSelector(
            selectedPlatform = platform,
            onPlatformSelected = { platform = it },
            compact = true
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Template Title") },
            placeholder = { Text("उदा. Reel Hook + CTA / YT Bio Links") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = studioInputColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${platform.label} Caption / Post",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = CreatorColors.TextPrimary
                )
                Text(
                    text = "${content.length} chars",
                    style = MaterialTheme.typography.labelSmall,
                    color = CreatorColors.TextMuted
                )
            }
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Write your ready-to-copy caption, post or description here...") },
                singleLine = false,
                maxLines = Int.MAX_VALUE,
                shape = RoundedCornerShape(14.dp),
                colors = studioInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 155.dp, max = 230.dp)
            )
        }
    }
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
    var isOtherExpanded by remember {
        mutableStateOf(
            initial != null && !ScriptCategory.isBuiltInNonOther(initial.category)
        )
    }
    var customCategoryText by remember {
        mutableStateOf(
            if (initial != null &&
                initial.category != ScriptCategory.OTHER &&
                !ScriptCategory.isBuiltInNonOther(initial.category)
            ) {
                initial.category.label
            } else {
                ""
            }
        )
    }
    var hashtags by remember { mutableStateOf(initial?.hashtags ?: "") }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = CreatorColors.GlassSurface,
        labelColor = CreatorColors.TextSecondary,
        selectedContainerColor = CreatorColors.SpotlightStart,
        selectedLabelColor = CreatorColors.IndigoDeep
    )

    StudioSheetShell(
        title = if (initial == null) "New Hashtag Group" else "Edit Hashtag Group",
        subtitle = "Bundle niche hashtags together to paste in 1 click",
        accentColor = CreatorColors.CoralAccent,
        saveLabel = if (initial == null) "Save Group" else "Update Group",
        saveEnabled = name.isNotBlank() && hashtags.isNotBlank(),
        onSave = { onSave(name, category, hashtags) },
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Group Name (उदा. Fashion Reels)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = studioInputColors(),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ScriptCategory.entries.forEach { cat ->
                val selected = if (cat == ScriptCategory.OTHER) {
                    isOtherExpanded || !ScriptCategory.isBuiltInNonOther(category)
                } else {
                    !isOtherExpanded && category == cat
                }
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (cat == ScriptCategory.OTHER) {
                            isOtherExpanded = true
                            category = if (customCategoryText.isNotBlank()) {
                                ScriptCategory.custom(customCategoryText)
                            } else {
                                ScriptCategory.OTHER
                            }
                        } else {
                            isOtherExpanded = false
                            category = cat
                        }
                    },
                    colors = chipColors,
                    label = { Text(cat.label) }
                )
            }
        }
        if (isOtherExpanded || !ScriptCategory.isBuiltInNonOther(category)) {
            OutlinedTextField(
                value = customCategoryText,
                onValueChange = { value ->
                    customCategoryText = value
                    category = if (value.isNotBlank()) {
                        ScriptCategory.custom(value)
                    } else {
                        ScriptCategory.OTHER
                    }
                },
                label = { Text("Custom Category Name (Optional)") },
                placeholder = { Text("उदा. Fashion, Fitness, Comedy (किंवा Other ठेवा)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = studioInputColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = hashtags,
            onValueChange = { hashtags = it },
            label = { Text("Hashtags") },
            placeholder = { Text("#MarathiCreator #OOTD #Reels") },
            singleLine = false,
            maxLines = Int.MAX_VALUE,
            shape = RoundedCornerShape(14.dp),
            colors = studioInputColors(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 180.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatorLinkCard(
    link: CreatorLink,
    isSelectedForBundle: Boolean,
    isCopied: Boolean,
    onToggleBundle: () -> Unit,
    onCopyUrl: () -> Unit,
    onCopyFormatted: () -> Unit,
    onOpenUrl: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelectedForBundle) CreatorColors.SpotlightStart else CreatorColors.GlassSurface
        ),
        border = BorderStroke(
            width = if (isSelectedForBundle) 1.5.dp else 1.dp,
            color = if (isSelectedForBundle) CreatorColors.IndigoPrimary else CreatorColors.GlassBorder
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = CreatorColors.IndigoPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = link.category.label,
                            color = CreatorColors.IndigoDeep,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleBundle),
                        color = if (isSelectedForBundle) CreatorColors.IndigoPrimary else CreatorColors.ChipSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelectedForBundle) CreatorColors.IndigoPrimary else CreatorColors.GlassBorder
                        )
                    ) {
                        Text(
                            text = if (isSelectedForBundle) "✓ Bundled" else "+ Bundle",
                            color = if (isSelectedForBundle) Color.White else CreatorColors.TextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (link.isFavorite) CreatorIcons.StarFilled else CreatorIcons.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (link.isFavorite) CreatorColors.AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = link.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary
                )
                Text(
                    text = link.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = CreatorColors.SkyBlue,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenUrl)
                )
                if (link.note.isNotBlank()) {
                    Text(
                        text = link.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreatorColors.TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onCopyUrl,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCopied) CreatorColors.MintGreen else CreatorColors.ButtonPrimary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = if (isCopied) CreatorIcons.Check else CreatorIcons.Copy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isCopied) "Copied!" else "Copy Link",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    OutlinedButton(
                        onClick = onCopyFormatted,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Copy Name+URL",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreatorColors.TextPrimary
                        )
                    }
                }

                StudioCardActionRow(
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onOpenUrl = onOpenUrl
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkEditorDialog(
    initial: CreatorLink?,
    defaultCategory: LinkCategory,
    onSave: (String, String, String, LinkCategory) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var url by remember { mutableStateOf(initial?.url ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    val startCat = initial?.category ?: defaultCategory
    val startIsCustom = !LinkCategory.isPreset(startCat)
    var category by remember {
        mutableStateOf(if (startIsCustom) LinkCategory.OTHER else startCat)
    }
    var customCategoryName by remember {
        mutableStateOf(if (startIsCustom) startCat.label else "")
    }

    val urlTrimmed = url.trim()
    val urlValid = isValidWebUrl(urlTrimmed)
    val showUrlError = urlTrimmed.isNotEmpty() && !urlValid

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = CreatorColors.GlassSurface,
        labelColor = CreatorColors.TextSecondary,
        selectedContainerColor = CreatorColors.SpotlightStart,
        selectedLabelColor = CreatorColors.IndigoDeep
    )

    StudioSheetShell(
        title = if (initial == null) "Save Product / Outfit Link" else "Edit Link",
        subtitle = "Keep shopping, affiliate & social links ready for 1-tap copy",
        accentColor = CreatorColors.IndigoPrimary,
        saveLabel = if (initial == null) "Save Link" else "Update Link",
        saveEnabled = title.isNotBlank() && urlValid,
        onSave = {
            val finalCategory = if (category == LinkCategory.OTHER && customCategoryName.isNotBlank()) {
                LinkCategory.custom(customCategoryName)
            } else {
                category
            }
            onSave(title, normalizeWebUrl(urlTrimmed), note, finalCategory)
        },
        onDismiss = onDismiss
    ) {
        Text(
            text = "Link Category",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = CreatorColors.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LinkCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    colors = chipColors,
                    label = { Text(cat.label) }
                )
            }
        }
        if (category == LinkCategory.OTHER) {
            OutlinedTextField(
                value = customCategoryName,
                onValueChange = { customCategoryName = it },
                label = { Text("Custom Category Name (Optional)") },
                placeholder = { Text("उदा. Makeup, Jewellery, Home Decor (किंवा Other ठेवा)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = studioInputColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Item / Link Name") },
            placeholder = { Text("उदा. Festive Kurti Set / Mic Link") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = studioInputColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("URL / Link") },
            placeholder = { Text("https://...") },
            isError = showUrlError,
            supportingText = if (showUrlError) {
                { Text("Enter a valid link (e.g. https://amazon.in/...)") }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = studioInputColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note / Promo Code (Optional)") },
            placeholder = { Text("उदा. Use code RUTU10 for 10% off") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = studioInputColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
