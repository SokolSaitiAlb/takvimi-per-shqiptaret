package com.example.engine.profiles

/**
 * Verification status for a regional prayer configuration profile.
 */
enum class RegionalProfileVerificationStatus {
    VERIFIED,
    APPROXIMATION_ONLY,
    UNVERIFIED,
    UNAVAILABLE
}

/**
 * A neutral regional prayer configuration profile.
 *
 * This model represents a proposed calculation profile only. It does not
 * claim official religious authority and does not bundle external timetable data.
 */
data class RegionalPrayerProfile(
    val id: String,
    val displayName: String,
    val countryCode: String,
    val regionName: String,
    val verificationStatus: RegionalProfileVerificationStatus,
    val fajrAngle: Double? = null,
    val ishaAngle: Double? = null,
    val asrMadhab: String? = null,
    val imsakOffsetMinutes: Int? = null,
    val source: String? = null
)

/**
 * A proposal to change the active regional prayer profile.
 *
 * The proposal is never applied automatically. Explicit user confirmation is required.
 */
data class RegionalProfileProposal(
    val detectedProfile: RegionalPrayerProfile,
    val currentProfileId: String?,
    val requiresConfirmation: Boolean
)

/**
 * Resolver that classifies a location into a regional prayer profile.
 *
 * This resolver does not modify the Prayer Engine and does not apply any
 * calculation parameters automatically.
 */
object RegionalPrayerConfigurationResolver {

    fun classify(
        countryCode: String?,
        locality: String?,
        municipality: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): RegionalPrayerProfile {
        val cc = countryCode?.trim()?.lowercase().orEmpty()
        val loc = locality?.trim()?.lowercase().orEmpty()
        val mun = municipality?.trim()?.lowercase().orEmpty()

        return when {
            cc == "xk" || cc == "kosovo" || cc == "kosova" -> RegionalPrayerProfile(
                id = "kosovo_independent",
                displayName = "Kosovo Independent Astronomical",
                countryCode = "xk",
                regionName = "Kosovo",
                verificationStatus = RegionalProfileVerificationStatus.UNVERIFIED,
                source = "Independent astronomical profile"
            )
            cc == "rs" && (loc.contains("preshev") || mun.contains("preshev")) -> RegionalPrayerProfile(
                id = "presheva_independent",
                displayName = "Presheva Independent Astronomical",
                countryCode = "rs",
                regionName = "Presheva",
                verificationStatus = RegionalProfileVerificationStatus.UNVERIFIED,
                source = "Independent astronomical profile"
            )
            cc == "al" || cc == "albania" -> RegionalPrayerProfile(
                id = "albania_independent",
                displayName = "Albania Independent Astronomical",
                countryCode = "al",
                regionName = "Albania",
                verificationStatus = RegionalProfileVerificationStatus.UNVERIFIED,
                source = "Independent astronomical profile"
            )
            cc == "mk" || cc == "macedonia" -> RegionalPrayerProfile(
                id = "north_macedonia_independent",
                displayName = "North Macedonia Independent Astronomical",
                countryCode = "mk",
                regionName = "North Macedonia",
                verificationStatus = RegionalProfileVerificationStatus.UNVERIFIED,
                source = "Independent astronomical profile"
            )
            cc == "me" || cc == "montenegro" -> RegionalPrayerProfile(
                id = "montenegro_independent",
                displayName = "Montenegro Independent Astronomical",
                countryCode = "me",
                regionName = "Montenegro",
                verificationStatus = RegionalProfileVerificationStatus.UNVERIFIED,
                source = "Independent astronomical profile"
            )
            else -> RegionalPrayerProfile(
                id = "diaspora_independent",
                displayName = "Diaspora Independent Astronomical",
                countryCode = cc.ifBlank { "unknown" },
                regionName = "Diaspora",
                verificationStatus = RegionalProfileVerificationStatus.UNVERIFIED,
                source = "Independent astronomical profile"
            )
        }
    }

    fun propose(
        countryCode: String?,
        locality: String?,
        municipality: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        currentProfileId: String? = null
    ): RegionalProfileProposal {
        val detected = classify(countryCode, locality, municipality, latitude, longitude)
        return RegionalProfileProposal(
            detectedProfile = detected,
            currentProfileId = currentProfileId,
            requiresConfirmation = detected.id != currentProfileId
        )
    }
}
