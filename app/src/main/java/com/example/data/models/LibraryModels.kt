package com.example.data.models

import kotlinx.serialization.Serializable

@Serializable
data class LibraryCategory(
    val id: String,
    val title: String,
    val icon: String, // Or use a mapped icon in UI
    val description: String
)

@Serializable
data class LibraryArticleMetadata(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val version: Int
)

@Serializable
data class LibraryArticleContent(
    val introduction: String,
    val sections: List<LibrarySection> = emptyList()
)

@Serializable
data class LibrarySection(
    val title: String,
    val content: String
)
