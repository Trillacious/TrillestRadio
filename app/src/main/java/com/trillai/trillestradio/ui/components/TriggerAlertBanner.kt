package com.trillai.trillestradio.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.data.model.AlertIntensity
import com.trillai.trillestradio.data.model.AlertPresentation
import com.trillai.trillestradio.ui.state.ActiveAlertBanner
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.DispatchCrimsonContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalAmberContainer
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@Composable
fun TriggerAlertBanner(
    banner: ActiveAlertBanner,
    onJumpToConsole: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHigh = banner.intensity == AlertIntensity.HIGH
    val visual = AlertPresentation.styleFor(banner.division)
    val baseColor = Color(android.graphics.Color.parseColor(visual.primaryColorHex))
    val secondaryColor = Color(android.graphics.Color.parseColor(visual.secondaryColorHex))
    val containerColor = Color(android.graphics.Color.parseColor(visual.screenTintHex))

    val borderColor = if (isHigh) {
        val transition = rememberInfiniteTransition(label = "alert_pulse")
        val animated by transition.animateColor(
            initialValue = baseColor,
            targetValue = secondaryColor,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "alert_border",
        )
        animated
    } else {
        baseColor
    }

    Surface(
        color = containerColor.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onJumpToConsole)
            .testTag("trigger_alert_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerColor.copy(alpha = 0.2f))
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = visual.iconType.composeIcon(),
                contentDescription = "${visual.division.label} alert",
                tint = borderColor,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${visual.division.label.uppercase()} · ${if (isHigh) "CRITICAL HIT" else "TRIGGER HIT"} · ${banner.phrases.joinToString(", ").uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = borderColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${banner.feedName} — ${banner.excerpt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Tap to view in Live Console",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_trigger_banner_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss alert",
                    tint = TextPrimary,
                )
            }
        }
    }
}
