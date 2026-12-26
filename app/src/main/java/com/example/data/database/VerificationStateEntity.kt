package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "verification_state",
    indices = [
        androidx.room.Index(value = ["contentType"]),
        androidx.room.Index(value = ["verificationStatus"])
    ]
)
data class VerificationStateEntity(
    @PrimaryKey val contentKey: String, // composite: contentType:contentId
    val contentType: String,
    val contentId: String,
    val contentRevision: Int,
    val contentHash: String,
    val verificationStatus: String,
    val verificationScope: String?, // comma-separated dimension:state pairs
    val authenticityTechnicalOrigin: String?,
    val latestEventId: String?,
    val lastStateChangeTimestamp: Long,
    val reviewerRole: String?
)