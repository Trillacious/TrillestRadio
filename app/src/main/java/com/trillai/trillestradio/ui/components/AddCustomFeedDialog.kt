package com.trillai.trillestradio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.data.model.FeedCategory
import com.trillai.trillestradio.data.model.isValidHttpUrl
import com.trillai.trillestradio.data.model.looksLikeHlsUrl
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomFeedDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, streamUrl: String, category: FeedCategory, location: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(FeedCategory.POLICE) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val selectableCategories = remember {
        FeedCategory.entries.filter { it != FeedCategory.ALL }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "Add HLS Integration",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Add a labeled HTTP(S) HLS playlist (.m3u8) for an authorized integration. Other feed types and directories are not available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Integration label") },
                    placeholder = { Text("Cleveland Fire Dispatch") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_feed_name_input"),
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorText = null
                    },
                    label = { Text("HLS playlist URL (.m3u8)") },
                    placeholder = { Text("https://stream.example.org/live/playlist.m3u8") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_feed_url_input"),
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("City / Region (optional)") },
                    placeholder = { Text("Chicago, IL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_feed_location_input"),
                )

                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    selectableCategories.forEach { cat ->
                        val selected = cat == category
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RadarCyanContainer,
                                selectedLabelColor = RadarCyan,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = DispatchCrimson,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        confirmButton = {
            Row {
                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        val trimmedUrl = url.trim()
                        when {
                            trimmedName.isEmpty() -> errorText = "Enter a channel name."
                            !isValidHttpUrl(trimmedUrl) ->
                                errorText = "URL must be a valid http:// or https:// address"
                            !looksLikeHlsUrl(trimmedUrl) ->
                                errorText = "Use an HLS playlist URL containing .m3u8"
                            else -> onAdd(trimmedName, trimmedUrl, category, location.trim())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadarCyan,
                        contentColor = TextInverse,
                    ),
                    modifier = Modifier.testTag("custom_feed_save_button"),
                ) {
                    Text("Save & Tune")
                }
            }
        },
    )
}
