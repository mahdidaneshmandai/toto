package com.example.domain.service

import android.content.Context
import com.example.BuildConfig
import com.example.billing.StorePurchaseRecord
import com.example.security.LicenseVerificationResult
import com.example.security.SecureVault
import com.example.security.StoreLicenseVerifier

// محدودیت‌های نسخه رایگان و قوانین تایید خرید غیرمصرفی کافه‌بازار با امضای دیجیتال RSA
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
    const val PREMIUM_SKU = "premium_full"
    const val OFFLINE_GRACE_MS = 7L * 24L * 60L * 60L * 1000L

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

    // بررسی اعتبار رکورد خرید از کافه‌بازار (SKU، وضعیت خرید، توکن و امضای RSA)
    fun verifyStorePurchaseRecord(
        record: StorePurchaseRecord,
        expectedPayload: String? = null,
        rsaPublicKey: String = BuildConfig.STORE_RSA_PUBLIC_KEY
    ): LicenseVerificationResult {
        if (!record.isPurchased) {
            return LicenseVerificationResult.Failed("وضعیت این خرید در فروشگاه فعال نیست.")
        }
        if (record.productId != PREMIUM_SKU) {
            return LicenseVerificationResult.Failed("شناسه محصول خریداری‌شده با نسخه ویژه مطابقت ندارد.")
        }
        if (record.purchaseToken.isBlank()) {
            return LicenseVerificationResult.Failed("توکن تایید خرید از فروشگاه دریافت نشد.")
        }
        if (!expectedPayload.isNullOrBlank() && record.payload.isNotBlank() && record.payload != expectedPayload) {
            return LicenseVerificationResult.Failed("شناسه امنیتی تراکنش مطابقت ندارد.")
        }
        val validSig = StoreLicenseVerifier.verifyRsaPurchaseSignature(
            signedDataJson = record.signedDataJson,
            base64Signature = record.dataSignature,
            base64PublicKey = rsaPublicKey
        )
        if (!validSig) {
            return LicenseVerificationResult.Failed("امضای دیجیتال خرید فروشگاه معتبر نیست.")
        }
        return LicenseVerificationResult.Verified(
            storeName = record.storeId,
            purchaseToken = record.purchaseToken
        )
    }

    // تایید امضای دیجیتال خرید از کافه‌بازار یا مایکت و مهر کردن آن روی دستگاه کاربر
    fun verifyAndActivateStorePurchase(
        context: Context,
        storeId: String,
        signedDataJson: String,
        base64Signature: String,
        purchaseToken: String,
        rsaPublicKey: String = BuildConfig.STORE_RSA_PUBLIC_KEY
    ): LicenseVerificationResult {
        val validSig = StoreLicenseVerifier.verifyRsaPurchaseSignature(
            signedDataJson = signedDataJson,
            base64Signature = base64Signature,
            base64PublicKey = rsaPublicKey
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
}
