package com.example.data.repository

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupPrivacyPolicyTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun legacyLocationFieldsAreRemovedRecursively() {
        val legacy = """
            {
              "bookmarks": [{"id": 1, "title": "Saved", "latitude": 42.6, "longitude": 21.1}],
              "prayer_preferences": {"calculation_method": "MWL", "asr_method": "HANAFI"},
              "location": {"city": "Prishtina", "country": "xk", "timezone": "Europe/Belgrade"},
              "nested": [{"gps_lat": 42.6, "gps_lng": 21.1, "label": "private"}],
              "selected_profile_id": "regional-profile"
            }
        """.trimIndent()

        val sanitized = JsonBackupPrivacyPolicy.sanitizePayload(legacy)
        val element = json.parseToJsonElement(sanitized)
        val encoded = json.encodeToString(kotlinx.serialization.json.JsonElement.serializer(), element)

        listOf(
            "latitude", "longitude", "gps_lat", "gps_lng", "location",
            "city", "country", "timezone", "selected_profile_id"
        ).forEach { key -> assertFalse("Sensitive key leaked: $key", encoded.contains("\"$key\"")) }

        assertTrue(encoded.contains("prayer_preferences"))
        assertTrue(encoded.contains("calculation_method"))
        assertTrue(encoded.contains("HANAFI"))
        assertTrue(encoded.contains("\"label\":\"private\""))
    }

    @Test
    fun safePayloadRemainsUnchangedSemantically() {
        val safe = """{"prayer_preferences":{"calculation_method":"MWL"},"bookmarks":[]}"""
        val before = json.parseToJsonElement(safe)
        val after = json.parseToJsonElement(JsonBackupPrivacyPolicy.sanitizePayload(safe))
        assertEquals(before, after)
    }

    @Test
    fun malformedLegacyPayloadIsRejected() {
        try {
            JsonBackupPrivacyPolicy.sanitizePayload("{not-json")
            throw AssertionError("Malformed JSON must be rejected")
        } catch (_: kotlinx.serialization.SerializationException) {
            // Expected: caller must not continue with an invalid legacy payload.
        }
    }
}
