package com.example.ui.viewmodels

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.billing.BillingManager
import com.example.data.billing.BillingUiState
import com.example.data.billing.SupporterPlan
import com.example.data.billing.SupporterPurchaseState
import com.example.data.datastore.OnboardingDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SupporterOnboardingViewModel @JvmOverloads constructor(
    application: Application,
    private val billingManager: BillingManager = BillingManager(application.applicationContext),
    private val dataStore: OnboardingDataStore = OnboardingDataStore(application.applicationContext)
) : AndroidViewModel(application) {

    val uiState: StateFlow<BillingUiState> = billingManager.uiState

    val purchaseState: StateFlow<SupporterPurchaseState> = uiState.map { it.purchaseState }
        .stateIn(viewModelScope, SharingStarted.Eagerly, uiState.value.purchaseState)

    private val _selectedProductId = MutableStateFlow(BillingManager.PRODUCT_MONTHLY)
    val selectedProductId: StateFlow<String> = _selectedProductId.asStateFlow()

    fun selectProduct(productId: String) {
        _selectedProductId.value = productId
    }

    fun launchPurchaseFlow(activity: Activity) {
        val currentPlans = uiState.value.plans
        val plan = currentPlans.firstOrNull { it.productId == _selectedProductId.value }
            ?: currentPlans.firstOrNull()

        if (plan != null) {
            billingManager.launchPurchaseFlow(activity, plan)
        } else {
            val currentProducts = uiState.value.products
            val product = currentProducts.firstOrNull { it.productId == _selectedProductId.value }
                ?: currentProducts.firstOrNull()
                ?: return

            billingManager.launchPurchaseFlow(activity, product)
        }
    }

    fun restorePurchases() {
        billingManager.restorePurchases()
    }

    fun openSubscriptionManagement(context: Context) {
        billingManager.openSubscriptionManagement(context)
    }

    fun clearMessages() {
        billingManager.clearMessages()
    }

    fun markOnboardingDismissed(onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            dataStore.setSupporterOnboardingSeen(true)
            onFinished()
        }
    }

    fun openBuyMeACoffee(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://buymeacoffee.com/takvimi")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    fun openPrivacyPolicy(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://takvimi.app/privacy")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.destroy()
    }
}
