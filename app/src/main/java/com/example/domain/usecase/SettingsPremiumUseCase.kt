package com.example.domain.usecase

import android.content.Context
import androidx.activity.result.ActivityResultRegistry
import com.example.BuildConfig
import com.example.billing.BillingGateway
import com.example.billing.BillingPurchaseResult
import com.example.billing.BillingQueryResult
import com.example.data.db.DatabaseSnapshot
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.*
import com.example.domain.service.BackupService
import com.example.domain.service.PremiumService
import com.example.domain.service.ReportService
import com.example.notifications.NotificationService
import com.example.security.LicenseVerificationResult
import com.example.security.SecureVault
import com.example.security.StoreLicenseVerifier
import java.util.UUID

enum class StartupVerificationOutcome {
    VERIFIED_ONLINE,
    KEPT_DEBUG_DEV,
    OFFLINE_WITHIN_GRACE,
    CLEARED_REVOKED,
    CLEARED_GRACE_EXPIRED,
    CLEARED_INVALID_OR_TAMPERED
}

data class PremiumActionOutcome(
    val unlocked: Boolean,
    val messageFa: String?,
    val shouldTriggerRestore: Boolean = false
)

// عملیات تنظیمات، راستی‌آزمایی خرید کافه‌بازار با مهلت آفلاین ۷ روزه، پشتیبان‌گیری اتمی و گزارش PDF
class SettingsPremiumUseCase(
    private val appContext: Context,
    private val repository: ParrotRepository,
    private val settingsStore: SettingsDataStore,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val isDebugBuild: Boolean = BuildConfig.DEBUG,
    private val scheduleAlarmFn: (Context, Reminder, Boolean) -> Unit = { ctx, rem, en ->
        NotificationService.scheduleNative(ctx, rem, en)
    }
) {
    suspend fun setDarkMode(mode: DarkModePref) {
        settingsStore.setDarkMode(mode)
    }

    suspend fun acceptMedicalDisclaimer() {
        settingsStore.setMedicalDisclaimerAccepted(true)
    }

    suspend fun completeOnboarding() {
        settingsStore.setMedicalDisclaimerAccepted(true)
        settingsStore.setOnboardingDone(true)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean, reminders: List<Reminder>) {
        settingsStore.setNotificationsEnabled(enabled)
        reminders.forEach { scheduleAlarmFn(appContext, it, enabled) }
    }

    suspend fun toggleDevPremium(currentPremium: Boolean): Boolean? {
        if (!isDebugBuild) return null
        val next = !currentPremium
        settingsStore.setPremium(
            premium = next,
            storeId = "debug_dev",
            purchaseToken = "debug_only",
            verifiedAtMs = nowMs()
        )
        return next
    }

    // بررسی وضعیت لایسنس در هر بار اجرای برنامه + مهلت آفلاین ۷ روزه و باطل‌سازی در صورت لغو خرید
    suspend fun verifyStartupEntitlement(
        billingGateway: BillingGateway,
        rsaPublicKey: String
    ): StartupVerificationOutcome {
        return when (val res = billingGateway.queryOwnedPurchases()) {
            is BillingQueryResult.Success -> {
                if (!StoreLicenseVerifier.isRsaPublicKeyConfigured(rsaPublicKey)) {
                    if (isDebugBuild && SecureVault.isDebugDevPremium(appContext)) {
                        return StartupVerificationOutcome.KEPT_DEBUG_DEV
                    }
                    settingsStore.setPremium(false, verifiedAtMs = nowMs())
                    return StartupVerificationOutcome.CLEARED_REVOKED
                }

                val verifiedPurchase = res.purchases
                    .asSequence()
                    .filter { it.productId == PremiumService.PREMIUM_SKU && it.isPurchased }
                    .map { record ->
                        PremiumService.verifyStorePurchaseRecord(
                            record = record,
                            expectedPayload = null,
                            rsaPublicKey = rsaPublicKey
                        )
                    }
                    .filterIsInstance<LicenseVerificationResult.Verified>()
                    .firstOrNull()

                if (verifiedPurchase != null) {
                    settingsStore.setPremium(
                        premium = true,
                        storeId = verifiedPurchase.storeName,
                        purchaseToken = verifiedPurchase.purchaseToken,
                        verifiedAtMs = nowMs()
                    )
                    StartupVerificationOutcome.VERIFIED_ONLINE
                } else {
                    settingsStore.setPremium(false, verifiedAtMs = nowMs())
                    StartupVerificationOutcome.CLEARED_REVOKED
                }
            }

            is BillingQueryResult.Error -> {
                val verifiedAt = SecureVault.getPremiumVerifiedAtMs(appContext)
                if (verifiedAt != null && verifiedAt > 0L) {
                    val elapsed = nowMs() - verifiedAt
                    if (elapsed >= -60_000L && elapsed <= PremiumService.OFFLINE_GRACE_MS) {
                        StartupVerificationOutcome.OFFLINE_WITHIN_GRACE
                    } else {
                        settingsStore.setPremium(false, verifiedAtMs = nowMs())
                        StartupVerificationOutcome.CLEARED_GRACE_EXPIRED
                    }
                } else {
                    settingsStore.setPremium(false, verifiedAtMs = nowMs())
                    StartupVerificationOutcome.CLEARED_INVALID_OR_TAMPERED
                }
            }
        }
    }

    suspend fun restorePurchases(
        billingGateway: BillingGateway,
        rsaPublicKey: String,
        isUserTriggered: Boolean
    ): PremiumActionOutcome {
        if (!isUserTriggered) {
            val outcome = verifyStartupEntitlement(billingGateway, rsaPublicKey)
            return PremiumActionOutcome(
                unlocked = outcome == StartupVerificationOutcome.VERIFIED_ONLINE ||
                    outcome == StartupVerificationOutcome.OFFLINE_WITHIN_GRACE ||
                    outcome == StartupVerificationOutcome.KEPT_DEBUG_DEV,
                messageFa = null
            )
        }

        return when (val res = billingGateway.queryOwnedPurchases()) {
            is BillingQueryResult.Success -> {
                val matched = res.purchases.firstOrNull {
                    it.productId == PremiumService.PREMIUM_SKU && it.isPurchased
                }
                if (matched == null) {
                    settingsStore.setPremium(false, verifiedAtMs = nowMs())
                    PremiumActionOutcome(false, "خرید فعالی برای این حساب در کافه‌بازار یافت نشد.")
                } else {
                    when (val verified = PremiumService.verifyStorePurchaseRecord(
                        record = matched,
                        expectedPayload = null,
                        rsaPublicKey = rsaPublicKey
                    )) {
                        is LicenseVerificationResult.Verified -> {
                            settingsStore.setPremium(
                                premium = true,
                                storeId = verified.storeName,
                                purchaseToken = verified.purchaseToken,
                                verifiedAtMs = nowMs()
                            )
                            PremiumActionOutcome(true, "نسخه ویژه شما با موفقیت بازیابی و فعال شد.")
                        }
                        is LicenseVerificationResult.Failed -> {
                            settingsStore.setPremium(false, verifiedAtMs = nowMs())
                            PremiumActionOutcome(false, verified.reasonFa)
                        }
                    }
                }
            }
            is BillingQueryResult.Error -> {
                val verifiedAt = SecureVault.getPremiumVerifiedAtMs(appContext)
                val withinGrace = verifiedAt != null &&
                    verifiedAt > 0L &&
                    (nowMs() - verifiedAt) in -60_000L..PremiumService.OFFLINE_GRACE_MS
                if (!withinGrace) {
                    settingsStore.setPremium(false, verifiedAtMs = nowMs())
                }
                PremiumActionOutcome(withinGrace, res.messageFa)
            }
        }
    }

    suspend fun purchasePremium(
        billingGateway: BillingGateway,
        registry: ActivityResultRegistry,
        rsaPublicKey: String
    ): PremiumActionOutcome {
        val nonce = UUID.randomUUID().toString()
        return when (val result = billingGateway.purchaseProduct(registry, PremiumService.PREMIUM_SKU, nonce)) {
            is BillingPurchaseResult.Success -> {
                when (val verified = PremiumService.verifyStorePurchaseRecord(
                    record = result.record,
                    expectedPayload = nonce,
                    rsaPublicKey = rsaPublicKey
                )) {
                    is LicenseVerificationResult.Verified -> {
                        settingsStore.setPremium(
                            premium = true,
                            storeId = verified.storeName,
                            purchaseToken = verified.purchaseToken,
                            verifiedAtMs = nowMs()
                        )
                        PremiumActionOutcome(true, "خرید نسخه ویژه با موفقیت تایید و فعال شد.")
                    }
                    is LicenseVerificationResult.Failed -> {
                        PremiumActionOutcome(false, verified.reasonFa)
                    }
                }
            }
            BillingPurchaseResult.Cancelled -> {
                PremiumActionOutcome(false, "پرداخت توسط شما لغو شد.")
            }
            is BillingPurchaseResult.Error -> {
                PremiumActionOutcome(
                    unlocked = false,
                    messageFa = result.messageFa,
                    shouldTriggerRestore = result.messageFa.contains("بازیابی")
                )
            }
        }
    }

    suspend fun exportJson(): String = BackupService.exportJson(repository)

    suspend fun exportZipBytes(): ByteArray = BackupService.exportZipBytes(repository)

    suspend fun restoreBackupBytes(
        bytes: ByteArray,
        notificationsEnabled: Boolean
    ): DatabaseSnapshot {
        val snapshot = BackupService.restoreBackupBytes(repository, bytes).getOrThrow()
        val firstBirdId = snapshot.birds.firstOrNull()?.id
        settingsStore.setSelectedBirdId(firstBirdId)
        snapshot.reminders.forEach { scheduleAlarmFn(appContext, it, notificationsEnabled) }
        return snapshot
    }

    fun printBirdReport(
        uiContext: Context,
        bird: Bird,
        weights: List<WeightEntry>,
        careLogs: List<CareLog>,
        medications: List<Medication>,
        vetVisits: List<VetVisit>,
        vetOrders: List<VetOrder>
    ): Boolean {
        val html = ReportService.buildReportHtml(
            bird = bird,
            weights = weights.filter { it.birdId == bird.id },
            careLogs = careLogs.filter { it.birdId == bird.id },
            medications = medications.filter { it.birdId == bird.id },
            vetVisits = vetVisits.filter { it.birdId == bird.id },
            vetOrders = vetOrders.filter { it.birdId == bird.id }
        )
        return ReportService.printReportHtml(uiContext, bird.name, html)
    }
}
