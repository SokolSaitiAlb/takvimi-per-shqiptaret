package com.example.data.models

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAyahReferenceTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun singleAyahIsValid() {
        val ref = QuranAyahReference(5)
        assertTrue(ref.isValid())
        assertEquals("Ajeti 5", ref.toDisplayString())
    }

    @Test
    fun rangeIsValid() {
        val ref = QuranAyahReference(1, 4)
        assertTrue(ref.isValid())
        assertEquals("Ajeti 1-4", ref.toDisplayString())
    }

    @Test
    fun sentinelZeroIsInvalid() {
        val ref = QuranAyahReference(0)
        assertFalse(ref.isValid())
        assertEquals("Ajeti ?", ref.toDisplayString())
    }

    @Test
    fun reversedRangeIsInvalid() {
        val ref = QuranAyahReference(4, 1)
        assertFalse(ref.isValid())
    }

    @Test
    fun zeroEndIsInvalid() {
        val ref = QuranAyahReference(5, 0)
        assertFalse(ref.isValid())
    }

    @Test
    fun serializeSingleAyahAsInt() {
        val ref = QuranAyahReference(183)
        val encoded = json.encodeToString(QuranAyahReference.serializer(), ref)
        assertEquals("183", encoded)
    }

    @Test
    fun serializeRangeAsString() {
        val ref = QuranAyahReference(1, 4)
        val encoded = json.encodeToString(QuranAyahReference.serializer(), ref)
        assertEquals("\"1-4\"", encoded)
    }

    @Test
    fun deserializeInteger() {
        val decoded = json.decodeFromString<QuranAyahReference>("183")
        assertEquals(183, decoded.start)
        assertEquals(null, decoded.end)
    }

    @Test
    fun deserializeStringSingle() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"5\"")
        assertEquals(5, decoded.start)
        assertEquals(null, decoded.end)
    }

    @Test
    fun deserializeStringRange() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"1-4\"")
        assertEquals(1, decoded.start)
        assertEquals(4, decoded.end)
    }

    @Test
    fun defaultReferenceIsInvalid() {
        val defaultRef = QuranAyahReference()
        assertEquals(0, defaultRef.start)
        assertEquals(null, defaultRef.end)
        assertFalse(defaultRef.isValid())
    }

    @Test
    fun explicitNullBehavior() {
        val decoded = json.decodeFromString<QuranAyahReference>("null")
        assertEquals(0, decoded.start)
        assertEquals(null, decoded.end)
    }

    @Test
    fun malformedRange5DashRejects() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"5-\"")
        assertFalse(decoded.isValid())
        assertEquals(0, decoded.start)
    }

    @Test
    fun malformedRangeNegativeRejects() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"-5\"")
        assertFalse(decoded.isValid())
        assertEquals(0, decoded.start)
    }

    @Test
    fun malformedRangeReversedRejects() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"5-3\"")
        assertFalse(decoded.isValid())
        assertEquals(0, decoded.start)
    }

    @Test
    fun malformedRangeMultipleSeparatorsRejects() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"5-3-1\"")
        assertFalse(decoded.isValid())
        assertEquals(0, decoded.start)
    }

    @Test
    fun emptyStringRejects() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"\"")
        assertFalse(decoded.isValid())
        assertEquals(0, decoded.start)
    }

    @Test
    fun invalidTextRejects() {
        val decoded = json.decodeFromString<QuranAyahReference>("\"abc\"")
        assertFalse(decoded.isValid())
        assertEquals(0, decoded.start)
    }

    @Test
    fun negativeIntegerRejects() {
        val decoded = json.decodeFromString<QuranAyahReference>("-1")
        assertFalse(decoded.isValid())
        assertEquals(0, decoded.start)
    }

    @Test
    fun zeroIntegerIsSentinel() {
        val decoded = json.decodeFromString<QuranAyahReference>("0")
        assertEquals(0, decoded.start)
        assertFalse(decoded.isValid())
    }

    @Test
    fun toDisplayStringSingle() {
        assertEquals("Ajeti 5", QuranAyahReference(5).toDisplayString())
    }

    @Test
    fun toDisplayStringRange() {
        assertEquals("Ajeti 1-4", QuranAyahReference(1, 4).toDisplayString())
    }

    @Test
    fun toDisplayStringSentinel() {
        assertEquals("Ajeti ?", QuranAyahReference(0).toDisplayString())
    }

    @Test
    fun toDisplayStringInvalid() {
        assertEquals("Ajeti ?", QuranAyahReference(4, 1).toDisplayString())
    }
}