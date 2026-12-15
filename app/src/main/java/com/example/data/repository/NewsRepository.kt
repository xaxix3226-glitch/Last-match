package com.example.data.repository

import com.example.data.local.NewsEventDao
import com.example.data.local.NewsEventEntity
import com.example.data.model.NewsCategory
import com.example.data.model.WorldEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NewsRepository(private val newsEventDao: NewsEventDao) {

    fun getAllNewsStream(): Flow<List<WorldEvent>> {
        return newsEventDao.getAllNews().map { entities ->
            entities.map { it.toWorldEvent() }
        }
    }

    /**
     * Fetches news events from Room DAO using the category filter parameter.
     * When category is null or ALL, the DAO returns all news.
     */
    fun getNewsByCategoryStream(category: NewsCategory?): Flow<List<WorldEvent>> {
        val categoryParam = if (category == null || category == NewsCategory.ALL) null else category.name
        return newsEventDao.getNewsFilteredByCategory(categoryParam).map { entities ->
            entities.map { it.toWorldEvent() }
        }
    }

    /**
     * Overload for raw string category filter parameter.
     */
    fun getNewsByCategoryStream(category: String?): Flow<List<WorldEvent>> {
        val categoryParam = if (category.isNullOrBlank() || category.equals("ALL", ignoreCase = true)) null else category
        return newsEventDao.getNewsFilteredByCategory(categoryParam).map { entities ->
            entities.map { it.toWorldEvent() }
        }
    }

    /**
     * Fetches news events filtered directly in Room DAO by category and optional userClubId.
     */
    fun getNewsStream(category: NewsCategory? = NewsCategory.ALL, userClubId: String? = null): Flow<List<WorldEvent>> {
        val categoryParam = if (category == null || category == NewsCategory.ALL) null else category.name
        return newsEventDao.getNewsFiltered(categoryParam, userClubId).map { entities ->
            entities.map { it.toWorldEvent() }
        }
    }

    fun getUnreadCountStream(): Flow<Int> {
        return newsEventDao.getUnreadCount()
    }

    suspend fun markAsRead(id: String) {
        newsEventDao.markAsRead(id)
    }

    suspend fun syncEvents(events: List<WorldEvent>) {
        if (events.isEmpty()) return
        val entities = events.mapIndexed { idx, evt ->
            NewsEventEntity.fromWorldEvent(evt, timestamp = System.currentTimeMillis() - (idx * 1000L))
        }
        newsEventDao.insertAll(entities)
    }

    suspend fun insertEvent(event: WorldEvent) {
        newsEventDao.insertNews(NewsEventEntity.fromWorldEvent(event))
    }

    suspend fun clearAll() {
        newsEventDao.clearAll()
    }
}
