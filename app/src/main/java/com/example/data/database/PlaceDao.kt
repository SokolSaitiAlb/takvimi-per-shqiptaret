package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    // Kosovo Mosques Offline Dataset
    @Query("SELECT * FROM mosques ORDER BY name ASC")
    fun getAllMosquesFlow(): Flow<List<MosqueEntity>>

    @Query("SELECT * FROM mosques ORDER BY name ASC")
    suspend fun getAllMosques(): List<MosqueEntity>

    @Query("SELECT * FROM mosques WHERE id = :id LIMIT 1")
    suspend fun getMosqueById(id: String): MosqueEntity?

    @Query("""
        SELECT * FROM mosques 
        WHERE name LIKE '%' || :query || '%' 
           OR city LIKE '%' || :query || '%' 
           OR municipality LIKE '%' || :query || '%' 
           OR address LIKE '%' || :query || '%' 
           OR notes LIKE '%' || :query || '%'
           OR (:query LIKE '%skopje%' AND (city LIKE '%Shkup%' OR municipality LIKE '%Shkup%' OR address LIKE '%Shkup%'))
           OR (:query LIKE '%shkup%' AND (city LIKE '%Skopje%' OR municipality LIKE '%Skopje%' OR address LIKE '%Skopje%'))
        ORDER BY name ASC
    """)
    suspend fun searchMosques(query: String): List<MosqueEntity>

    @Query("""
        SELECT mosques.* FROM mosques
        JOIN mosques_fts ON mosques.rowid = mosques_fts.docid
        WHERE mosques_fts MATCH :query
        ORDER BY mosques.name ASC
    """)
    suspend fun searchMosquesFts(query: String): List<MosqueEntity>

    @Query("SELECT * FROM mosques WHERE city = :city OR municipality = :city ORDER BY name ASC")
    suspend fun getMosquesByCity(city: String): List<MosqueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMosques(mosques: List<MosqueEntity>)

    @Query("DELETE FROM mosques")
    suspend fun deleteAllMosques()

    @Query("SELECT COUNT(*) FROM mosques")
    suspend fun getMosqueCount(): Int

    // Favorites
    @Query("SELECT * FROM favorite_places ORDER BY timestamp DESC")
    fun getAllFavoritePlaces(): Flow<List<FavoritePlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoritePlace(place: FavoritePlaceEntity)

    @Query("DELETE FROM favorite_places WHERE id = :id")
    suspend fun deleteFavoritePlaceById(id: String)
    
    @Query("SELECT EXISTS(SELECT 1 FROM favorite_places WHERE id = :id)")
    suspend fun isPlaceFavorite(id: String): Boolean

    @Query("SELECT id FROM favorite_places")
    suspend fun getFavoritePlaceIds(): List<String>

    @Query("UPDATE favorite_places SET customName = :newName WHERE id = :id")
    suspend fun renameFavoritePlace(id: String, newName: String)

    // Offline Cache
    @Query("SELECT * FROM cached_places ORDER BY lastUpdated DESC")
    suspend fun getAllCachedPlaces(): List<CachedPlaceEntity>

    @Query("SELECT * FROM cached_places WHERE type = :type ORDER BY distanceMeters ASC")
    suspend fun getCachedPlacesByType(type: String): List<CachedPlaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedPlaces(places: List<CachedPlaceEntity>)

    @Query("DELETE FROM cached_places WHERE lastUpdated < :cutoffTimestamp")
    suspend fun clearOldCache(cutoffTimestamp: Long)

    // Recent Searches
    @Query("SELECT * FROM recent_place_searches ORDER BY timestamp DESC LIMIT 10")
    fun getRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentSearch(search: RecentSearchEntity)

    @Query("DELETE FROM recent_place_searches WHERE query = :query")
    suspend fun deleteRecentSearch(query: String)
}
