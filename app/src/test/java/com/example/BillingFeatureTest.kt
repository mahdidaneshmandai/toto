package com.example

import android.app.Application
import android.util.Base64
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.example.billing.*
import com.example.domain.service.PremiumService
import com.example.security.LicenseVerificationResult
import com.example.security.SecureVault
import com.example.security.StoreLicenseVerifier
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BillingFeatureTest {

    private lateinit var app: Application
    private lateinit var keyPair: KeyPair
    private lateinit var pubKeyBase64: String
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        app = ApplicationProvider.getApplicationContext()
        val kpg = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        keyPair = kpg.generateKeyPair()
        pubKeyBase64 = Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP)
    }

    @After
    fun tearDown() {
        SecureVault.sealPremiumEntitlement(app, isPremium = false)
        Dispatchers.resetMain()
    }

    private fun signJson(json: String): String {
        val signer = Signature.getInstance("SHA1withRSA").apply {
            initSign(keyPair.private)
            update(json.toByteArray(Charsets.UTF_8))
        }
        return Base64.encodeToString(signer.sign(), Base64.NO_WRAP)
    }

    private val dummyRegistry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?
        ) = Unit
    }

    @Test
    fun tempAndUnsetRsaKeysAreRejectedSafely() {
        assertFalse(StoreLicenseVerifier.isRsaPublicKeyConfigured(""))
        assertFalse(StoreLicenseVerifier.isRsaPublicKeyConfigured("TEMP"))
        assertFalse(StoreLicenseVerifier.isRsaPublicKeyConfigured("UNSET"))
        assertFalse(StoreLicenseVerifier.isRsaPublicKeyConfigured("YOUR_KEY_HERE"))
        assertTrue(StoreLicenseVerifier.isRsaPublicKeyConfigured(pubKeyBase64))

        val signedJson = """{"productId":"premium_full","purchaseToken":"tok-1"}"""
        val sig = signJson(signedJson)
        assertFalse(StoreLicenseVerifier.verifyRsaPurchaseSignature(signedJson, sig, "TEMP"))
        assertFalse(StoreLicenseVerifier.verifyRsaPurchaseSignature(signedJson, sig, "UNSET"))
        assertTrue(StoreLicenseVerifier.verifyRsaPurchaseSignature(signedJson, sig, pubKeyBase64))
    }

    @Test
    fun poolakeyGatewayHandlesUnconfiguredKeyInDebugAndReleaseWithoutCrash() = runTest {
        val debugGateway = PoolakeyBillingGateway(
            context = app,
            rsaPublicKey = "TEMP",
            isDebugBuild = true
        )
        assertFalse(debugGateway.billingState.value.isBillingConfigured)
        val debugQuery = debugGateway.queryOwnedPurchases()
        assertTrue(debugQuery is BillingQueryResult.Success)
        assertTrue((debugQuery as BillingQueryResult.Success).purchases.isEmpty())

        val debugPurchase = debugGateway.purchaseProduct(dummyRegistry, PremiumService.PREMIUM_SKU, "n1")
        assertTrue(debugPurchase is BillingPurchaseResult.Error)

        val releaseGateway = PoolakeyBillingGateway(
            context = app,
            rsaPublicKey = "TEMP",
            isDebugBuild = false
        )
        assertFalse(releaseGateway.billingState.value.isBillingConfigured)
        val releaseQuery = releaseGateway.queryOwnedPurchases()
        assertTrue(releaseQuery is BillingQueryResult.Error)
    }

    @Test
    fun premiumServiceVerifiesSkuTokenPayloadAndRsaSignature() {
        val signedJson = """{"orderId":"ord-1","productId":"premium_full","purchaseToken":"tok-abc","purchaseState":0}"""
        val sig = signJson(signedJson)

        val validRecord = StorePurchaseRecord(
            storeId = StoreLicenseVerifier.BAZAAR_PACKAGE,
            productId = PremiumService.PREMIUM_SKU,
            orderId = "ord-1",
            purchaseToken = "tok-abc",
            signedDataJson = signedJson,
            dataSignature = sig,
            payload = "nonce-123",
            isPurchased = true
        )

        val ok = PremiumService.verifyStorePurchaseRecord(validRecord, expectedPayload = "nonce-123", rsaPublicKey = pubKeyBase64)
        assertTrue(ok is LicenseVerificationResult.Verified)

        val wrongSku = PremiumService.verifyStorePurchaseRecord(validRecord.copy(productId = "other_sku"), "nonce-123", pubKeyBase64)
        assertTrue(wrongSku is LicenseVerificationResult.Failed)

        val wrongPayload = PremiumService.verifyStorePurchaseRecord(validRecord, expectedPayload = "different-nonce", rsaPublicKey = pubKeyBase64)
        assertTrue(wrongPayload is LicenseVerificationResult.Failed)

        val unpurchased = PremiumService.verifyStorePurchaseRecord(validRecord.copy(isPurchased = false), "nonce-123", pubKeyBase64)
        assertTrue(unpurchased is LicenseVerificationResult.Failed)

        val badSig = PremiumService.verifyStorePurchaseRecord(validRecord.copy(dataSignature = "ZmFrZQ=="), "nonce-123", pubKeyBase64)
        assertTrue(badSig is LicenseVerificationResult.Failed)
    }

    @Test
    fun viewModelPurchaseAndRestoreUnlockPremiumWithDynamicPrice(): Unit = kotlinx.coroutines.runBlocking {
        val fakeGateway = object : BillingGateway {
            private val _state = MutableStateFlow(BillingUiState(isConnected = true, isBillingConfigured = true))
            override val billingState: StateFlow<BillingUiState> = _state

            var ownedToReturn: List<StorePurchaseRecord> = emptyList()

            override suspend fun ensureConnected(): Boolean = true

            override suspend fun fetchProductDetails(sku: String): BillingSkuInfo {
                _state.value = _state.value.copy(dynamicPriceText = "۱۲۰٬۰۰۰ تومان")
                return BillingSkuInfo(sku, "طوطی‌یار ویژه", "۱۲۰٬۰۰۰ تومان")
            }

            override suspend fun queryOwnedPurchases(): BillingQueryResult =
                BillingQueryResult.Success(ownedToReturn)

            override suspend fun purchaseProduct(
                registry: ActivityResultRegistry,
                sku: String,
                payload: String
            ): BillingPurchaseResult {
                val json = """{"orderId":"ord-live","productId":"$sku","purchaseToken":"tok-live","purchaseState":0}"""
                return BillingPurchaseResult.Success(
                    StorePurchaseRecord(
                        storeId = StoreLicenseVerifier.BAZAAR_PACKAGE,
                        productId = sku,
                        orderId = "ord-live",
                        purchaseToken = "tok-live",
                        signedDataJson = json,
                        dataSignature = signJson(json),
                        payload = payload,
                        isPurchased = true
                    )
                )
            }

            override fun disconnect() = Unit
        }

        val vm = AppViewModel(app)
        vm.setBillingGatewayForTest(fakeGateway, pubKeyBase64)
        vm.refreshPremiumCatalog()
        assertEquals("۱۲۰٬۰۰۰ تومان", vm.billingState.value.dynamicPriceText)

        vm.purchasePremium(dummyRegistry)
        val settingsAfterPurchase = kotlinx.coroutines.withTimeout(3_000) {
            (app as ParrotYarApp).settingsStore.settingsFlow.first { it.isPremium }
        }
        assertTrue(settingsAfterPurchase.isPremium)
        assertTrue(SecureVault.verifyPremiumEntitlement(app))

        // Reset premium, then test restorePurchases()
        (app as ParrotYarApp).settingsStore.setPremium(false)
        assertFalse(
            kotlinx.coroutines.withTimeout(3_000) {
                (app as ParrotYarApp).settingsStore.settingsFlow.first { !it.isPremium }
            }.isPremium
        )

        val restoreJson = """{"orderId":"ord-old","productId":"premium_full","purchaseToken":"tok-restored","purchaseState":0}"""
        fakeGateway.ownedToReturn = listOf(
            StorePurchaseRecord(
                storeId = StoreLicenseVerifier.BAZAAR_PACKAGE,
                productId = PremiumService.PREMIUM_SKU,
                orderId = "ord-old",
                purchaseToken = "tok-restored",
                signedDataJson = restoreJson,
                dataSignature = signJson(restoreJson),
                isPurchased = true
            )
        )
        vm.restorePurchases(isUserTriggered = true)
        assertTrue(
            kotlinx.coroutines.withTimeout(3_000) {
                (app as ParrotYarApp).settingsStore.settingsFlow.first { it.isPremium }
            }.isPremium
        )
    }
}
