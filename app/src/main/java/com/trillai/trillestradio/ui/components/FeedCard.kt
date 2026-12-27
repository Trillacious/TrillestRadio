package com.trillai.trillestradio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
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
import com.trillai.trillestradio.data.model.FeedSourceType
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.BorderSubtle
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextMuted
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@Composable
fun FeedCard(
    feed: ScannerFeed,
    isActive: Boolean,
    playbackStatus: PlaybackStatus,
    onTune: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteCustom: (() -> Unit)? = null,
    onEditUrl: (() -> Unit)? = null,
) {
    val vis = feed.category.visual()
    val borderColor = if (isActive) vis.accent.copy(alpha = 0.7f) else BorderSubtle
    val bgColor = if (isActive) SurfaceElevated else SurfaceDeck

    val signalLevel = when {
        !feed.isOnline -> 1
        feed.bitrateKbps >= 96 -> 4
        feed.bitrateKbps >= 48 -> 3
        feed.isHls -> 4
        else -> 3
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onTune)
            .testTag("feed_card_${feed.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(if (isActive) vis.accent else vis.accent.copy(alpha = 0.45f)),
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isActive) vis.accent.copy(alpha = 0.18f) else vis.container)
                    .border(
                        width = 1.dp,
                        color = if (isActive) vis.accent.copy(alpha = 0.55f) else BorderHairline,
                        shape = RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (
                        isActive && (playbackStatus == PlaybackStatus.LIVE || playbackStatus == PlaybackStatus.BUFFERING)
                    ) {
                        Icons.Filled.GraphicEq
                    } else {
                        Icons.Filled.PlayArrow
                    },
                    contentDescription = null,
                    tint = if (isActive) vis.accent else TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = feed.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isActive) RadarCyan else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (feed.hasCoordinates) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = SignalEmerald,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text = feed.locationLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CategoryBadge(category = feed.category)
                    MonoSpecPill(
                        text = feed.technicalSpec,
                        color = if (feed.isHls) SignalEmerald else TextSecondary,
                    )
                    when (feed.sourceType) {
                        FeedSourceType.BROADCASTIFY -> MonoSpecPill(
                            text = "BROADCASTIFY",
                            color = SignalEmerald,
                        )
                        FeedSourceType.MANUAL_HLS -> MonoSpecPill(
                            text = "MANUAL HLS",
                            color = SignalAmber,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    SignalStrengthBars(
                        level = signalLevel,
                        activeColor = if (feed.isOnline) SignalEmerald else DispatchCrimson,
                    )
                }
            }
        }

        if (onEditUrl != null && feed.isCustom && feed.sourceType == FeedSourceType.MANUAL_HLS) {
            IconButton(
                onClick = onEditUrl,
                modifier = Modifier.testTag("edit_url_button_${feed.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit stream URL",
                    tint = if (feed.streamUrl.isBlank()) SignalAmber else RadarCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (onDeleteCustom != null && feed.isCustom) {
            IconButton(
                onClick = onDeleteCustom,
                modifier = Modifier.testTag("delete_custom_button_${feed.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_feed),
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("favorite_button_${feed.id}"),
        ) {
            Icon(
                imageVector = if (feed.isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = stringResource(R.string.cd_favorite),
                tint = if (feed.isFavorite) SignalAmber else TextMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
