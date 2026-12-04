package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.billing.*
import com.example.data.models.cosmetics.UnlockSource
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SupporterEntitlementSecurityUnitTest {

    private lateinit var context: android.content.Context
    private lateinit var verifier: SupporterEntitlementVerifier
    private lateinit var repository: SupporterEntitlementRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        verifier = object : SupporterEntitlementVerifier {
            override suspend fun verifyPurchase(
                purchaseToken: String,
                productId: String,
                userId: String?,
                isAutoRenewing: Boolean
            ): VerificationResult {
                if (!BillingProductValidator.isValidSupporterProduct(productId) ||
                    purchaseToken.isBlank() || purchaseToken.length < 8
                ) return VerificationResult.Failed("Invalid test purchase")
                return VerificationResult.Verified(
                    expiryTimeMillis = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000,
                    autoRenewing = isAutoRenewing,
                    orderId = "GPA.test-" + BillingTokenSanitizer.hashToken(purchaseToken).take(12)
                )
            }
        }
        repository = SupporterEntitlementRepository(context, verifier)
    }

    /**
     * Test 1: Product ID Safety & Rejection of Malformed / Unauthorized Product IDs
     */
    @Test
    fun testProductIdSafety() {
        // Valid products
        assertTrue(BillingProductValidator.isValidSupporterProduct("supporter_monthly"))
        assertTrue(BillingProductValidator.isValidSupporterProduct("supporter_yearly"))
        assertTrue(BillingProductValidator.isValidSupporterProduct("takvimi_supporter_monthly_1"))

        // Invalid products
        assertFalse(BillingProductValidator.isValidSupporterProduct(null))
        assertFalse(BillingProductValidator.isValidSupporterProduct(""))
        assertFalse(BillingProductValidator.isValidSupporterProduct("unknown_product_999"))
        assertFalse(BillingProductValidator.isValidSupporterProduct("fake_premium_pass"))
        assertFalse(BillingProductValidator.isValidSupporterProduct("supporter_lifetime_free"))
    }

    /**
     * Test 2: Token Sanitization and Privacy Redaction
     */
    @Test
    fun testTokenHashingAndRedaction() {
        val rawToken = "inapp_play_purchase_token_secret_123456789"
        val hash = BillingTokenSanitizer.hashToken(rawToken)
        val redacted = BillingTokenSanitizer.redactToken(rawToken)

        // Hashing produces non-empty deterministic 64-char hex string
        assertNotNull(hash)
        assertEquals(64, hash.length)
        assertEquals(hash, BillingTokenSanitizer.hashToken(rawToken))

        // Redaction hides the bulk of the token
        assertTrue(redacted.startsWith("inap"))
        assertTrue(redacted.endsWith("6789"))
        assertFalse(redacted.contains("token_secret"))
    }

    /**
     * Test 3: Verification Boundary Handles Valid Purchases
     */
    @Test
    fun testVerificationBoundaryValidPurchase() = runBlocking {
        // Production verification must fail closed without a configured authenticated Firebase user.
        val productionVerifier = DefaultSupporterEntitlementVerifier()
        val result = productionVerifier.verifyPurchase(
            purchaseToken = "valid_play_billing_token_xyz_12345",
            productId = BillingProductValidator.PRODUCT_MONTHLY,
            userId = "user_123"
        )
        assertTrue(result is VerificationResult.Failed)
    }

    /**
     * Test 4: Verification Boundary Rejects Invalid Product & Empty Tokens
     */
    @Test
    fun testVerificationBoundaryRejectsInvalidProduct() = runBlocking {
        val invalidProductResult = verifier.verifyPurchase(
            purchaseToken = "valid_play_billing_token_xyz_12345",
            productId = "forged_product_id",
            userId = "user_123"
        )
        assertTrue(invalidProductResult is VerificationResult.Failed)

        val malformedTokenResult = verifier.verifyPurchase(
            purchaseToken = "short",
            productId = BillingProductValidator.PRODUCT_MONTHLY,
            userId = "user_123"
        )
        assertTrue(malformedTokenResult is VerificationResult.Failed)
    }

    /**
     * Test 5: Idempotent Purchase Processing
     */
    @Test
    fun testIdempotentPurchaseProcessing() = runBlocking {
        val token = "idempotent_test_token_987654321"
        val productId = BillingProductValidator.PRODUCT_YEARLY
        val uid = "user_idempotent_test"

        repository.onUserAuthenticated(uid)

        val firstResult = repository.processPurchase(token, productId, uid)
        assertTrue(firstResult is VerificationResult.Verified)

        val stateAfterFirst = repository.entitlementFlow.value
        assertTrue(stateAfterFirst.isActive)
        assertTrue(stateAfterFirst.isVerified)
        assertEquals(EntitlementStatus.ACTIVE_SUPPORTER, stateAfterFirst.status)
        assertEquals(productId, stateAfterFirst.productId)

        // Second processing of identical token
        val secondResult = repository.processPurchase(token, productId, uid)
        assertTrue(secondResult is VerificationResult.Verified)

        val stateAfterSecond = repository.entitlementFlow.value
        assertTrue(stateAfterSecond.isActive)
        assertEquals(stateAfterFirst.purchaseTokenHash, stateAfterSecond.purchaseTokenHash)
    }

    /**
     * Test 6: Account Switching & UID Isolation
     */
    @Test
    fun testUidIsolationAndAccountSwitching() = runBlocking {
        val userA = "user_alpha_supporter"
        val userB = "user_beta_free"

        // Authenticate User A and grant supporter
        repository.onUserAuthenticated(userA)
        repository.processPurchase("token_user_a_123456789", BillingProductValidator.PRODUCT_MONTHLY, userA)

        assertTrue(repository.hasActiveSupporterEntitlement(userA))
        assertEquals(userA, repository.entitlementFlow.value.userId)
        assertTrue(repository.entitlementFlow.value.isActive)

        // Switch to User B (Unprivileged user)
        repository.onUserAuthenticated(userB)

        // User B must NOT inherit User A's supporter privileges
        assertFalse("User B must NOT inherit User A's entitlement", repository.hasActiveSupporterEntitlement(userB))
        assertFalse(repository.entitlementFlow.value.isActive)
        assertEquals(EntitlementStatus.NOT_SUPPORTER, repository.entitlementFlow.value.status)
        assertEquals(userB, repository.entitlementFlow.value.userId)

        // Switch back to User A -> User A's verified entitlement is restored from cache
        repository.onUserAuthenticated(userA)
        assertTrue("User A entitlement should be restored upon switching back", repository.hasActiveSupporterEntitlement(userA))
        assertTrue(repository.entitlementFlow.value.isActive)
    }

    /**
     * Test 7: Pending Purchase Does NOT Grant Verified Supporter Privileges
     */
    @Test
    fun testPendingPurchaseNoPrivileges() {
        val uid = "user_pending_test"
        repository.onUserAuthenticated(uid)

        repository.setPendingPurchase(
            productId = BillingProductValidator.PRODUCT_MONTHLY,
            purchaseToken = "pending_play_token_777888",
            targetUid = uid
        )

        val state = repository.entitlementFlow.value
        assertFalse("Pending purchase MUST NOT be active", state.isActive)
        assertFalse("Pending purchase MUST NOT be verified", state.isVerified)
        assertEquals(EntitlementStatus.PURCHASE_PENDING, state.status)
        assertEquals(EntitlementSource.PENDING, state.source)
        assertFalse(repository.hasActiveSupporterEntitlement(uid))
    }

    /**
     * Test 8: Supporter Cosmetics Cannot Be Forged via Standard Unlock Flow
     */
    @Test
    fun testSupporterCosmeticCannotBeForgedViaStandardUnlock() = runBlocking {
        val cosmeticRepo = FirebaseCosmeticRepositoryImpl(context = context)

        // Attempting to unlock a SUPPORTER source cosmetic through standard unlock must fail
        val result = cosmeticRepo.unlockCosmetic(
            uid = "test_user_malicious",
            cosmeticId = "theme_emerald_gold",
            source = UnlockSource.SUPPORTER
        )

        assertTrue("Unlocking SUPPORTER cosmetics via standard unlock must fail", result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
    }

    /**
     * Test 9: Active Supporter Verification Function
     */
    @Test
    fun testHasActiveSupporterEntitlement() = runBlocking {
        val uid = "verified_supporter_user"
        repository.onUserAuthenticated(uid)

        assertFalse(repository.hasActiveSupporterEntitlement(uid))

        repository.processPurchase("valid_token_abc_123456", BillingProductValidator.PRODUCT_YEARLY, uid)
        assertTrue(repository.hasActiveSupporterEntitlement(uid))

        // Anonymous/null user check
        assertFalse(repository.hasActiveSupporterEntitlement(null))
        assertFalse(repository.hasActiveSupporterEntitlement(""))
    }
}
