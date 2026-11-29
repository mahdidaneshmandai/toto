package com.example.domain.usecase

import androidx.activity.result.ActivityResultRegistry
import com.example.billing.BillingGateway
import com.example.billing.BillingUiState
import com.example.domain.service.PremiumService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// هماهنگ‌کننده ارتباط با درگاه پرداخت کافه‌بازار و بررسی لایسنس نسخه ویژه
class BillingCoordinator(
    private val settingsPremiumUseCase: SettingsPremiumUseCase,
    initialGateway: BillingGateway,
    initialRsaKey: String,
    private val scope: CoroutineScope
) {
    private var gateway: BillingGateway = initialGateway
    private var rsaPublicKey: String = initialRsaKey
    private var collectorJob: Job? = null

    private val _billingState = MutableStateFlow(initialGateway.billingState.value)
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    init {
        observeGateway(initialGateway)
    }

    private fun observeGateway(target: BillingGateway) {
        collectorJob?.cancel()
        collectorJob = scope.launch {
            target.billingState.collect { state ->
                _billingState.value = state
            }
        }
    }

    fun replaceGatewayForTest(newGateway: BillingGateway, newRsaKey: String) {
        gateway.disconnect()
        gateway = newGateway
        rsaPublicKey = newRsaKey
        observeGateway(newGateway)
    }

    suspend fun verifyStartupEntitlement() {
        settingsPremiumUseCase.verifyStartupEntitlement(gateway, rsaPublicKey)
    }

    suspend fun refreshCatalog() {
        gateway.fetchProductDetails(PremiumService.PREMIUM_SKU)
    }

    suspend fun restorePurchases(
        isUserTriggered: Boolean,
        onMessage: (String) -> Unit
    ) {
        val outcome = settingsPremiumUseCase.restorePurchases(
            billingGateway = gateway,
            rsaPublicKey = rsaPublicKey,
            isUserTriggered = isUserTriggered
        )
        if (isUserTriggered && outcome.messageFa != null) {
            onMessage(outcome.messageFa)
        }
    }

    suspend fun purchasePremium(
        registry: ActivityResultRegistry,
        onMessage: (String) -> Unit
    ) {
        val outcome = settingsPremiumUseCase.purchasePremium(
            billingGateway = gateway,
            registry = registry,
            rsaPublicKey = rsaPublicKey
        )
        if (outcome.messageFa != null) {
            onMessage(outcome.messageFa)
        }
        if (outcome.shouldTriggerRestore) {
            restorePurchases(isUserTriggered = true, onMessage = onMessage)
        }
    }

    fun disconnect() {
        collectorJob?.cancel()
        gateway.disconnect()
    }
}
