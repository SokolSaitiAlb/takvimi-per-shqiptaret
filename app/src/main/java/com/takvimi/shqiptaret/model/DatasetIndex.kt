package com.takvimi.shqiptaret.model

import kotlinx.serialization.Serializable

@Serializable
data class DatasetIndex(
    val schemaVersion: Int = 1,
    val datasetVersion: String = "2026.1",
    val generatedAt: String = "2026-08-19T00:00:00Z",
    val cities: List<CityDataset> = emptyList()
)
