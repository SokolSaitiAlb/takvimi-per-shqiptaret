package com.example.data.repository

object CityAliasResolver {

    /**
     * Normalizes a country name or ISO code to the short code used by the datasets.
     *
     * Returns `null` when the country is not recognized. Callers that must never guess
     * a country (the GPS timezone/dataset path) use this method; [normalizeCountry]
     * keeps the historical Kosovo default for the legacy UI paths.
     */
    fun normalizeCountryOrNull(countryName: String): String? {
        val c = countryName.trim().lowercase()
        if (c.isEmpty()) return null
        // A two-letter value is an ISO 3166-1 alpha-2 code. Whether a dataset exists for
        // it is decided by the caller, never by assuming Kosovo.
        if (c.length == 2) return c
        return when {
            c.contains("kosov") -> "xk"
            c.contains("alban") || c.contains("shqip") -> "al"
            c.contains("macedon") || c.contains("makedon") || c.contains("maqedon") -> "mk"
            c.contains("serb") || c.contains("srbij") || c.contains("srb") -> "rs"
            c.contains("lugin") -> "rs"
            c.contains("monteneg") || c.contains("mali i zi") || c.contains("crna gora") -> "me"
            c.contains("german") || c.contains("deutsch") || c.contains("gjerman") -> "de"
            c.contains("united kingdom") || c.contains("england") || c.contains("britain") ||
                c.contains("anglez") -> "gb"
            c.contains("united states") || c.contains("america") || c.contains("shba") -> "us"
            c.contains("switzer") || c.contains("zvic") || c.contains("schweiz") ||
                c.contains("suisse") -> "ch"
            c.contains("diaspora") || c.contains("diasporë") -> "diaspore"
            else -> null
        }
    }

    fun normalizeCountry(countryName: String): String {
        return normalizeCountryOrNull(countryName) ?: "xk"
    }

    fun normalizeCity(cityName: String): String {
        val c = cityName.lowercase()
        return when {
            c.contains("prishtin") || c.contains("pristina") -> "prishtine"
            c.contains("tiran") -> "tirane"
            c.contains("shkup") || c.contains("skopje") -> "shkup"
            c.contains("preshev") || c.contains("presevo") -> "presheve"
            c.contains("beograd") || c.contains("belgrade") -> "beograd"
            c.contains("novi pazar") || c.contains("novipazar") || c.contains("pazari i ri") -> "novipazar"
            c.contains("podgoric") -> "podgorice"
            c.contains("diaspora") || c.contains("diasporë") -> "diaspore"
            else -> c.replace(" ", "")
        }
    }
}
