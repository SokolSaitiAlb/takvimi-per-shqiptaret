package com.example.data.repository

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.PrayerPreferencesManager
import com.example.data.preferences.RegionalProfileConfirmationManager
import com.example.data.preferences.RegionalProfileDecision
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.data.preferences.prayerDataStore
import com.example.data.preferences.regionalProfileConfirmationDataStore
import com.example.engine.profiles.RegionalPrayerConfigurationResolver
import com.example.engine.profiles.RegionalPrayerProfile
import com.example.engine.profiles.RegionalProfileProposal
import com.example.engine.profiles.RegionalProfileVerificationStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 3.21 — regional profile proposal & explicit confirmation.
 *
 * Pins: no repeated proposal on same-region restart; a first eligible region change proposes;
 * verified acceptance follows the resolver contract (records decision, activates no parameters);
 * rejection/deferral preserve every preference; UNVERIFIED profiles can never be activated nor
 * become verified; manual method/Asr/angles/Imsak/corrections are untouched by detection; a later
 * different region re-proposes; decisions survive process death; and no proposal is generated
 * from a non-Ready (invalid/loading) location. Location mode and manual location are preserved.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RegionalProfileConfirmationTest {

    private lateinit var context: Application
    private lateinit var locationPreferences: LocationPreferencesManager
    private lateinit var prayerPreferences: PrayerPreferencesManager
    private lateinit var confirmationManager: RegionalProfileConfirmationManager

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        context.prayerDataStore.edit { it.clear() }
        context.regionalProfileConfirmationDataStore.edit { it.clear() }
        locationPreferences = LocationPreferencesManager(context)
        prayerPreferences = PrayerPreferencesManager(context)
        confirmationManager = RegionalProfileConfirmationManager(context)
    }

    private fun repository(): LocationRepository =
        LocationRepository(context, locationPreferences, DatasetResolver(context))

    private fun coordinator(repo: LocationRepository) =
        RegionalProfileConfirmationCoordinator(repo, confirmationManager)

    private suspend fun seedAuto(country: String, city: String, lat: Double, lng: Double, tz: String) {
        locationPreferences.saveLocationSettings(
            mode = "AUTO", country = country, city = city, lat = lat, lng = lng, timezone = tz
        )
    }

    private suspend fun seedInvalidAuto() {
        locationPreferences.saveLocationSettings(
            mode = "AUTO", country = "", city = "hajvali", lat = 42.6210, lng = 21.1660,
            timezone = "Europe/Belgrade"
        )
    }

    private fun verifiedFixture(): RegionalProfileProposal = RegionalProfileProposal(
        detectedProfile = RegionalPrayerProfile(
            id = "test_verified_profile",
            displayName = "Test Verified",
            countryCode = "xk",
            regionName = "Kosovo",
            verificationStatus = RegionalProfileVerificationStatus.VERIFIED
        ),
        currentProfileId = null,
        requiresConfirmation = true
    )

    @Test
    fun `same region after restart does not repeat the proposal`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val first = coordinator(repo).evaluate()
        assertNotNull(first)
        coordinator(repo).markPresented(first!!)

        // Simulate process restart: fresh coordinator/manager over the same persisted store.
        val restarted = RegionalProfileConfirmationCoordinator(
            repository().also { it.refreshSettings() },
            RegionalProfileConfirmationManager(context)
        )
        assertNull("Restart in the same region must not re-propose", restarted.evaluate())
    }

    @Test
    fun `first eligible region change produces a proposal`() = runBlocking {
        seedAuto("al", "tirane", 41.3275, 19.8187, "Europe/Tirane")
        val repo = repository(); repo.refreshSettings()
        val proposal = coordinator(repo).evaluate()
        assertNotNull(proposal)
        assertEquals("albania_independent", proposal!!.detectedProfile.id)
        assertTrue(proposal.requiresConfirmation)
    }

    @Test
    fun `verified acceptance records the decision and activates no parameters`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = prayerPreferences.preferencesFlow.first()
        val beforeLocation = locationPreferences.preferencesFlow.first()

        val accepted = coordinator(repo).accept(verifiedFixture())

        assertTrue(accepted)
        val state = confirmationManager.stateFlow.first()
        assertEquals(RegionalProfileDecision.ACCEPTED, state.lastDecision)
        assertEquals("test_verified_profile", state.acceptedProfileId)
        // Resolver contract: acceptance records the confirmation only; no parameter activation.
        assertEquals(beforePrayer, prayerPreferences.preferencesFlow.first())
        assertEquals(beforeLocation, locationPreferences.preferencesFlow.first())
    }

    @Test
    fun `verified rejection preserves existing preferences`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = prayerPreferences.preferencesFlow.first()
        val beforeLocation = locationPreferences.preferencesFlow.first()

        coordinator(repo).reject(verifiedFixture())

        val state = confirmationManager.stateFlow.first()
        assertEquals(RegionalProfileDecision.REJECTED, state.lastDecision)
        assertNull(state.acceptedProfileId)
        assertEquals(beforePrayer, prayerPreferences.preferencesFlow.first())
        assertEquals(beforeLocation, locationPreferences.preferencesFlow.first())
    }

    @Test
    fun `unverified profile cannot activate its parameters`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = prayerPreferences.preferencesFlow.first()
        val proposal = coordinator(repo).evaluate()!!
        assertEquals(RegionalProfileVerificationStatus.UNVERIFIED, proposal.detectedProfile.verificationStatus)

        val accepted = coordinator(repo).accept(proposal)

        assertFalse("UNVERIFIED must not be acceptable", accepted)
        assertEquals(beforePrayer, prayerPreferences.preferencesFlow.first())
        assertNull(confirmationManager.stateFlow.first().acceptedProfileId)
    }

    @Test
    fun `unverified profile cannot acquire verified status through acceptance`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val proposal = coordinator(repo).evaluate()!!

        coordinator(repo).accept(proposal)

        assertEquals(
            RegionalProfileVerificationStatus.UNVERIFIED,
            proposal.detectedProfile.verificationStatus
        )
        assertEquals(
            RegionalProfileVerificationStatus.UNVERIFIED,
            RegionalPrayerConfigurationResolver.classify("xk", "prishtine").verificationStatus
        )
        assertFalse(
            confirmationManager.stateFlow.first().lastDecision == RegionalProfileDecision.ACCEPTED
        )
    }

    @Test
    fun `ignored proposal keeps the current method active`() = runBlocking {
        prayerPreferences.saveCalculationSettings("Muslim World League (MWL)", "Hanafi", "Middle of the night")
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val before = prayerPreferences.preferencesFlow.first()

        val proposal = coordinator(repo).evaluate()
        assertNotNull(proposal)
        coordinator(repo).markPresented(proposal!!)

        assertEquals("Muslim World League (MWL)", prayerPreferences.preferencesFlow.first().calculationMethod)
        assertEquals(before, prayerPreferences.preferencesFlow.first())
    }

    @Test
    fun `manual method and manual location remain unchanged after region detection`() = runBlocking {
        prayerPreferences.saveCalculationSettings("Muslim World League (MWL)", "Hanafi", "Middle of the night")
        locationPreferences.saveLocationSettings(
            mode = "MANUAL", country = "xk", city = "prishtine", lat = 42.6629, lng = 21.1655,
            timezone = "Europe/Belgrade"
        )
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = prayerPreferences.preferencesFlow.first()
        val beforeLocation = locationPreferences.preferencesFlow.first()

        val proposal = coordinator(repo).evaluate()
        assertNotNull(proposal)
        coordinator(repo).markPresented(proposal!!)
        coordinator(repo).reject(proposal)

        assertEquals(beforePrayer, prayerPreferences.preferencesFlow.first())
        assertEquals(beforeLocation, locationPreferences.preferencesFlow.first())
        assertEquals("MANUAL", locationPreferences.preferencesFlow.first().locationMode)
    }

    @Test
    fun `manual fajr and isha angles remain unchanged after detection`() = runBlocking {
        prayerPreferences.saveCalculationSettings("Regional Reference (Kosova)", "Hanafi", "Middle of the night")
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforeKeys = context.prayerDataStore.data.first().asMap().keys.toSet()
        val beforeMethod = prayerPreferences.preferencesFlow.first().calculationMethod

        val proposal = coordinator(repo).evaluate()
        coordinator(repo).markPresented(proposal!!)

        // Angles are derived from the unchanged method/profile; no angle key is introduced.
        assertEquals(beforeKeys, context.prayerDataStore.data.first().asMap().keys.toSet())
        assertEquals(beforeMethod, prayerPreferences.preferencesFlow.first().calculationMethod)
    }

    @Test
    fun `manual asr selection remains unchanged after detection`() = runBlocking {
        prayerPreferences.saveCalculationSettings("Muslim World League (MWL)", "Hanafi", "Middle of the night")
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()

        val proposal = coordinator(repo).evaluate()
        coordinator(repo).markPresented(proposal!!)
        coordinator(repo).defer(proposal)

        assertEquals("Hanafi", prayerPreferences.preferencesFlow.first().asrMadhab)
    }

    @Test
    fun `manual imsak and corrections remain unchanged after detection`() = runBlocking {
        prayerPreferences.saveCalculationSettings("Muslim World League (MWL)", "Hanafi", "Middle of the night")
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforeMap = context.prayerDataStore.data.first().asMap()

        val proposal = coordinator(repo).evaluate()
        coordinator(repo).markPresented(proposal!!)
        coordinator(repo).reject(proposal)

        // No Imsak/correction/angle keys are written by detection or decision.
        assertEquals(beforeMap, context.prayerDataStore.data.first().asMap())
    }

    @Test
    fun `a later different region can produce a new proposal`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val first = coordinator(repo).evaluate()!!
        coordinator(repo).markPresented(first)
        coordinator(repo).reject(first)
        assertNull(coordinator(repo).evaluate())

        // Move to Albania: a new eligible region.
        locationPreferences.saveLocationSettings(
            mode = "AUTO", country = "al", city = "tirane", lat = 41.3275, lng = 19.8187,
            timezone = "Europe/Tirane"
        )
        repo.refreshSettings()
        val second = coordinator(repo).evaluate()
        assertNotNull("A different region must re-propose", second)
        assertEquals("albania_independent", second!!.detectedProfile.id)
        coordinator(repo).reject(second)

        // Move to North Macedonia: yet another new region.
        locationPreferences.saveLocationSettings(
            mode = "AUTO", country = "mk", city = "skopje", lat = 41.9981, lng = 21.4254,
            timezone = "Europe/Skopje"
        )
        repo.refreshSettings()
        val third = coordinator(repo).evaluate()
        assertNotNull(third)
        assertEquals("north_macedonia_independent", third!!.detectedProfile.id)
    }

    @Test
    fun `process death and restart preserve the recorded decision`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val proposal = coordinator(repo).evaluate()!!
        coordinator(repo).markPresented(proposal)
        coordinator(repo).reject(proposal)

        // New manager instance over the same DataStore = process restart.
        val restartedManager = RegionalProfileConfirmationManager(context)
        val state = restartedManager.stateFlow.first()
        assertEquals(RegionalProfileDecision.REJECTED, state.lastDecision)
        assertTrue(
            RegionalProfileConfirmationCoordinator.regionKey(proposal.detectedProfile) in state.decidedRegionKeys
        )
        val restarted = RegionalProfileConfirmationCoordinator(repository().also { it.refreshSettings() }, restartedManager)
        assertNull(restarted.evaluate())
    }

    @Test
    fun `location unavailable or loading generates no proposal from invalid data`() = runBlocking {
        // Loading (never refreshed): no proposal.
        val loadingRepo = repository()
        assertNull(coordinator(loadingRepo).evaluate())

        // Invalid legacy AUTO snapshot: Unavailable, no proposal.
        seedInvalidAuto()
        val invalidRepo = repository(); invalidRepo.refreshSettings()
        assertFalse(invalidRepo.isReady)
        assertNull(coordinator(invalidRepo).evaluate())
    }

    @Test
    fun `regional confirmation never changes location mode or manual location`() = runBlocking {
        locationPreferences.saveLocationSettings(
            mode = "MANUAL", country = "al", city = "tirane", lat = 41.3275, lng = 19.8187,
            timezone = "Europe/Tirane"
        )
        val repo = repository(); repo.refreshSettings()
        val before = locationPreferences.preferencesFlow.first()
        val proposal = coordinator(repo).evaluate()!!

        coordinator(repo).accept(proposal) // UNVERIFIED -> refused
        coordinator(repo).reject(proposal)
        coordinator(repo).defer(proposal)

        assertEquals(before, locationPreferences.preferencesFlow.first())
        assertEquals("MANUAL", locationPreferences.preferencesFlow.first().locationMode)
        assertEquals("al", locationPreferences.preferencesFlow.first().country)
    }
}