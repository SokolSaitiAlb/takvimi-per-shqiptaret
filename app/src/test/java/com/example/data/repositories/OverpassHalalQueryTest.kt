package com.example.data.repositories

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OverpassHalalQueryTest {
    private val repository = OverpassRepositoryImpl()

    @Test
    fun halalFilterQueriesOnlyHalalTaggedPlaces() {
        val query = repository.buildRadiusQuery(42.6629, 21.1655, 20000, "HALAL")

        assertTrue(query.contains("diet:halal"))
        assertTrue(query.contains("\"halal\"=\"yes\""))
        assertTrue(query.contains("cuisine"))
        assertFalse(query.contains("\"building\"=\"mosque\""))
    }

    @Test
    fun mosqueFilterDoesNotMixInHalalBusinesses() {
        val query = repository.buildRadiusQuery(42.6629, 21.1655, 20000, "MOSQUE")

        assertTrue(query.contains("\"building\"=\"mosque\""))
        assertFalse(query.contains("diet:halal"))
        assertFalse(query.contains("cuisine"))
    }

    @Test
    fun allFilterIncludesBothMosquesAndHalalPlaces() {
        val query = repository.buildRadiusQuery(42.6629, 21.1655, 20000, "ALL")

        assertTrue(query.contains("\"building\"=\"mosque\""))
        assertTrue(query.contains("diet:halal"))
    }

    @Test
    fun invalidCoordinatesAndRadiusAreRejectedBeforeBuildingQuery() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            repository.buildRadiusQuery(91.0, 21.0, 20000, "HALAL")
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            repository.buildRadiusQuery(42.0, 21.0, 50, "HALAL")
        }
    }

    @Test
    fun halalButcherTagsProduceSpecificCategory() {
        val tags = JSONObject()
            .put("diet:halal", "yes")
            .put("shop", "butcher")

        assertTrue(repository.classifyPlaceCategory(tags, "HALAL") == "Halal Butcher")
    }

    @Test
    fun halalRestaurantTagsProduceRestaurantCategory() {
        val tags = JSONObject()
            .put("cuisine", "turkish;halal")
            .put("amenity", "restaurant")

        assertTrue(repository.classifyPlaceCategory(tags, "ALL") == "Halal Restaurant")
    }
}
