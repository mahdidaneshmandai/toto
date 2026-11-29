package com.example.billing

import androidx.activity.result.ActivityResultRegistry
import kotlinx.coroutines.flow.StateFlow

// مدل داده‌های وضعیت و نتیجه پرداخت درون‌برنامه‌ای کافه‌بازار (پولکی)
data class BillingSkuInfo(
    val sku: String,
    val title: String,
    val priceText: String,
    val description: String = ""
)

data class StorePurchaseRecord(
    val storeId: String,
    val productId: String,
    val orderId: String,
    val purchaseToken: String,
    val signedDataJson: String,
    val dataSignature: String,
    val payload: String = "",
    val isPurchased: Boolean = true
)

sealed interface BillingPurchaseResult {
    data class Success(val record: StorePurchaseRecord) : BillingPurchaseResult
    data object Cancelled : BillingPurchaseResult
    data class Error(val messageFa: String) : BillingPurchaseResult
}

sealed interface BillingQueryResult {
    data class Success(val purchases: List<StorePurchaseRecord>) : BillingQueryResult
    data class Error(val messageFa: String) : BillingQueryResult
}

data class BillingUiState(
    val isConnected: Boolean = false,
    val isBusy: Boolean = false,
    val isBillingConfigured: Boolean = true,
    val dynamicPriceText: String? = null,
    val statusMessageFa: String? = null
)

// رابط انتزاعی درگاه پرداخت برای اتصال به Poolakey و امکان تست خودکار با Mock
interface BillingGateway {
    val billingState: StateFlow<BillingUiState>

    suspend fun ensureConnected(): Boolean
    suspend fun fetchProductDetails(sku: String): BillingSkuInfo?
    suspend fun queryOwnedPurchases(): BillingQueryResult
    suspend fun purchaseProduct(
        registry: ActivityResultRegistry,
        sku: String,
        payload: String
    ): BillingPurchaseResult

    fun disconnect()
}
