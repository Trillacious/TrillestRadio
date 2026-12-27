package com.trillai.trillestradio.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.audio.PlaybackStatus
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.TextMuted
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun SignalBarsVisualizer(
    status: PlaybackStatus,
    modifier: Modifier = Modifier,
    fftBins: List<Float> = emptyList(),
    barCount: Int = 24,
    accentColor: Color = RadarCyan,
    secondaryColor: Color = SignalAmber,
) {
    val transition = rememberInfiniteTransition(label = "bars_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bars_phase",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = 3.dp.toPx()
        val barWidth = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val midY = h / 2f
        val hasRealFft = fftBins.isNotEmpty() && status == PlaybackStatus.LIVE

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val amp = when {
                hasRealFft -> {
                    val idx = ((norm * (fftBins.size - 1)).toInt()).coerceIn(0, fftBins.lastIndex)
                    fftBins[idx].coerceIn(0.08f, 1f)
                }
                status == PlaybackStatus.LIVE -> {
                    val sweep = abs(sin(phase * 1.4f + i * 0.45f))
                    0.16f + 0.36f * sweep
                }
                status == PlaybackStatus.BUFFERING -> {
                    val sweep = abs(sin(phase * 1.5f - norm * 4.5f))
                    0.12f + 0.34f * sweep
                }
                status == PlaybackStatus.ERROR -> 0.1f + if (i % 5 == 0) 0.14f else 0.04f
                else -> 0.09f
            }

            val barHeight = (h * amp).coerceAtLeast(4f)
            val left = i * (barWidth + gap)
            val top = midY - barHeight / 2f

            val color = when (status) {
                PlaybackStatus.LIVE -> if (amp > 0.68f) secondaryColor else accentColor
                PlaybackStatus.BUFFERING -> secondaryColor.copy(alpha = 0.78f)
                PlaybackStatus.ERROR -> DispatchCrimson.copy(alpha = 0.65f)
                PlaybackStatus.PAUSED, PlaybackStatus.IDLE -> TextMuted.copy(alpha = 0.4f)
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun OscilloscopeWave(
    status: PlaybackStatus,
    modifier: Modifier = Modifier,
    fftBins: List<Float> = emptyList(),
    primaryColor: Color = RadarCyan,
    secondaryColor: Color = SignalAmber,
) {
    val transition = rememberInfiniteTransition(label = "scope_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scope_phase",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        drawLine(
            color = primaryColor.copy(alpha = 0.14f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.dp.toPx(),
        )

        val primaryPath = Path()
        val secondaryPath = Path()
        val steps = 72
        val hasRealFft = fftBins.isNotEmpty() && status == PlaybackStatus.LIVE

        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val env = sin(t * PI).toFloat()
            val binVal = if (hasRealFft) {
                val idx = (t * (fftBins.size - 1)).toInt().coerceIn(0, fftBins.lastIndex)
                fftBins[idx]
            } else {
                0.3f
            }

            val yOffset = when (status) {
                PlaybackStatus.LIVE -> sin(t * 18f + phase * 2.2f) * (0.14f + binVal * 0.78f) * env * (h * 0.44f)
                PlaybackStatus.BUFFERING -> sin(t * 12f + phase * 2f) * env * (h * 0.16f)
                PlaybackStatus.ERROR -> if (i % 7 == 0) (h * 0.08f) else -(h * 0.03f)
                PlaybackStatus.PAUSED, PlaybackStatus.IDLE -> sin(t * 6f) * env * (h * 0.04f)
            }
            val secOffset = when (status) {
                PlaybackStatus.LIVE -> sin(t * 11f - phase * 1.8f + 1.1f) * (0.1f + binVal * 0.48f) * env * (h * 0.34f)
                PlaybackStatus.BUFFERING -> sin(t * 9f - phase) * env * (h * 0.1f)
                else -> 0f
            }

            if (i == 0) {
                primaryPath.moveTo(x, midY + yOffset)
                secondaryPath.moveTo(x, midY + secOffset)
            } else {
                primaryPath.lineTo(x, midY + yOffset)
                secondaryPath.lineTo(x, midY + secOffset)
            }
        }

        val activePrimary = if (status == PlaybackStatus.ERROR) DispatchCrimson else primaryColor
        drawPath(
            path = secondaryPath,
            color = secondaryColor.copy(alpha = if (status == PlaybackStatus.LIVE) 0.48f else 0.18f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
            path = primaryPath,
            brush = Brush.horizontalGradient(
                listOf(
                    activePrimary.copy(alpha = 0.25f),
                    activePrimary,
                    secondaryColor.copy(alpha = 0.9f),
                    activePrimary.copy(alpha = 0.25f),
                ),
            ),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
