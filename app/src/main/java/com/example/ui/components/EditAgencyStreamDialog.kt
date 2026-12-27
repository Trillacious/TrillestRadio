package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.model.ScannerFeed
import com.example.data.model.isValidHttpUrl
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DispatchCrimson
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SurfaceDeck
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextInverse
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EditAgencyStreamDialog(
    feed: ScannerFeed,
    onDismiss: () -> Unit,
    onSave: (streamUrl: String, playImmediately: Boolean) -> Unit,
) {
    var urlText by remember(feed.id, feed.streamUrl) { mutableStateOf(feed.streamUrl) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val trimmed = urlText.trim()
    val canSubmit = trimmed.isEmpty() || isValidHttpUrl(trimmed)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Set Stream URL",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = feed.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = RadarCyan,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter your authorized HLS (.m3u8) or Icecast/Shoutcast stream URL. Leave blank to keep this agency pinned on the map without a stream.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = urlText,
                    onValueChange = {
                        urlText = it
                        errorMsg = null
                    },
                    label = { Text("Stream URL (http:// or https://)") },
                    placeholder = { Text("https://example.org/live.m3u8", color = TextMuted) },
                    singleLine = true,
                    isError = errorMsg != null || (trimmed.isNotEmpty() && !canSubmit),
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
                        .testTag("edit_agency_url_input"),
                )
                if (errorMsg != null || (trimmed.isNotEmpty() && !canSubmit)) {
                    Text(
                        text = errorMsg ?: "Must start with http:// or https://",
                        style = MaterialTheme.typography.labelSmall,
                        color = DispatchCrimson,
                    )
                }
                Text(
                    text = "Unofficial community scanner directory · ${feed.locationLine}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel", color = TextSecondary)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (trimmed.isNotEmpty()) {
                    Button(
                        onClick = {
                            if (canSubmit) {
                                onSave(trimmed, false)
                            } else {
                                errorMsg = "Enter a valid http:// or https:// URL"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceDeck,
                            contentColor = RadarCyan,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_agency_save_btn"),
                    ) {
                        Text("Save")
                    }
                    Button(
                        onClick = {
                            if (canSubmit) {
                                onSave(trimmed, true)
                            } else {
                                errorMsg = "Enter a valid http:// or https:// URL"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalEmerald,
                            contentColor = TextInverse,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_agency_save_tune_btn"),
                    ) {
                        Text("Save & Tune")
                    }
                } else {
                    Button(
                        onClick = { onSave("", false) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RadarCyan,
                            contentColor = TextInverse,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_agency_save_btn"),
                    ) {
                        Text("Save")
                    }
                }
            }
        },
    )
}
