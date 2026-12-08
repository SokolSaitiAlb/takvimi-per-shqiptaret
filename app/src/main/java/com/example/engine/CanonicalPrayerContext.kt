package com.example.engine

import com.example.data.preferences.LocationSettings
import com.example.engine.profiles.KosovoRegionalPrayerProfile
import com.example.engine.profiles.KosovoRegionalProfileResolver
import com.takvimi.shqiptaret.model.CityMetadata
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Identifies which existing location input supplied the authoritative context.
 */
enum class CanonicalLocationSource {
    /** Live GPS / automatic location. */
    LIVE_LOCATION,

    /** A manually selected regional profile with explicit profile identity. */
    MANUAL_PROFILE,

    /** A city supplied by the canonical dataset index (coordinates and timezone from metadata). */
    DATASET_CITY,

    /** An explicitly requested city (Offline screen), independent of the active location settings. */
    EXPLICIT_CITY,

    /** Manual coordinates that are not backed by a dataset city or a selected regional profile. */
    MANUAL_COORDINATES
}

/**
 * One coherent location/profile context for an astronomical calculation.
 *
 * Every field originates from the same source decision. A regional profile may
 * describe the context, but it never changes coordinates, timezone, or minute
 * offsets on its own.
 */
data class CanonicalPrayerContext(
    val latitude: Double,
    val longitude: Double,
    val timezone: ZoneId,
    val countryCode: String,
    val locality: String,
    val municipality: String,
    val selectedProfileId: String?,
    val locationSource: CanonicalLocationSource,
    val regionalProfile: KosovoRegionalPrayerProfile?
) {
    /** Resolved profile identity, whether explicitly selected or derived from city metadata. */
    val resolvedProfileId: String? get() = regionalProfile?.profileId
}

/**
 * Resolves the authoritative location/profile context from existing persisted inputs.
 *
 * Source precedence for ordinary (Home / notification / widget) calculations:
 * 1. LIVE_LOCATION when location mode is AUTO or AUTOMATIC. Uses the persisted live
 *    coordinates and ignores any stale explicit profile id.
 * 2. MANUAL_PROFILE when an explicit profile id is present and its reference coordinates
 *    match the persisted manual coordinates. Uses the profile's timezone.
 * 3. DATASET_CITY when the persisted country/city resolves to dataset metadata. Uses the
 *    complete metadata record, never a mixture of settings and metadata.
 * 4. MANUAL_COORDINATES otherwise. Uses the persisted manual coordinates/timezone.
 *
 * Offline calculations use [fromExplicitCity] and always use that city's metadata.
 *
 * A stale profile id from a different city is never combined with other coordinates.
 * Derived profiles must also be geographically coherent with the context coordinates.
 */
object CanonicalPrayerContextResolver {

    /** Exact-enough match for a manually selected profile, whose coordinates are copied verbatim. */
    const val PROFILE_COORDINATE_TOLERANCE_DEGREES = 0.02

    /** Maximum distance for a profile derived from a locality/municipality or nearby GPS point. */
    const val DERIVED_PROFILE_MAX_DISTANCE_DEGREES = 0.50

    private const val KOSOVO_MIN_LATITUDE = 41.85
    private const val KOSOVO_MAX_LATITUDE = 43.30
    private const val KOSOVO_MIN_LONGITUDE = 20.00
    private const val KOSOVO_MAX_LONGITUDE = 21.85

    fun fromSettings(
        settings: LocationSettings,
        datasetMetadata: CityMetadata? = null
    ): CanonicalPrayerContext {
        if (settings.isLiveLocation) {
            val profile = resolveDerivedProfile(
                countryCode = settings.country,
                locality = settings.locality ?: settings.city,
                municipality = settings.municipality,
                latitude = settings.latitude,
                longitude = settings.longitude
            )
            return CanonicalPrayerContext(
                latitude = settings.latitude,
                longitude = settings.longitude,
                timezone = parseZone(settings.timezone, profile?.timezone, settings.country),
                countryCode = normalizeCountryCode(settings.country),
                locality = settings.locality?.takeIf { it.isNotBlank() } ?: settings.city,
                municipality = settings.municipality?.takeIf { it.isNotBlank() } ?: settings.city,
                selectedProfileId = null,
                locationSource = CanonicalLocationSource.LIVE_LOCATION,
                regionalProfile = profile
            )
        }

        val explicitProfile = settings.selectedProfileId
            ?.takeIf { it.isNotBlank() }
            ?.let { profileId ->
                KosovoRegionalPrayerProfile.ALL_PROFILES.firstOrNull {
                    it.profileId.equals(profileId.trim(), ignoreCase = true)
                }
            }

        val explicitProfileMatchesCoordinates = explicitProfile != null &&
            coordinatesMatch(
                settings.latitude,
                settings.longitude,
                explicitProfile.latitude,
                explicitProfile.longitude
            )

        if (explicitProfile != null && explicitProfileMatchesCoordinates) {
            return CanonicalPrayerContext(
                latitude = settings.latitude,
                longitude = settings.longitude,
                timezone = parseZone(explicitProfile.timezone, settings.timezone, explicitProfile.countryCode),
                countryCode = normalizeCountryCode(settings.country).ifBlank { explicitProfile.countryCode },
                locality = settings.locality?.takeIf { it.isNotBlank() } ?: explicitProfile.locality,
                municipality = settings.municipality?.takeIf { it.isNotBlank() } ?: explicitProfile.municipality,
                selectedProfileId = explicitProfile.profileId,
                locationSource = CanonicalLocationSource.MANUAL_PROFILE,
                regionalProfile = explicitProfile
            )
        }

        if (datasetMetadata != null) {
            val profile = resolveDerivedProfile(
                countryCode = datasetMetadata.countryCode,
                locality = datasetMetadata.name,
                municipality = datasetMetadata.name,
                latitude = datasetMetadata.latitude,
                longitude = datasetMetadata.longitude
            )
            return CanonicalPrayerContext(
                latitude = datasetMetadata.latitude,
                longitude = datasetMetadata.longitude,
                timezone = parseZone(datasetMetadata.timezone, null, datasetMetadata.countryCode),
                countryCode = normalizeCountryCode(datasetMetadata.countryCode),
                locality = datasetMetadata.nativeName?.takeIf { it.isNotBlank() } ?: datasetMetadata.name,
                municipality = datasetMetadata.name,
                selectedProfileId = null,
                locationSource = CanonicalLocationSource.DATASET_CITY,
                regionalProfile = profile
            )
        }

        val profile = resolveDerivedProfile(
            countryCode = settings.country,
            locality = settings.locality ?: settings.city,
            municipality = settings.municipality,
            latitude = settings.latitude,
            longitude = settings.longitude
        )
        return CanonicalPrayerContext(
            latitude = settings.latitude,
            longitude = settings.longitude,
            timezone = parseZone(settings.timezone, profile?.timezone, settings.country),
            countryCode = normalizeCountryCode(settings.country),
            locality = settings.locality?.takeIf { it.isNotBlank() } ?: settings.city,
            municipality = settings.municipality?.takeIf { it.isNotBlank() } ?: settings.city,
            selectedProfileId = null,
            locationSource = CanonicalLocationSource.MANUAL_COORDINATES,
            regionalProfile = profile
        )
    }

