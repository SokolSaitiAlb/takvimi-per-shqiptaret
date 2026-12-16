package com.example.data.repository

import android.Manifest
import android.app.Application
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Phase 3.22 — regional runtime validation under realistic location transitions.
 *
 * Controlled fixtures (Robolectric + real DataStore), NOT physical travel. Covers scenarios A–G:
 * same-region restart, region change, verified accept, reject, ignore/defer, travel-and-return,
 * and location failure/recovery; plus every UNVERIFIED profile and before/after preference
 * invariants. No production location data is altered; no calculation parameter is activated.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RegionalRuntimeValidationTest {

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
        prayerPreferences.saveCalculationSettings(
            "Regional Reference (Kosova)", "Hanafi", "Middle of the night"
        )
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

    private suspend fun movedRegion(
        repo: LocationRepository, country: String, city: String, lat: Double, lng: Double, tz: String
    ) {
        locationPreferences.saveLocationSettings(
            mode = "AUTO", country = country, city = city, lat = lat, lng = lng, timezone = tz
        )
        repo.refreshSettings()
    }

    private fun verifiedFixture(): RegionalProfileProposal = RegionalProfileProposal(
        detectedProfile = RegionalPrayerProfile(
            id = "runtime_verified", displayName = "Runtime Verified", countryCode = "xk",
            regionName = "Kosovo", verificationStatus = RegionalProfileVerificationStatus.VERIFIED
        ),
        currentProfileId = null, requiresConfirmation = true
    )

    // A. Same-region restart: no duplicate proposal; preferences unchanged.
    @Test
    fun `A same-region restart shows no duplicate proposal and preserves preferences`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = context.prayerDataStore.data.first().asMap()
        val beforeLocation = context.dataStore.data.first().asMap()

        val p = coordinator(repo).evaluate()!!
        coordinator(repo).markPresented(p)
        coordinator(repo).reject(p)

        val restarted = RegionalProfileConfirmationCoordinator(
            repository().also { it.refreshSettings() }, RegionalProfileConfirmationManager(context)
        )
        assertNull("No duplicate proposal on same-region restart", restarted.evaluate())
        assertEquals(beforePrayer, context.prayerDataStore.data.first().asMap())
        assertEquals(beforeLocation, context.dataStore.data.first().asMap())
    }

    // B. Region change: readiness required, exactly one proposal, active method unchanged pre-action.
    @Test
    fun `B region change requires readiness and yields exactly one proposal`() = runBlocking {
        seedAuto("al", "tirane", 41.3275, 19.8187, "Europe/Tirane")
        val loading = repository()
        assertNull("Loading must not propose", coordinator(loading).evaluate())

        val repo = repository(); repo.refreshSettings()
        assertTrue(repo.isReady)
        val beforeMethod = prayerPreferences.preferencesFlow.first().calculationMethod
        val p = coordinator(repo).evaluate()
        assertNotNull(p)
        assertEquals("albania_independent", p!!.detectedProfile.id)

        coordinator(repo).markPresented(p)
        // Exactly one: re-evaluating with the pending proposal returns the same instance,
        // and a fresh evaluate (restart) returns null rather than a second proposal.
        assertTrue(coordinator(repo).evaluate(p) === p)
        assertNull(coordinator(repo).evaluate())
        assertEquals(beforeMethod, prayerPreferences.preferencesFlow.first().calculationMethod)
    }

    // C. Accept: verified only, authorized fields only, persists across process death.
    @Test
    fun `C verified accept changes only authorized fields and persists across restart`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = context.prayerDataStore.data.first().asMap()
        val beforeLocation = context.dataStore.data.first().asMap()

        assertTrue(coordinator(repo).accept(verifiedFixture()))

        // Resolver contract authorizes recording the confirmation only; no parameter writes.
        assertEquals(beforePrayer, context.prayerDataStore.data.first().asMap())
        assertEquals(beforeLocation, context.dataStore.data.first().asMap())

        val restartedManager = RegionalProfileConfirmationManager(context)
        val state = restartedManager.stateFlow.first()
        assertEquals(RegionalProfileDecision.ACCEPTED, state.lastDecision)
        assertEquals("runtime_verified", state.acceptedProfileId)
    }

    // D. Reject: preferences unchanged; no repeat after restart.
    @Test
    fun `D reject preserves every preference and does not repeat after restart`() = runBlocking {
        seedAuto("al", "tirane", 41.3275, 19.8187, "Europe/Tirane")
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = context.prayerDataStore.data.first().asMap()
        val beforeLocation = context.dataStore.data.first().asMap()
        val p = coordinator(repo).evaluate()!!

        coordinator(repo).reject(p)

        assertEquals(beforePrayer, context.prayerDataStore.data.first().asMap())
        assertEquals(beforeLocation, context.dataStore.data.first().asMap())
        val restarted = RegionalProfileConfirmationCoordinator(
            repository().also { it.refreshSettings() }, RegionalProfileConfirmationManager(context)
        )
        assertNull(restarted.evaluate())
    }

    // E. Ignore/defer: navigate away + restart => no implicit acceptance; method unchanged.
    @Test
    fun `E ignored proposal never becomes acceptance across navigate-away and restart`() = runBlocking {
        seedAuto("mk", "skopje", 41.9981, 21.4254, "Europe/Skopje")
        val repo = repository(); repo.refreshSettings()
        val beforeMethod = prayerPreferences.preferencesFlow.first().calculationMethod
        val p = coordinator(repo).evaluate()!!
        coordinator(repo).markPresented(p)

        // Navigate away (drop UI pending) then restart: no implicit acceptance, no re-show.
        val restarted = RegionalProfileConfirmationCoordinator(
            repository().also { it.refreshSettings() }, RegionalProfileConfirmationManager(context)
        )
        assertNull(restarted.evaluate())
        val state = confirmationManager.stateFlow.first()
        assertFalse(state.lastDecision == RegionalProfileDecision.ACCEPTED)
        assertNull(state.acceptedProfileId)
        assertEquals(beforeMethod, prayerPreferences.preferencesFlow.first().calculationMethod)

        // Explicit defer also keeps the method active and records DEFERRED.
        val repo2 = repository(); repo2.refreshSettings()
        val p2 = coordinator(repo2).evaluate()
        // mk already presented -> null; use a fresh region for the explicit-defer branch.
        assertNull(p2)
        movedRegion(repo2, "me", "podgorica", 42.4304, 19.2594, "Europe/Podgorica")
        val p3 = coordinator(repo2).evaluate()!!
        coordinator(repo2).defer(p3)
        assertEquals(RegionalProfileDecision.DEFERRED, confirmationManager.stateFlow.first().lastDecision)
        assertEquals(beforeMethod, prayerPreferences.preferencesFlow.first().calculationMethod)
    }

    // F. Travel and return: each transition detected; return respects decisions; new region proposes.
    @Test
    fun `F travel across regions and return respects decisions without duplicates`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val pxk = coordinator(repo).evaluate()!!
        assertEquals("kosovo_independent", pxk.detectedProfile.id)
        coordinator(repo).markPresented(pxk); coordinator(repo).reject(pxk)

        movedRegion(repo, "al", "tirane", 41.3275, 19.8187, "Europe/Tirane")
        val pal = coordinator(repo).evaluate()!!
        assertEquals("albania_independent", pal.detectedProfile.id)
        coordinator(repo).markPresented(pal); coordinator(repo).reject(pal)

        movedRegion(repo, "mk", "skopje", 41.9981, 21.4254, "Europe/Skopje")
        val pmk = coordinator(repo).evaluate()!!
        assertEquals("north_macedonia_independent", pmk.detectedProfile.id)
        coordinator(repo).markPresented(pmk); coordinator(repo).reject(pmk)

        // Return to original region: decision respected, no duplicate.
        movedRegion(repo, "xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        assertNull("Return to a decided region must not re-propose", coordinator(repo).evaluate())

        // A genuinely new region still proposes.
        movedRegion(repo, "me", "podgorica", 42.4304, 19.2594, "Europe/Podgorica")
        val pme = coordinator(repo).evaluate()
        assertNotNull(pme)
        assertEquals("montenegro_independent", pme!!.detectedProfile.id)
    }

    // G. Location failure and recovery: no proposal from invalid; resolver resumes only after Ready.
    @Test
    fun `G invalid snapshot yields no proposal and resolver resumes only after recovery`() = runBlocking {
        locationPreferences.saveLocationSettings(
            mode = "AUTO", country = "", city = "hajvali", lat = 42.6210, lng = 21.1660,
            timezone = "Europe/Belgrade"
        )
        val repo = repository(); repo.refreshSettings()
        assertFalse(repo.isReady)
        assertNull("No proposal from invalid snapshot", coordinator(repo).evaluate())

        // Recover with a valid fix; resolver resumes only now.
        locationPreferences.saveLocationSettings(
            mode = "AUTO", country = "xk", city = "prishtine", lat = 42.6629, lng = 21.1655,
            timezone = "Europe/Belgrade"
        )
        repo.refreshSettings()
        assertTrue(repo.isReady)
        assertNotNull(coordinator(repo).evaluate())
    }

    // G (permission): revocation keeps a validated Ready snapshot; no crash, no invalid proposal.
    @Test
    fun `G permission revocation keeps Ready and does not fabricate a proposal`() = runBlocking {
        shadowOf(context).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
        )
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        assertTrue(repo.isReady)

        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
        )
        // Validated snapshot retained; readiness (and thus proposal eligibility) unchanged.
        assertTrue(repo.isReady)
        assertNotNull(coordinator(repo).evaluate())
    }

    // Every relevant UNVERIFIED profile: no official label, no activation, no fabrication,
    // no silent replacement, no status change through interaction.
    @Test
    fun `all UNVERIFIED profiles remain unverified and never activate`() = runBlocking {
        val regions = listOf(
            Triple("xk", "prishtine", "Europe/Belgrade") to Pair(42.6629, 21.1655),
            Triple("rs", "presheva", "Europe/Belgrade") to Pair(42.3089, 21.6500),
            Triple("al", "tirane", "Europe/Tirane") to Pair(41.3275, 19.8187),
            Triple("mk", "skopje", "Europe/Skopje") to Pair(41.9981, 21.4254),
            Triple("me", "podgorica", "Europe/Podgorica") to Pair(42.4304, 19.2594),
            Triple("de", "hamburg", "Europe/Berlin") to Pair(53.551, 9.9941)
        )
        for ((triple, coords) in regions) {
            val (cc, city, tz) = triple
            context.regionalProfileConfirmationDataStore.edit { it.clear() }
            seedAuto(cc, city, coords.first, coords.second, tz)
            val repo = repository(); repo.refreshSettings()
            val beforePrayer = context.prayerDataStore.data.first().asMap()
            val beforeMethod = prayerPreferences.preferencesFlow.first().calculationMethod

            val p = coordinator(repo).evaluate()
            assertNotNull("proposal for $cc", p)
            val profile = p!!.detectedProfile
            assertEquals(RegionalProfileVerificationStatus.UNVERIFIED, profile.verificationStatus)
            // No fabricated methodology.
            assertNull(profile.fajrAngle); assertNull(profile.ishaAngle)
            assertNull(profile.asrMadhab); assertNull(profile.imsakOffsetMinutes)

            // Interaction cannot accept nor confer verification.
            assertFalse(coordinator(repo).accept(p))
            assertEquals(RegionalProfileVerificationStatus.UNVERIFIED, profile.verificationStatus)
            assertNull(confirmationManager.stateFlow.first().acceptedProfileId)
            // No silent replacement of the active method / preferences.
            assertEquals(beforeMethod, prayerPreferences.preferencesFlow.first().calculationMethod)
            assertEquals(beforePrayer, context.prayerDataStore.data.first().asMap())
        }
    }

    // Preference invariants: detection + decision never write calculation or location prefs,
    // and never introduce angle/Imsak/correction keys.
    @Test
    fun `preference invariants hold across detection and decision`() = runBlocking {
        seedAuto("xk", "prishtine", 42.6629, 21.1655, "Europe/Belgrade")
        val repo = repository(); repo.refreshSettings()
        val beforePrayer = context.prayerDataStore.data.first().asMap()
        val beforeLocation = context.dataStore.data.first().asMap()
        val beforeSettings = prayerPreferences.preferencesFlow.first()
        val beforeLocSettings = locationPreferences.preferencesFlow.first()

        val p = coordinator(repo).evaluate()!!
        coordinator(repo).markPresented(p)
        coordinator(repo).reject(p)

        assertEquals(beforePrayer, context.prayerDataStore.data.first().asMap())
        assertEquals(beforeLocation, context.dataStore.data.first().asMap())
        assertEquals(beforeSettings, prayerPreferences.preferencesFlow.first())
        assertEquals(beforeLocSettings, locationPreferences.preferencesFlow.first())
        // Only the three existing calculation keys; no angle/Imsak/correction keys introduced.
        assertEquals(
            setOf("calculationMethod", "asrMadhab", "highLatitudeRule"),
            beforePrayer.keys.map { it.name }.toSet()
        )
        assertEquals(beforeLocSettings.locationMode, locationPreferences.preferencesFlow.first().locationMode)
        assertEquals(beforeLocSettings.timezone, locationPreferences.preferencesFlow.first().timezone)
    }
}