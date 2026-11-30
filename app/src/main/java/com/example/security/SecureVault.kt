package com.example.security

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

// گاوصندوق رمزنگاری‌شده با Android Keystore (AES-256-GCM) و مهر HMAC وابسته به دستگاه
// برای جلوگیری از انتقال فایل تنظیمات به گوشی دیگر یا دستکاری وضعیت پرداخت
object SecureVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "parrotyar_vault_aes_v1"
    private const val PREFS_NAME = "parrotyar_secure_vault"
    private const val KEY_WRAPPED_HMAC = "wrapped_hmac_secret"
    private const val KEY_ENTITLEMENT_PAYLOAD = "entitlement_payload"
    private const val KEY_ENTITLEMENT_HMAC = "entitlement_hmac"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateMasterKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrNull()
    }

    private fun getOrCreateHmacSecret(context: Context): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_WRAPPED_HMAC, null)
        val masterKey = getOrCreateMasterKey()

        if (stored != null) {
            val decoded = runCatching { decryptWithKeystore(stored, masterKey) }.getOrNull()
            if (decoded != null && decoded.size == 32) return decoded
        }

        val fresh = ByteArray(32).apply { SecureRandom().nextBytes(this) }
        val encoded = encryptWithKeystore(fresh, masterKey)
        prefs.edit { putString(KEY_WRAPPED_HMAC, encoded) }
        return fresh
    }

    private fun encryptWithKeystore(plain: ByteArray, key: SecretKey?): String {
        if (key == null) {
            return "RAW:" + Base64.encodeToString(plain, Base64.NO_WRAP)
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain)
        return "GCM:" +
            Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    private fun decryptWithKeystore(encoded: String, key: SecretKey?): ByteArray? {
        if (encoded.startsWith("RAW:")) {
            return Base64.decode(encoded.removePrefix("RAW:"), Base64.NO_WRAP)
        }
        if (encoded.startsWith("GCM:") && key != null) {
            val parts = encoded.split(":")
            if (parts.size != 3) return null
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val data = Base64.decode(parts[2], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            return cipher.doFinal(data)
        }
        return null
    }

    @SuppressLint("HardwareIds")
    private fun deviceBindingFingerprint(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        val certHash = SecurityIntegrityManager.getSigningCertSha256(context).orEmpty()
        return "${context.packageName}|$androidId|$certHash|${Build.MODEL}"
    }

    fun computeHmacSha256(secret: ByteArray, message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret, "HmacSHA256"))
        val digest = mac.doFinal(message.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    // مهر کردن وضعیت اشتراک ویژه و زمان آخرین راستی‌آزمایی روی سخت‌افزار و شناسه دستگاه فعلی
    fun sealPremiumEntitlement(
        context: Context,
        isPremium: Boolean,
        storeId: String = "verified",
        purchaseToken: String = "",
        verifiedAtMs: Long = System.currentTimeMillis()
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!isPremium) {
            prefs.edit {
                remove(KEY_ENTITLEMENT_PAYLOAD)
                remove(KEY_ENTITLEMENT_HMAC)
            }
            return
        }
        val cleanStore = storeId.replace("|", "_").trim().ifBlank { "verified" }
        val cleanToken = purchaseToken.replace("|", "_").trim()
        val secret = getOrCreateHmacSecret(context)
        val payload = "PREMIUM=1|STORE=$cleanStore|TOKEN=$cleanToken|VERIFIED_AT=$verifiedAtMs|DEV=${deviceBindingFingerprint(context)}"
        val hmac = computeHmacSha256(secret, payload)
        prefs.edit {
            putString(KEY_ENTITLEMENT_PAYLOAD, payload)
            putString(KEY_ENTITLEMENT_HMAC, hmac)
        }
    }

    private fun readVerifiedPayload(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val payload = prefs.getString(KEY_ENTITLEMENT_PAYLOAD, null) ?: return null
        val savedHmac = prefs.getString(KEY_ENTITLEMENT_HMAC, null) ?: return null
        val expectedDevice = deviceBindingFingerprint(context)
        if (!payload.startsWith("PREMIUM=1|") || !payload.endsWith("|DEV=$expectedDevice")) {
            return null
        }
        val secret = getOrCreateHmacSecret(context)
        val expectedHmac = computeHmacSha256(secret, payload)
        return if (constantTimeEquals(savedHmac, expectedHmac)) payload else null
    }

    private fun extractField(payload: String, prefix: String): String? {
        val parts = payload.split("|")
        return parts.firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix)
    }

    // استخراج امن زمان آخرین تایید آنلاین (در صورت دستکاری null برمی‌گرداند)
    fun getPremiumVerifiedAtMs(context: Context): Long? {
        val payload = readVerifiedPayload(context) ?: return null
        return extractField(payload, "VERIFIED_AT=")?.toLongOrNull()
    }

    fun getSealedStoreId(context: Context): String? {
        val payload = readVerifiedPayload(context) ?: return null
        return extractField(payload, "STORE=")
    }

    fun isDebugDevPremium(context: Context): Boolean {
        return getSealedStoreId(context) == "debug_dev"
    }

    // راستی‌آزمایی مهر امنیتی اشتراک (در صورت کپی فایل از گوشی دیگر یا دستکاری، false برمی‌گردد)
    fun verifyPremiumEntitlement(context: Context): Boolean {
        return readVerifiedPayload(context) != null
    }

    // راستی‌آزمایی مهر امنیتی همراه با مهلت آفلاین ۷ روزه
    fun verifyPremiumEntitlement(
        context: Context,
        nowMs: Long,
        maxOfflineGraceMs: Long
    ): Boolean {
        val payload = readVerifiedPayload(context) ?: return false
        val verifiedAt = extractField(payload, "VERIFIED_AT=")?.toLongOrNull() ?: return false
        if (verifiedAt <= 0L) return false
        val elapsed = nowMs - verifiedAt
        return elapsed >= -60_000L && elapsed <= maxOfflineGraceMs
    }
}
