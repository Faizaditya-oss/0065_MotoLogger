package com.faizaditya.motolog.ui.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessRestrictedScreen(role: String?, onLogout: () -> Unit) {
    val roleName = when (role?.lowercase()) {
        "mekanik" -> "Mekanik"
        "pelanggan" -> "Pelanggan"
        else -> "akun ini"
    }

    Scaffold(topBar = { TopAppBar(title = { Text("MotoLog") }) }) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Akses dashboard admin ditolak", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Akun $roleName tidak memiliki izin untuk membuka dashboard admin. " +
                    "Halaman khusus peran Anda belum tersedia.",
                style = MaterialTheme.typography.bodyLarge
            )
            Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Text("Keluar")
            }
        }
    }
}
