package com.takvimi.shqiptaret.model

import kotlinx.serialization.Serializable

@Serializable
data class DatasetManifestFiles(
    val metadata: String = "metadata.json",
    val qibla: String = "qibla.json",
    val prayers: String = "prayers_2026.json"
)

@Serializable
data class DatasetManifest(
    val schemaVersion: Int = 1,
    val cityId: String,
    val year: Int = 2026,
    val source: String = "NamazVakti.com",
    val sourceClassification: String = "ASTRONOMICAL_MWL",
    val timezone: String,
    val calendarDays: Int = 365,
    val files: DatasetManifestFiles = DatasetManifestFiles()
)
