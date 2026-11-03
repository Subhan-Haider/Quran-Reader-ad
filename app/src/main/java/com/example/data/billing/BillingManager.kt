package tech.subhan.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BillingManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        }
    }

    private var billingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private val _isPremium = MutableStateFlow(false)
    val isPremium = _isPremium.asStateFlow()

    private val _productDetails = MutableStateFlow<List<ProductDetails>>(emptyList())
    val productDetails = _productDetails.asStateFlow()

    private val _billingError = MutableStateFlow<String?>(null)
    val billingError = _billingError.asStateFlow()

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting = _isConnecting.asStateFlow()

    init {
        startConnection()
    }

    fun startConnection() {
        if (billingClient.isReady) {
            _isConnecting.value = true
            _billingError.value = null
            queryPurchases()
            queryProductDetails()
            return
        }

        if (_isConnecting.value) return
        _isConnecting.value = true
        _billingError.value = null

        android.util.Log.d("BillingManager", "Starting connection...")
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    android.util.Log.d("BillingManager", "Setup finished: ${billingResult.responseCode} - ${billingResult.debugMessage}")
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        queryPurchases()
                        queryProductDetails()
                    } else {
                        _isConnecting.value = false
                        _billingError.value = "Billing Setup Failed: ${billingResult.debugMessage} (Code ${billingResult.responseCode})"
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isConnecting.value = false
                    android.util.Log.d("BillingManager", "Service disconnected")
                }
            })
        } catch (e: Exception) {
            _isConnecting.value = false
            _billingError.value = "Error connecting to Play Store: ${e.message}"
        }
    }

    fun queryPurchases() {
        if (!billingClient.isReady) return

        // Query Subscriptions
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        ) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                processPurchases(purchases)
            }
        }

        // Query In-App Products (Lifetime)
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        ) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                processPurchases(purchases)
            }
        }
    }

    private fun processPurchases(purchases: List<Purchase>) {
        var premium = false
        for (purchase in purchases) {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                premium = true
                if (!purchase.isAcknowledged) {
                    acknowledgePurchase(purchase)
                }
            }
        }
        _isPremium.value = premium
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            _isPremium.value = true
            if (!purchase.isAcknowledged) {
                acknowledgePurchase(purchase)
            }
        }
    }

    private fun acknowledgePurchase(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { billingResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                // Handle error
            }
        }
    }

    private fun queryProductDetails() {
        if (!billingClient.isReady) {
            _isConnecting.value = false
            android.util.Log.w("BillingManager", "queryProductDetails called but billingClient is not ready")
            return
        }

        val collectedProducts = mutableListOf<ProductDetails>()
        var subsCompleted = false
        var inAppCompleted = false

        fun checkCompletion() {
            if (subsCompleted && inAppCompleted) {
                _isConnecting.value = false
                _productDetails.value = collectedProducts.toList()
                android.util.Log.d("BillingManager", "All queries completed. Total products: ${collectedProducts.size}")
                if (collectedProducts.isEmpty()) {
                    _billingError.value = "No products found in Play Store. Please check your tester account and Play Console setup."
                } else {
                    _billingError.value = null
                }
            }
        }

        // 1. Query Subscriptions (SUBS) - Never mix SUBS and INAPP in a single QueryProductDetailsParams!
        try {
            val subsList = listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId("premium_yearly")
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build(),
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId("premium_monthly")
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            )
            val subsParams = QueryProductDetailsParams.newBuilder()
                .setProductList(subsList)
                .build()

            billingClient.queryProductDetailsAsync(subsParams) { billingResult, result ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val list = result.productDetailsList ?: emptyList()
                    android.util.Log.d("BillingManager", "Found ${list.size} subscriptions")
                    synchronized(collectedProducts) {
                        collectedProducts.addAll(list)
                        _productDetails.value = collectedProducts.toList()
                    }
                } else {
                    android.util.Log.e("BillingManager", "SUBS query failed: ${billingResult.responseCode} - ${billingResult.debugMessage}")
                }
                subsCompleted = true
                checkCompletion()
            }
        } catch (e: Exception) {
            android.util.Log.e("BillingManager", "Exception querying SUBS", e)
            subsCompleted = true
            checkCompletion()
        }

        // 2. Query In-App Products (INAPP) in its own separate call
        try {
            val inAppList = listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId("premium_lifetime")
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )
            val inAppParams = QueryProductDetailsParams.newBuilder()
                .setProductList(inAppList)
                .build()

            billingClient.queryProductDetailsAsync(inAppParams) { billingResult, result ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val list = result.productDetailsList ?: emptyList()
                    android.util.Log.d("BillingManager", "Found ${list.size} in-app products")
                    synchronized(collectedProducts) {
                        collectedProducts.addAll(list)
                        _productDetails.value = collectedProducts.toList()
                    }
                } else {
                    android.util.Log.e("BillingManager", "INAPP query failed: ${billingResult.responseCode} - ${billingResult.debugMessage}")
                }
                inAppCompleted = true
                checkCompletion()
            }
        } catch (e: Exception) {
            android.util.Log.e("BillingManager", "Exception querying INAPP", e)
            inAppCompleted = true
            checkCompletion()
        }
    }

    fun launchBillingFlow(activity: Activity, productDetails: ProductDetails) {
        val productDetailsParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)

        // Only set offer token for subscriptions
        if (productDetails.productType == BillingClient.ProductType.SUBS) {
            val offerToken = productDetails.subscriptionOfferDetails
                ?.find { it.basePlanId == "monthly-plan" || it.basePlanId == "yearly-plans" || it.basePlanId == "yearly-plan" }
                ?.offerToken
                ?: productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken
            
            offerToken?.let {
                productDetailsParamsBuilder.setOfferToken(it)
            }
        }

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParamsBuilder.build()))
            .build()

        billingClient.launchBillingFlow(activity, billingFlowParams)
    }

    fun retry() {
        startConnection()
    }

    fun restorePurchases() {
        queryPurchases()
    }
}
