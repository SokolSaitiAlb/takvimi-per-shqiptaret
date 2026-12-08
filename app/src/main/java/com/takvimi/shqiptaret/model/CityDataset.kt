package com.takvimi.shqiptaret.model

import kotlinx.serialization.Serializable

@Serializable
data class CityDataset(
    val id: String,
    val countryCode: String,
    val country: String,
    val name: String,
    val timezone: String,
    val datasetPath: String
)
