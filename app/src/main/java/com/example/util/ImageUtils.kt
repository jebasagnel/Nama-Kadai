package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ImageEncodeResult {
    data class Success(val base64: String) : ImageEncodeResult
    data object TooLarge : ImageEncodeResult
    data object InvalidImage : ImageEncodeResult
}

object ImageUtils {

    private const val MAX_INPUT_BYTES = 10L * 1024L * 1024L

    private val bitmapCache = object : LruCache<String, Bitmap>(64) {}

    fun decodeCachedBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = base64.hashCode().toString() + "_" + base64.length
        bitmapCache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) bitmapCache.put(key, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    suspend fun processSquareThumbnail(
        context: Context,
        uri: Uri,
        targetSizePx: Int = 300,
        maxBase64Chars: Int = 180_000
    ): ImageEncodeResult = withContext(Dispatchers.IO) {
        try {
            val fileSize = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            if (fileSize > MAX_INPUT_BYTES) return@withContext ImageEncodeResult.TooLarge

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext ImageEncodeResult.InvalidImage

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetSizePx * 2, targetSizePx * 2)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext ImageEncodeResult.InvalidImage

            val side = minOf(decoded.width, decoded.height)
            val x = (decoded.width - side) / 2
            val y = (decoded.height - side) / 2
            val cropped = Bitmap.createBitmap(decoded, x, y, side, side)
            if (cropped !== decoded) decoded.recycle()

            val scaled = if (side != targetSizePx) {
                Bitmap.createScaledBitmap(cropped, targetSizePx, targetSizePx, true).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            var quality = 82
            var encoded = compressJpegBase64(scaled, quality)
            while (encoded.length > maxBase64Chars && quality > 35) {
                quality -= 10
                encoded = compressJpegBase64(scaled, quality)
            }
            scaled.recycle()
            if (encoded.length > maxBase64Chars) ImageEncodeResult.TooLarge else ImageEncodeResult.Success(encoded)
        } catch (_: Exception) {
            ImageEncodeResult.InvalidImage
        }
    }

    suspend fun processQrImage(
        context: Context,
        uri: Uri,
        maxSidePx: Int = 560,
        maxBase64Chars: Int = 320_000
    ): ImageEncodeResult = withContext(Dispatchers.IO) {
        try {
            val fileSize = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            if (fileSize > MAX_INPUT_BYTES) return@withContext ImageEncodeResult.TooLarge

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext ImageEncodeResult.InvalidImage

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSidePx * 2, maxSidePx * 2)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext ImageEncodeResult.InvalidImage

            val scale = minOf(maxSidePx.toFloat() / decoded.width, maxSidePx.toFloat() / decoded.height, 1f)
            val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (targetW != decoded.width || targetH != decoded.height) {
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            var quality = 86
            var encoded = compressJpegBase64(scaled, quality)
            while (encoded.length > maxBase64Chars && quality > 40) {
                quality -= 10
                encoded = compressJpegBase64(scaled, quality)
            }
            scaled.recycle()
            if (encoded.length > maxBase64Chars) ImageEncodeResult.TooLarge else ImageEncodeResult.Success(encoded)
        } catch (_: Exception) {
            ImageEncodeResult.InvalidImage
        }
    }

    private fun compressJpegBase64(bitmap: Bitmap, quality: Int): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
