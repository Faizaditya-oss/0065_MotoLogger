package com.faizaditya.motolog.ui.screens.dashboard.customer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.faizaditya.motolog.data.local.toInvoiceData
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.CustomerKendaraanDto
import com.faizaditya.motolog.data.remote.dto.CustomerServisDto
import com.faizaditya.motolog.ui.screens.dashboard.components.DashboardMessageCard
import com.faizaditya.motolog.ui.screens.dashboard.components.serviceStatusColor
import com.faizaditya.motolog.ui.screens.dashboard.components.serviceStatusLabel
import com.faizaditya.motolog.ui.screens.invoice.InvoiceExportButton
import com.faizaditya.motolog.ui.screens.pelanggan.VehiclePhotoPreview
import com.faizaditya.motolog.domain.ServiceDateStatus
import com.faizaditya.motolog.domain.ServiceRecommendation
import com.faizaditya.motolog.domain.recommendService
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.text.NumberFormat

@Composable
internal fun CustomerVehicleSection(vehicles: List<CustomerKendaraanDto>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Kendaraan saya", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (vehicles.isEmpty()) {
            DashboardMessageCard("Belum ada kendaraan yang terhubung ke akun ini.")
        } else {
            vehicles.forEach { vehicle -> CustomerVehicleCard(vehicle) }
        }
    }
}

@Composable
private fun CustomerVehicleCard(vehicle: CustomerKendaraanDto) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VehiclePhotoPreview(vehicle.foto, "Foto kendaraan ${vehicle.nomorPolisi}")
            Text(vehicle.nomorPolisi, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(vehicle.merk, vehicle.model, vehicle.tahun?.toString()).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium
            )
            vehicle.warna?.takeIf(String::isNotBlank)?.let {
                Text("Warna: $it", style = MaterialTheme.typography.bodySmall)
            }
            vehicle.kmTerakhir?.let {
                Text("Kilometer terakhir: $it km", style = MaterialTheme.typography.bodySmall)
            }
            ServiceRecommendationContent(recommendService(
                vehicle.kmServisTerakhir, vehicle.tanggalServisTerakhir, vehicle.kmTerakhir,
                initialKm = vehicle.kmAwalRekomendasi, initialDate = vehicle.tanggalAwalRekomendasi
            ))
        }
    }
}

@Composable
internal fun ServiceRecommendationContent(recommendation: ServiceRecommendation) {
            Text("Rekomendasi servis berkala", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (recommendation.dateStatus == ServiceDateStatus.NO_HISTORY) {
                Text("Data dasar rekomendasi belum tersedia.", style = MaterialTheme.typography.bodySmall)
            } else {
                if (recommendation.isInitial) Text("Target awal kendaraan yang belum pernah servis.")
                val dateFormat = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.forLanguageTag("id-ID"))
                recommendation.targetDate?.let { Text("Target tanggal: " + it.format(dateFormat)) }
                val kmFormat = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
                Text("Target kilometer: " + (recommendation.targetKm?.let { kmFormat.format(it) + " km" } ?: "Belum tersedia"))
                Text(when (recommendation.kmDue) {
                    true -> "Status kilometer: Target tercapai"
                    false -> "Status kilometer: Belum mencapai target"
                    null -> "Status kilometer: Belum dapat dihitung"
                }, color = if (recommendation.kmDue == true) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant)
                if (recommendation.kmDue == true || recommendation.dateStatus == ServiceDateStatus.DUE_TODAY ||
                    recommendation.dateStatus == ServiceDateStatus.OVERDUE) {
                    Text("Waktunya servis berkala", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                } else if (recommendation.kmDue == false) {
                    Text("Kondisi baik", color = MaterialTheme.colorScheme.primary)
                    recommendation.remainingKm?.let { Text("Sisa jarak: " + kmFormat.format(it) + " km") }
                }
                Text(when (recommendation.dateStatus) {
                    ServiceDateStatus.UPCOMING -> "Status tanggal: Belum jatuh tempo"
                    ServiceDateStatus.DUE_TODAY -> "Status tanggal: Jatuh tempo hari ini"
                    ServiceDateStatus.OVERDUE -> "Status tanggal: Terlewat"
                    ServiceDateStatus.NO_HISTORY -> "Belum tersedia"
                }, color = if (recommendation.dateStatus == ServiceDateStatus.OVERDUE ||
                    recommendation.dateStatus == ServiceDateStatus.DUE_TODAY) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant)
            }
}

@Composable
internal fun CustomerServiceHistory(
    services: List<CustomerServisDto>,
    customerId: String?,
    customerName: String?,
    api: ApiService
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Riwayat dan status servis", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (services.isEmpty()) {
            DashboardMessageCard("Belum ada riwayat servis untuk kendaraan Anda.")
        } else {
            services.forEach { service -> key(service.id) { CustomerServiceCard(service, customerId, customerName, api) } }
        }
    }
}

@Composable
private fun CustomerServiceCard(
    service: CustomerServisDto,
    customerId: String?,
    customerName: String?,
    api: ApiService
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(service.nomorServis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    serviceStatusLabel(service.status),
                    color = serviceStatusColor(service.status),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Text(
                listOfNotNull(service.nomorPolisi, service.merk, service.model).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium
            )
            Text("Keluhan: ${service.keluhan}", style = MaterialTheme.typography.bodyMedium)
            Text("Tanggal masuk: ${service.tanggalMasuk.take(10)}", style = MaterialTheme.typography.bodySmall)
            service.tanggalSelesai?.take(10)?.let { Text("Selesai: $it", style = MaterialTheme.typography.bodySmall) }
            InvoiceExportButton {
                val response = api.getMyServis()
                val body = response.body()
                if (!response.isSuccessful || body?.success != true) error(body?.message ?: "Riwayat servis gagal dimuat.")
                val latest = body.data.orEmpty().firstOrNull { it.id == service.id }
                    ?: error("Servis tidak ditemukan pada riwayat terbaru.")
                latest.toInvoiceData(requireNotNull(customerId) { "Profil pelanggan belum tersedia." }, customerName)
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
