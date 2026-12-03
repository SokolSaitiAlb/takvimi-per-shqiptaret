package com.example.data.hijri

import com.example.data.database.AppDao
import com.example.data.database.IslamicEventEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class IslamicEventRepository(
    private val appDao: AppDao
) {
    val allEvents: Flow<List<IslamicEventEntity>> = appDao.getAllIslamicEventsFlow()
    val bookmarkedEvents: Flow<List<IslamicEventEntity>> = appDao.getBookmarkedIslamicEventsFlow()

    suspend fun toggleBookmark(eventId: String, isBookmarked: Boolean) {
        appDao.updateEventBookmarkStatus(eventId, isBookmarked)
    }

    suspend fun searchEvents(query: String): List<IslamicEventEntity> {
        return appDao.searchIslamicEvents(query)
    }

    suspend fun initializeDefaultEventsIfEmpty() {
        // Here we could check if DB is empty and insert default events
        // For simplicity, we'll just prepopulate with some core events.
        val defaultEvents = listOf(
            IslamicEventEntity(
                id = "1_muharram",
                name = "1 Muharram",
                hijriMonth = 1,
                hijriDay = 1,
                description = "Viti i Ri Hixhri (Hijri New Year).",
                importanceLevel = 2,
                iconName = "Moon"
            ),
            IslamicEventEntity(
                id = "ashura",
                name = "Dita e Ashures",
                hijriMonth = 1,
                hijriDay = 10,
                description = "Dita e 10-të e Muharremit.",
                importanceLevel = 3,
                iconName = "Star"
            ),
            IslamicEventEntity(
                id = "ramadan_start",
                name = "1 Ramazan",
                hijriMonth = 9,
                hijriDay = 1,
                description = "Fillimi i muajit të bekuar të Ramazanit.",
                importanceLevel = 3,
                iconName = "Crescent"
            ),
            IslamicEventEntity(
                id = "eid_fitr",
                name = "Fitër Bajrami",
                hijriMonth = 10,
                hijriDay = 1,
                description = "Dita e parë e Fitër Bajramit.",
                importanceLevel = 3,
                iconName = "Celebration"
            ),
            IslamicEventEntity(
                id = "arafah",
                name = "Dita e Arafatit",
                hijriMonth = 12,
                hijriDay = 9,
                description = "Dita e 9-të e Dhul Hixhxhes.",
                importanceLevel = 3,
                iconName = "Mountain"
            ),
            IslamicEventEntity(
                id = "eid_adha",
                name = "Kurban Bajrami",
                hijriMonth = 12,
                hijriDay = 10,
                description = "Dita e parë e Kurban Bajramit.",
                importanceLevel = 3,
                iconName = "Gift"
            )
        )
        // Just directly insert, REPLACE strategy will update them.
        appDao.insertIslamicEvents(defaultEvents)
    }
}
