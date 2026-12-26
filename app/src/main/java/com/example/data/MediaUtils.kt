package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.annotation.DrawableRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class EncodedMedia(
    val mediaType: String,
    val base64: String,
    val localUri: String? = null,
    val durationSec: Long = 0L
)

object MediaUtils {
    private const val MAX_IMAGE_DIM = 720
    private const val MAX_AVATAR_DIM = 256
    private const val MAX_BASE64_BYTES = 420_000

    private val bitmapCache = object : LruCache<Int, Bitmap>(32) {}

    suspend fun compressUriImageToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = MAX_IMAGE_DIM
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val scaled = scaleDown(decoded, maxDimension)
            val result = encodeBitmapToBase64(scaled)
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
            result
        } catch (_: Exception) {
            null
        }
    }

    suspend fun compressAvatarToBase64(context: Context, uri: Uri): String? =
        compressUriImageToBase64(context, uri, MAX_AVATAR_DIM)

    suspend fun compressDrawableToBase64(
        context: Context,
        @DrawableRes resId: Int,
        maxDimension: Int = MAX_IMAGE_DIM
    ): String? = withContext(Dispatchers.IO) {
        try {
            val decoded = BitmapFactory.decodeResource(context.resources, resId) ?: return@withContext null
            val scaled = scaleDown(decoded, maxDimension)
            val result = encodeBitmapToBase64(scaled)
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
            result
        } catch (_: Exception) {
            null
        }
    }

    suspend fun extractVideoThumbnailAndDuration(
        context: Context,
        uri: Uri
    ): EncodedMedia? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
            val base64 = if (frame != null) {
                val scaled = scaleDown(frame, MAX_IMAGE_DIM)
                val encoded = encodeBitmapToBase64(scaled)
                if (scaled !== frame) frame.recycle()
                scaled.recycle()
                encoded
            } else {
                ""
            }
            EncodedMedia(
                mediaType = "video",
                base64 = base64,
                localUri = uri.toString(),
                durationSec = (durationMs / 1000L).coerceIn(0L, 36000L)
            )
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = base64.hashCode()
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also {
                bitmapCache.put(key, it)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val width = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun encodeBitmapToBase64(bitmap: Bitmap): String {
        var quality = 74
        val stream = ByteArrayOutputStream()
        var encoded: String
        do {
            stream.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            encoded = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            quality -= 10
        } while (encoded.length > MAX_BASE64_BYTES && quality >= 30)
        return encoded
    }

    fun formatDuration(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return String.format("%d:%02d", mins, secs)
    }
}
