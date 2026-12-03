package com.example.data.repository

import com.example.data.models.LibraryArticleMetadata

class RecommendationRepository(private val libraryRepository: LibraryRepository) {
    
    fun getRecommendations(): List<LibraryArticleMetadata> {
        val recommended = mutableListOf<LibraryArticleMetadata>()
        
        // Fetch recommendations from various categories
        val tawhid = libraryRepository.getArticlesInCategory("tawhid")
        if (tawhid.isNotEmpty()) recommended.add(tawhid.first())

        val worships = libraryRepository.getArticlesInCategory("adhurimet")
        if (worships.isNotEmpty()) recommended.add(worships.first())

        val events = libraryRepository.getArticlesInCategory("events")
        if (events.isNotEmpty()) recommended.add(events.first())

        val prophets = libraryRepository.getArticlesInCategory("prophets")
        if (prophets.isNotEmpty()) recommended.add(prophets.first())

        val companions = libraryRepository.getArticlesInCategory("companions")
        if (companions.isNotEmpty()) recommended.add(companions.first())

        val history = libraryRepository.getArticlesInCategory("history")
        if (history.isNotEmpty()) recommended.add(history.first())

        val aqidah = libraryRepository.getArticlesInCategory("aqidah")
        if (aqidah.isNotEmpty()) recommended.add(aqidah.first())

        val fiqh = libraryRepository.getArticlesInCategory("fiqh")
        if (fiqh.isNotEmpty()) recommended.add(fiqh.first())

        val allahNames = libraryRepository.getArticlesInCategory("allah_names")
        if (allahNames.isNotEmpty()) recommended.add(allahNames.first())

        return recommended
    }
}
