package com.trillai.trillestradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.data.model.FeedCategory
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.TextSecondary

@Composable
fun ChannelsScreen(
    state: ScannerUiState,
    onSelectCategory: (FeedCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onTuneFeed: (ScannerFeed) -> Unit,
    onToggleFavorite: (ScannerFeed) -> Unit,
    onEditAgencyUrl: (ScannerFeed) -> Unit,
    onDeleteCustom: (ScannerFeed) -> Unit,
    onOpenAddCustom: () -> Unit,
    onOpenPlayer: () -> Unit,
    onToggleScan: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = mode == 0,
                onClick = { mode = 0 },
                label = { Text("Local HLS (${state.filteredFeeds.size})", style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = SurfaceDeck,
                    selectedContainerColor = RadarCyanContainer,
                    selectedLabelColor = RadarCyan,
                    labelColor = TextSecondary,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("channels_mode_browse"),
            )
            FilterChip(
                selected = mode == 1,
                onClick = { mode = 1 },
                label = {
                    Text(
                        "Saved & Custom (${state.favorites.size + state.customFeeds.size})",
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = SurfaceDeck,
                    selectedContainerColor = RadarCyanContainer,
                    selectedLabelColor = RadarCyan,
                    labelColor = TextSecondary,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("channels_mode_saved"),
            )
        }

        if (mode == 0) {
            ScannerHomeScreen(
                state = state,
                onSelectCategory = onSelectCategory,
                onSearchChange = onSearchChange,
                onRefresh = onRefresh,
                onTuneFeed = onTuneFeed,
                onToggleFavorite = onToggleFavorite,
                onEditAgencyUrl = onEditAgencyUrl,
                onOpenAddCustom = onOpenAddCustom,
                onOpenPlayer = onOpenPlayer,
                onToggleScan = onToggleScan,
                onOpenMap = onOpenMap,
                modifier = Modifier.weight(1f),
            )
        } else {
            FavoritesScreen(
                state = state,
                onTuneFeed = onTuneFeed,
                onToggleFavorite = onToggleFavorite,
                onEditAgencyUrl = onEditAgencyUrl,
                onDeleteCustom = onDeleteCustom,
                onOpenAddCustom = onOpenAddCustom,
                onBrowseFeeds = { mode = 0 },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
