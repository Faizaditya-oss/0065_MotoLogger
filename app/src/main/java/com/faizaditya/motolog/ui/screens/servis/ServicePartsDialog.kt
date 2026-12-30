package com.faizaditya.motolog.ui.screens.servis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.faizaditya.motolog.data.remote.dto.SparepartDto
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

data class ServicePartSelection(
    val sparepartId: String,
    val quantity: Int,
    val priceText: String
) {
    val unitPrice: BigDecimal? get() = priceText.toBigDecimalOrNull()
    val validPrice: Boolean get() = unitPrice?.let {
        it >= BigDecimal.ZERO && it <= BigDecimal("9999999999.99") && it.scale() <= 2
    } == true
}

fun BigDecimal?.asPriceText(): String = this?.stripTrailingZeros()?.toPlainString() ?: "0"

@Composable
fun ServicePartsDialog(
    parts: List<SparepartDto>,
    selections: List<ServicePartSelection>,
    laborCost: BigDecimal?,
    loading: Boolean,
    saving: Boolean,
    canSave: Boolean = true,
    error: String?,
    onAdd: (String) -> Unit,
    onQuantity: (String, Int) -> Unit,
    onPrice: (String, String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val partsById = parts.associateBy { it.id }
    val subtotal = selections.fold(BigDecimal.ZERO) { sum, item ->
        sum + (item.unitPrice ?: BigDecimal.ZERO).multiply(item.quantity.toBigDecimal())
    }
    val currency = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Sparepart servis") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (loading) CircularProgressIndicator() else {
                    Text("Item terpilih", style = MaterialTheme.typography.titleSmall)
                    if (selections.isEmpty()) Text("Belum ada sparepart yang dicatat.")
                    selections.forEach { item ->
                        Text(partsById[item.sparepartId]?.nama ?: "Sparepart tercatat")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onQuantity(item.sparepartId, -1) }) { Text("−") }
                            Text("Jumlah " + item.quantity)
                            TextButton(onClick = { onQuantity(item.sparepartId, 1) }) { Text("+") }
                            TextButton(enabled = !saving, onClick = { onQuantity(item.sparepartId, -item.quantity) }) {
                                Text("Hapus item", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        OutlinedTextField(
                            value = item.priceText,
                            onValueChange = { value ->
                                if (value.matches(Regex("[0-9]{0,10}(\\.[0-9]{0,2})?"))) {
                                    onPrice(item.sparepartId, value)
                                }
                            },
                            label = { Text("Harga satuan (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            isError = !item.validPrice
                        )
                    }
                    Text("Biaya jasa: " + currency.format(laborCost ?: BigDecimal.ZERO))
                    Text("Subtotal sparepart: " + currency.format(subtotal))
                    Text("Total servis: " + currency.format((laborCost ?: BigDecimal.ZERO) + subtotal))
                    Text("Perubahan stok dan total tersimpan setelah menekan Simpan pemakaian.", style = MaterialTheme.typography.bodySmall)
                    Text("Pilih sparepart", style = MaterialTheme.typography.titleSmall)
                    parts.forEach { part ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(part.nama + " (" + part.kode + ")")
                                Text("Stok " + part.stok + " · " + currency.format(part.hargaJual))
                            }
                            TextButton(enabled = part.stok > 0, onClick = { onAdd(part.id) }) { Text("Tambah") }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = canSave && !loading && !saving && selections.all { it.validPrice }, onClick = onSave) {
                Text(if (saving) "Menyimpan…" else "Simpan pemakaian")
            }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Batal") } }
    )
}
