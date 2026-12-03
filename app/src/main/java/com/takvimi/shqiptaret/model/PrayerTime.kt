package com.takvimi.shqiptaret.model

import kotlinx.serialization.Serializable

@Serializable
data class PrayerTime(
    val imsak: String? = null,
    val fajr: String,
    val shuruq: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)
