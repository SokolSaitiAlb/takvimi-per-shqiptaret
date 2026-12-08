package com.takvimi.shqiptaret.model

import kotlinx.serialization.Serializable

@Serializable
data class CityMetadata(
    val cityId: String,
    val countryCode: String,
    val country: String,
    val name: String,
    val nativeName: String? = null,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val source: String = "NamazVakti.com",
    val sourceClassification: String = "ASTRONOMICAL_MWL"
)
