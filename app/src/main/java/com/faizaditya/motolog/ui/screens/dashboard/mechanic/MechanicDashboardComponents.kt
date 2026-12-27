package com.faizaditya.motolog.ui.screens.dashboard.mechanic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.faizaditya.motolog.data.remote.dto.MechanicServisDto
import com.faizaditya.motolog.data.remote.dto.ServiceSummaryDto
import com.faizaditya.motolog.ui.screens.dashboard.components.serviceStatusColor
import com.faizaditya.motolog.ui.screens.dashboard.components.serviceStatusLabel

@Composable
internal fun MechanicStatusSummary(summary: ServiceSummaryDto) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MechanicMetric("Menunggu", summary.menunggu ?: 0, Modifier.weight(1f))
        MechanicMetric("Dikerjakan", summary.proses ?: 0, Modifier.weight(1f))
        MechanicMetric("Selesai", (summary.selesai ?: 0) + (summary.diambil ?: 0), Modifier.weight(1f))
    }
}

@Composable
private fun MechanicMetric(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
internal fun MechanicServiceCard(
    service: MechanicServisDto,
    isUpdating: Boolean,
    anyUpdateInProgress: Boolean,
    canManageParts: Boolean,
    onUpdateStatus: (String, String) -> Unit,
    onManageParts: (String) -> Unit
) {
    val nextStatus = when (service.status.lowercase()) {
        "menunggu" -> "proses"
        "proses" -> "selesai"
        else -> null
    }
    val nextStatusLabel = when (nextStatus) {
        "proses" -> "Mulai pengerjaan"
        "selesai" -> "Tandai selesai"
        else -> null
    }
    val vehicle = listOfNotNull(service.merk, service.model).joinToString(" ")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(service.nomorServis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    serviceStatusLabel(service.status),
                    style = MaterialTheme.typography.labelLarge,
                    color = serviceStatusColor(service.status)
                )
            }
            Text(
                listOfNotNull(service.nomorPolisi, vehicle.takeIf(String::isNotBlank)).joinToString(" • ")
                    .ifBlank { "Kendaraan" },
                style = MaterialTheme.typography.bodyMedium
            )
            Text("Pelanggan: ${service.pelangganNama ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text("Keluhan: ${service.keluhan}", style = MaterialTheme.typography.bodyMedium)
            Text("Masuk: ${service.tanggalMasuk.take(10)}", style = MaterialTheme.typography.bodySmall)

            if (nextStatus != null && nextStatusLabel != null) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = { onUpdateStatus(service.id, nextStatus) },
                    enabled = !anyUpdateInProgress,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp).padding(end = 4.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    Text(nextStatusLabel)
                }
            }
            if (canManageParts) {
                OutlinedButton(
                    onClick = { onManageParts(service.id) },
                    enabled = !anyUpdateInProgress,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Catat sparepart") }
            }
        }
    }
}
