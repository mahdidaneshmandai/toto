package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream
import kotlin.math.max

// ابزارهای فشرده‌سازی و تبدیل تصاویر پرنده و ثبت روزانه به فرمت Base64 کم‌حجم
object ImageUtils {

    private const val MAX_DECODE_DIM = 512
    private const val MAX_BASE64_LENGTH = 2_500_000
    private val bitmapCache = object : LruCache<String, ImageBitmap>(24) {}

    private fun cacheKeyFor(base64Str: String): String {
        return "${base64Str.length}:${base64Str.hashCode()}:${base64Str.takeLast(16)}"
    }

    fun getCachedBitmap(base64Str: String?): ImageBitmap? {
        if (base64Str.isNullOrBlank()) return null
        return bitmapCache.get(cacheKeyFor(base64Str))
    }

    // فشرده‌سازی تصویر انتخابی تا حداکثر ۵۱۲ پیکسل و کیفیت ۷۰ درصد JPEG
    fun compressUriToBase64(
        context: Context,
        uri: Uri,
        maxSize: Int = 512,
        quality: Int = 70
    ): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while (max(origW / sampleSize, origH / sampleSize) > maxSize * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scale = maxSize.toFloat() / max(decoded.width, decoded.height).toFloat()
            val finalBitmap = if (scale < 1f) {
                val w = (decoded.width * scale).toInt().coerceAtLeast(1)
                val h = (decoded.height * scale).toInt().coerceAtLeast(1)
                decoded.scale(w, h, filter = true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            finalBitmap.recycle()
            val bytes = out.toByteArray()
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("ImageUtils", "Failed to compress image uri", e)
            null
        }
    }

    // تبدیل رشته Base64 ذخیره‌شده به ImageBitmap همراه با کش و نمونه‌برداری ایمن
    fun decodeBase64ToImageBitmap(base64Str: String?): ImageBitmap? {
        if (base64Str.isNullOrBlank() || base64Str.length > MAX_BASE64_LENGTH) return null
        val key = cacheKeyFor(base64Str)
        bitmapCache.get(key)?.let { return it }

        return try {
            val pureBase64 = base64Str.substringAfter("base64,", base64Str)
            val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
            if (bytes.isEmpty()) return null

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            var sampleSize = 1
            if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
                while (max(boundsOpts.outWidth / sampleSize, boundsOpts.outHeight / sampleSize) > MAX_DECODE_DIM * 2) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            bitmapCache.put(key, imageBitmap)
            imageBitmap
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("ImageUtils", "Failed to decode base64 image", e)
            null
        }
    }
}
