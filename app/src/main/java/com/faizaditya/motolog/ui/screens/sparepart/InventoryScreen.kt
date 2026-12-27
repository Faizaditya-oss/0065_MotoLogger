package com.faizaditya.motolog.ui.screens.sparepart

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.SparepartDto
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(api: ApiService, onBack: () -> Unit) {
    val vm: InventoryViewModel = viewModel(factory = remember(api) { InventoryViewModelFactory(api) })
    val state by vm.state.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SparepartDto?>(null) }
    var stockTarget by remember { mutableStateOf<SparepartDto?>(null) }
    var deleteTarget by remember { mutableStateOf<SparepartDto?>(null) }
    val currency = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")) }
    Scaffold(topBar = { TopAppBar(title = { Text("Inventaris sparepart") },
        navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.search, vm::search, Modifier.fillMaxWidth(),
                label = { Text("Cari kode, nama, atau kategori") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { creating = true }) { Text("Tambah sparepart") }
                OutlinedButton(onClick = vm::reload) { Text("Muat ulang") }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            when {
                state.loading -> CircularProgressIndicator()
                state.items.isEmpty() -> Text("Tidak ada sparepart yang cocok.")
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.items, key = { it.id }) { part ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(part.nama + " (" + part.kode + ")", style = MaterialTheme.typography.titleMedium)
                                Text("Kategori: " + part.kategori)
                                Text("Stok: " + part.stok)
                                if (part.stok <= 5) Text("Stok menipis", color = MaterialTheme.colorScheme.error)
                                if (!part.isActive) Text("Nonaktif")
                                Text("Harga beli: " + currency.format(part.hargaBeli))
                                Text("Harga jual: " + currency.format(part.hargaJual))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { editing = part }) { Text("Ubah") }
                                    TextButton(onClick = { stockTarget = part }) { Text("Stok masuk") }
                                }
                                Row {
                                    if (part.isActive) TextButton(onClick = { deleteTarget = part }) { Text("Hapus / nonaktifkan") }
                                    else TextButton(enabled = !state.saving, onClick = {
                                        vm.save(part.copy(isActive = true)) {}
                                    }) { Text("Aktifkan") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (creating || editing != null) {
        InventoryForm(editing, state.saving, state.error,
            onDismiss = { if (!state.saving) { creating = false; editing = null } },
            onSave = { vm.save(it) { creating = false; editing = null } })
    }
    stockTarget?.let { part ->
        var amount by remember(part.id) { mutableStateOf("") }
        AlertDialog(onDismissRequest = { if (!state.saving) stockTarget = null },
            title = { Text("Stok masuk") },
            text = { Column {
                Text(part.nama)
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Jumlah masuk") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { TextButton(enabled = !state.saving && (amount.toIntOrNull() ?: 0) > 0, onClick = {
                amount.toIntOrNull()?.let { vm.addStock(part, it) { stockTarget = null } }
            }) { Text("Simpan") } },
            dismissButton = { TextButton(enabled = !state.saving, onClick = { stockTarget = null }) { Text("Batal") } })
    }
    deleteTarget?.let { part ->
        AlertDialog(onDismissRequest = { if (!state.saving) deleteTarget = null },
            title = { Text("Kelola penghapusan sparepart") },
            text = { Column {
                Text("Nonaktifkan " + part.nama + " untuk mempertahankan data. Jika dihapus dan sudah dipakai pada servis, data akan dinonaktifkan.")
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { Row {
                TextButton(enabled = !state.saving, onClick = { vm.save(part.copy(isActive = false)) { deleteTarget = null } }) { Text("Nonaktifkan") }
                TextButton(enabled = !state.saving, onClick = { vm.remove(part) { deleteTarget = null } }) { Text("Hapus") }
            } },
            dismissButton = { TextButton(enabled = !state.saving, onClick = { deleteTarget = null }) { Text("Batal") } })
    }
}

@Composable
private fun InventoryForm(initial: SparepartDto?, saving: Boolean, error: String?, onDismiss: () -> Unit, onSave: (SparepartDto) -> Unit) {
    var code by remember(initial?.id) { mutableStateOf(initial?.kode.orEmpty()) }
    var name by remember(initial?.id) { mutableStateOf(initial?.nama.orEmpty()) }
    var category by remember(initial?.id) { mutableStateOf(initial?.kategori.orEmpty()) }
    var purchase by remember(initial?.id) { mutableStateOf(initial?.hargaBeli?.stripTrailingZeros()?.toPlainString().orEmpty()) }
    var sale by remember(initial?.id) { mutableStateOf(initial?.hargaJual?.stripTrailingZeros()?.toPlainString().orEmpty()) }
    var stock by remember(initial?.id) { mutableStateOf("0") }
    var validation by remember { mutableStateOf<String?>(null) }
    fun validPrice(value: String): BigDecimal? = value.toBigDecimalOrNull()?.takeIf {
        it >= BigDecimal.ZERO && it <= BigDecimal("9999999999.99") && it.scale() <= 2
    }
    AlertDialog(onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (initial == null) "Tambah sparepart" else "Ubah sparepart") },
        text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(code, { code = it }, label = { Text("Kode") }, singleLine = true)
            OutlinedTextField(name, { name = it }, label = { Text("Nama") }, singleLine = true)
            OutlinedTextField(category, { category = it }, label = { Text("Kategori") }, singleLine = true)
            OutlinedTextField(purchase, { purchase = it }, label = { Text("Harga beli (Rp)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(sale, { sale = it }, label = { Text("Harga jual (Rp)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            if (initial == null) OutlinedTextField(stock, { stock = it.filter(Char::isDigit) },
                label = { Text("Stok awal") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            else Text("Stok diperbarui melalui tombol Stok masuk.")
            validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton(enabled = !saving, onClick = {
            val buy = validPrice(purchase)
            val sell = validPrice(sale)
            val quantity = stock.toIntOrNull()
            if (code.isBlank() || name.isBlank() || category.isBlank() || buy == null || sell == null || quantity == null) {
                validation = "Isi kode, nama, kategori, harga nonnegatif, dan stok yang valid."
            } else onSave(SparepartDto(initial?.id.orEmpty(), code.trim(), name.trim(), category.trim(),
                initial?.stok ?: quantity, buy, sell, initial?.isActive ?: true))
        }) { Text("Simpan") } },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Batal") } })
}
