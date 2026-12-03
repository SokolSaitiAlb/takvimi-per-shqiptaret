package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.Dua
import com.example.data.repository.AssetRepository
import com.example.data.repository.DuaRepositoryImpl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DuaModuleUnitTest {

    private lateinit var context: Context
    private lateinit var assetRepository: AssetRepository
    private lateinit var duaRepository: DuaRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val preferencesManager = com.example.data.preferences.LocationPreferencesManager(context)
        val datasetResolver = com.example.data.repository.DatasetResolver(context)
        val locationRepository = com.example.data.repository.LocationRepository(context, preferencesManager, datasetResolver)
        assetRepository = AssetRepository(context, locationRepository)
        duaRepository = DuaRepositoryImpl(assetRepository)
    }

    @Test
    fun testHasbunallahuDua_ExistsAndAllTextFieldsAreNonEmpty() {
        val duas = assetRepository.getDuas()
        assertTrue("Dua list should not be empty", duas.isNotEmpty())

        val dua = duas.find { it.title.contains("Hasbunallahu") }
        assertNotNull("Hasbunallahu Dua should exist in the dataset", dua)

        dua?.let {
            assertEquals("Hasbunallahu – Na mjafton Allahu", it.title)
            
            // 1. Arabic text must be non-empty and match
            assertTrue("Arabic text must not be empty or blank", it.arabic.isNotBlank())
            assertEquals("حَسْبُنَا اللَّهُ سَيُؤْتِينَا اللَّهُ مِنْ فَضْلِهِ وَرَسُولُهُ إِنَّا إِلَى اللَّهِ رَاغِبُونَ", it.arabic)

            // 2. Transliteration must be non-empty and match
            assertTrue("Transliteration must not be empty or blank", it.transliteration.isNotBlank())
            assertEquals("Hasbunall-llahu, seju'tinall-llahu min fadlihi ue resuluhu, innā ilallāhi rāghibūn.", it.transliteration)

            // 3. Translation must be non-empty and match
            assertTrue("Albanian translation must not be empty or blank", it.translation.isNotBlank())
            assertEquals(
                "Na mjafton Allahu. Allahu do të na japë nga mirësia e Tij, e po ashtu edhe i Dërguari i Tij. Me të vërtetë, ne vetëm tek Allahu i drejtojmë shpresat tona.",
                it.translation
            )

            // Category and source verification
            assertEquals("hope_trust", it.category)
            assertTrue("Source should not be blank", it.source.isNotBlank())
        }
    }

    @Test
    fun testHasbunallahuDua_IsSearchableAndFilterable() {
        // Search by title
        val titleSearchResult = duaRepository.searchDuas("Hasbunallahu")
        assertTrue(titleSearchResult.any { it.title.contains("Hasbunallahu") })

        // Search by translation snippet
        val translationSearchResult = duaRepository.searchDuas("mirësia e Tij")
        assertTrue(translationSearchResult.any { it.title.contains("Hasbunallahu") })

        // Search by transliteration snippet
        val transliterationSearchResult = duaRepository.searchDuas("fadlihi")
        assertTrue(transliterationSearchResult.any { it.title.contains("Hasbunallahu") })

        // Category filter by ID
        val categoryResultsById = duaRepository.getDuasByCategory("hope_trust")
        assertTrue(categoryResultsById.any { it.title.contains("Hasbunallahu") })

        // Category filter by Albanian title
        val categoryResultsByName = duaRepository.getDuasByCategory("Shpresë & Mbështetje")
        assertTrue(categoryResultsByName.any { it.title.contains("Hasbunallahu") })
    }
}
