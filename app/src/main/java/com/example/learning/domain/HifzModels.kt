package com.example.learning.domain

import kotlinx.serialization.Serializable

enum class HifzStatus {
    NOT_STARTED,
    LEARNING,
    MEMORIZED,
    NEEDS_REVISION
}

@Serializable
data class HifzSession(
    val id: String,
    val surahNumber: Int,
    val startAyah: Int,
    val endAyah: Int,
    val status: HifzStatus = HifzStatus.NOT_STARTED,
    val selfAssessment: String? = null,
    val nextReviewEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val schemaVersion: Int = CURRENT_HIFZ_SCHEMA_VERSION
) {
    companion object {
        const val CURRENT_HIFZ_SCHEMA_VERSION = 1
    }
}
