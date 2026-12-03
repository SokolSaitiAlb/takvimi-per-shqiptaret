package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.FavoriteEntity
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    fun getAllFavorites(): Flow<List<FavoriteEntity>>
    suspend fun insertFavorite(favorite: FavoriteEntity)
    suspend fun deleteFavoriteById(id: String)
    suspend fun isFavoriteExists(id: String): Boolean
}

class FavoriteRepositoryImpl(private val dao: AppDao) : FavoriteRepository {
    override fun getAllFavorites(): Flow<List<FavoriteEntity>> = dao.getAllFavorites()

    override suspend fun insertFavorite(favorite: FavoriteEntity) {
        dao.insertFavorite(favorite)
    }

    override suspend fun deleteFavoriteById(id: String) {
        dao.deleteFavoriteById(id)
    }

    override suspend fun isFavoriteExists(id: String): Boolean {
        return dao.isFavoriteExists(id)
    }
}
