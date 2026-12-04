package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val DATA_IMAGE_JPEG_PREFIX = "data:image/jpeg;base64,"
private const val DATA_IMAGE_ANY_PREFIX = "data:image/"
private const val MAX_BRAND_LOGO_ENCODED_CHARS = 28_000
private const val MAX_SAREE_IMAGE_ENCODED_CHARS = 140_000

suspend fun encodeBrandLogoFromUri(
    context: Context,
    uri: Uri,
    targetSizePx: Int = 160
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val original = decodeSampledBitmap(context, uri, targetSizePx * 2) ?: return@withContext null

        val minSide = min(original.width, original.height).coerceAtLeast(1)
        val cropX = ((original.width - minSide) / 2).coerceAtLeast(0)
        val cropY = ((original.height - minSide) / 2).coerceAtLeast(0)
        val squareBitmap = Bitmap.createBitmap(original, cropX, cropY, minSide, minSide)
        val scaledBitmap = if (minSide > targetSizePx) {
            Bitmap.createScaledBitmap(squareBitmap, targetSizePx, targetSizePx, true)
        } else {
            squareBitmap
        }

        val qualities = intArrayOf(82, 68, 52, 38)
        for (quality in qualities) {
            val out = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            val dataUri = "$DATA_IMAGE_JPEG_PREFIX$base64"
            if (dataUri.length <= MAX_BRAND_LOGO_ENCODED_CHARS) {
                return@withContext dataUri
            }
        }
        null
    }.getOrNull()
}

suspend fun encodeSareeImageFromUri(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 720
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val original = decodeSampledBitmap(context, uri, maxDimensionPx) ?: return@withContext null
        val largestSide = max(original.width, original.height).coerceAtLeast(1)
        val scaledBitmap = if (largestSide > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / largestSide.toFloat()
            val targetW = (original.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (original.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }

        val qualities = intArrayOf(84, 72, 58, 44, 32)
        for (quality in qualities) {
            val out = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            val dataUri = "$DATA_IMAGE_JPEG_PREFIX$base64"
            if (dataUri.length <= MAX_SAREE_IMAGE_ENCODED_CHARS) {
                return@withContext dataUri
            }
        }
        null
    }.getOrNull()
}

private fun decodeSampledBitmap(
    context: Context,
    uri: Uri,
    reqMaxSide: Int
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    }
    var inSampleSize = 1
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (width > reqMaxSide || height > reqMaxSide) {
        val halfW = width / 2
        val halfH = height / 2
        while ((halfW / inSampleSize) >= reqMaxSide && (halfH / inSampleSize) >= reqMaxSide) {
            inSampleSize *= 2
        }
    }
    val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
    return context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
    }
}

fun decodeImageDataUriBytes(raw: String?): ByteArray? {
    if (raw.isNullOrBlank() || !raw.startsWith(DATA_IMAGE_ANY_PREFIX)) return null
    val commaIdx = raw.indexOf(',')
    if (commaIdx < 0 || commaIdx + 1 >= raw.length) return null
    return runCatching {
        Base64.decode(raw.substring(commaIdx + 1), Base64.DEFAULT)
    }.getOrNull()
}

fun decodeBrandLogoBitmap(raw: String?): Bitmap? {
    val bytes = decodeImageDataUriBytes(raw) ?: return null
    return runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
