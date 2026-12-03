package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.billing.BillingManager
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
class SupporterOnboardingUnitTest {

    private lateinit var dataStore: OnboardingDataStore

    @Before
    fun setUp() = runBlocking(Dispatchers.IO) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        dataStore = OnboardingDataStore(context)
        dataStore.setSupporterOnboardingSeen(false)
    }

    @Test
    fun testSupporterOnboardingSeenDefaultIsFalse() = runBlocking(Dispatchers.IO) {
        val seen = dataStore.supporterOnboardingSeenFlow.first()
        assertFalse("Supporter onboarding seen should be false when reset", seen)
    }

    @Test
    fun testSetSupporterOnboardingSeenPersists() = runBlocking(Dispatchers.IO) {
        dataStore.setSupporterOnboardingSeen(true)
        val seen = dataStore.supporterOnboardingSeenFlow.first()
        assertTrue("Supporter onboarding seen should be persisted as true", seen)
    }

    @Test
    fun testViewModelDefaultSelectedProduct() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = SupporterOnboardingViewModel(app)

        assertEquals(BillingManager.PRODUCT_MONTHLY, vm.selectedProductId.value)

        vm.selectProduct(BillingManager.PRODUCT_YEARLY)
        assertEquals(BillingManager.PRODUCT_YEARLY, vm.selectedProductId.value)
    }
}
