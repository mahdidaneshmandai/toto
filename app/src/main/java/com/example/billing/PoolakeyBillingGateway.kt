package com.example.billing

import android.content.Context
import androidx.activity.result.ActivityResultRegistry
import com.example.BuildConfig
import com.example.security.StoreLicenseVerifier
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.entity.PurchaseState
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

// پیاده‌سازی درگاه پرداخت کافه‌بازار با کتابخانه رسمی Poolakey و بررسی کلید RSA
class PoolakeyBillingGateway(
    private val context: Context,
    private val rsaPublicKey: String = BuildConfig.STORE_RSA_PUBLIC_KEY,
    private val isDebugBuild: Boolean = BuildConfig.DEBUG
) : BillingGateway {

    private val keyConfigured = StoreLicenseVerifier.isRsaPublicKeyConfigured(rsaPublicKey)

    private val _billingState = MutableStateFlow(
        BillingUiState(
            isConnected = false,
            isBusy = false,
            isBillingConfigured = keyConfigured,
            statusMessageFa = if (!keyConfigured && !isDebugBuild) {
                "کلید پرداخت کافه‌بازار در این نسخه پیکربندی نشده است."
            } else {
                null
            }
        )
    )
    override val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    private val payment: Payment? by lazy {
        if (!keyConfigured) return@lazy null
        runCatching {
            val securityCheck = SecurityCheck.Enable(rsaPublicKey = rsaPublicKey.trim())
            Payment(
                context = context.applicationContext,
                config = PaymentConfiguration(localSecurityCheck = securityCheck)
            )
        }.getOrNull()
    }

    private var activeConnection: Connection? = null

    override suspend fun ensureConnected(): Boolean {
        val pay = payment
        if (!keyConfigured || pay == null) {
            _billingState.update {
                it.copy(
                    isConnected = false,
                    isBillingConfigured = false,
                    statusMessageFa = if (isDebugBuild) {
                        "کلید عمومی کافه‌بازار هنوز تنظیم نشده است (محیط توسعه)."
                    } else {
                        "کلید پرداخت کافه‌بازار در این نسخه تنظیم نشده است."
                    }
                )
            }
            return false
        }

        if (_billingState.value.isConnected && activeConnection != null) {
            return true
        }

        return withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { cont ->
                var settled = false
                fun finish(connected: Boolean, msg: String? = null) {
                    if (!settled && cont.isActive) {
                        settled = true
                        _billingState.update {
                            it.copy(isConnected = connected, statusMessageFa = msg)
                        }
                        cont.resume(connected)
                    } else {
                        _billingState.update {
                            it.copy(isConnected = connected, statusMessageFa = msg)
                        }
                    }
                }

                runCatching {
                    activeConnection = pay.connect {
                        connectionSucceed {
                            finish(true, null)
                        }
                        connectionFailed { throwable ->
                            finish(
                                false,
                                friendlyConnectionError(throwable)
                            )
                        }
                        disconnected {
                            activeConnection = null
                            finish(
                                false,
                                "ارتباط با سرویس پرداخت کافه‌بازار قطع شد."
                            )
                        }
                    }
                }.onFailure { err ->
                    finish(false, friendlyConnectionError(err))
                }
            }
        }
    }

    override suspend fun fetchProductDetails(sku: String): BillingSkuInfo? {
        if (!ensureConnected()) return null
        val pay = payment ?: return null

        return withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    pay.getInAppSkuDetails(skuIds = listOf(sku)) {
                        getSkuDetailsSucceed { details ->
                            val match = details.firstOrNull { it.sku == sku } ?: details.firstOrNull()
                            val mapped = match?.let {
                                val cleanPrice = it.price.trim().ifBlank { null }
                                if (cleanPrice != null) {
                                    _billingState.update { st -> st.copy(dynamicPriceText = cleanPrice) }
                                }
                                BillingSkuInfo(
                                    sku = it.sku,
                                    title = it.title,
                                    priceText = it.price,
                                    description = it.description
                                )
                            }
                            if (cont.isActive) cont.resume(mapped)
                        }
                        getSkuDetailsFailed {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    override suspend fun queryOwnedPurchases(): BillingQueryResult {
        if (!keyConfigured || payment == null) {
            return if (isDebugBuild) {
                BillingQueryResult.Success(emptyList())
            } else {
                BillingQueryResult.Error("کلید پرداخت کافه‌بازار تنظیم نشده است.")
            }
        }
        if (!ensureConnected()) {
            return BillingQueryResult.Error(
                _billingState.value.statusMessageFa
                    ?: "امکان برقراری ارتباط با کافه‌بازار وجود ندارد."
            )
        }
        val pay = payment ?: return BillingQueryResult.Error("سرویس پرداخت آماده نیست.")

        return withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    pay.getPurchasedProducts {
                        querySucceed { items ->
                            val mapped = items.map { it.toRecord() }
                            if (cont.isActive) cont.resume(BillingQueryResult.Success(mapped))
                        }
                        queryFailed { err ->
                            if (cont.isActive) {
                                cont.resume(
                                    BillingQueryResult.Error(
                                        err.message?.takeIf { it.isNotBlank() && isPersianOrSimple(it) }
                                            ?: "بررسی خریدهای قبلی از کافه‌بازار ناموفق بود."
                                    )
                                )
                            }
                        }
                    }
                }.onFailure { err ->
                    if (cont.isActive) cont.resume(BillingQueryResult.Error(friendlyConnectionError(err)))
                }
            }
        }
    }

    override suspend fun purchaseProduct(
        registry: ActivityResultRegistry,
        sku: String,
        payload: String
    ): BillingPurchaseResult {
        if (!keyConfigured || payment == null) {
            return BillingPurchaseResult.Error(
                if (isDebugBuild) {
                    "کلید عمومی کافه‌بازار تنظیم نشده است (حالت توسعه). برای تست آزمایشی در بخش تنظیمات ۷ بار روی شماره نسخه بزنید."
                } else {
                    "پرداخت درون‌برنامه‌ای در این نسخه پیکربندی نشده است."
                }
            )
        }
        _billingState.update { it.copy(isBusy = true, statusMessageFa = null) }

        if (!ensureConnected()) {
            _billingState.update { it.copy(isBusy = false) }
            return BillingPurchaseResult.Error(
                _billingState.value.statusMessageFa
                    ?: "برای پرداخت، لطفاً برنامه رسمی کافه‌بازار را نصب و وارد حساب کاربری شوید."
            )
        }

        val pay = payment ?: run {
            _billingState.update { it.copy(isBusy = false) }
            return BillingPurchaseResult.Error("سرویس پرداخت کافه‌بازار در دسترس نیست.")
        }

        val result = withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { cont ->
                var settled = false
                fun settle(res: BillingPurchaseResult) {
                    if (!settled && cont.isActive) {
                        settled = true
                        cont.resume(res)
                    }
                }

                runCatching {
                    pay.purchaseProduct(
                        registry = registry,
                        request = PurchaseRequest(
                            productId = sku,
                            payload = payload
                        )
                    ) {
                        purchaseFlowBegan {
                            // صفحه پرداخت کافه‌بازار باز شد
                        }
                        failedToBeginFlow { err ->
                            settle(
                                BillingPurchaseResult.Error(
                                    friendlyPurchaseError(err, fallback = "صفحه پرداخت کافه‌بازار باز نشد. اتصال و نصب بودن کافه‌بازار را بررسی کنید.")
                                )
                            )
                        }
                        purchaseSucceed { info ->
                            settle(BillingPurchaseResult.Success(info.toRecord()))
                        }
                        purchaseCanceled {
                            settle(BillingPurchaseResult.Cancelled)
                        }
                        purchaseFailed { err ->
                            settle(
                                BillingPurchaseResult.Error(
                                    friendlyPurchaseError(err, fallback = "پرداخت توسط فروشگاه تایید نشد.")
                                )
                            )
                        }
                    }
                }.onFailure { err ->
                    settle(BillingPurchaseResult.Error(friendlyPurchaseError(err)))
                }
            }
        }

        _billingState.update { it.copy(isBusy = false) }
        return result
    }

    override fun disconnect() {
        runCatching { activeConnection?.disconnect() }
        activeConnection = null
        _billingState.update { it.copy(isConnected = false, isBusy = false) }
    }

    private fun PurchaseInfo.toRecord(): StorePurchaseRecord {
        return StorePurchaseRecord(
            storeId = StoreLicenseVerifier.BAZAAR_PACKAGE,
            productId = productId,
            orderId = orderId,
            purchaseToken = purchaseToken,
            signedDataJson = originalJson,
            dataSignature = dataSignature,
            payload = payload,
            isPurchased = purchaseState == PurchaseState.PURCHASED
        )
    }

    private fun friendlyConnectionError(err: Throwable?): String {
        val msg = err?.message?.lowercase().orEmpty()
        return when {
            msg.contains("bazaar") && (msg.contains("install") || msg.contains("not found")) ->
                "برنامه کافه‌بازار روی گوشی نصب نیست. لطفاً کافه‌بازار را نصب کنید."
            msg.contains("update") ->
                "نسخه کافه‌بازار قدیمی است؛ لطفاً کافه‌بازار را به‌روزرسانی کنید."
            else ->
                "اتصال به سرویس پرداخت کافه‌بازار برقرار نشد. از نصب بودن و ورود به حساب کافه‌بازار مطمئن شوید."
        }
    }

    private fun friendlyPurchaseError(
        err: Throwable?,
        fallback: String = "پرداخت انجام نشد. لطفاً دوباره تلاش کنید."
    ): String {
        val msg = err?.message?.lowercase().orEmpty()
        return when {
            msg.contains("already owned") || msg.contains("item already owned") ->
                "شما قبلاً نسخه ویژه را خریداری کرده‌اید؛ در حال بازیابی خرید..."
            msg.contains("disconnect") ->
                "ارتباط با کافه‌بازار در میانه پرداخت قطع شد؛ اگر مبلغی کسر شده باشد با دکمه «بازیابی خرید» فعال می‌شود."
            else -> fallback
        }
    }

    private fun isPersianOrSimple(text: String): Boolean {
        return text.any { it in '\u0600'..'\u06FF' }
    }
}