    fun fromExplicitCity(metadata: CityMetadata): CanonicalPrayerContext {
        val profile = resolveDerivedProfile(
            countryCode = metadata.countryCode,
            locality = metadata.name,
            municipality = metadata.name,
            latitude = metadata.latitude,
            longitude = metadata.longitude
        )
        return CanonicalPrayerContext(
            latitude = metadata.latitude,
            longitude = metadata.longitude,
            timezone = parseZone(metadata.timezone, null, metadata.countryCode),
            countryCode = normalizeCountryCode(metadata.countryCode),
            locality = metadata.nativeName?.takeIf { it.isNotBlank() } ?: metadata.name,
            municipality = metadata.name,
            selectedProfileId = null,
            locationSource = CanonicalLocationSource.EXPLICIT_CITY,
            regionalProfile = profile
        )
    }

    private fun resolveDerivedProfile(
        countryCode: String?,
        locality: String?,
        municipality: String?,
        latitude: Double,
        longitude: Double
    ): KosovoRegionalPrayerProfile? {
        val profile = KosovoRegionalProfileResolver.resolve(
            countryCode = countryCode,
            locality = locality,
            municipality = municipality,
            profileId = null,
            latitude = latitude,
            longitude = longitude
        ) ?: return null

        return profile.takeIf { isProfileCoherentWithCoordinates(it, latitude, longitude) }
    }

    private fun isProfileCoherentWithCoordinates(
        profile: KosovoRegionalPrayerProfile,
        latitude: Double,
        longitude: Double
    ): Boolean {
        if (profile.profileId == "kosovo_default") {
            return latitude in KOSOVO_MIN_LATITUDE..KOSOVO_MAX_LATITUDE &&
                longitude in KOSOVO_MIN_LONGITUDE..KOSOVO_MAX_LONGITUDE
        }

        val meanLatitudeRadians = Math.toRadians((profile.latitude + latitude) / 2.0)
        val latitudeDelta = profile.latitude - latitude
        val longitudeDelta = (profile.longitude - longitude) * cos(meanLatitudeRadians)
        return sqrt(latitudeDelta * latitudeDelta + longitudeDelta * longitudeDelta) <=
            DERIVED_PROFILE_MAX_DISTANCE_DEGREES
    }

    private fun coordinatesMatch(
        latitude: Double,
        longitude: Double,
        profileLatitude: Double,
        profileLongitude: Double
    ): Boolean {
        return kotlin.math.abs(latitude - profileLatitude) <= PROFILE_COORDINATE_TOLERANCE_DEGREES &&
            kotlin.math.abs(longitude - profileLongitude) <= PROFILE_COORDINATE_TOLERANCE_DEGREES
    }

    private fun normalizeCountryCode(countryCode: String?): String {
        return countryCode?.trim()?.lowercase().orEmpty()
    }

    private fun parseZone(
        primary: String?,
        secondary: String?,
        countryCode: String?
    ): ZoneId {
        val candidates = listOfNotNull(
            primary?.takeIf { it.isNotBlank() },
            secondary?.takeIf { it.isNotBlank() },
            defaultZoneForCountry(countryCode)
        )
        for (candidate in candidates) {
            try {
                return ZoneId.of(candidate)
            } catch (_: Exception) {
                // Try the next coherent fallback.
            }
        }
        return ZoneId.of("Europe/Belgrade")
    }

    private fun defaultZoneForCountry(countryCode: String?): String {
        return when (normalizeCountryCode(countryCode)) {
            "al" -> "Europe/Tirane"
            "mk" -> "Europe/Skopje"
            "me" -> "Europe/Podgorica"
            "de" -> "Europe/Berlin"
            "rs", "xk" -> "Europe/Belgrade"
            "gb" -> "Europe/London"
            else -> "Europe/Belgrade"
        }
    }
}
