package com.trillai.trillestradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.trillai.trillestradio.R
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.ui.components.FeedCard
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@Composable
fun FavoritesScreen(
    state: ScannerUiState,
    onTuneFeed: (ScannerFeed) -> Unit,
    onToggleFavorite: (ScannerFeed) -> Unit,
    onEditAgencyUrl: (ScannerFeed) -> Unit,
    onDeleteCustom: (ScannerFeed) -> Unit,
    onOpenAddCustom: () -> Unit,
    onBrowseFeeds: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeId = state.playerState.activeFeed?.id
    val hasNothing = state.favorites.isEmpty() && state.customFeeds.isEmpty() && state.recentFeeds.isEmpty()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Saved Channels", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                        Text(
                            "${state.favorites.size} bookmarks · ${state.customFeeds.size} custom URLs",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    IconButton(
                        onClick = onOpenAddCustom,
                        modifier = Modifier.testTag("saved_add_custom_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_add_feed),
                            tint = SignalAmber,
                        )
                    }
                }
            }

            if (hasNothing) {
                item {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_empty_favorites)
                    } else {
                        null
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(SurfaceDeck)
                            .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_favorites,
                            contentDescription = stringResource(R.string.cd_empty_favorites),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .widthIn(max = 180.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Text(
                            text = "No saved channels yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Bookmark any live feed for rapid access, or add your own direct .m3u8 HLS / Icecast / Shoutcast URL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onBrowseFeeds,
                                colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Browse Feeds")
                            }
                            Button(
                                onClick = onOpenAddCustom,
                                colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = TextInverse),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Add URL")
                            }
                        }
                    }
                }
            }

            if (state.favorites.isNotEmpty()) {
                item {
                    Text(
                        text = "BOOKMARKS (${state.favorites.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = SignalAmber,
                    )
                }
                items(state.favorites, key = { "fav_${it.id}" }) { feed ->
                    FeedCard(
                        feed = feed,
                        isActive = activeId == feed.id,
                        playbackStatus = state.playerState.status,
                        onTune = { onTuneFeed(feed) },
                        onToggleFavorite = { onToggleFavorite(feed) },
                        onDeleteCustom = if (feed.isCustom) ({ onDeleteCustom(feed) }) else null,
                        onEditUrl = { onEditAgencyUrl(feed) },
                    )
                }
            }

            val customNonFav = state.customFeeds.filter { !it.isFavorite }
            if (customNonFav.isNotEmpty()) {
                item {
                    Text(
                        text = "CUSTOM STREAMS (${customNonFav.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = RadarCyan,
                    )
                }
                items(customNonFav, key = { "custom_${it.id}" }) { feed ->
                    FeedCard(
                        feed = feed,
                        isActive = activeId == feed.id,
                        playbackStatus = state.playerState.status,
                        onTune = { onTuneFeed(feed) },
                        onToggleFavorite = { onToggleFavorite(feed) },
                        onDeleteCustom = { onDeleteCustom(feed) },
                        onEditUrl = { onEditAgencyUrl(feed) },
                    )
                }
            }

            if (state.recentFeeds.isNotEmpty()) {
                item {
                    Text(
                        text = "RECENTLY MONITORED (${state.recentFeeds.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                }
                items(state.recentFeeds, key = { "rec_${it.id}" }) { feed ->
                    FeedCard(
                        feed = feed,
                        isActive = activeId == feed.id,
                        playbackStatus = state.playerState.status,
                        onTune = { onTuneFeed(feed) },
                        onToggleFavorite = { onToggleFavorite(feed) },
                        onDeleteCustom = if (feed.isCustom) ({ onDeleteCustom(feed) }) else null,
                        onEditUrl = { onEditAgencyUrl(feed) },
                    )
                }
            }
        }
    }
}
