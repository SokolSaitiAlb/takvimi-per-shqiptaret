package com.example.ui.viewmodels

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.data.billing.BillingManager
import com.example.data.billing.BillingUiState
import com.example.data.billing.SupporterProductInfo
import kotlinx.coroutines.flow.StateFlow

class SupportViewModel(application: Application) : AndroidViewModel(application) {

    private val billingManager = BillingManager(application.applicationContext)

    val uiState: StateFlow<BillingUiState> = billingManager.uiState

    fun refreshProducts() {
        billingManager.startConnection()
        billingManager.queryProducts()
        billingManager.queryExistingPurchases()
    }

    fun launchPurchaseFlow(activity: Activity, productInfo: SupporterProductInfo) {
        billingManager.launchPurchaseFlow(activity, productInfo)
    }

    fun openSubscriptionManagement(context: Context) {
        billingManager.openSubscriptionManagement(context)
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.destroy()
    }
}
