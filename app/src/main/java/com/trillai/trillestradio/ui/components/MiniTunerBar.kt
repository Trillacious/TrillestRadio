package com.trillai.trillestradio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.R
import com.trillai.trillestradio.audio.PlaybackStatus
import com.trillai.trillestradio.audio.ScannerPlayerState
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@Composable
fun MiniTunerBar(
    playerState: ScannerPlayerState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feed = playerState.activeFeed ?: return
    val accent = feed.category.visual().accent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceElevated)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onExpand)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("mini_tuner_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SignalBarsVisualizer(
            status = playerState.status,
            fftBins = playerState.fftBins,
            barCount = 6,
            accentColor = accent,
            modifier = Modifier.size(width = 32.dp, height = 24.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LiveStatusBadge(status = playerState.status)
                if (playerState.isCapturingBurst) {
                    MonoSpecPill(text = "REC STT", color = DispatchCrimson)
                } else if (playerState.corsAudioAvailable) {
                    MonoSpecPill(text = "DSP", color = SignalEmerald)
                }
                if (playerState.status == PlaybackStatus.LIVE) {
                    Text(
                        text = formatElapsed(playerState.elapsedSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarCyan,
                    )
                }
            }
            Text(
                text = feed.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = when {
                playerState.status == PlaybackStatus.ERROR && !playerState.errorMessage.isNullOrBlank() ->
                    playerState.errorMessage
                playerState.icyTitle.isNotBlank() -> playerState.icyTitle
                else -> "${feed.technicalSpec} · ${feed.locationLine}"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    playerState.status == PlaybackStatus.ERROR -> DispatchCrimson
                    playerState.isCapturingBurst -> SignalAmber
                    else -> TextSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        when (playerState.status) {
            PlaybackStatus.BUFFERING -> {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_pause_button"),
                ) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            PlaybackStatus.ERROR -> {
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("mini_retry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = DispatchCrimson,
                    )
                }
            }

            PlaybackStatus.LIVE -> {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_pause_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = TextPrimary,
                    )
                }
            }

            PlaybackStatus.PAUSED, PlaybackStatus.IDLE -> {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_play_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = accent,
                    )
                }
            }
        }

        IconButton(
            onClick = onNext,
            modifier = Modifier
                .height(48.dp)
                .testTag("mini_next_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = stringResource(R.string.cd_next_feed),
                tint = TextSecondary,
            )
        }
    }
}
