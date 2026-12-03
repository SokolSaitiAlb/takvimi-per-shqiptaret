package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastActiveAt: Long = System.currentTimeMillis(),
    val activeAvatarFrameId: String? = null,
    val activeProfileBackgroundId: String? = null,
    val activeThemeId: String? = null,
    val activeBadgeId: String? = null
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "uid" to uid,
            "displayName" to displayName,
            "email" to email,
            "photoUrl" to photoUrl,
            "createdAt" to createdAt,
            "lastActiveAt" to lastActiveAt,
            "activeAvatarFrameId" to activeAvatarFrameId,
            "activeProfileBackgroundId" to activeProfileBackgroundId,
            "activeThemeId" to activeThemeId,
            "activeBadgeId" to activeBadgeId
        ).filterValues { it != null }
    }

    companion object {
        fun fromMap(map: Map<String, Any>): UserProfile {
            return UserProfile(
                uid = map["uid"] as? String ?: "",
                displayName = map["displayName"] as? String ?: "",
                email = map["email"] as? String ?: "",
                photoUrl = map["photoUrl"] as? String ?: "",
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                lastActiveAt = (map["lastActiveAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                activeAvatarFrameId = map["activeAvatarFrameId"] as? String,
                activeProfileBackgroundId = map["activeProfileBackgroundId"] as? String,
                activeThemeId = map["activeThemeId"] as? String,
                activeBadgeId = map["activeBadgeId"] as? String
            )
        }
    }
}
