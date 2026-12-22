package com.faizaditya.motolog.ui.screens.invoice

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.faizaditya.motolog.data.local.LocalFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

private data class RenderedPage(val image: ImageBitmap? = null, val count: Int = 0, val error: String? = null)

private fun renderPage(file: File, index: Int): RenderedPage {
    return try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (index !in 0 until renderer.pageCount) return RenderedPage(error = "Halaman tidak tersedia.")
                renderer.openPage(index).use { page ->
                    val scale = minOf(1440f / page.width, 2048f / page.height)
                    val bitmap = Bitmap.createBitmap(
                        (page.width * scale).roundToInt().coerceAtLeast(1),
                        (page.height * scale).roundToInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    RenderedPage(bitmap.asImageBitmap(), renderer.pageCount)
                }
            }
        }
    } catch (_: Exception) {
        RenderedPage(error = "PDF tidak dapat dibuka. Berkas mungkin rusak atau sudah dipindahkan.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalInvoicesScreen(
    onBack: () -> Unit,
    showAll: Boolean = false,
    customerId: String? = null,
    legacyServiceIds: Set<String> = emptySet()
) {
    val context = LocalContext.current.applicationContext
    var selected by remember { mutableStateOf<File?>(null) }
    var pageIndex by remember(selected) { mutableStateOf(0) }
    val files by produceState<List<File>?>(null, context, showAll, customerId, legacyServiceIds) {
        value = withContext(Dispatchers.IO) {
            if (showAll) LocalFileHelper.getAllInvoices(context)
            else customerId?.let { LocalFileHelper.getCustomerInvoices(context, it, legacyServiceIds) }.orEmpty()
        }
    }
    val current = selected
    val rendered by produceState<RenderedPage?>(null, current, pageIndex) {
        value = null
        if (current != null) value = withContext(Dispatchers.IO) { renderPage(current, pageIndex) }
    }
    fun back() {
        if (selected != null) selected = null else onBack()
    }
    BackHandler(onBack = ::back)
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (current == null) "Nota PDF lokal" else "Baca nota") },
            navigationIcon = { TextButton(onClick = ::back) { Text("Kembali") } }
        )
    }) { padding ->
        if (current == null) {
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    files == null -> CircularProgressIndicator()
                    files!!.isEmpty() -> Text("Belum ada nota PDF tersimpan di perangkat ini.")
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(files.orEmpty(), key = { it.absolutePath }) { file ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(file.nameWithoutExtension.substringBeforeLast("_", file.nameWithoutExtension).replace("Nota_", "Nota "))
                                    Text("Disimpan " + DateFormat.getDateTimeInstance().format(Date(file.lastModified())),
                                        style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { selected = file; pageIndex = 0 }) { Text("Baca PDF") }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(padding).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val result = rendered
                when {
                    result == null -> CircularProgressIndicator()
                    result.error != null -> Text(result.error, color = MaterialTheme.colorScheme.error)
                    result.image != null -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Button(onClick = { pageIndex-- }, enabled = pageIndex > 0) { Text("Sebelumnya") }
                            Text((pageIndex + 1).toString() + " / " + result.count)
                            Button(onClick = { pageIndex++ }, enabled = pageIndex + 1 < result.count) { Text("Berikutnya") }
                        }
                        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                            Image(result.image, contentDescription = "Halaman nota PDF",
                                modifier = Modifier.fillMaxWidth().aspectRatio(result.image.width.toFloat() / result.image.height))
                        }
                    }
                }
            }
        }
    }
}
