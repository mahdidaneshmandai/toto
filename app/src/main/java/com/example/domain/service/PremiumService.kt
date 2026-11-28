package com.example.domain.service

import android.content.Context
import com.example.security.LicenseVerificationResult
import com.example.security.SecureVault
import com.example.security.StoreLicenseVerifier

// محدودیت‌های نسخه رایگان و یکپارچه‌سازی پرداخت کافه‌بازار و مایکت با تایید امضای دیجیتال RSA
data class PremiumLimits(
    val isPremium: Boolean,
    val maxBirds: Int,
    val maxActiveReminders: Int,
    val freeSpeciesLimit: Int,
    val freeFoodsLimit: Int,
    val weightVisibleDays: Int?,
    val canExportPdf: Boolean,
    val canBackup: Boolean,
    val canBreeding: Boolean
)

object PremiumService {
    const val PREMIUM_PRICE_TEXT = "۹۹٬۰۰۰ تومان"
    const val PREMIUM_SKU = "parrotyar_pro_lifetime"

    fun limitsFor(isPremium: Boolean): PremiumLimits {
        return if (isPremium) {
            PremiumLimits(
                isPremium = true,
                maxBirds = Int.MAX_VALUE,
                maxActiveReminders = Int.MAX_VALUE,
                freeSpeciesLimit = Int.MAX_VALUE,
                freeFoodsLimit = Int.MAX_VALUE,
                weightVisibleDays = null,
                canExportPdf = true,
                canBackup = true,
                canBreeding = true
            )
        } else {
            PremiumLimits(
                isPremium = false,
                maxBirds = 1,
                maxActiveReminders = 3,
                freeSpeciesLimit = 5,
                freeFoodsLimit = 30,
                weightVisibleDays = 90,
                canExportPdf = false,
                canBackup = false,
                canBreeding = false
            )
        }
    }

    // تایید امضای دیجیتال خرید از کافه‌بازار یا مایکت و مهر کردن آن روی دستگاه کاربر
    fun verifyAndActivateStorePurchase(
        context: Context,
        storeId: String,
        signedDataJson: String,
        base64Signature: String,
        purchaseToken: String
    ): LicenseVerificationResult {
        val validSig = StoreLicenseVerifier.verifyRsaPurchaseSignature(
            signedDataJson = signedDataJson,
            base64Signature = base64Signature
        )
        if (!validSig || purchaseToken.isBlank()) {
            return LicenseVerificationResult.Failed("امضای دیجیتال خرید فروشگاه معتبر نیست.")
        }
        SecureVault.sealPremiumEntitlement(
            context = context,
            isPremium = true,
            storeId = storeId,
            purchaseToken = purchaseToken
        )
        return LicenseVerificationResult.Verified(storeName = storeId, purchaseToken = purchaseToken)
    }

    // بررسی وضعیت سرویس پرداخت فروشگاه رسمی روی دستگاه و راهنمایی کاربر
    fun purchasePremium(context: Context, onMessage: (String) -> Unit) {
        val detectedStore = StoreLicenseVerifier.detectInstalledBillingStore(context)
        when (detectedStore) {
            StoreLicenseVerifier.BAZAAR_PACKAGE -> {
                onMessage("سرویس پرداخت کافه‌بازار شناسایی شد؛ پس از انتشار بسته نهایی روی کافه‌بازار، تراکنش با تایید امضای RSA تکمیل می‌شود.")
            }
            StoreLicenseVerifier.MYKET_PACKAGE -> {
                onMessage("سرویس پرداخت مایکت شناسایی شد؛ پس از انتشار بسته نهایی روی مایکت، تراکنش با تایید امضای RSA تکمیل می‌شود.")
            }
            else -> {
                val opened = StoreLicenseVerifier.openOfficialStore(context, preferMyket = false)
                onMessage(
                    if (opened) "برای خرید ایمن نسخه کامل، برنامه رسمی کافه‌بازار یا مایکت را نصب و به‌روز کنید."
                    else "فروشگاه کافه‌بازار یا مایکت روی این دستگاه یافت نشد."
                )
            }
        }
    }
}
