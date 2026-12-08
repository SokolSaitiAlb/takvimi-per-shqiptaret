package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.repositories.MosqueRepository
import com.example.data.repositories.MosqueRepositoryImpl
import com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl
import com.takvimi.shqiptaret.data.PrayerRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MosqueDiscoverySkopjeUnitTest {

    private lateinit var context: Context
    private lateinit var prayerRepository: PrayerRepository
    private lateinit var mosqueRepository: MosqueRepository
    private lateinit var mosqueRepositoryImpl: MosqueRepositoryImpl
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prayerRepository = PrayerRepository(context)
        mosqueRepository = MosqueRepository(context)
        mosqueRepositoryImpl = MosqueRepositoryImpl(context, mosqueRepository)
        database = AppDatabase.getDatabase(context)
    }

    @Test
    fun testSkopjeCityMetadataResolvesCorrectly() {
        val meta = prayerRepository.loadCityMetadata("skopje")
        assertNotNull(meta)
        assertEquals("MK", meta.countryCode)
        assertTrue("Name should be Skopje or Shkup", meta.name.equals("Skopje", ignoreCase = true) || meta.name.equals("Shkup", ignoreCase = true))
        assertTrue("Skopje latitude must be near 41.99", abs(meta.latitude - 41.9982) < 0.05)
        assertTrue("Skopje longitude must be near 21.42", abs(meta.longitude - 21.4260) < 0.05)
    }

    @Test
    fun testSkopjeMosquesAssetValidAndContainsKeyMosques() {
        val jsonString = context.assets.open("osm/skopje_mosques.json").bufferedReader().use { it.readText() }
        assertNotNull(jsonString)
        assertTrue(jsonString.isNotBlank())

        val array = JSONArray(jsonString)
        assertTrue("Should contain at least 30 verified Skopje mosques", array.length() >= 30)

        var foundSultanMurat = false
        var foundIsaBeg = false
        var foundMustafaPasha = false

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val name = obj.getString("name")
            val city = obj.getString("city")
            val lat = obj.getDouble("latitude")
            val lon = obj.getDouble("longitude")

            assertEquals("Shkup", city)
            assertTrue("Latitude must be within Skopje valley", lat in 41.90..42.10)
            assertTrue("Longitude must be within Skopje valley", lon in 21.30..21.60)

            if (name.contains("Sulltan Murat", ignoreCase = true)) foundSultanMurat = true
            if (name.contains("Isa Beg", ignoreCase = true)) foundIsaBeg = true
            if (name.contains("Mustaf", ignoreCase = true)) foundMustafaPasha = true
        }

        assertTrue("Must include Xhamia e Sulltan Muratit", foundSultanMurat)
        assertTrue("Must include Xhamia e Isa Begit", foundIsaBeg)
        assertTrue("Must include Xhamia e Mustafa Pashës", foundMustafaPasha)
    }

    @Test
    fun testDatabaseInitializationPopulatesSkopjeMosques() = runBlocking {
        mosqueRepository.initializeDatabaseFromAssets()
        val dao = database.placeDao()
        val totalMosques = dao.getMosqueCount()
        assertTrue("Total mosques count should exceed 1900 with all regions", totalMosques >= 1900)

        val skopjeMosques = dao.getMosquesByCity("Shkup")
        assertTrue("Should have mosques indexed under city 'Shkup'", skopjeMosques.isNotEmpty())
    }

    @Test
    fun testSkopjeProximityCalculation() = runBlocking {
        val skopjeLat = 41.9982
        val skopjeLng = 21.4260

        val nearby = mosqueRepository.getNearbyMosques(
            userLat = skopjeLat,
            userLng = skopjeLng,
            radiusMeters = 5000,
            categoryFilter = "MOSQUE"
        )

        assertFalse("Nearby mosques in Skopje center within 5km must not be empty", nearby.isEmpty())

        val nearest = nearby.first()
        assertTrue("Nearest mosque should be under 2000 meters from center", nearest.distanceMeters < 2000)
        assertTrue(
            "Nearest mosque city should be Shkup or North Macedonia",
            nearest.city.contains("Shkup", ignoreCase = true) || nearest.municipality.contains("Shkup", ignoreCase = true)
        )
    }

    @Test
    fun testNearestMosqueEtaSkopje() = runBlocking {
        val skopjeLat = 41.9982
        val skopjeLng = 21.4260

        val eta = mosqueRepository.getNearestMosqueEta(skopjeLat, skopjeLng)
        assertNotNull("ETA info should be resolved for Skopje", eta)
        assertTrue("Distance should be under 2km", eta!!.distanceMeters < 2000)
        assertTrue("Walking time should be reasonable (< 30 min)", eta.walkingTimeMinutes < 30)
    }

    @Test
    fun testSkopjeSearchReturnsMosques() = runBlocking {
        mosqueRepository.initializeDatabaseFromAssets()
        val dao = database.placeDao()

        val resultsShkup = dao.searchMosques("Shkup")
        assertTrue("Searching 'Shkup' must return mosques", resultsShkup.isNotEmpty())

        val resultsSkopje = dao.searchMosques("Skopje")
        assertTrue("Searching 'Skopje' must return mosques via alias matching", resultsSkopje.isNotEmpty())
    }

    @Test
    fun testNoSyntheticAttributesInRawMosques() = runBlocking {
        mosqueRepository.initializeDatabaseFromAssets()
        val dao = database.placeDao()

        // Mejtep in Decan from kosovo.json has no wheelchair or prayer_facilities in raw JSON
        val decanMosque = dao.getMosqueById("ks_node_8327603911")
        assertNotNull("Mejtep mosque from kosovo.json must be loaded", decanMosque)
        assertNull("Raw dataset lacks wheelchair info; must not synthesize 'yes'", decanMosque!!.wheelchair)
        assertNull("Raw dataset lacks prayer facilities info; must be null", decanMosque.prayer_facilities)
        assertNull("Raw dataset lacks wudu info; must be null", decanMosque.wudu)
        assertNull("Raw dataset lacks female prayer room info; must be null", decanMosque.female_prayer_room)
    }
}
