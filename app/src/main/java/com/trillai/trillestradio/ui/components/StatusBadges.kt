package com.trillai.trillestradio.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.audio.PlaybackStatus
import com.trillai.trillestradio.data.model.FeedCategory
import com.trillai.trillestradio.ui.theme.AviationViolet
import com.trillai.trillestradio.ui.theme.AviationVioletContainer
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.DispatchCrimsonContainer
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalAmberContainer
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.SignalEmeraldContainer
import com.trillai.trillestradio.ui.theme.SurfaceHighlight
import com.trillai.trillestradio.ui.theme.TextMuted
import com.trillai.trillestradio.ui.theme.TextSecondary
import com.trillai.trillestradio.ui.theme.WeatherSky
import com.trillai.trillestradio.ui.theme.WeatherSkyContainer

data class CategoryVisual(
    val accent: Color,
    val container: Color,
    val icon: ImageVector,
)

fun FeedCategory.visual(): CategoryVisual = when (this) {
    FeedCategory.ALL -> CategoryVisual(RadarCyan, RadarCyanContainer, Icons.Filled.Radar)
    FeedCategory.HLS -> CategoryVisual(SignalEmerald, SignalEmeraldContainer, Icons.Filled.GraphicEq)
    FeedCategory.POLICE -> CategoryVisual(RadarCyan, RadarCyanContainer, Icons.Filled.Shield)
    FeedCategory.FIRE_EMS -> CategoryVisual(DispatchCrimson, DispatchCrimsonContainer, Icons.Filled.LocalFireDepartment)
    FeedCategory.WEATHER -> CategoryVisual(WeatherSky, WeatherSkyContainer, Icons.Filled.Cloud)
    FeedCategory.AVIATION -> CategoryVisual(AviationViolet, AviationVioletContainer, Icons.Filled.Flight)
    FeedCategory.RAIL_MARINE -> CategoryVisual(SignalAmber, SignalAmberContainer, Icons.Filled.Train)
    FeedCategory.AMATEUR -> CategoryVisual(SignalEmerald, SignalEmeraldContainer, Icons.Filled.SettingsInputAntenna)
}

@Composable
fun LiveStatusBadge(
    status: PlaybackStatus,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val (label, dotColor, bgColor, textColor, animate) = when (status) {
        PlaybackStatus.LIVE -> StatusTuple("LIVE", DispatchCrimson, DispatchCrimsonContainer, DispatchCrimson, true)
        PlaybackStatus.BUFFERING -> StatusTuple("TUNING", SignalAmber, SignalAmberContainer, SignalAmber, true)
        PlaybackStatus.PAUSED -> StatusTuple("PAUSED", SignalAmber, SignalAmberContainer, SignalAmber, false)
        PlaybackStatus.ERROR -> StatusTuple("RETRY", DispatchCrimson, DispatchCrimsonContainer, DispatchCrimson, false)
        PlaybackStatus.IDLE -> StatusTuple("READY", SignalEmerald, SignalEmeraldContainer, SignalEmerald, false)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, dotColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .alpha(if (animate) pulse else 1f)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
        )
    }
}

private data class StatusTuple(
    val label: String,
    val dot: Color,
    val bg: Color,
    val text: Color,
    val animate: Boolean,
)

@Composable
fun CategoryBadge(
    category: FeedCategory,
    modifier: Modifier = Modifier,
) {
    val vis = category.visual()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(vis.container)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = vis.icon,
            contentDescription = null,
            tint = vis.accent,
            modifier = Modifier.size(11.dp),
        )
        Text(
            text = category.shortCode,
            style = MaterialTheme.typography.labelSmall,
            color = vis.accent,
        )
    }
}

@Composable
fun MonoSpecPill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextSecondary,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(SurfaceHighlight)
            .border(1.dp, BorderHairline, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

@Composable
fun SignalStrengthBars(
    level: Int,
    activeColor: Color = SignalEmerald,
    modifier: Modifier = Modifier,
) {
    val clamped = level.coerceIn(0, 4)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (i in 1..4) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((4 + i * 2).dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (i <= clamped) activeColor else TextMuted.copy(alpha = 0.25f)),
            )
        }
    }
}

fun formatElapsed(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
