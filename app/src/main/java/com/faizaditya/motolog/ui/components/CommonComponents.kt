package com.faizaditya.motolog.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// ── Loading Indicator ─────────────────────────────────────────────────────────

/**
 * LoadingIndicator — Spinner fullscreen yang muncul saat data sedang dimuat.
 */
@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

// ── Empty State ───────────────────────────────────────────────────────────────

/**
 * EmptyStateView — Tampilan kosong saat daftar data tidak memiliki item.
 */
@Composable
fun EmptyStateView(
    message: String = "Belum ada data",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ── Confirm Delete Dialog ─────────────────────────────────────────────────────

/**
 * ConfirmDeleteDialog — Dialog konfirmasi sebelum menghapus data.
 *
 * @param itemName  nama item yang akan dihapus (ditampilkan dalam pesan)
 * @param onConfirm callback saat tombol "Hapus" ditekan
 * @param onDismiss callback saat dialog dibatalkan
 */
@Composable
fun ConfirmDeleteDialog(
    itemName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hapus Data") },
        text  = {
            Text(
                text = "Apakah Anda yakin ingin menghapus \"$itemName\"? " +
                        "Tindakan ini tidak dapat dibatalkan."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Hapus")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
