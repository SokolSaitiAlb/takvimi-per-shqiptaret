package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "verification_history",
    indices = [
        androidx.room.Index(value = ["contentId"]),
        androidx.room.Index(value = ["contentType"]),
        androidx.room.Index(value = ["timestamp"]),
        androidx.room.Index(value = ["idempotencyKey"], unique = true)
    ]
)
data class VerificationHistoryEntity(
    @PrimaryKey val eventId: String, // UUID
    val contentId: String,
    val contentType: String,
    val contentRevision: Int,
    val contentHash: String,
    val fromStatus: String,
    val toStatus: String,
    val timestamp: Long,
    val reviewerRole: String,
    val verificationScope: String?, // comma-separated dimension:state pairs
    val evidenceRefs: String?, // comma-separated references
    val reason: String?,
    val transitionId: String,
    val isHumanGenerated: Boolean,
    val supersedesEventId: String?,
    val idempotencyKey: String? = null
)