package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mosques")
data class MosqueEntity(
    @PrimaryKey val id: String,
    val name: String,
    val city: String,
    val municipality: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val phone: String? = null,
    val website: String? = null,
    val email: String? = null,
    val imam: String? = null,
    val operator: String? = null,
    val osm_id: String? = null,
    val wheelchair: String? = null,
    val opening_hours: String? = null,
    val prayer_facilities: String? = null,
    val wudu: String? = null,
    val female_prayer_room: String? = null,
    val notes: String? = null,
    val category: String = "Mosque", // Mosque, Masjid, Islamic Center, Musalla
    val last_updated: String = ""
)

@Entity(tableName = "favorite_places")
data class FavoritePlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // Mosque, Halal Restaurant, Halal Market, Bookstore
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val customName: String? = null,
    val phoneNumber: String? = null,
    val website: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_places")
data class CachedPlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val distanceMeters: Int = 0,
    val phoneNumber: String? = null,
    val website: String? = null,
    val openingHours: String? = null,
    val operator: String? = null,
    val wheelchair: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_place_searches")
data class RecentSearchEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val query: String,
    val timestamp: Long = System.currentTimeMillis()
)
