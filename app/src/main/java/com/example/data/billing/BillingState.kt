package com.example.data.billing

import com.android.billingclient.api.ProductDetails

enum class PurchaseStatus {
    IDLE,
    PURCHASED,
    PENDING,
    CANCELED,
    ERROR,
    EXPIRED,
    ACCOUNT_HOLD,
    GRACE_PERIOD,
    USER_CANCELED
}

enum class EntitlementSource {
    NONE,
    PENDING,
    GOOGLE_PLAY_VERIFIED,
    CACHED_VERIFIED
}

enum class EntitlementStatus {
    NOT_SUPPORTER,
    PURCHASE_PENDING,
    VERIFICATION_PENDING,
    ACTIVE_SUPPORTER,
    EXPIRED_SUPPORTER,
    CANCELLED_BUT_ACTIVE,
    BILLING_UNAVAILABLE,
    VERIFICATION_FAILED
}

data class SupporterPlan(
    val productId: String,
    val title: String,
    val description: String,
    val price: String,
    val billingPeriod: String,
    val isRecommended: Boolean
)

sealed interface SupporterPurchaseState {
    data object Idle : SupporterPurchaseState
    data object Loading : SupporterPurchaseState
    data object Pending : SupporterPurchaseState
    data object VerificationPending : SupporterPurchaseState
    data object Active : SupporterPurchaseState
    data object Cancelled : SupporterPurchaseState
    data object Expired : SupporterPurchaseState
    data object NotSupporter : SupporterPurchaseState
    data class Error(val message: String) : SupporterPurchaseState
}

data class SupporterProductInfo(
    val productId: String,
    val title: String,
    val description: String,
    val formattedPrice: String,
    val billingPeriod: String = "P1M",
    val offerToken: String = "",
    val badgeLabel: String? = null,
    val weeklyBreakdown: String? = null,
    val rawProductDetails: ProductDetails? = null
)

data class SupporterEntitlement(
    val isActive: Boolean = false,
    val productId: String? = null,
    val purchaseTokenHash: String? = null,
    val orderId: String? = null,
    val expiryTimeMillis: Long? = null,
    val autoRenewing: Boolean = true,
    val isVerified: Boolean = false,
    val status: EntitlementStatus = EntitlementStatus.NOT_SUPPORTER,
    val source: EntitlementSource = EntitlementSource.NONE,
    val lastVerifiedTimestamp: Long? = null,
    val userId: String? = null
) {
    val hasSupporterPrivileges: Boolean
        get() = isActive && isVerified && (status == EntitlementStatus.ACTIVE_SUPPORTER || status == EntitlementStatus.CANCELLED_BUT_ACTIVE)
}

data class SupporterEntitlementState(
    val isSupporter: Boolean = false,
    val activeProductId: String? = null,
    val purchaseToken: String? = null,
    val status: PurchaseStatus = PurchaseStatus.IDLE,
    val entitlementStatus: EntitlementStatus = EntitlementStatus.NOT_SUPPORTER,
    val entitlementSource: EntitlementSource = EntitlementSource.NONE,
    val expiryTimestamp: Long = 0L,
    val isPending: Boolean = false,
    val isVerified: Boolean = false,
    val autoRenewing: Boolean = true,
    val orderId: String? = null
)

enum class BillingConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE,
    ERROR
}

data class BillingUiState(
    val connectionState: BillingConnectionState = BillingConnectionState.DISCONNECTED,
    val isBillingAvailable: Boolean = false,
    val isLoading: Boolean = true,
    val isRestoring: Boolean = false,
    val products: List<SupporterProductInfo> = emptyList(),
    val plans: List<SupporterPlan> = emptyList(),
    val entitlement: SupporterEntitlementState = SupporterEntitlementState(),
    val canonicalEntitlement: SupporterEntitlement = SupporterEntitlement(),
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val purchaseState: SupporterPurchaseState = SupporterPurchaseState.Idle
) {
    val hasPurchasableProducts: Boolean
        get() = isBillingAvailable && products.any { it.isPurchasable }
}

val SupporterProductInfo.isPurchasable: Boolean
    get() = rawProductDetails != null && offerToken.isNotBlank()

