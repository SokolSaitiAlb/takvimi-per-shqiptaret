package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DatasetResolverTest {

    private lateinit var context: Context
    private lateinit var datasetScanner: FakeDatasetScanner
    private lateinit var datasetResolver: DatasetResolver

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        datasetScanner = FakeDatasetScanner(context)
        datasetResolver = DatasetResolver(context, datasetScanner)
    }

    @Test
    fun `test resolveDataset matches specific city`() = runBlocking {
        val dataset = datasetResolver.resolveDataset("kosove", "prishtine")
        assertNotNull(dataset)
        assertEquals("prishtine", dataset.cityCode)
    }
    
    @Test
    fun `test resolveDataset matches fallback aliases`() = runBlocking {
        val dataset = datasetResolver.resolveDataset("Macedonia", "Skopje")
        assertNotNull(dataset)
        assertEquals("shkup", dataset.cityCode)
    }
    
    @Test
    fun `test resolveDatasetPath unknown country uses the diaspora marker`() = runBlocking {
        // P3.6D: an unrecognized country is never silently mapped to Kosovo. It resolves
        // to the explicitly identified diaspora marker instead.
        val datasetPath = datasetResolver.resolveDatasetPath("unknown", "unknown")
        assertEquals("DIASPORA", datasetPath)
    }

    @Test
    fun `test unknown country is marked as a fallback`() = runBlocking {
        val match = datasetResolver.resolveDatasetMatch("unknown", "unknown")
        assertEquals(DatasetMatchKind.DIASPORA, match.kind)
        assertTrue(match.isFallback)
        assertEquals("DIASPORA", match.dataset.path)
    }
}
