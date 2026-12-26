package com.example.ui.viewmodels

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.VerificationRepository
import com.example.data.verification.VerificationTransitionService
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppViewModelVerificationWiringTest {

    @Test
    fun verificationRepositoryIsNotNull() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(application)
        assertNotNull(viewModel.verificationRepository)
    }

    @Test
    fun verificationTransitionServiceIsNotNull() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(application)
        assertNotNull(viewModel.verificationTransitionService)
    }

    @Test
    fun verificationRepositoryIsVerificationRepositoryImpl() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(application)
        assertTrue(viewModel.verificationRepository is com.example.data.repository.VerificationRepositoryImpl)
    }

    @Test
    fun verificationTransitionServiceIsCorrectType() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(application)
        assertTrue(viewModel.verificationTransitionService is com.example.data.verification.VerificationTransitionService)
    }

    @Test
    fun getVerificationStatusFlowReturnsFlow() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(application)
        val flow = viewModel.getVerificationStatusFlow("test_id", "hadith")
        assertNotNull(flow)
    }
}