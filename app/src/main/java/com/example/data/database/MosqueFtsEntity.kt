package com.example.data.database

import androidx.room.Entity
import androidx.room.Fts4

@Entity(tableName = "mosques_fts")
@Fts4(contentEntity = MosqueEntity::class)
data class MosqueFtsEntity(
    val name: String,
    val city: String,
    val address: String,
    val notes: String?
)
