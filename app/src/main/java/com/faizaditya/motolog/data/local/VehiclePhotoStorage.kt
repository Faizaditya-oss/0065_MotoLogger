package com.faizaditya.motolog.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Stores compressed vehicle photos inside the app's private filesDir. */
object VehiclePhotoStorage {
    private const val DIRECTORY = "vehicle_photos"
    private const val MAX_DIMENSION = 1280
    private const val JPEG_QUALITY = 82

    suspend fun saveCompressed(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Foto tidak dapat dibaca." }
            BitmapFactory.decodeStream(input, null, bounds)
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Berkas yang dipilih bukan gambar yang valid." }

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DIMENSION * 2) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = appContext.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Foto tidak dapat dibaca." }
            BitmapFactory.decodeStream(input, null, options)
        } ?: error("Foto tidak dapat diproses.")

        val scale = minOf(1f, MAX_DIMENSION.toFloat() / maxOf(decoded.width, decoded.height))
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            ).also { if (it !== decoded) decoded.recycle() }
        } else decoded

        val directory = File(appContext.filesDir, DIRECTORY).apply { check(isDirectory || mkdirs()) }
        val destination = File(directory, "${UUID.randomUUID()}.jpg")
        try {
            FileOutputStream(destination).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                    "Foto gagal disimpan."
                }
                output.flush()
            }
            "$DIRECTORY/${destination.name}"
        } catch (error: Exception) {
            destination.delete()
            throw error
        } finally {
            bitmap.recycle()
        }
    }

    fun resolveFile(context: Context, relativePath: String?): File? {
        if (relativePath.isNullOrBlank()) return null
        val directory = File(context.applicationContext.filesDir, DIRECTORY).canonicalFile
        val candidate = File(context.applicationContext.filesDir, relativePath).canonicalFile
        if (!candidate.path.startsWith(directory.path + File.separator)) return null
        return candidate.takeIf { it.isFile }
    }

    suspend fun delete(context: Context, relativePath: String?) = withContext(Dispatchers.IO) {
        resolveFile(context, relativePath)?.delete()
    }
}
