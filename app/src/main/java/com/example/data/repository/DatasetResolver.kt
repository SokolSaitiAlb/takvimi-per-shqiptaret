package com.example.data.repository

import android.content.Context

/**
 * How a dataset was matched to a requested country/city pair.
 *
 * The distinction is user-visible policy: only [EXACT] and [ALIAS] describe a real,
 * bundled city. [COUNTRY_FALLBACK] and [DIASPORA] are deterministic fallbacks and must
 * never be presented as the user's actual city.
 */
enum class DatasetMatchKind {
    /** Country and city matched a bundled dataset directly. */
    EXACT,

    /** Country and city matched through a documented alias. */
    ALIAS,

    /** The country is bundled but the city is not: a real city of that country is used as fallback. */
    COUNTRY_FALLBACK,

    /** No bundled dataset applies. The diaspora marker is returned. */
    DIASPORA
}

data class DatasetMatch(
    val dataset: DatasetInfo,
    val kind: DatasetMatchKind
) {
    val isFallback: Boolean
        get() = kind == DatasetMatchKind.COUNTRY_FALLBACK || kind == DatasetMatchKind.DIASPORA
}

/**
 * Resolves a requested country/city pair to a bundled dataset.
 *
 * Deterministic precedence (documented in docs/PRAYER_CALCULATION_SPEC.md):
 * 1. exact country + city id;
 * 2. country + documented city alias;
 * 3. first bundled city of the requested country (marked fallback);
 * 4. the diaspora marker (marked fallback).
 *
 * A fallback never invents coordinates or a timezone: live-location prayer times come
 * from the GPS coordinates and the resolved IANA zone, never from a fallback dataset.
 */
class DatasetResolver(
    private val context: Context,
    val datasetScanner: DatasetScanner = DatasetScanner(context)
) {

    companion object {
        /**
         * Documented aliases from the normalized spellings used by the app to the city
         * ids of the bundled datasets. The app has historically used several spellings
         * (Prishtinë/Prishtina, Shkup/Skopje, Podgoricë/Katun).
         */
        private val CITY_ALIASES = mapOf(
            "prishtine" to "prishtina",
            "pristina" to "prishtina",
            "prishtina" to "prishtina",
            "shkup" to "skopje",
            "skopje" to "skopje",
            "podgorice" to "katun",
            "podgorica" to "katun",
            "katun" to "katun"
        )

        const val DIASPORA_CITY = "diaspore"
    }

    suspend fun resolveDatasetMatch(country: String, city: String): DatasetMatch {
        val datasets = datasetScanner.scanDatasets()
        val diaspora = datasets.firstOrNull { it.countryCode == "diaspore" }
            ?: DatasetInfo(
                countryCode = "diaspore",
                cityCode = DIASPORA_CITY,
                title = "Diasporë",
                latitude = 0.0,
                longitude = 0.0,
                path = "DIASPORA",
                isFallback = true
            )

        // Never guess a country. An unrecognized country (for example a diaspora country
        // without a bundled dataset) resolves to the diaspora marker, not to Kosovo.
        val normCountry = CityAliasResolver.normalizeCountryOrNull(country)
            ?: return DatasetMatch(diaspora, DatasetMatchKind.DIASPORA)
        val requestedCity = city.trim().lowercase()
        val normCity = CityAliasResolver.normalizeCity(city)
        val canonicalCity = CITY_ALIASES[normCity] ?: CITY_ALIASES[requestedCity]

        if (normCountry == "diaspore") {
            return DatasetMatch(diaspora, DatasetMatchKind.DIASPORA)
        }

        // 1. Exact country + city id.
        datasets.firstOrNull {
            it.countryCode == normCountry && it.cityCode.equals(requestedCity, ignoreCase = true)
        }?.let { return DatasetMatch(it, DatasetMatchKind.EXACT) }

        // 2. Country + documented alias.
        val cityCandidates = listOfNotNull(normCity, canonicalCity).distinct()
        for (candidate in cityCandidates) {
            datasets.firstOrNull {
                it.countryCode == normCountry && it.cityCode.equals(candidate, ignoreCase = true)
            }?.let { return DatasetMatch(it, DatasetMatchKind.ALIAS) }
        }

        // 3. Deterministic country fallback: the first bundled city of that country.
        //    The result is marked as a fallback, so it is never shown as the user's city.
        datasets.firstOrNull { it.countryCode == normCountry }?.let {
            return DatasetMatch(it.copy(isFallback = true), DatasetMatchKind.COUNTRY_FALLBACK)
        }

        // 4. No bundled dataset applies.
        return DatasetMatch(diaspora, DatasetMatchKind.DIASPORA)
    }

    suspend fun resolveDataset(country: String, city: String): DatasetInfo =
        resolveDatasetMatch(country, city).dataset

    /**
     * Resolves the dataset path given a country and city. Suspending: the canonical
     * scanner reads assets on `Dispatchers.IO`, so callers must never block the main
     * thread waiting for it.
     */
    suspend fun resolveDatasetPath(country: String, city: String): String {
        val ds = resolveDataset(country, city)
        return if (ds.path == "DIASPORA") "DIASPORA" else ds.path
    }
}
