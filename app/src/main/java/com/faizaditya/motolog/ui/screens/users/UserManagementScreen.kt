package com.faizaditya.motolog.ui.screens.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.UserDto

@Composable
fun UserManagementScreen(api: ApiService, onBack: () -> Unit) {
    val vm: UserManagementViewModel = viewModel(factory = UserManagementViewModelFactory(api))
    val state by vm.state.collectAsState()
    var editor by remember { mutableStateOf<UserDto?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<UserDto?>(null) }

    UserManagementContent(
        state = state,
        onBack = onBack,
        onSearch = vm::onSearchChanged,
        onRefresh = vm::refresh,
        onCreate = { creating = true; editor = null },
        onEdit = { editor = it; creating = false },
        onDelete = { deleteTarget = it }
    )

    if (creating || editor != null) {
        UserEditorDialog(
            initial = editor,
            saving = state.saving,
            onDismiss = { creating = false; editor = null },
            onSave = { vm.save(it, creating); creating = false; editor = null }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Nonaktifkan akun?") },
            text = { Text("Akun ${target.nama} akan dinonaktifkan. Riwayat servisnya tetap tersimpan.") },
            confirmButton = {
                TextButton(enabled = !state.saving, onClick = { vm.delete(target); deleteTarget = null }) { Text("Nonaktifkan") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserManagementContent(
    state: UserManagementState,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (UserDto) -> Unit,
    onDelete: (UserDto) -> Unit
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Kelola Akun Staf") }, navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.accessDenied) {
                Text("Akses ditolak. Modul ini hanya tersedia untuk Admin.", color = MaterialTheme.colorScheme.error)
                return@Column
            }
            OutlinedTextField(
                value = state.search,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cari nama, username, atau email") },
                singleLine = true
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreate) { Text("Tambah akun") }
                OutlinedButton(onClick = onRefresh) { Text("Muat ulang") }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (state.loading) {
                CircularProgressIndicator()
            } else if (state.users.isEmpty()) {
                Text("Tidak ada akun yang cocok dengan pencarian.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.users, key = { it.id }) { user ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(user.nama, style = MaterialTheme.typography.titleMedium)
                                Text("${user.role.replaceFirstChar(Char::uppercase)} • @${user.username}")
                                Text(user.email)
                                Text(user.noTelepon.orEmpty().ifBlank { "Nomor telepon belum diisi" })
                                Text(if (user.isActive) "Aktif" else "Nonaktif", color = if (user.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onEdit(user) }) { Text("Ubah") }
                                    if (user.isActive) TextButton(onClick = { onDelete(user) }) { Text("Nonaktifkan", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserEditorDialog(initial: UserDto?, saving: Boolean, onDismiss: () -> Unit, onSave: (UserDto) -> Unit) {
    var username by remember(initial) { mutableStateOf(initial?.username.orEmpty()) }
    var name by remember(initial) { mutableStateOf(initial?.nama.orEmpty()) }
    var email by remember(initial) { mutableStateOf(initial?.email.orEmpty()) }
    var phone by remember(initial) { mutableStateOf(initial?.noTelepon.orEmpty()) }
    var password by remember(initial) { mutableStateOf("") }
    var role by remember(initial) { mutableStateOf(initial?.role ?: "mekanik") }
    var active by remember(initial) { mutableStateOf(initial?.isActive ?: true) }
    var validation by remember { mutableStateOf<String?>(null) }
    val isCreate = initial == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCreate) "Tambah Akun Staf" else "Ubah Akun Staf") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(username, { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(name, { name = it }, label = { Text("Nama lengkap") }, singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Nomor telepon") }, singleLine = true)
                if (isCreate) OutlinedTextField(password, { password = it }, label = { Text("Kata sandi (min. 6 karakter)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Peran: $role")
                    TextButton(onClick = { role = if (role == "mekanik") "admin" else "mekanik" }) { Text("Ganti") }
                }
                if (!isCreate) TextButton(onClick = { active = !active }) { Text(if (active) "Nonaktifkan akun" else "Aktifkan akun") }
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                validation = when {
                    username.trim().length < 3 -> "Username minimal 3 karakter."
                    name.trim().length < 2 -> "Nama minimal 2 karakter."
                    !email.contains('@') -> "Masukkan email yang valid."
                    isCreate && password.length < 6 -> "Kata sandi minimal 6 karakter."
                    else -> null
                }
                if (validation == null) onSave(UserDto(
                    id = initial?.id.orEmpty(), username = username.trim(), nama = name.trim(), email = email.trim(),
                    role = role, fotoProfil = initial?.fotoProfil, noTelepon = phone.trim().ifBlank { null },
                    isActive = active, password = password.takeIf { isCreate }
                ))
            }) { Text(if (saving) "Menyimpan…" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
