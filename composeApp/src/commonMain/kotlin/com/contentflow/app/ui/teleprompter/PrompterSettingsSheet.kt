package com.contentflow.app.ui.teleprompter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.PrompterTextColor
import com.contentflow.app.domain.model.VideoQualityOption
import com.contentflow.app.ui.theme.CreatorColors
import com.contentflow.app.ui.theme.creatorSwitchColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrompterSettingsSheet(
    settings: PrompterSettings,
    showCameraOptions: Boolean = true,
    onUpdateSettings: ((PrompterSettings) -> PrompterSettings) -> Unit,
    onQualityChanged: () -> Unit,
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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Teleprompter Settings",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CreatorColors.TextPrimary
                )
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    color = CreatorColors.ButtonPrimary
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            SettingSlider(
                label = "Scroll Speed",
                valueText = "${settings.scrollSpeedDpPerSec.roundToInt()} dp/s",
                value = settings.scrollSpeedDpPerSec,
                range = 12f..140f,
                onValueChange = { v -> onUpdateSettings { it.copy(scrollSpeedDpPerSec = v) } }
            )

            SettingSlider(
                label = "Font Size",
                valueText = "${settings.fontSizeSp.roundToInt()} sp",
                value = settings.fontSizeSp,
                range = 16f..40f,
                onValueChange = { v -> onUpdateSettings { it.copy(fontSizeSp = v) } }
            )

            SettingSlider(
                label = "Background Opacity",
                valueText = "${(settings.backgroundOpacity * 100).roundToInt()}%",
                value = settings.backgroundOpacity,
                range = 0.0f..0.88f,
                onValueChange = { v -> onUpdateSettings { it.copy(backgroundOpacity = v) } }
            )

            SettingSlider(
                label = "Script Box Height",
                valueText = "${(settings.overlayHeightFraction * 100).roundToInt()}%",
                value = settings.overlayHeightFraction,
                range = 0.28f..0.58f,
                onValueChange = { v -> onUpdateSettings { it.copy(overlayHeightFraction = v) } }
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Script Text Color",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = CreatorColors.TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrompterTextColor.entries.forEach { option ->
                        val selected = settings.textColor == option
                        val swatchColor = Color(option.hexArgb)
                        Surface(
                            onClick = { onUpdateSettings { it.copy(textColor = option) } },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) CreatorColors.ButtonPrimary else CreatorColors.ChipSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CreatorColors.ButtonPrimary else CreatorColors.GlassBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            1.dp,
                                            if (selected) Color.White else CreatorColors.GlassBorder,
                                            CircleShape
                                        )
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else CreatorColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (showCameraOptions) {
                val isAutoBrightness = settings.screenBrightness < 0f
                val sliderBrightness = if (isAutoBrightness) 0.75f else settings.screenBrightness.coerceIn(0.1f, 1.0f)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Screen Brightness",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = CreatorColors.TextPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAutoBrightness) "Auto" else "${(sliderBrightness * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = CreatorColors.CoralAccent
                            )
                            Surface(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(screenBrightness = if (isAutoBrightness) 0.85f else -1f)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isAutoBrightness) CreatorColors.ButtonPrimary else CreatorColors.ChipSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isAutoBrightness) CreatorColors.ButtonPrimary else CreatorColors.GlassBorder
                                )
                            ) {
                                Text(
                                    text = "Auto",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAutoBrightness) Color.White else CreatorColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Slider(
                        value = sliderBrightness,
                        onValueChange = { v -> onUpdateSettings { it.copy(screenBrightness = v.coerceIn(0.1f, 1.0f)) } },
                        valueRange = 0.1f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = CreatorColors.ButtonPrimary,
                            activeTrackColor = CreatorColors.ButtonPrimary,
                            inactiveTrackColor = CreatorColors.PipelineInactive
                        )
                    )
                }
            }

            HorizontalDivider(color = CreatorColors.GlassBorder)

            if (showCameraOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Countdown Before Recording",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = CreatorColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Off", 3 to "3 sec", 5 to "5 sec").forEach { (sec, label) ->
                            FilterChip(
                                selected = settings.countdownSeconds == sec,
                                onClick = { onUpdateSettings { it.copy(countdownSeconds = sec) } },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CreatorColors.ButtonPrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = CreatorColors.ChipSurface,
                                    labelColor = CreatorColors.TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = settings.countdownSeconds == sec,
                                    borderColor = CreatorColors.GlassBorder,
                                    selectedBorderColor = CreatorColors.ButtonPrimary
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Video Quality",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = CreatorColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoQualityOption.entries.forEach { option ->
                            FilterChip(
                                selected = settings.videoQuality == option,
                                onClick = {
                                    if (settings.videoQuality != option) {
                                        onUpdateSettings { it.copy(videoQuality = option) }
                                        onQualityChanged()
                                    }
                                },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CreatorColors.ButtonPrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = CreatorColors.ChipSurface,
                                    labelColor = CreatorColors.TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = settings.videoQuality == option,
                                    borderColor = CreatorColors.GlassBorder,
                                    selectedBorderColor = CreatorColors.ButtonPrimary
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = CreatorColors.GlassBorder)

                SettingSwitch(
                    label = "Auto-scroll when recording starts",
                    checked = settings.autoScrollOnRecord,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(autoScrollOnRecord = checked) }
                    }
                )
            }

            SettingSwitch(
                label = "Eye-level reading guide",
                checked = settings.showReadingGuide,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(showReadingGuide = checked) }
                }
            )

            SettingSwitch(
                label = "Mirror text (for glass rigs)",
                checked = settings.mirrorMode,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(mirrorMode = checked) }
                }
            )

            if (showCameraOptions) {
                SettingSwitch(
                    label = "Record microphone audio",
                    checked = settings.audioEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(audioEnabled = checked) }
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = CreatorColors.TextPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = CreatorColors.CoralAccent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CreatorColors.ButtonPrimary,
                activeTrackColor = CreatorColors.ButtonPrimary,
                inactiveTrackColor = CreatorColors.PipelineInactive
            )
        )
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CreatorColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = creatorSwitchColors()
        )
    }
}
