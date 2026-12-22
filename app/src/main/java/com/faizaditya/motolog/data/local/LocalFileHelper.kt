package com.faizaditya.motolog.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

/**
 * LocalFileHelper — Kerangka fungsi untuk:
 * 1. Menyimpan & membaca foto kendaraan ke Context.filesDir/vehicle_photos/
 * 2. Menyimpan & membaca PDF nota servis ke Context.filesDir/invoices/
 *
 */
object LocalFileHelper {

    private const val VEHICLE_PHOTOS_DIR = "vehicle_photos"
    private const val INVOICES_DIR        = "invoices"

    // ── Foto Kendaraan ───────────────────────────────────────────────────────

    /**
     * Simpan Bitmap foto kendaraan ke penyimpanan internal.
     * @return path absolut file yang disimpan, atau null jika gagal.
     */
    fun saveVehiclePhoto(context: Context, bitmap: Bitmap, fileName: String): String? {
        return try {
            val dir = File(context.filesDir, VEHICLE_PHOTOS_DIR).also { it.mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Baca foto kendaraan dari penyimpanan internal berdasarkan path.
     * @return Bitmap atau null jika file tidak ditemukan.
     */
    fun loadVehiclePhoto(absolutePath: String): Bitmap? {
        return try {
            val file = File(absolutePath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Dapatkan File foto kendaraan berdasarkan nama file (untuk Coil).
     */
    fun getVehiclePhotoFile(context: Context, fileName: String): File {
        val dir = File(context.filesDir, VEHICLE_PHOTOS_DIR).also { it.mkdirs() }
        return File(dir, fileName)
    }

    /**
     * Hapus foto kendaraan dari penyimpanan internal.
     */
    fun deleteVehiclePhoto(absolutePath: String): Boolean {
        return try {
            File(absolutePath).delete()
        } catch (e: Exception) {
            false
        }
    }

    // ── PDF Nota Servis ──────────────────────────────────────────────────────

    /**
     * Simpan byte array PDF nota ke penyimpanan internal.
     * @return path absolut file PDF, atau null jika gagal.
     */
    fun saveInvoicePdf(context: Context, pdfBytes: ByteArray, fileName: String, customerId: String): String? {
        return try {
            require(customerId.matches(Regex("[A-Za-z0-9_-]+")))
            val dir = File(File(context.filesDir, INVOICES_DIR), customerId).also { it.mkdirs() }
            val file = File(dir, fileName)
            file.writeBytes(pdfBytes)
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Dapatkan File PDF nota berdasarkan nama file.
     */
    fun getInvoicePdfFile(context: Context, fileName: String): File {
        val dir = File(context.filesDir, INVOICES_DIR).also { it.mkdirs() }
        return File(dir, fileName)
    }

    /**
     * Dapatkan semua file nota PDF yang tersimpan.
     */
    fun getAllInvoices(context: Context): List<File> {
        val dir = File(context.filesDir, INVOICES_DIR)
        return if (dir.exists()) dir.walkTopDown()
            .filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }.toList() else emptyList()
    }

    fun getCustomerInvoices(context: Context, customerId: String, legacyServiceIds: Set<String>): List<File> {
        if (!customerId.matches(Regex("[A-Za-z0-9_-]+"))) return emptyList()
        val root = File(context.filesDir, INVOICES_DIR)
        return getAllInvoices(context).filter { file ->
            file.parentFile?.name == customerId ||
                (file.parentFile == root && legacyServiceIds.any { id -> file.name.endsWith("_" + id + ".pdf") })
        }
    }
}
