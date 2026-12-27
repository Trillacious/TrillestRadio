package com.trillai.trillestradio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.data.model.CustomMapMarker
import com.trillai.trillestradio.data.model.MarkerIconType
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary
import java.util.Locale

fun MarkerIconType.composeIcon(): ImageVector = when (this) {
    MarkerIconType.SHIELD -> Icons.Filled.Shield
    MarkerIconType.FIRE -> Icons.Filled.LocalFireDepartment
    MarkerIconType.MEDICAL -> Icons.Filled.LocalHospital
    MarkerIconType.WARNING -> Icons.Filled.WarningAmber
    MarkerIconType.CAMERA -> Icons.Filled.Videocam
    MarkerIconType.CAR -> Icons.Filled.DirectionsCar
    MarkerIconType.TOWER -> Icons.Filled.Radio
    MarkerIconType.PIN -> Icons.Filled.LocationOn
}

fun MarkerIconType.composeColor(): Color =
    Color(android.graphics.Color.parseColor(defaultColorHex))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarkerComposerDialog(
    latitude: Double,
    longitude: Double,
    editingMarker: CustomMapMarker?,
    onDismiss: () -> Unit,
    onSave: (label: String, iconType: MarkerIconType, notes: String) -> Unit,
) {
    var label by remember(editingMarker?.id, latitude, longitude) {
        mutableStateOf(editingMarker?.label.orEmpty())
    }
    var selectedIcon by remember(editingMarker?.id, latitude, longitude) {
        mutableStateOf(editingMarker?.iconType ?: MarkerIconType.WARNING)
    }
    var notes by remember(editingMarker?.id, latitude, longitude) {
        mutableStateOf(editingMarker?.notes.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (editingMarker != null) "Edit Map Marker" else "Drop Tactical Marker",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = String.format(Locale.US, "%.4f, %.4f", latitude, longitude),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = RadarCyan,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Marker Label") },
                    placeholder = { Text("e.g. Roadblock, Structure Fire, Staging") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("marker_label_input"),
                )

                Text(
                    text = "Select Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MarkerIconType.entries.forEach { iconType ->
                        val isSelected = selectedIcon == iconType
                        val accent = iconType.composeColor()
                        Surface(
                            color = if (isSelected) accent.copy(alpha = 0.2f) else ObsidianBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .border(
                                    1.dp,
                                    if (isSelected) accent else BorderHairline,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedIcon = iconType }
                                .testTag("marker_icon_${iconType.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = iconType.composeIcon(),
                                        contentDescription = iconType.label,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = iconType.label.substringBefore(" /"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) accent else TextPrimary,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("marker_notes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(label, selectedIcon, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                modifier = Modifier.heightIn(min = 48.dp).testTag("marker_save_button"),
            ) {
                Text(if (editingMarker != null) "Update" else "Pin Marker")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
