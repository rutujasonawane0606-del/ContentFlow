package com.contentflow.app.ui.teleprompter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.formatPrompterDuration
import com.contentflow.app.domain.model.teleprompterBodyText
import com.contentflow.app.domain.model.teleprompterEstimatedSeconds
import com.contentflow.app.domain.model.teleprompterWordCount
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.components.PlatformBadge
import com.contentflow.app.ui.theme.CreatorColors

private val DarkStudioBg = Color(0xFF0A0C12)
private val DarkStudioSurface = Color(0xFF151822)
private val DarkStudioBorder = Color(0xFF2E3446)
private val DarkStudioTextPrimary = Color(0xFFF8FAFC)
private val DarkStudioTextSecondary = Color(0xFF94A3B8)

@Composable
fun ScriptPickerChip(
    scriptTitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = Color.Black.copy(alpha = 0.56f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = CreatorIcons.Scripts,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = scriptTitle.ifBlank { "Untitled Script" },
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (enabled) {
                Text(
                    text = "Switch",
                    color = CreatorColors.CoralAccent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScriptSwitcherBottomSheet(
    scripts: List<Script>,
    activeScriptId: String?,
    onSelectScript: (String) -> Unit,
    onCreateNewScript: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreatorColors.GlassElevated,
        contentColor = CreatorColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Choose Script to Record",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = "Using scripts from your ContentFlow library",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreatorColors.TextSecondary
                    )
                }
                Surface(
                    onClick = {
                        onDismiss()
                        onCreateNewScript()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = CreatorColors.IndigoPrimary
                ) {
                    Text(
                        text = "+ New",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(scripts, key = { it.id }) { item ->
                    val isSelected = item.id == activeScriptId
                    val estLabel = formatPrompterDuration(item.teleprompterEstimatedSeconds)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectScript(item.id)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) CreatorColors.IndigoPrimary.copy(alpha = 0.22f) else CreatorColors.GlassSurface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) CreatorColors.CoralAccent else CreatorColors.GlassBorder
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
                                    text = item.title.ifBlank { "Untitled Script" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CreatorColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${item.teleprompterWordCount} words • $estLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreatorColors.CoralAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlatformBadge(item.platform)
                                Text(
                                    text = item.teleprompterBodyText.replace("\n", " ").ifBlank { "Empty script body" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreatorColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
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
fun TeleprompterEmptyScriptsScreen(
    onBack: () -> Unit,
    onCreateNewScript: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreatorColors.ObsidianBg)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = CreatorIcons.VideoCamera,
            contentDescription = null,
            tint = CreatorColors.CoralAccent,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "No Scripts Ready Yet",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = CreatorColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Teleprompter uses your ContentFlow scripts. Write a script first, then come back here to read & record!",
            style = MaterialTheme.typography.bodyMedium,
            color = CreatorColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onCreateNewScript,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CreatorColors.CoralAccent,
                contentColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Create First Script", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back", color = DarkStudioTextSecondary)
        }
    }
}

@Composable
fun TeleprompterReadingOnlyStudio(
    scripts: List<Script>,
    activeScript: Script,
    settings: PrompterSettings,
    onSelectScript: (String) -> Unit,
    onUpdateSettings: ((PrompterSettings) -> PrompterSettings) -> Unit,
    onBack: () -> Unit,
    onEditScript: (String) -> Unit,
    onCreateNewScript: () -> Unit
) {
    val scrollState = rememberScrollState()
    var isScrolling by remember { mutableStateOf(false) }
    var showOverlay by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showScriptPicker by remember { mutableStateOf(false) }
    var resetTick by remember { mutableStateOf(0) }

    LaunchedEffect(resetTick) {
        if (resetTick > 0) {
            scrollState.animateScrollTo(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkStudioBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleGlassButton(
                    icon = CreatorIcons.ArrowBack,
                    contentDescription = "Back",
                    size = 38.dp,
                    onClick = onBack
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    ScriptPickerChip(
                        scriptTitle = activeScript.title,
                        enabled = true,
                        onClick = { showScriptPicker = true }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircleGlassButton(
                        icon = if (showOverlay) CreatorIcons.Visibility else CreatorIcons.VisibilityOff,
                        contentDescription = "Toggle script",
                        size = 38.dp,
                        onClick = { showOverlay = !showOverlay }
                    )
                    CircleGlassButton(
                        icon = CreatorIcons.Edit,
                        contentDescription = "Edit script",
                        size = 38.dp,
                        onClick = { onEditScript(activeScript.id) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showOverlay,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    TeleprompterOverlay(
                        scriptText = activeScript.teleprompterBodyText,
                        settings = settings,
                        isScrolling = isScrolling,
                        scrollState = scrollState,
                        onReachedEnd = { isScrolling = false },
                        onToggleScroll = { isScrolling = !isScrolling },
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(settings.overlayHeightFraction.coerceIn(0.42f, 0.85f))
                    )
                }
            }

            Text(
                text = "Reading & rehearsal mode (Live CameraX video recording runs on Android)",
                style = MaterialTheme.typography.labelSmall,
                color = DarkStudioTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DarkStudioSurface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, DarkStudioBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallPillButton(
                            icon = CreatorIcons.Replay,
                            label = "Top",
                            onClick = {
                                isScrolling = false
                                resetTick++
                            }
                        )
                        SmallPillButton(
                            icon = if (isScrolling) CreatorIcons.Pause else CreatorIcons.PlayArrow,
                            label = if (isScrolling) "Pause Scroll" else "Auto-Scroll",
                            isActive = isScrolling,
                            onClick = { isScrolling = !isScrolling }
                        )
                        SmallPillButton(
                            icon = CreatorIcons.Tune,
                            label = "Settings",
                            onClick = { showSettingsSheet = true }
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        PrompterSettingsSheet(
            settings = settings,
            showCameraOptions = false,
            onUpdateSettings = onUpdateSettings,
            onQualityChanged = {},
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showScriptPicker) {
        ScriptSwitcherBottomSheet(
            scripts = scripts,
            activeScriptId = activeScript.id,
            onSelectScript = { id ->
                isScrolling = false
                resetTick++
                onSelectScript(id)
            },
            onCreateNewScript = onCreateNewScript,
            onDismiss = { showScriptPicker = false }
        )
    }
}

@Composable
fun RecordingTimerBadge(
    durationSec: Int,
    isPaused: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rec_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPaused) 1f else 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_dot_alpha"
    )

    Surface(
        color = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(if (isPaused) CreatorColors.AmberGold else CreatorColors.CoralAccent)
            )
            Text(
                text = if (isPaused) "PAUSED • ${formatPrompterDuration(durationSec)}" else formatPrompterDuration(durationSec),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            )
        }
    }
}

@Composable
fun CircleGlassButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = Color.White,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = if (enabled) 0.48f else 0.24f))
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.16f else 0.06f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint.copy(alpha = if (enabled) 1f else 0.42f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun SmallPillButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isActive: Boolean = false,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (isActive) CreatorColors.CoralAccent else Color.White.copy(alpha = 0.09f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.45f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = if (enabled) 1f else 0.45f),
            style = MaterialTheme.typography.labelMedium
        )
    }
}
