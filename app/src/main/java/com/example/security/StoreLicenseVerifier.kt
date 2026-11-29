package com.example.security

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import com.example.BuildConfig
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

// نتیجه راستی‌آزمایی خرید یا لایسنس فروشگاه
sealed interface LicenseVerificationResult {
    data class Verified(val storeName: String, val purchaseToken: String) : LicenseVerificationResult
    data class Failed(val reasonFa: String) : LicenseVerificationResult
}

// سرویس راستی‌آزمایی امضای RSA و اتصال به فروشگاه‌های کافه‌بازار و مایکت
object StoreLicenseVerifier {

    const val BAZAAR_PACKAGE = "com.farsitel.bazaar"
    const val MYKET_PACKAGE = "ir.mservices.market"
    const val PLAY_PACKAGE = "com.android.vending"

    fun isRsaPublicKeyConfigured(base64PublicKey: String = BuildConfig.STORE_RSA_PUBLIC_KEY): Boolean {
        val trimmed = base64PublicKey.trim()
        return trimmed.isNotBlank() &&
            trimmed != "TEMP" &&
            trimmed != "UNSET" &&
            !trimmed.startsWith("YOUR_")
    }

    // بررسی امضای دیجیتال RSA (استاندارد IAB کافه‌بازار / پولکی و مایکت)
    fun verifyRsaPurchaseSignature(
        signedDataJson: String,
        base64Signature: String,
        base64PublicKey: String = BuildConfig.STORE_RSA_PUBLIC_KEY
    ): Boolean {
        if (
            signedDataJson.isBlank() ||
            base64Signature.isBlank() ||
            !isRsaPublicKeyConfigured(base64PublicKey)
        ) {
            return false
        }
        return runCatching {
            val keyBytes = Base64.decode(base64PublicKey.trim(), Base64.DEFAULT)
            val keySpec = X509EncodedKeySpec(keyBytes)
            val publicKey = KeyFactory.getInstance("RSA").generatePublic(keySpec)
            val sigBytes = Base64.decode(base64Signature.trim(), Base64.DEFAULT)
            val signature = Signature.getInstance("SHA1withRSA")
            signature.initVerify(publicKey)
            signature.update(signedDataJson.toByteArray(Charsets.UTF_8))
            signature.verify(sigBytes)
        }.getOrDefault(false)
    }

    // بررسی نصب بودن سرویس پرداخت کافه‌بازار یا مایکت روی دستگاه کاربر
    fun detectInstalledBillingStore(context: Context): String? {
        val pm = context.packageManager
        val bazaarIntent = Intent("ir.cafebazaar.pardakht.InAppBillingService.BIND").setPackage(BAZAAR_PACKAGE)
        val myketIntent = Intent("ir.mservices.market.InAppBillingService.BIND").setPackage(MYKET_PACKAGE)
        val hasBazaar = isPackageInstalled(pm, BAZAAR_PACKAGE) &&
            pm.queryIntentServices(bazaarIntent, 0).isNotEmpty()
        if (hasBazaar) return BAZAAR_PACKAGE
        val hasMyket = isPackageInstalled(pm, MYKET_PACKAGE) &&
            pm.queryIntentServices(myketIntent, 0).isNotEmpty()
        if (hasMyket) return MYKET_PACKAGE
        return null
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        }.getOrDefault(false)
    }

    // باز کردن صفحه رسمی برنامه در کافه‌بازار یا مایکت برای دانلود قانونی یا خرید
    fun openOfficialStore(context: Context, preferMyket: Boolean = false): Boolean {
        val pkg = context.packageName
        val uriCandidates = if (preferMyket) {
            listOf(
                "myket://details?id=$pkg",
                "https://myket.ir/app/$pkg"
            )
        } else {
            listOf(
                "bazaar://details?id=$pkg",
                "https://cafebazaar.ir/app/$pkg"
            )
        }
        for (raw in uriCandidates) {
            val launched = runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(raw)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }
}
