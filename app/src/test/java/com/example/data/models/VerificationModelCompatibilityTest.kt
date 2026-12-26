package com.example.data.models

import com.example.data.verification.VerificationScope
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationModelCompatibilityTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun hadithItemDefaultVerificationStatus() {
        val item = HadithItem(id = "test_1", title = "Test", translation = "Test translation")
        assertEquals("NOT_VERIFIED", item.verificationStatus)
        assertNull(item.verificationScope)
        assertNull(item.authenticityTechnicalOrigin)
    }

    @Test
    fun hadithItemSerializationRoundTrip() {
        val item = HadithItem(
            id = "test_2", title = "Test", translation = "Test translation",
            authenticity = "Sahih", verificationStatus = "PENDING_REVIEW",
            verificationScope = "arabic_text:VERIFIED,translation:NOT_REVIEWED"
        )
        val encoded = json.encodeToString(HadithItem.serializer(), item)
        val decoded = json.decodeFromString<HadithItem>(encoded)
        assertEquals("Sahih", decoded.authenticity)
        assertEquals("PENDING_REVIEW", decoded.verificationStatus)
        assertEquals("arabic_text:VERIFIED,translation:NOT_REVIEWED", decoded.verificationScope)
    }

    @Test
    fun hadithItemOldJsonWithoutNewFields() {
        val oldJson = """{"id":"test_3","title":"Test","translation":"Test translation","authenticity":"Sahih"}"""
        val decoded = json.decodeFromString<HadithItem>(oldJson)
        assertEquals("Sahih", decoded.authenticity)
        assertEquals("NOT_VERIFIED", decoded.verificationStatus)
        assertNull(decoded.verificationScope)
        assertNull(decoded.authenticityTechnicalOrigin)
    }

    @Test
    fun dhikrDefaultVerificationStatus() {
        val dhikr = Dhikr(
            id = "test_4", category = "general", title = "Test",
            arabic = "test", transliteration = "test", translation = "test",
            count = 33, source = "test"
        )
        assertEquals("NOT_VERIFIED", dhikr.verificationStatus)
        assertNull(dhikr.verificationScope)
    }

    @Test
    fun aqidahQuranVerseDefaultVerificationStatus() {
        val verse = AqidahQuranVerse(surah = "Al-Fatiha")
        assertEquals("NOT_VERIFIED", verse.verificationStatus)
        assertNull(verse.verificationScope)
    }

    @Test
    fun tawhidQuranVerseDefaultVerificationStatus() {
        val verse = TawhidQuranVerse(surah = "Al-Ikhlas")
        assertEquals("NOT_VERIFIED", verse.verificationStatus)
        assertNull(verse.verificationScope)
    }

    @Test
    fun asmaulHusnaDefaultChanged() {
        val item = AsmaulHusnaHadithItem(collection = "Bukhari", text = "Test")
        assertEquals("", item.authenticity)
        assertEquals("NOT_VERIFIED", item.verificationStatus)
        assertEquals("model_default", item.authenticityTechnicalOrigin)
    }

    @Test
    fun knowledgeHadithNullAuthenticity() {
        val hadith = KnowledgeHadith(id = "test_5", translation = "Test")
        assertNull(hadith.authenticity)
        assertEquals("NOT_VERIFIED", hadith.verificationStatus)
        assertNull(hadith.authenticityTechnicalOrigin)
    }

    @Test
    fun adhkarHadithRefDefault() {
        val ref = AdhkarHadithRef(source = "Bukhari")
        assertEquals("", ref.authenticity)
        assertEquals("NOT_VERIFIED", ref.verificationStatus)
        assertNull(ref.authenticityTechnicalOrigin)
    }

    @Test
    fun verificationScopeRoundTrip() {
        val scope = VerificationScope.fromScopeString("arabic_text:VERIFIED,translation:NOT_REVIEWED")
        assertTrue(scope != null)
        val serialized = scope!!.toScopeString()
        val deserialized = VerificationScope.fromScopeString(serialized)
        assertEquals(scope.dimensions, deserialized!!.dimensions)
    }
}