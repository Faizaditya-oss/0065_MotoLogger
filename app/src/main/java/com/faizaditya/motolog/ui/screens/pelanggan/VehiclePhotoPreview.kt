package com.faizaditya.motolog.ui.screens.pelanggan

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.faizaditya.motolog.data.local.VehiclePhotoStorage

@Composable
fun VehiclePhotoPreview(photoPath: String?, contentDescription: String) {
    if (photoPath.isNullOrBlank()) return
    val context = LocalContext.current
    val file = remember(context, photoPath) { VehiclePhotoStorage.resolveFile(context, photoPath) }
    if (file != null) {
        AsyncImage(
            model = file,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxWidth().height(170.dp),
            contentScale = ContentScale.Crop
        )
    } else {
        Card(Modifier.fillMaxWidth()) {
            Text(
                "Foto tersimpan di perangkat Admin ini, tetapi berkasnya tidak tersedia pada perangkat ini.",
                modifier = Modifier.fillMaxWidth().height(64.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
