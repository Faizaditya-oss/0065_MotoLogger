package com.faizaditya.motolog.ui.screens.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardTopBar(title: String, onLogout: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        actions = { TextButton(onClick = onLogout) { Text("Keluar") } }
    )
}

@Composable
fun DashboardHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DashboardLoading(verticalPadding: Dp = 36.dp) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = verticalPadding),
        horizontalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
fun DashboardMessageCard(
    message: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Text(
            message,
            modifier = Modifier.padding(20.dp),
            color = color
        )
    }
}

@Composable
fun DashboardErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(message, color = MaterialTheme.colorScheme.error)
            Button(onClick = onRetry) { Text("Coba lagi") }
        }
    }
}

fun serviceStatusLabel(status: String): String = when (status.lowercase()) {
    "menunggu" -> "Menunggu"
    "proses" -> "Dikerjakan"
    "selesai" -> "Selesai"
    "diambil" -> "Sudah diambil"
    "batal" -> "Dibatalkan"
    else -> status
}

@Composable
fun serviceStatusColor(status: String): Color = when (status.lowercase()) {
    "menunggu" -> MaterialTheme.colorScheme.tertiary
    "proses" -> MaterialTheme.colorScheme.primary
    "selesai", "diambil" -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.error
}
