package com.trillai.trillestradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.trillai.trillestradio.data.model.JailReportRecord
import com.trillai.trillestradio.data.model.JailReportState
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary
import java.io.File

@Composable
fun JailScreen(
    state: JailReportState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember { mutableStateOf<JailReportRecord?>(null) }
    val report = state.report

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Just Busted",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Bradley County Jail · public arrest PDF",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }
            IconButton(onClick = onRefresh, enabled = !state.isLoading) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh jail report", tint = RadarCyan)
                }
            }
        }

        if (state.error != null) {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = SignalAmber)
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (state.isLoading && report == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = RadarCyan)
                Text(
                    text = "Downloading and reading today’s PDF…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        } else if (report == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "No jail report loaded",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Button(onClick = onRefresh, modifier = Modifier.padding(top = 12.dp)) {
                    Text("Load today’s report")
                }
            }
        } else {
            Text(
                text = "${report.dateLabel} · ${report.records.size} record(s)",
                style = MaterialTheme.typography.labelMedium,
                color = RadarCyan,
            )
            Text(
                text = "Public information as published. An arrest or charge is not a conviction.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            if (report.records.isEmpty()) {
                Text(
                    text = "No offender records could be extracted from this PDF. Try the full page images or refresh later.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(report.records, key = { it.id }) { record ->
                        JailRecordCard(record = record, onClick = { selected = record })
                    }
                }
            }
        }
    }

    selected?.let { record ->
        JailRecordDetailDialog(record = record, onDismiss = { selected = null })
    }
}

@Composable
private fun JailRecordCard(record: JailReportRecord, onClick: () -> Unit) {
    Surface(
        color = SurfaceDeck,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (record.imagePath.isNotBlank()) {
                AsyncImage(
                    model = File(record.imagePath),
                    contentDescription = "Photo for ${record.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = RadarCyan,
                    modifier = Modifier.size(56.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = record.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (record.bookingNumber.isNotBlank()) {
                    Text(
                        text = "Booking #${record.bookingNumber} · ${record.bookDateTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (record.arrestingAgency.isNotBlank()) {
                    Text(
                        text = record.arrestingAgency,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (record.charges.isNotBlank()) {
                    Text(
                        text = record.charges,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(Icons.Filled.ExpandMore, contentDescription = "Open full record", tint = TextSecondary)
        }
    }
}

@Composable
private fun JailRecordDetailDialog(record: JailReportRecord, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianBg,
            modifier = Modifier.fillMaxSize().padding(12.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = record.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close full record", tint = TextPrimary)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (record.imagePath.isNotBlank()) {
                        AsyncImage(
                            model = File(record.imagePath),
                            contentDescription = "Larger photo for ${record.name}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 320.dp, max = 480.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceDeck),
                        )
                    }
                    if (record.pageImagePath.isNotBlank() && record.pageImagePath != record.imagePath) {
                        Text(
                            text = "Original report page",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        AsyncImage(
                            model = File(record.pageImagePath),
                            contentDescription = "Full PDF page for ${record.name}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 360.dp, max = 620.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceDeck),
                        )
                    }
                    Text(
                        text = buildList {
                            if (record.bookingNumber.isNotBlank()) add("Booking #${record.bookingNumber}")
                            if (record.bookDateTime.isNotBlank()) add("Booked ${record.bookDateTime}")
                            if (record.age.isNotBlank()) add("Age ${record.age}")
                            if (record.address.isNotBlank()) add(record.address)
                            if (record.arrestingAgency.isNotBlank()) add(record.arrestingAgency)
                            if (record.arrestingOfficer.isNotBlank()) add("Officer: ${record.arrestingOfficer}")
                            if (record.arrestDateTime.isNotBlank()) add("Arrested ${record.arrestDateTime}")
                        }.joinToString("\n"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                    if (record.charges.isNotBlank()) {
                        Text(
                            text = "Charges / bond information:\n${record.charges}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SignalAmber,
                        )
                    }
                    if (record.details.isNotBlank()) {
                        Text(
                            text = "Extracted PDF information:\n${record.details}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Text(
                        text = "Source: ${record.pageIndex + 1} of the dated public PDF",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}
