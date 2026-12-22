package com.faizaditya.motolog.data.local

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.faizaditya.motolog.data.remote.dto.CustomerServisDto
import com.faizaditya.motolog.data.remote.dto.DetailServisDto
import com.faizaditya.motolog.data.remote.dto.ServisDto
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

data class InvoiceData(
    val id: String,
    val customerId: String,
    val number: String,
    val customer: String?,
    val plate: String?,
    val vehicle: String,
    val date: String,
    val status: String,
    val complaint: String,
    val parts: List<DetailServisDto>,
    val labor: BigDecimal,
    val total: BigDecimal
)

fun ServisDto.toInvoiceData() = InvoiceData(
    id, requireNotNull(pelangganId) { "Pelanggan servis belum tersedia." }, nomorServis, pelangganNama, nomorPolisi,
    listOfNotNull(merk, model).joinToString(" "), tanggalMasuk.take(10), status, keluhan,
    requireNotNull(detailServis) { "Detail sparepart belum tersedia." },
    requireNotNull(biayaJasa) { "Biaya jasa belum tersedia." },
    requireNotNull(totalBiaya) { "Total biaya belum tersedia." }
)

fun CustomerServisDto.toInvoiceData(customerId: String, customerName: String?) = InvoiceData(
    id, customerId, nomorServis, customerName, nomorPolisi,
    listOfNotNull(merk, model).joinToString(" "), tanggalMasuk.take(10), status, keluhan,
    requireNotNull(detailServis) { "Detail nota belum tersedia. Perbarui backend." },
    requireNotNull(biayaJasa) { "Biaya jasa belum tersedia. Perbarui backend." },
    requireNotNull(totalBiaya) { "Total biaya belum tersedia." }
)

object InvoicePdf {
    fun save(context: Context, invoice: InvoiceData): File {
        val currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"))
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var page: PdfDocument.Page? = null
        var pageNumber = 0
        var y = 0f

        fun finishPage() {
            val current = page ?: return
            paint.color = Color.DKGRAY
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 10f
            current.canvas.drawText("MotoLogger • Halaman $pageNumber", 42f, 812f, paint)
            document.finishPage(current)
            page = null
        }

        fun startPage() {
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            val canvas = requireNotNull(page).canvas
            paint.color = Color.rgb(25, 55, 85)
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textSize = 20f
            canvas.drawText("NOTA SERVIS MOTOLOGGER", 42f, 48f, paint)
            canvas.drawLine(42f, 60f, 553f, 60f, paint)
            y = 84f
        }

        fun line(text: String, bold: Boolean = false) {
            paint.color = Color.rgb(32, 38, 44)
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            paint.textSize = if (bold) 13f else 12f
            for (paragraph in text.split('\n')) {
                var remaining = paragraph.ifEmpty { " " }
                while (remaining.isNotEmpty()) {
                    if (y > 780f) {
                        finishPage()
                        startPage()
                        paint.color = Color.rgb(32, 38, 44)
                        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                        paint.textSize = if (bold) 13f else 12f
                    }
                    val count = paint.breakText(remaining, true, 511f, null).coerceAtLeast(1)
                    val split = if (count < remaining.length) remaining.lastIndexOf(' ', count - 1).takeIf { it > 0 } ?: count else count
                    requireNotNull(page).canvas.drawText(remaining.substring(0, split), 42f, y, paint)
                    y += 18f
                    remaining = remaining.substring(split).trimStart()
                }
            }
        }

        try {
            startPage()
            line("Nomor nota: " + invoice.number, true)
            line("Tanggal masuk: " + invoice.date)
            line("Status servis: " + invoice.status)
            invoice.customer?.let { line("Pelanggan: $it") }
            y += 8f
            line("Kendaraan", true)
            line("Nomor polisi: " + (invoice.plate ?: "Tidak tersedia"))
            line("Merek / model: " + invoice.vehicle.ifBlank { "Tidak tersedia" })
            line("Keluhan", true)
            line(invoice.complaint)
            y += 8f
            line("Suku cadang terpakai", true)
            if (invoice.parts.isEmpty()) line("Tidak ada suku cadang tercatat.")
            invoice.parts.forEach { part ->
                line(listOfNotNull(part.kodeSparepart, part.namaSparepart).joinToString(" · ").ifBlank { part.sparepartId })
                val subtotal = part.hargaSatuan.multiply(part.jumlah.toBigDecimal())
                line("Jumlah " + part.jumlah + " × " + currency.format(part.hargaSatuan) + " = " + currency.format(subtotal))
            }
            y += 8f
            line("Biaya jasa: " + currency.format(invoice.labor))
            line("Total biaya: " + currency.format(invoice.total), true)
            finishPage()
            val bytes = ByteArrayOutputStream().use { output ->
                document.writeTo(output)
                output.toByteArray()
            }
            val safeNumber = invoice.number.replace(Regex("[^A-Za-z0-9_-]"), "_").take(60)
            val safeId = invoice.id.replace(Regex("[^A-Za-z0-9_-]"), "_").take(60)
            val file = LocalFileHelper.saveInvoicePdf(context, bytes, "Nota_" + safeNumber + "_" + safeId + ".pdf", invoice.customerId)
                ?: error("Nota gagal disimpan ke perangkat.")
            return File(file)
        } finally {
            if (page != null) finishPage()
            document.close()
        }
    }
}
