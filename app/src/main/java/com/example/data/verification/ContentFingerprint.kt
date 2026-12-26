package com.example.data.verification

import java.security.MessageDigest

/**
 * Content fingerprint calculation for verification identity.
 *
 * Uses SHA-256 over a canonical representation of the content.
 * The canonical representation includes only materially relevant fields.
 */
object ContentFingerprint {

    /**
     * Calculate a SHA-256 fingerprint for a Dhikr item.
     */
    fun forDhikr(id: String, category: String, title: String, arabic: String,
                 transliteration: String, translation: String, count: Int, source: String): String {
        val canonical = "dhikr|$id|$category|$title|$arabic|$transliteration|$translation|$count|$source"
        return sha256(canonical)
    }

    /**
     * Calculate a SHA-256 fingerprint for a Dua item.
     */
    fun forDua(id: String, category: String, title: String, arabic: String,
               transliteration: String, translation: String, source: String): String {
        val canonical = "dua|$id|$category|$title|$arabic|$transliteration|$translation|$source"
        return sha256(canonical)
    }

    /**
     * Calculate a SHA-256 fingerprint for a Hadith item.
     */
    fun forHadith(id: String, category: String, text: String, translation: String,
                  narrator: String, source: String, reference: String): String {
        val canonical = "hadith|$id|$category|$text|$translation|$narrator|$source|$reference"
        return sha256(canonical)
    }

    /**
     * Calculate a SHA-256 fingerprint for a HadithItem.
     */
    fun forHadithItem(id: String, title: String, arabic: String, translation: String,
                      narrator: String, collection: String, book: String, chapter: String,
                      hadithNumber: String): String {
        val canonical = "hadith_item|$id|$title|$arabic|$translation|$narrator|$collection|$book|$chapter|$hadithNumber"
        return sha256(canonical)
    }

    /**
     * Calculate a SHA-256 fingerprint for an Aqidah/Tawhid Quran verse.
     */
    fun forQuranVerse(surah: String, ayahStart: Int, ayahEnd: Int?, arabic: String, translation: String): String {
        val canonical = "quran_verse|$surah|$ayahStart|${ayahEnd ?: ""}|$arabic|$translation"
        return sha256(canonical)
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }
}