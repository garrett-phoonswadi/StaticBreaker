package com.StaticBreaker.StaticBreak.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BillingManager(private val context: Context) {

    private val coroutineScope = CoroutineScope(Dispatchers.IO)
    
    // We'll define a product ID that you will later create in the Google Play Console
    private val tipProductId = "tip_coffee_199" 
    
    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                // If the purchase is successful, we must consume it so they can buy it again later!
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            Log.d("BillingManager", "User cancelled the purchase flow.")
        } else {
            Log.e("BillingManager", "Billing Error: ${billingResult.debugMessage}")
        }
    }

    private var billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases()
        .build()

    fun startConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.d("BillingManager", "Billing client successfully connected")
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.d("BillingManager", "Billing client disconnected - retrying...")
                // You might want to implement a retry policy here
            }
        })
    }

    fun launchBillingFlow(activity: Activity) {
        if (!billingClient.isReady) {
            Log.e("BillingManager", "Billing client not ready")
            return
        }

        coroutineScope.launch {
            val productList = listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(tipProductId)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )
            
            val params = QueryProductDetailsParams.newBuilder().setProductList(productList)
            
            val productDetailsResult = billingClient.queryProductDetails(params.build())
            
            withContext(Dispatchers.Main) {
                val productDetails = productDetailsResult.productDetailsList?.firstOrNull()
                
                if (productDetails != null) {
                    val productDetailsParamsList = listOf(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                            .setProductDetails(productDetails)
                            .build()
                    )

                    val billingFlowParams = BillingFlowParams.newBuilder()
                        .setProductDetailsParamsList(productDetailsParamsList)
                        .build()

                    billingClient.launchBillingFlow(activity, billingFlowParams)
                } else {
                    Log.e("BillingManager", "Product details not found. Make sure the ID matches Google Play Console.")
                }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        coroutineScope.launch {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                // Since this is a tip, we consume it so it can be bought again
                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                
                val consumeResult = billingClient.consumePurchase(consumeParams)
                if (consumeResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.d("BillingManager", "Purchase consumed successfully! Thanks for the tip!")
                }
            }
        }
    }
}
