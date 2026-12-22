package com.faizaditya.motolog.ui.screens.invoice

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.faizaditya.motolog.data.local.InvoiceData
import com.faizaditya.motolog.data.local.InvoicePdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun InvoiceExportButton(loadInvoice: suspend () -> InvoiceData) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var savedFile by remember { mutableStateOf<File?>(null) }
    val saveCopy = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val file = savedFile
        if (uri != null && file != null) {
            scope.launch {
                busy = true
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        val output = requireNotNull(context.contentResolver.openOutputStream(uri))
                        output.use { file.inputStream().use { input -> input.copyTo(it) } }
                    }.isSuccess
                }
                busy = false
                message = if (copied) "Salinan PDF berhasil disimpan." else "Salinan PDF gagal disimpan."
            }
        }
    }
    TextButton(enabled = !busy, onClick = {
        scope.launch {
            busy = true
            val result = runCatching {
                val invoice = loadInvoice()
                withContext(Dispatchers.IO) { InvoicePdf.save(context, invoice) }
            }
            busy = false
            result.onSuccess {
                savedFile = it
                message = "Nota PDF tersimpan di penyimpanan internal aplikasi."
            }.onFailure {
                savedFile = null
                message = it.message ?: "Nota PDF gagal dibuat."
            }
        }
    }) { Text(if (busy) "Memproses PDF…" else "Ekspor nota PDF") }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("Nota servis") },
            text = { Text(text) },
            confirmButton = {
                if (text == "Nota PDF tersimpan di penyimpanan internal aplikasi." && savedFile != null) {
                    TextButton(onClick = {
                        message = null
                        savedFile?.let { saveCopy.launch(it.name) }
                    }) { Text("Simpan salinan") }
                } else TextButton(onClick = { message = null }) { Text("Tutup") }
            },
            dismissButton = { TextButton(onClick = { message = null }) { Text("Tutup") } }
        )
    }
}
