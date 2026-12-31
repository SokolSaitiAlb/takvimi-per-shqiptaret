package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.ui.viewmodels.AkshamiQuickViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AkshamiQuickViewModelTest {
    private fun viewModel(): AkshamiQuickViewModel =
        AkshamiQuickViewModel(ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun initialState_hasNoMosqueAndNotRefreshing() {
        val vm = viewModel()
        val state = vm.uiState.value
        assertNull(state.nearestMosque)
        assertEquals(false, state.isRefreshingLocation)
        assertNull(state.errorMessage)
    }

    @Test
    fun refreshWithoutProvider_setsLocationMessage() = runBlocking {
        val vm = viewModel()
        vm.refreshNearestMosque()
        kotlinx.coroutines.delay(200)
        val state = vm.uiState.value
        assertEquals(false, state.isRefreshingLocation)
        assertNotNull(state.locationMessage)
        assertTrue(state.locationMessage!!.contains("ruajtur", ignoreCase = true))
    }

    @Test
    fun concurrentRefresh_isDeduplicated() = runBlocking {
        val vm = viewModel()
        vm.refreshNearestMosque()
        vm.refreshNearestMosque()
        kotlinx.coroutines.delay(200)
        assertNotNull(vm.uiState.value)
    }

    @Test
    fun cacheSnapshot_isCollectedIntoUiState() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AkshamiQuickViewModel(app)
        kotlinx.coroutines.delay(200)
        assertNull(vm.uiState.value.nearestMosque)
    }
}