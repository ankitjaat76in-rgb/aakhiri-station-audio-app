package com.aakhiristation.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aakhiristation.app.ui.theme.StationColors

@Composable
fun InteractiveWaveform(
    peaks: List<Float>,
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    showThumb: Boolean = true,
    onSeek: ((Float) -> Unit)? = null,
) {
    val safePeaks = if (peaks.isEmpty()) List(40) { 0.35f } else peaks
    val clamped = progress.coerceIn(0f, 1f)

    val gestureMod = if (onSeek != null) {
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(onSeek) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(frac)
                }
            }
            .pointerInput(onSeek) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(frac)
                }
            }
    } else {
        modifier
            .fillMaxWidth()
            .height(height)
    }

    Canvas(modifier = gestureMod) {
        val count = safePeaks.size
        val step = size.width / count.toFloat()
        val barWidth = (step * 0.56f).coerceAtLeast(2.2f)
        val centerY = size.height / 2f
        val maxBarHeight = size.height * 0.86f
        val thumbX = size.width * clamped

        // Subtle baseline
        drawLine(
            color = StationColors.BorderSubtle.copy(alpha = 0.55f),
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 1.5f,
        )

        val playedBrush = Brush.horizontalGradient(
            colors = listOf(StationColors.AccentCyan, StationColors.AccentCoral),
            startX = 0f,
            endX = thumbX.coerceAtLeast(10f),
        )

        safePeaks.forEachIndexed { idx, amp ->
            val x = idx * step + (step - barWidth) / 2f
            val h = (amp.coerceIn(0.12f, 1f) * maxBarHeight).coerceAtLeast(4f)
            val isPlayed = x + barWidth / 2f <= thumbX

            drawRoundRect(
                brush = if (isPlayed) playedBrush else Brush.verticalGradient(
                    listOf(Color(0xFF425468), Color(0xFF314154))
                ),
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }

        if (showThumb) {
            // Glow halo
            drawCircle(
                color = StationColors.AccentCoral.copy(alpha = 0.30f),
                radius = 16f,
                center = Offset(thumbX, centerY),
            )
            // Inner glowing core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD0B5), StationColors.AccentCoral),
                    center = Offset(thumbX, centerY),
                    radius = 10f,
                ),
                radius = 8.5f,
                center = Offset(thumbX, centerY),
            )
        }
    }
}

@Composable
fun MiniDecorativeWaveform(
    modifier: Modifier = Modifier,
    color: Color = StationColors.AccentCoral.copy(alpha = 0.45f),
) {
    val heights = listOf(0.22f, 0.35f, 0.65f, 0.90f, 0.50f, 0.78f, 0.40f, 0.60f, 0.28f, 0.48f, 0.72f, 0.32f)
    Canvas(modifier = modifier) {
        val count = heights.size
        val step = size.width / count.toFloat()
        val barWidth = (step * 0.5f).coerceAtLeast(2f)
        val centerY = size.height / 2f
        heights.forEachIndexed { i, hFrac ->
            val h = hFrac * size.height * 0.85f
            val x = i * step + (step - barWidth) / 2f
            drawRoundRect(
                color = if (i < 5) StationColors.AccentCyan.copy(alpha = 0.45f) else color,
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
