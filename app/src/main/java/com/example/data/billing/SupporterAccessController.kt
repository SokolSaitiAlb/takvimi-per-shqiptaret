package com.example.data.billing

import kotlinx.coroutines.flow.StateFlow

/**
 * Authoritative controller enforcing premium supporter access policies.
 * Ensures zero-trust:
 * - Premium features and cosmetics are unlocked strictly through backend-verified entitlements.
 * - Ads are disabled ONLY when status == ACTIVE_SUPPORTER and isVerified == true.
 * - Access is NOT granted based on client-side SharedPreferences tampering or unverified purchases.
 */
class SupporterAccessController(
    private val entitlementRepository: SupporterEntitlementRepository
) {

    val entitlementFlow: StateFlow<SupporterEntitlement> = entitlementRepository.entitlementFlow

    /**
     * Determines whether advertisements should be displayed.
     * Ads are disabled ONLY when:
     * 1. entitlement.status == ACTIVE_SUPPORTER
     * 2. entitlement.isVerified == true
     *
     * Pending, unverified, cancelled, expired, or failed states MUST show ads.
     */
    fun shouldShowAds(entitlement: SupporterEntitlement = entitlementFlow.value): Boolean {
        val isVerifiedActive = entitlement.isVerified && entitlement.status == EntitlementStatus.ACTIVE_SUPPORTER
        return !isVerifiedActive
    }

    /**
     * Checks whether the user is entitled to general supporter privileges.
     * Granted to:
     * - ACTIVE_SUPPORTER (verified)
     * - CANCELLED_BUT_ACTIVE (verified and current time < expiryTimeMillis)
     */
    fun hasSupporterPrivileges(entitlement: SupporterEntitlement = entitlementFlow.value): Boolean {
        if (!entitlement.isVerified) return false

        val now = System.currentTimeMillis()
        return when (entitlement.status) {
            EntitlementStatus.ACTIVE_SUPPORTER -> true
            EntitlementStatus.CANCELLED_BUT_ACTIVE -> {
                val expiry = entitlement.expiryTimeMillis ?: return true
                expiry > now
            }
            EntitlementStatus.EXPIRED_SUPPORTER,
            EntitlementStatus.VERIFICATION_FAILED,
            EntitlementStatus.PURCHASE_PENDING,
            EntitlementStatus.VERIFICATION_PENDING,
            EntitlementStatus.BILLING_UNAVAILABLE,
            EntitlementStatus.NOT_SUPPORTER -> false
        }
    }

    /**
     * Determines whether the exclusive supporter badge (e.g. badge_supporter_gold) is accessible.
     */
    fun canAccessSupporterBadge(entitlement: SupporterEntitlement = entitlementFlow.value): Boolean {
        return hasSupporterPrivileges(entitlement)
    }

    /**
     * Determines whether the exclusive supporter theme (e.g. theme_emerald_gold) is accessible.
     */
    fun canAccessSupporterTheme(entitlement: SupporterEntitlement = entitlementFlow.value): Boolean {
        return hasSupporterPrivileges(entitlement)
    }

    /**
     * Determines whether premium supporter cosmetic items are accessible.
     */
    fun canAccessSupporterCosmetics(entitlement: SupporterEntitlement = entitlementFlow.value): Boolean {
        return hasSupporterPrivileges(entitlement)
    }

    /**
     * Identifies if the user is in normal app experience (free user).
     */
    fun isNormalUser(entitlement: SupporterEntitlement = entitlementFlow.value): Boolean {
        return !hasSupporterPrivileges(entitlement)
    }

    /**
     * Identifies if the subscription has been cancelled but remains active until the end of the billing period.
     */
    fun isCancelledButActive(entitlement: SupporterEntitlement = entitlementFlow.value): Boolean {
        return entitlement.isVerified && entitlement.status == EntitlementStatus.CANCELLED_BUT_ACTIVE && hasSupporterPrivileges(entitlement)
    }
}
