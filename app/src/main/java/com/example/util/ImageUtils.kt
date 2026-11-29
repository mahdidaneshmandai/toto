package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream
import kotlin.math.max

// ابزارهای فشرده‌سازی و تبدیل تصاویر پرنده و ثبت روزانه به فرمت Base64 کم‌حجم
object ImageUtils {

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
                Bitmap.createScaledBitmap(decoded, w, h, true).also {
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

    // تبدیل رشته Base64 ذخیره‌شده به ImageBitmap برای نمایش در رابط کاربری
    fun decodeBase64ToImageBitmap(base64Str: String?): ImageBitmap? {
        if (base64Str.isNullOrBlank()) return null
        return try {
            val pureBase64 = base64Str.substringAfter("base64,", base64Str)
            val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            bmp.asImageBitmap()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("ImageUtils", "Failed to decode base64 image", e)
            null
        }
    }
}
