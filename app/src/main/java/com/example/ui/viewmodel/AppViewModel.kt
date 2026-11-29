package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.activity.result.ActivityResultRegistry
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ParrotYarApp
import com.example.ai.MagazineUiState
import com.example.ai.ParrotMagazineService
import com.example.billing.BillingGateway
import com.example.billing.BillingUiState
import com.example.billing.PoolakeyBillingGateway
import com.example.domain.usecase.*
import com.example.security.IntegrityReport
import com.example.security.SecurityIntegrityManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// ویومدل مرکزی جهت ترکیب UseCaseها، هماهنگ‌کننده‌ها و وضعیت واکنش‌گرای UI
class AppViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "AppViewModel"
    }

    private val app = application as ParrotYarApp
    private val repository = app.repository
    private val settingsStore = app.settingsStore

    val birdsUseCase = BirdsUseCase(app, repository, settingsStore)
    val healthUseCase = HealthUseCase(app, repository)
    val remindersUseCase = RemindersUseCase(app, repository)
    val weightUseCase = WeightUseCase(repository)
    val settingsPremiumUseCase = SettingsPremiumUseCase(app, repository, settingsStore)
    val magazineUseCase = MagazineUseCase(ParrotMagazineService(repository))

    private val billingCoordinator = BillingCoordinator(
        settingsPremiumUseCase = settingsPremiumUseCase,
        initialGateway = PoolakeyBillingGateway(app),
        initialRsaKey = BuildConfig.STORE_RSA_PUBLIC_KEY,
        scope = viewModelScope
    )

    val uiState: StateFlow<ParrotUiState> = buildParrotUiStateFlow(settingsStore, repository, viewModelScope)
    val billingState: StateFlow<BillingUiState> = billingCoordinator.billingState

    private val _integrityReport = MutableStateFlow(SecurityIntegrityManager.verifyEnvironment(app))
    val integrityReport: StateFlow<IntegrityReport> = _integrityReport.asStateFlow()

    private val _magazineState = MutableStateFlow<MagazineUiState>(MagazineUiState.Idle)
    val magazineState: StateFlow<MagazineUiState> = _magazineState.asStateFlow()

    private val _uiError = MutableStateFlow<UiError?>(null)
    val uiError: StateFlow<UiError?> = _uiError.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    val birdActions = BirdActions(birdsUseCase, { uiState.value }, ::launchSafe)
    val careActions = CareHealthActions(healthUseCase, weightUseCase, { uiState.value }, ::launchSafe, ::showToast)
    val reminderActions = ReminderActions(remindersUseCase, { uiState.value }, ::launchSafe, ::showToast)
    val settingsActions = SettingsActions(settingsPremiumUseCase, { uiState.value }, ::launchSafe, ::showToast)

    init {
        launchSafe {
            val cachedState = magazineUseCase.loadInitialCachedState()
            if (cachedState != null && _magazineState.value is MagazineUiState.Idle) {
                _magazineState.value = cachedState
            }
        }
        launchSafe {
            billingCoordinator.verifyStartupEntitlement()
        }
    }

    internal fun setBillingGatewayForTest(gateway: BillingGateway, rsaPublicKey: String) {
        billingCoordinator.replaceGatewayForTest(gateway, rsaPublicKey)
    }

    override fun onCleared() {
        billingCoordinator.disconnect()
        super.onCleared()
    }

    fun recheckIntegrity() {
        _integrityReport.value = SecurityIntegrityManager.verifyEnvironment(app)
    }

    fun clearUiError() {
        _uiError.value = null
    }

    fun showToast(message: String) {
        _toastMessages.tryEmit(message)
    }

    internal fun launchSafe(successMsg: String? = null, block: suspend () -> Unit): Job {
        return viewModelScope.launch {
            try {
                block()
                _uiError.value = null
                if (successMsg != null) showToast(successMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unhandled operation error", e)
                val mapped = UiError.fromThrowable(e)
                _uiError.value = mapped
                showToast(mapped.userMessageFa)
            }
        }
    }

    fun loadDailyMagazine(forceRefresh: Boolean = false) {
        launchSafe {
            _magazineState.value = MagazineUiState.Loading
            _magazineState.value = magazineUseCase.refreshDailyMagazine(forceRefresh)
        }
    }

    fun refreshPremiumCatalog() {
        launchSafe { billingCoordinator.refreshCatalog() }
    }

    fun restorePurchases(isUserTriggered: Boolean = true) {
        launchSafe { billingCoordinator.restorePurchases(isUserTriggered, ::showToast) }
    }

    fun purchasePremium(registry: ActivityResultRegistry?) {
        if (registry == null) {
            showToast("امکان باز کردن صفحه پرداخت در این وضعیت وجود ندارد.")
            return
        }
        launchSafe { billingCoordinator.purchasePremium(registry, ::showToast) }
    }
}
