package com.personal.biovault.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Handles OOM-safe downsampling, EXIF orientation correction, and private internal storage for avatars.
 */
object AvatarStorage {
    private const val AVATARS_DIR = "avatars"
    private const val MAX_DIMENSION_PX = 512
    private const val JPEG_QUALITY = 85

    suspend fun saveAvatarFromUri(
        context: Context,
        uri: Uri,
        previousAvatarPath: String? = null
    ): String? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val avatarsDir = File(appContext.filesDir, AVATARS_DIR).apply {
            if (!exists()) mkdirs()
        }
        val targetFile = File(avatarsDir, "${UUID.randomUUID()}.jpg")

        var decoded: Bitmap? = null
        var rotated: Bitmap? = null
        var scaled: Bitmap? = null

        try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: return@withContext null

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@withContext null
            }

            val sampleSize = calculateInSampleSize(
                width = boundsOptions.outWidth,
                height = boundsOptions.outHeight,
                maxDimension = MAX_DIMENSION_PX
            )

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val orientation = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            rotated = applyExifOrientation(decoded, orientation)
            if (rotated !== decoded) {
                decoded.recycle()
            }
            decoded = null

            scaled = scaleDownIfNeeded(rotated, MAX_DIMENSION_PX)
            if (scaled !== rotated) {
                rotated.recycle()
            }
            rotated = null

            FileOutputStream(targetFile).use { out ->
                if (!scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    throw IllegalStateException("Failed to compress avatar bitmap")
                }
                out.flush()
            }

            deleteAvatarFileInternal(appContext, previousAvatarPath)
            targetFile.absolutePath
        } catch (_: Exception) {
            if (targetFile.exists()) {
                targetFile.delete()
            }
            null
        } finally {
            scaled?.recycle()
            rotated?.recycle()
            decoded?.recycle()
        }
    }

    suspend fun deleteAvatar(context: Context, avatarPath: String?) = withContext(Dispatchers.IO) {
        deleteAvatarFileInternal(context.applicationContext, avatarPath)
    }

    suspend fun loadAvatarBitmap(avatarPath: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (avatarPath.isNullOrBlank()) return@withContext null
        try {
            val file = File(avatarPath)
            if (!file.exists() || !file.isFile) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    private fun deleteAvatarFileInternal(context: Context, avatarPath: String?) {
        if (avatarPath.isNullOrBlank()) return
        try {
            val avatarsDir = File(context.filesDir, AVATARS_DIR).canonicalFile
            val file = File(avatarPath).canonicalFile
            if (file.parentFile == avatarsDir && file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors to avoid crashing on missing/unreadable files.
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        if (width > maxDimension || height > maxDimension) {
            val halfWidth = width / 2
            val halfHeight = height / 2
            while ((halfWidth / inSampleSize) >= maxDimension &&
                (halfHeight / inSampleSize) >= maxDimension
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val currentMax = max(bitmap.width, bitmap.height)
        if (currentMax <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / currentMax.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
