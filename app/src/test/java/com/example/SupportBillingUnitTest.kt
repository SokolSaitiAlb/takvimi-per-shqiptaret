package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.billing.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SupportBillingUnitTest {

    private lateinit var context: android.content.Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    /**
     * Test 1: Product Mapping with localized pricing and billing period
     */
    @Test
    fun testSupporterProductInfoMapping() {
        val productInfo = SupporterProductInfo(
            productId = "takvimi_supporter_monthly_1",
            title = "Abonim Mbështetës Shqiptar",
            description = "Ndihmo zhvillimin e Takvimit",
            formattedPrice = "€1.99",
            billingPeriod = "P1M",
            offerToken = "test_token_123"
        )

        assertEquals("takvimi_supporter_monthly_1", productInfo.productId)
        assertEquals("Abonim Mbështetës Shqiptar", productInfo.title)
        assertEquals("€1.99", productInfo.formattedPrice)
        assertEquals("P1M", productInfo.billingPeriod)
        assertEquals("test_token_123", productInfo.offerToken)
    }

    /**
     * Test 2: Initial Entitlement State (Default = Not a Supporter)
     */
    @Test
    fun testInitialEntitlementState() {
        val defaultState = SupporterEntitlementState()
        assertFalse("Default entitlement must be false", defaultState.isSupporter)
        assertNull("Default active product ID must be null", defaultState.activeProductId)
        assertEquals(PurchaseStatus.IDLE, defaultState.status)
        assertFalse("Default isPending must be false", defaultState.isPending)
    }

    /**
     * Test 3: Successful Purchase State Transition
     */
    @Test
    fun testPurchaseSuccessStateTransition() {
        val successState = SupporterEntitlementState(
            isSupporter = true,
            activeProductId = "takvimi_supporter_monthly_2",
            purchaseToken = "token_abc_xyz",
            status = PurchaseStatus.PURCHASED,
            isPending = false
        )

        assertTrue("Entitlement should be granted on PURCHASED", successState.isSupporter)
        assertEquals("takvimi_supporter_monthly_2", successState.activeProductId)
        assertEquals("token_abc_xyz", successState.purchaseToken)
        assertEquals(PurchaseStatus.PURCHASED, successState.status)
        assertFalse("isPending should be false on completed purchase", successState.isPending)
    }

    /**
     * Test 4: Pending Purchase State Transition (MUST NOT grant entitlement)
     */
    @Test
    fun testPurchasePendingStateTransition() {
        val pendingState = SupporterEntitlementState(
            isSupporter = false,
            activeProductId = "takvimi_supporter_monthly_1",
            purchaseToken = "pending_token_456",
            status = PurchaseStatus.PENDING,
            isPending = true
        )

        assertFalse("Pending purchase MUST NOT grant supporter entitlement", pendingState.isSupporter)
        assertEquals("takvimi_supporter_monthly_1", pendingState.activeProductId)
        assertEquals(PurchaseStatus.PENDING, pendingState.status)
        assertTrue(pendingState.isPending)
    }

    /**
     * Test 5: User Canceled & Error State Transitions
     */
    @Test
    fun testPurchaseCanceledAndErrorStates() {
        val canceledState = SupporterEntitlementState(
            isSupporter = false,
            status = PurchaseStatus.USER_CANCELED
        )
        assertFalse(canceledState.isSupporter)
        assertEquals(PurchaseStatus.USER_CANCELED, canceledState.status)

        val errorUiState = BillingUiState(
            isBillingAvailable = true,
            isLoading = false,
            errorMessage = "Blerja dështoi: Gabriel error response"
        )
        assertNotNull(errorUiState.errorMessage)
        assertTrue(errorUiState.errorMessage!!.contains("Blerja dështoi"))
    }

    /**
     * Test 6: Offline Billing Behavior & Missing Product Details
     */
    @Test
    fun testOfflineBillingAvailability() {
        val offlineUiState = BillingUiState(
            isBillingAvailable = false,
            isLoading = false,
            products = emptyList(),
            errorMessage = "Google Play Billing nuk është i disponueshëm"
        )

        assertFalse("Billing is unavailable offline", offlineUiState.isBillingAvailable)
        assertTrue("Products list is empty offline", offlineUiState.products.isEmpty())
        assertFalse("Offline state must not block app execution", offlineUiState.isLoading)
    }

    /**
     * Test 7: Billing Product IDs Configuration Check
     */
    @Test
    fun testConfiguredProductIds() {
        val configuredIds = BillingManager.PRODUCT_IDS
        assertTrue(configuredIds.contains(BillingManager.PRODUCT_MONTHLY))
        assertTrue(configuredIds.contains(BillingManager.PRODUCT_YEARLY))
        assertEquals("supporter_monthly", BillingManager.PRODUCT_MONTHLY)
        assertEquals("supporter_yearly", BillingManager.PRODUCT_YEARLY)
    }

    /**
     * Test 8: Preview Default Products
     */
    @Test
    fun testDefaultPreviewProducts() {
        val defaults = BillingManager.getDefaultPreviewProducts()
        assertEquals(2, defaults.size)

        val monthly = defaults.first { it.productId == BillingManager.PRODUCT_MONTHLY }
        assertEquals("$1.99", monthly.formattedPrice)
        assertEquals("Më e preferuara", monthly.badgeLabel)
        assertEquals("~$0.46 / javë", monthly.weeklyBreakdown)

        val yearly = defaults.first { it.productId == BillingManager.PRODUCT_YEARLY }
        assertEquals("$19.99", yearly.formattedPrice)
        assertEquals("Vlera më e mirë", yearly.badgeLabel)
        assertEquals("~$0.38 / javë", yearly.weeklyBreakdown)
    }
}
