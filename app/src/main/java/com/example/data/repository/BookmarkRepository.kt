package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.BookmarkEntity
import kotlinx.coroutines.flow.Flow

interface BookmarkRepository {
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>
    suspend fun insertBookmark(bookmark: BookmarkEntity)
    suspend fun deleteBookmarkById(id: Int)
    suspend fun deleteBookmarkByRef(type: String, refId: String)
}

class BookmarkRepositoryImpl(private val dao: AppDao) : BookmarkRepository {
    override fun getAllBookmarks(): Flow<List<BookmarkEntity>> = dao.getAllBookmarks()

    override suspend fun insertBookmark(bookmark: BookmarkEntity) {
        dao.insertBookmark(bookmark)
    }

    override suspend fun deleteBookmarkById(id: Int) {
        dao.deleteBookmarkById(id)
    }

    override suspend fun deleteBookmarkByRef(type: String, refId: String) {
        dao.deleteBookmarkByRef(type, refId)
    }
}
