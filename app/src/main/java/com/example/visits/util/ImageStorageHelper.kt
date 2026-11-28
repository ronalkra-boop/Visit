package com.example.visits.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object ImageStorageHelper {
    private const val AVATAR_DIR = "avatars"
    private const val TEMP_CAPTURE_DIR = "camera_captures"
    private const val MAX_DIMENSION_PX = 960

    fun createTempCameraUri(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, TEMP_CAPTURE_DIR).apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    /**
     * Copia y redimensiona cualquier imagen (de cámara o galería) dentro del almacenamiento
     * persistente de la aplicación (filesDir/avatars) para evitar pérdida por limpieza de caché
     * o caducidad de permisos de URIs content://.
     */
    suspend fun persistAvatarFromUri(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@withContext null

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (max(boundsOptions.outWidth, boundsOptions.outHeight) / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
                ?: return@withContext null

            val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
            val avatarsDir = File(context.filesDir, AVATAR_DIR).apply { mkdirs() }
            val destFile = File(avatarsDir, "avatar_${UUID.randomUUID()}.jpg")

            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
