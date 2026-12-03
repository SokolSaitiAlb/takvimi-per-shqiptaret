package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DatasetScannerTest {

    private lateinit var context: Context
    private lateinit var datasetScanner: DatasetScanner

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        datasetScanner = DatasetScanner(context)
    }

    @Test
    fun `test scanDatasets reads assets`() = runBlocking {
        val datasets = datasetScanner.scanDatasets()
        
        assertTrue(datasets.isNotEmpty())
        
        // Diaspora should be added
        val diaspora = datasets.find { it.countryCode == "diaspore" }
        assertTrue(diaspora != null)
    }
}
