package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale

data class DatasetInfo(
    val countryCode: String,
    val cityCode: String,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val path: String,
    val version: String = "2026",
    val datasetYear: Int = 2026,
    /** IANA zone declared by the dataset metadata. `null` when unknown. */
    val timezone: String? = null,
    /**
     * True when this entry is a deterministic fallback rather than the user's actual
     * city. A fallback must never be presented as the user's location and its
     * coordinates must never be persisted as if they belonged to the user.
     */
    val isFallback: Boolean = false
)

/**
 * Discovers the bundled prayer datasets.
 *
 * The canonical source of truth is `assets/datasets/index.json`, which lists every
 * bundled city with its country code, dataset folder and timezone. The per-city
 * `metadata.json` supplies the coordinates. The same index is used by the canonical
 * prayer repository, so the scanner and the calculation context can never disagree
 * about which cities exist.
 *
 * The assets are laid out as `datasets/<city>/`, not `datasets/<country>/<city>/`.
 */
open class DatasetScanner(private val context: Context) {
    private var cachedDatasets: List<DatasetInfo>? = null

    open suspend fun scanDatasets(): List<DatasetInfo> = withContext(Dispatchers.IO) {
        cachedDatasets?.let { return@withContext it }

        val datasets = mutableListOf<DatasetInfo>()
        val basePath = "datasets"

        try {
            val indexText = context.assets.open("$basePath/index.json").bufferedReader().use { it.readText() }
            val index = JSONObject(indexText)
            val cities = index.optJSONArray("cities") ?: org.json.JSONArray()

            for (position in 0 until cities.length()) {
                val city = cities.optJSONObject(position) ?: continue
                val cityId = city.optString("id").takeIf { it.isNotBlank() } ?: continue
                val datasetFolder = city.optString("datasetPath").takeIf { it.isNotBlank() } ?: cityId
                val datasetPath = "$basePath/$datasetFolder/"

                val metadata = readMetadata(datasetPath)
                val title = metadata?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: city.optString("nativeName").takeIf { it.isNotBlank() }
                    ?: cityId.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

                datasets.add(
                    DatasetInfo(
                        countryCode = metadata?.optString("countryCode")?.lowercase()
                            ?.takeIf { it.isNotBlank() }
                            ?: city.optString("countryCode").lowercase(),
                        cityCode = cityId,
                        title = title,
                        latitude = metadata?.optDouble("latitude", Double.NaN) ?: Double.NaN,
                        longitude = metadata?.optDouble("longitude", Double.NaN) ?: Double.NaN,
                        path = datasetPath,
                        version = metadata?.optString("year", "2026") ?: "2026",
                        datasetYear = metadata?.optInt("datasetYear", 2026) ?: 2026,
                        timezone = metadata?.optString("timezone")?.takeIf { it.isNotBlank() }
                            ?: city.optString("timezone").takeIf { it.isNotBlank() }
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // The diaspora entry is a marker for "no bundled city dataset applies". It is
        // not a city, carries no coordinates and must never be presented as the user's
        // actual location. The 0,0 pair is a sentinel that is never persisted as a
        // location; see DatasetResolver and LocationRepository.
        datasets.add(
            DatasetInfo(
                countryCode = "diaspore",
                cityCode = "diaspore",
                title = "Diasporë",
                latitude = 0.0,
                longitude = 0.0,
                path = "DIASPORA",
                isFallback = true
            )
        )

        cachedDatasets = datasets
        datasets
    }

    private fun readMetadata(datasetPath: String): JSONObject? {
        return try {
            val text = context.assets.open("${datasetPath}metadata.json").bufferedReader().use { it.readText() }
            JSONObject(text)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
