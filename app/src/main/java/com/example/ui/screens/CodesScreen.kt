package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CodeGroup
import com.example.ui.components.MonoSpecPill
import com.example.ui.state.ScannerUiState
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DispatchCrimson
import com.example.ui.theme.DispatchCrimsonContainer
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.RadarCyanContainer
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SurfaceDeck
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CodesScreen(
    state: ScannerUiState,
    onSearchChange: (String) -> Unit,
    onSelectGroup: (CodeGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column {
                    Text("Field Codes", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        "APCO 10-Codes, Signals & NATO Phonetic Alphabet",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = state.codeSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(stringResource(R.string.search_codes_hint), color = TextMuted)
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RadarCyan) },
                    trailingIcon = {
                        if (state.codeSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.cd_clear_search), tint = TextSecondary)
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
                    modifier = Modifier.fillMaxWidth().testTag("codes_search_input"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CodeGroup.entries, key = { it.name }) { group ->
                        val selected = group == state.selectedCodeGroup
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGroup(group) },
                            label = { Text(group.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceDeck,
                                selectedContainerColor = RadarCyanContainer,
                                selectedLabelColor = RadarCyan,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            items(state.filteredCodes, key = { "${it.group.name}_${it.code}" }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceDeck)
                        .border(
                            width = 1.dp,
                            color = if (item.isUrgent) DispatchCrimson.copy(alpha = 0.45f) else BorderHairline,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 68.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (item.isUrgent) DispatchCrimsonContainer else RadarCyanContainer)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item.code,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (item.isUrgent) DispatchCrimson else RadarCyan,
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = item.meaning,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            if (item.isUrgent) {
                                MonoSpecPill("PRIORITY", color = DispatchCrimson)
                            }
                        }
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Note: Ten-code definitions vary slightly between local jurisdictions; many agencies now use plain-language dispatch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SignalAmber,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
