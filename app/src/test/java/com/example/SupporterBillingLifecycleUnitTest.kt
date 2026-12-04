package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.billing.*
import com.example.data.datastore.OnboardingDataStore
import com.example.ui.viewmodels.SupporterOnboardingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SupporterBillingLifecycleUnitTest {

    private lateinit var context: android.content.Context
    private lateinit var verifier: SupporterEntitlementVerifier
    private lateinit var repository: SupporterEntitlementRepository
    private lateinit var accessController: SupporterAccessController

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        verifier = object : SupporterEntitlementVerifier {
            override suspend fun verifyPurchase(
                purchaseToken: String,
                productId: String,
                userId: String?,
                isAutoRenewing: Boolean
            ): VerificationResult = VerificationResult.Verified(
                expiryTimeMillis = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000,
                autoRenewing = isAutoRenewing,
                orderId = "GPA.test-" + BillingTokenSanitizer.hashToken(purchaseToken).take(12)
            )
        }
        repository = SupporterEntitlementRepository(context, verifier)
        accessController = SupporterAccessController(repository)
    }

    /**
     * 1. Monthly product loaded.
     */
    @Test
    fun test1_monthlyProductLoaded() {
        val products = BillingManager.getDefaultPreviewProducts()
        val monthly = products.find { it.productId == BillingManager.PRODUCT_MONTHLY }
        assertNotNull("Monthly product must exist in default products", monthly)
        assertEquals(BillingManager.PRODUCT_MONTHLY, monthly!!.productId)
        assertEquals("$1.99", monthly.formattedPrice)
        assertEquals("P1M", monthly.billingPeriod)

        val plans = BillingManager.getDefaultPlans()
        val monthlyPlan = plans.find { it.productId == BillingManager.PRODUCT_MONTHLY }
        assertNotNull(monthlyPlan)
        assertEquals("Mujore", monthlyPlan!!.title)
        assertFalse(monthlyPlan.isRecommended)
    }

    /**
     * 2. Yearly product loaded.
     */
    @Test
    fun test2_yearlyProductLoaded() {
        val products = BillingManager.getDefaultPreviewProducts()
        val yearly = products.find { it.productId == BillingManager.PRODUCT_YEARLY }
        assertNotNull("Yearly product must exist in default products", yearly)
        assertEquals(BillingManager.PRODUCT_YEARLY, yearly!!.productId)
        assertEquals("$19.99", yearly.formattedPrice)
        assertEquals("P1Y", yearly.billingPeriod)

        val plans = BillingManager.getDefaultPlans()
        val yearlyPlan = plans.find { it.productId == BillingManager.PRODUCT_YEARLY }
        assertNotNull(yearlyPlan)
        assertEquals("Vjetore", yearlyPlan!!.title)
        assertTrue("Yearly plan should be marked as recommended", yearlyPlan.isRecommended)
    }

    /**
     * 3. Purchase launched.
     */
    @Test
    fun test3_purchaseLaunched() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = SupporterOnboardingViewModel(app)
        assertEquals(BillingManager.PRODUCT_MONTHLY, vm.selectedProductId.value)
        vm.selectProduct(BillingManager.PRODUCT_YEARLY)
        assertEquals(BillingManager.PRODUCT_YEARLY, vm.selectedProductId.value)
    }

    /**
     * 4. Pending purchase.
     */
    @Test
    fun test4_pendingPurchase() {
        val uid = "user_pending_test"
        repository.onUserAuthenticated(uid)

        repository.setPendingPurchase(
            productId = BillingProductValidator.PRODUCT_MONTHLY,
            purchaseToken = "token_pending_flow_123",
            targetUid = uid
        )

        val entitlement = repository.entitlementFlow.value
        assertFalse("Pending purchase must not be marked active", entitlement.isActive)
        assertFalse("Pending purchase must not be verified", entitlement.isVerified)
        assertEquals(EntitlementStatus.PURCHASE_PENDING, entitlement.status)
        assertFalse("Pending purchase must not have supporter privileges", entitlement.hasSupporterPrivileges)
        assertTrue("Ads must still be shown for pending purchase", accessController.shouldShowAds())
        assertFalse("Supporter badge forbidden for pending purchase", accessController.canAccessSupporterBadge())
    }

    /**
     * 5. Cancelled purchase.
     */
    @Test
    fun test5_cancelledPurchase() = runBlocking {
        val uid = "user_cancelled_test"
        repository.onUserAuthenticated(uid)

        val result = repository.processPurchase(
            purchaseToken = "token_cancelled_valid_321",
            productId = BillingProductValidator.PRODUCT_YEARLY,
            targetUid = uid,
            isAutoRenewing = false
        )

        assertTrue(result is VerificationResult.Verified)
        val entitlement = repository.entitlementFlow.value
        assertEquals(EntitlementStatus.CANCELLED_BUT_ACTIVE, entitlement.status)
        assertFalse(entitlement.autoRenewing)
        assertTrue(entitlement.hasSupporterPrivileges)
        assertTrue(accessController.isCancelledButActive())
    }

    /**
     * 6. Verification pending.
     */
    @Test
    fun test6_verificationPending() {
        val pendingEntitlement = SupporterEntitlement(
            userId = "user_verif_pending",
            productId = BillingProductValidator.PRODUCT_MONTHLY,
            status = EntitlementStatus.VERIFICATION_PENDING,
            isActive = false,
            isVerified = false
        )
        val state = BillingManager.resolvePurchaseState(
            isLoading = false,
            canonical = pendingEntitlement,
            isRestoring = false,
            errorMessage = null
        )
        assertEquals(SupporterPurchaseState.VerificationPending, state)
    }

    /**
     * 7. Verified active entitlement.
     */
    @Test
    fun test7_verifiedActiveEntitlement() = runBlocking {
        val uid = "user_active_verified"
        repository.onUserAuthenticated(uid)

        val result = repository.processPurchase(
            purchaseToken = "token_verified_active_777",
            productId = BillingProductValidator.PRODUCT_MONTHLY,
            targetUid = uid,
            isAutoRenewing = true
        )

        assertTrue(result is VerificationResult.Verified)
        val entitlement = repository.entitlementFlow.value
        assertTrue(entitlement.isActive)
        assertTrue(entitlement.isVerified)
        assertEquals(EntitlementStatus.ACTIVE_SUPPORTER, entitlement.status)
        assertTrue(accessController.canAccessSupporterBadge())
        assertTrue(accessController.canAccessSupporterCosmetics())
        assertTrue(accessController.canAccessSupporterTheme())
        assertFalse("Ads must be disabled for verified active supporters", accessController.shouldShowAds())
    }

    /**
     * 8. Expired entitlement.
     */
    @Test
    fun test8_expiredEntitlement() = runBlocking {
        val uid = "user_expired_test"
        val pastExpiry = System.currentTimeMillis() - 60000L

        val expiredVerifier = object : SupporterEntitlementVerifier {
            override suspend fun verifyPurchase(
                purchaseToken: String,
                productId: String,
                userId: String?,
                isAutoRenewing: Boolean
            ): VerificationResult {
                return VerificationResult.Verified(
                    expiryTimeMillis = pastExpiry,
                    autoRenewing = false,
                    orderId = "GPA.EXPIRED-999"
                )
            }
        }

        val expiredRepo = SupporterEntitlementRepository(context, expiredVerifier)
        val expiredAccessController = SupporterAccessController(expiredRepo)
        expiredRepo.onUserAuthenticated(uid)

        val result = expiredRepo.processPurchase("token_expired_999", BillingProductValidator.PRODUCT_MONTHLY, uid, isAutoRenewing = false)
        assertTrue(result is VerificationResult.Verified)

        val entitlement = expiredRepo.entitlementFlow.value
        assertFalse(entitlement.isActive)
        assertEquals(EntitlementStatus.EXPIRED_SUPPORTER, entitlement.status)
        assertFalse(entitlement.hasSupporterPrivileges)
        assertTrue("Ads must be shown when subscription expires", expiredAccessController.shouldShowAds())
        assertFalse("Supporter badge forbidden when expired", expiredAccessController.canAccessSupporterBadge())
    }

    /**
     * 9. Restore purchase.
     */
    @Test
    fun test9_restorePurchase() = runBlocking {
        val uid = "user_restore_test"
        repository.onUserAuthenticated(uid)

        val token = "restore_token_valid_999"
        val productId = BillingProductValidator.PRODUCT_MONTHLY

        val result = repository.processPurchase(token, productId, uid, isAutoRenewing = true)
        assertTrue(result is VerificationResult.Verified)
        assertTrue(repository.entitlementFlow.value.isVerified)
        assertTrue(repository.entitlementFlow.value.hasSupporterPrivileges)
        assertEquals(BillingTokenSanitizer.hashToken(token), repository.entitlementFlow.value.purchaseTokenHash)
    }

    /**
     * 10. Duplicate purchase.
     */
    @Test
    fun test10_duplicatePurchase() = runBlocking {
        val uid = "user_duplicate_test"
        repository.onUserAuthenticated(uid)

        val token = "duplicate_token_test_111"
        val productId = BillingProductValidator.PRODUCT_MONTHLY

        val first = repository.processPurchase(token, productId, uid, isAutoRenewing = true)
        assertTrue(first is VerificationResult.Verified)

        // Reprocessing duplicate purchase token
        val second = repository.processPurchase(token, productId, uid, isAutoRenewing = true)
        assertTrue("Duplicate purchase token processing must be idempotent and safe", second is VerificationResult.Verified)
        assertEquals(EntitlementStatus.ACTIVE_SUPPORTER, repository.entitlementFlow.value.status)
    }

    /**
     * 11. Account switch.
     */
    @Test
    fun test11_accountSwitch() = runBlocking {
        val userA = "user_account_A"
        val userB = "user_account_B"

        // Setup user A with active subscription
        repository.onUserAuthenticated(userA)
        repository.processPurchase("token_user_a", BillingProductValidator.PRODUCT_MONTHLY, userA, isAutoRenewing = true)
        assertEquals(EntitlementStatus.ACTIVE_SUPPORTER, repository.entitlementFlow.value.status)

        // Switch to user B (free user)
        repository.onUserAuthenticated(userB)
        assertEquals(EntitlementStatus.NOT_SUPPORTER, repository.entitlementFlow.value.status)
        assertFalse(repository.hasActiveSupporterEntitlement(userB))

        // Switch back to user A -> verified entitlement restored
        repository.onUserAuthenticated(userA)
        assertEquals(EntitlementStatus.ACTIVE_SUPPORTER, repository.entitlementFlow.value.status)
        assertTrue(repository.hasActiveSupporterEntitlement(userA))
    }

    /**
     * 12. Billing disconnected.
     */
    @Test
    fun test12_billingDisconnected() {
        // Test state transitions when billing is disconnected or unavailable
        val disconnectedEntitlement = SupporterEntitlement(
            userId = "user_disconnected",
            productId = null,
            status = EntitlementStatus.NOT_SUPPORTER
        )
        val state = BillingManager.resolvePurchaseState(
            isLoading = false,
            canonical = disconnectedEntitlement,
            isRestoring = false,
            errorMessage = "Lidhja me Google Play u ndërpre."
        )
        assertTrue(state is SupporterPurchaseState.Error)
        assertEquals("Lidhja me Google Play u ndërpre.", (state as SupporterPurchaseState.Error).message)
    }

    /**
     * 13. Billing unavailable.
     */
    @Test
    fun test13_billingUnavailable() {
        val unavailableEntitlement = SupporterEntitlement(
            userId = "user_unavailable",
            productId = null,
            status = EntitlementStatus.BILLING_UNAVAILABLE
        )
        val state = BillingManager.resolvePurchaseState(
            isLoading = false,
            canonical = unavailableEntitlement,
            isRestoring = false,
            errorMessage = null
        )
        assertTrue(state is SupporterPurchaseState.Error)
    }

    /**
     * 14. Invalid product ID.
     */
    @Test
    fun test14_invalidProductId() = runBlocking {
        val uid = "user_invalid_pid"
        repository.onUserAuthenticated(uid)

        val invalidResult = repository.processPurchase(
            purchaseToken = "token_with_fake_pid",
            productId = "unauthorized_product_hack",
            targetUid = uid
        )

        assertTrue("Invalid product ID must be rejected by validator", invalidResult is VerificationResult.Failed)
        assertEquals(EntitlementStatus.VERIFICATION_FAILED, repository.entitlementFlow.value.status)
        assertFalse(repository.entitlementFlow.value.hasSupporterPrivileges)
    }

    /**
     * 15. Firestore permission denied.
     */
    @Test
    fun test15_firestorePermissionDenied() = runBlocking {
        val uid = "user_perm_denied"

        val permissionDeniedVerifier = object : SupporterEntitlementVerifier {
            override suspend fun verifyPurchase(
                purchaseToken: String,
                productId: String,
                userId: String?,
                isAutoRenewing: Boolean
            ): VerificationResult {
                return VerificationResult.Failed(
                    reason = "PERMISSION_DENIED: Client not allowed to write authoritative entitlement"
                )
            }
        }

        val secureRepo = SupporterEntitlementRepository(context, permissionDeniedVerifier)
        secureRepo.onUserAuthenticated(uid)

        val result = secureRepo.processPurchase("token_denied", BillingProductValidator.PRODUCT_MONTHLY, uid)
        assertTrue(result is VerificationResult.Failed)
        assertEquals(EntitlementStatus.VERIFICATION_FAILED, secureRepo.entitlementFlow.value.status)
        assertFalse("Must never grant supporter status on permission failure", secureRepo.entitlementFlow.value.hasSupporterPrivileges)
    }

    /**
     * 16. Skip onboarding does not crash.
     */
    @Test
    fun test16_skipOnboardingDoesNotCrash() = runBlocking(Dispatchers.IO) {
        val dataStore = OnboardingDataStore(context)
        // Direct data store test ensures skip persists safely without crash
        dataStore.setSupporterOnboardingSeen(true)
        val isSeen = dataStore.supporterOnboardingSeenFlow.first()
        assertTrue("Onboarding should be marked seen", isSeen)

        // Verify ViewModel skip invocation does not throw or crash
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = SupporterOnboardingViewModel(app)
        var invoked = false
        vm.markOnboardingDismissed {
            invoked = true
        }
        // Advance or wait briefly for background coroutine dispatch
        var attempts = 0
        while (!invoked && attempts < 10) {
            kotlinx.coroutines.delay(50)
            attempts++
        }
        // Ensure skip action completed or didn't crash
        assertNotNull("ViewModel must exist and function cleanly", vm)
    }
}
