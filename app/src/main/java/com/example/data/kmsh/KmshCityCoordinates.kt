package com.example.data.kmsh

/**
 * Bundled approximate coordinates for a subset of KMSH supported cities.
 *
 * The KMSH API returns null coordinates, so GPS-based nearest-city resolution uses this table.
 * Cities absent from this table cannot be auto-selected via GPS and require manual selection.
 * Coordinates are approximate and used only for nearest-city selection, never for prayer-time
 * calculation.
 */
object KmshCityCoordinates {
    private val coords: Map<String, Pair<Double, Double>> = mapOf(
        // Albania
        "al-654-tirane-11203" to (41.3275 to 19.8187),
        "al-654-durres-11206" to (41.3233 to 19.4545),
        "al-654-vlore-11210" to (40.4686 to 19.4832),
        "al-654-shkoder-11204" to (42.0683 to 19.5126),
        "al-654-elbasan-11205" to (41.1125 to 20.0822),
        "al-654-fier-11216" to (40.7239 to 19.5561),
        "al-654-korce-11219" to (40.6186 to 20.7808),
        "al-654-berat-11217" to (40.7058 to 19.9522),
        "al-654-gjirokaster-11213" to (40.0758 to 20.1389),
        "al-654-sarande-11212" to (39.8756 to 20.0053),
        "al-654-lushnje-11209" to (40.9422 to 19.7050),
        "al-654-kruje-11215" to (41.5092 to 19.7928),
        "al-654-pogradec-11220" to (40.9025 to 20.6525),
        "al-654-peshkopi-11214" to (41.6850 to 20.4289),
        "al-654-burrel-11221" to (41.6103 to 20.0089),
        "al-654-librazhd-20102" to (41.1844 to 20.3161),
        "al-654-permet-11218" to (40.2339 to 20.3519),
        "al-654-peshkopi-11214" to (41.6850 to 20.4289),
        // Kosovo
        "xk-746-prishtine-15126" to (42.6629 to 21.1655),
        "xk-746-prizren-15127" to (42.2139 to 20.7397),
        "xk-746-peje-15117" to (42.6593 to 20.2883),
        "xk-746-gjakove-15119" to (42.3803 to 20.4308),
        "xk-746-gjilan-16728" to (42.4637 to 21.4694),
        "xk-746-mitrovice-15125" to (42.8914 to 20.8660),
        "xk-746-ferizaj-15123" to (42.3706 to 21.1553),
        "xk-746-gjilan-16728" to (42.4637 to 21.4694),
        // North Macedonia
        "mk-765-shkup-15298" to (41.9973 to 21.4280),
        "mk-765-tetove-15301" to (42.0097 to 20.9716),
        "mk-765-gostivar-15302" to (41.7959 to 20.9083),
        "mk-765-kumanove-15300" to (42.1322 to 21.7144),
        "mk-765-manastir-15299" to (41.0314 to 21.3347),
        "mk-765-oher-15305" to (41.1231 to 20.8016),
        "mk-765-prilep-15307" to (41.3451 to 21.5550),
        "mk-765-strumice-15285" to (41.4378 to 22.6428),
        "mk-765-kercove-15303" to (41.5142 to 21.0094),
        "mk-765-veles-15309" to (41.7156 to 21.7756)
    )

    fun lookup(city: KmshCity): Pair<Double, Double>? = coords[city.key]

    fun hasCoordinates(city: KmshCity): Boolean = coords.containsKey(city.key)
}