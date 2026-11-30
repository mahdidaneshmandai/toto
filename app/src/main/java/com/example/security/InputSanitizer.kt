package com.example.security

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import java.net.InetAddress
import java.net.URL

// اعتبارسنجی و پاک‌سازی ورودی‌ها و نشانی‌های اینترنتی برای جلوگیری از تزریق یا بازشدن پیوندهای ناامن
object InputSanitizer {

    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

    fun isSafeHttpsUrl(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim() ?: return false
        if (trimmed.isEmpty() || trimmed.length > 2048) return false
        val parsed = runCatching { URL(trimmed) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host?.lowercase()?.trim() ?: return false
        if (host.isEmpty() || host == "localhost" || host.endsWith(".local")) return false
        if (isPrivateOrLoopbackHost(host)) return false
        return true
    }

    private fun isPrivateOrLoopbackHost(host: String): Boolean {
        if (host == "127.0.0.1" || host == "::1" || host == "0.0.0.0") return true
        // بررسی نشانی‌های IP عددی خصوصی یا Link-Local
        val ipv4Match = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(host)
        if (ipv4Match != null) {
            val parts = ipv4Match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
            if (parts.size != 4 || parts.any { it !in 0..255 }) return true
            val (a, b, _, _) = parts
            if (a == 10 || a == 127 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 172 && b in 16..31) return true
            if (a == 192 && b == 168) return true
        }
        return runCatching {
            // تنها در صورتی که رشته مستقیماً IP است بررسی شود (بدون DNS Lookup در ترد اصلی)
            if (host.all { it.isDigit() || it == '.' || it == ':' }) {
                val addr = InetAddress.getByName(host)
                addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isAnyLocalAddress
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun openSafeExternalUrl(context: Context, rawUrl: String?): Boolean {
        if (!isSafeHttpsUrl(rawUrl)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, rawUrl!!.trim().toUri()).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun isValidIsoDate(value: String?): Boolean {
        if (value == null || !ISO_DATE_REGEX.matches(value)) return false
        val parts = value.split("-")
        val y = parts[0].toIntOrNull() ?: return false
        val m = parts[1].toIntOrNull() ?: return false
        val d = parts[2].toIntOrNull() ?: return false
        return y in 1990..2100 && m in 1..12 && d in 1..31
    }

    fun sanitizeSingleLine(raw: String?, maxLen: Int = 160): String {
        if (raw == null) return ""
        return raw.replace(Regex("""[\u0000-\u001F\u007F]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(maxLen)
    }

    fun sanitizeMultiline(raw: String?, maxLen: Int = 1000): String {
        if (raw == null) return ""
        return raw.replace(Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]"""), "")
            .trim()
            .take(maxLen)
    }
}
