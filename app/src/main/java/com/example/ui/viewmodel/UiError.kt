package com.example.ui.viewmodel

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import org.json.JSONException
import java.util.zip.ZipException

// نگاشت امن خطاها به پیام‌های فارسی قابل فهم برای کاربر (بدون افشای Exception خام)
sealed interface UiError {
    val userMessageFa: String

    data object DiskFull : UiError {
        override val userMessageFa: String =
            "فضای ذخیره‌سازی گوشی پر شده است. لطفاً بخشی از حافظه را آزاد کنید و دوباره تلاش کنید."
    }

    data object DatabaseError : UiError {
        override val userMessageFa: String =
            "خطایی در ثبت یا خواندن اطلاعات پایگاه داده رخ داد. لطفاً دوباره تلاش کنید."
    }

    data object InvalidBackup : UiError {
        override val userMessageFa: String =
            "فایل پشتیبان معتبر نیست یا آسیب دیده است؛ اطلاعات فعلی شما بدون تغییر باقی ماند."
    }

    data object Unknown : UiError {
        override val userMessageFa: String =
            "خطای غیرمنتظره‌ای رخ داد. لطفاً دوباره تلاش کنید."
    }

    companion object {
        fun fromThrowable(t: Throwable): UiError {
            val chain = generateSequence(t) { it.cause }.take(6).toList()
            if (chain.any {
                    it is SQLiteFullException ||
                        it.message?.contains("ENOSPC", ignoreCase = true) == true
                }
            ) {
                return DiskFull
            }
            if (chain.any { it is SQLiteException }) {
                return DatabaseError
            }
            if (chain.any {
                    it is ZipException ||
                        it is JSONException ||
                        (it is IllegalArgumentException && it.message?.contains("پشتیبان") == true)
                }
            ) {
                return InvalidBackup
            }
            return Unknown
        }
    }
}
