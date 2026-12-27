package com.trillai.trillestradio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.trillai.trillestradio.R
import com.trillai.trillestradio.audio.PlaybackStatus
import com.trillai.trillestradio.data.model.FeedCategory
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.ui.components.FeedCard
import com.trillai.trillestradio.ui.components.LiveStatusBadge
import com.trillai.trillestradio.ui.components.MonoSpecPill
import com.trillai.trillestradio.ui.components.OscilloscopeWave
import com.trillai.trillestradio.ui.components.formatElapsed
import com.trillai.trillestradio.ui.components.visual
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.DispatchCrimsonContainer
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextMuted
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@Composable
fun ScannerHomeScreen(
    state: ScannerUiState,
    onSelectCategory: (FeedCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onTuneFeed: (ScannerFeed) -> Unit,
    onToggleFavorite: (ScannerFeed) -> Unit,
    onEditAgencyUrl: (ScannerFeed) -> Unit,
    onOpenAddCustom: () -> Unit,
    onOpenPlayer: () -> Unit,
    onToggleScan: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFeed = state.playerState.activeFeed
    val hlsCount = state.feeds.count { it.isHls }
    val geoCount = state.geoFeeds.size

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header bar
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Cleveland default + manual HLS integrations",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("refresh_feeds_button"),
                        ) {
                            if (state.isRefreshing) {
                                CircularProgressIndicator(
                                    color = RadarCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_feeds),
                                    tint = RadarCyan,
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenAddCustom,
                            modifier = Modifier.testTag("add_custom_feed_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cd_add_feed),
                                tint = SignalAmber,
                            )
                        }
                    }
                }
            }

            // Hero Tactical Receiver Deck
            item(key = "hero_deck") {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_tuner_backdrop)
                } else {
                    null
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceDeck)
                        .border(1.dp, BorderHairline, RoundedCornerShape(18.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.img_tuner_backdrop,
                        contentDescription = stringResource(R.string.cd_tuner_backdrop),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.5f)
                            .alpha(0.38f),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianBg.copy(alpha = 0.25f),
                                        ObsidianBg.copy(alpha = 0.88f),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LiveStatusBadge(status = state.playerState.status)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MonoSpecPill(text = "$hlsCount HLS", color = SignalEmerald)
                                MonoSpecPill(text = "$geoCount GEO", color = RadarCyan)
                                if (state.playerState.status == PlaybackStatus.LIVE) {
                                    MonoSpecPill(
                                        text = formatElapsed(state.playerState.elapsedSeconds),
                                        color = SignalAmber,
                                    )
                                }
                            }
                        }

                        if (activeFeed != null) {
                            Text(
                                text = activeFeed.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = state.playerState.icyTitle.ifBlank {
                                    "${activeFeed.technicalSpec} · ${activeFeed.locationLine}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = "Tactical HLS Receiver Ready",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Tap any channel below to stream via Web Audio DSP, transcribe short radio bursts, or inspect live alerts on Map.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }

                        OscilloscopeWave(
                            status = state.playerState.status,
                            fftBins = state.playerState.fftBins,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (activeFeed != null) onOpenPlayer()
                                    else state.filteredFeeds.firstOrNull()?.let(onTuneFeed)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RadarCyan,
                                    contentColor = TextInverse,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .weight(1f)
                                    .testTag("hero_primary_action"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = if (activeFeed != null) "Open DSP Deck" else "Tune Top Live",
                                    maxLines = 1,
                                )
                            }

                            OutlinedButton(
                                onClick = onToggleScan,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hero_scan_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Radar,
                                    contentDescription = null,
                                    tint = if (state.playerState.isScanModeEnabled) SignalAmber else TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = if (state.playerState.isScanModeEnabled) "Scanning" else "Scan",
                                    color = if (state.playerState.isScanModeEnabled) SignalAmber else TextPrimary,
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenMap,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hero_map_button"),
                            ) {
                                Text("Map", color = SignalEmerald)
                            }
                        }
                    }
                }
            }

            // Search bar
            item(key = "search_bar") {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_feeds_hint),
                            color = TextMuted,
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = RadarCyan)
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    Icons.Filled.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = TextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RadarCyan,
                        unfocusedBorderColor = BorderHairline,
                        focusedContainerColor = SurfaceDeck,
                        unfocusedContainerColor = SurfaceDeck,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feeds_search_input"),
                )
            }

            // Category chips
            item(key = "categories") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FeedCategory.entries, key = { it.name }) { category ->
                        val selected = category == state.selectedCategory
                        val vis = category.visual()
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(category) },
                            leadingIcon = {
                                Icon(
                                    imageVector = vis.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceDeck,
                                labelColor = TextSecondary,
                                iconColor = TextMuted,
                                selectedContainerColor = vis.container,
                                selectedLabelColor = vis.accent,
                                selectedLeadingIconColor = vis.accent,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderHairline,
                                selectedBorderColor = vis.accent.copy(alpha = 0.65f),
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("category_chip_${category.name.lowercase()}"),
                        )
                    }
                }
            }

            // Sync Error Card
            item(key = "sync_error") {
                AnimatedVisibility(visible = state.syncError != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DispatchCrimsonContainer)
                            .border(1.dp, DispatchCrimson.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = DispatchCrimson,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local Feed Sync Issue",
                                style = MaterialTheme.typography.titleSmall,
                                color = DispatchCrimson,
                            )
                            Text(
                                text = state.syncError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                        OutlinedButton(
                            onClick = onRefresh,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Retry", color = TextPrimary)
                        }
                    }
                }
            }

            // Section count header
            item(key = "list_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${state.selectedCategory.label.uppercase()} (${state.filteredFeeds.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    if (state.lastSyncSource != null) {
                        Text(
                            text = state.lastSyncSource,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            // Empty / Loading / Feed list
            if (state.filteredFeeds.isEmpty()) {
                item(key = "empty_feeds") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDeck)
                            .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(color = RadarCyan)
                            Text(
                                text = "Loading local HLS integrations…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.SettingsInputAntenna,
                                contentDescription = null,
                                tint = RadarCyan,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = if (state.selectedCategory == FeedCategory.HLS) {
                                    "No HLS channels cached yet"
                                } else {
                                    "No feeds matched this filter"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Add your self-hosted .m3u8 HLS server in Settings or paste a direct stream URL to tune immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onOpenAddCustom,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RadarCyan,
                                        contentColor = TextInverse,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Add Stream URL")
                                }
                                OutlinedButton(
                                    onClick = onRefresh,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Sync Backup", color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            } else {
                items(state.filteredFeeds, key = { it.id }) { feed ->
                    FeedCard(
                        feed = feed,
                        isActive = activeFeed?.id == feed.id,
                        playbackStatus = state.playerState.status,
                        onTune = { onTuneFeed(feed) },
                        onToggleFavorite = { onToggleFavorite(feed) },
                        onEditUrl = { onEditAgencyUrl(feed) },
                    )
                }
            }
        }
    }
}
