package com.contentflow.app.ui.teleprompter

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.coroutines.isActive

@Composable
fun TeleprompterOverlay(
    scriptText: String,
    settings: PrompterSettings,
    isScrolling: Boolean,
    scrollState: ScrollState,
    onReachedEnd: () -> Unit,
    onToggleScroll: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    // Sub-pixel accurate, frame-rate independent auto-scroll (60Hz/90Hz/120Hz)
    LaunchedEffect(isScrolling, settings.scrollSpeedDpPerSec, scrollState) {
        if (!isScrolling) return@LaunchedEffect

        var lastFrameNanos = 0L
        var accumulatedPx = 0f
        val speedPxPerSec = with(density) { settings.scrollSpeedDpPerSec.dp.toPx() }

        while (isActive) {
            val frameNanos = withFrameNanos { it }
            if (lastFrameNanos == 0L) {
                lastFrameNanos = frameNanos
                continue
            }

            val deltaSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = frameNanos

            if (scrollState.isScrollInProgress) {
                accumulatedPx = 0f
                continue
            }

            accumulatedPx += speedPxPerSec * deltaSeconds
            val wholePx = accumulatedPx.toInt()
            if (wholePx >= 1) {
                val maxScroll = scrollState.maxValue
                if (maxScroll > 0 && scrollState.value >= maxScroll) {
                    onReachedEnd()
                    break
                }
                val target = (scrollState.value + wholePx).coerceAtMost(maxScroll)
                accumulatedPx -= wholePx
                scrollState.scrollTo(target)
            }
        }
    }

    val containerShape = RoundedCornerShape(22.dp)
    val fontSize = settings.fontSizeSp.sp
    val lineHeight = (settings.fontSizeSp * 1.48f).sp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(Color.Black.copy(alpha = settings.backgroundOpacity.coerceIn(0f, 0.9f)))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (settings.backgroundOpacity > 0.1f) 0.16f else 0.08f),
                shape = containerShape
            )
            .then(
                if (onToggleScroll != null) {
                    Modifier.pointerInput(onToggleScroll) {
                        detectTapGestures(onTap = { onToggleScroll() })
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val overlayHeight = maxHeight
        val guideTopOffset = overlayHeight * 0.24f
        val guideHeight = with(density) { (lineHeight.toPx() * 1.45f).toDp() }.coerceAtLeast(48.dp)

        if (settings.showReadingGuide) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = guideTopOffset)
                    .height(guideHeight)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(4.dp)
                        .height(guideHeight * 0.65f)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(CreatorColors.CoralAccent)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(4.dp)
                        .height(guideHeight * 0.65f)
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        .background(CreatorColors.CoralAccent)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.14f to Color.Black,
                            0.84f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(guideTopOffset + 6.dp))

            Text(
                text = scriptText.ifBlank { "Add script lines in the editor to read here." },
                color = Color(settings.textColor.hexArgb).copy(alpha = 0.98f),
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = if (settings.mirrorMode) -1f else 1f
                    }
            )

            Spacer(modifier = Modifier.height(overlayHeight * 0.78f))
        }

        if (onToggleScroll != null) {
            Text(
                text = if (isScrolling) "Tap to pause" else "Tap to scroll",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
