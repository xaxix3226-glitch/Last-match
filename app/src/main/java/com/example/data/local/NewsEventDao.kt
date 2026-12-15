package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsEventDao {

    @Query("SELECT * FROM news_events ORDER BY matchday DESC, timestamp DESC")
    fun getAllNews(): Flow<List<NewsEventEntity>>

    /**
     * Query news events with optional category filter parameter.
     * When category is null, empty, or 'ALL', returns all news events.
     */
    @Query("""
        SELECT * FROM news_events 
        WHERE (:category IS NULL OR :category = '' OR :category = 'ALL' OR category = :category)
        ORDER BY matchday DESC, timestamp DESC
    """)
    fun getNewsByCategory(category: String?): Flow<List<NewsEventEntity>>

    /**
     * Query news events with category filter parameter supporting semantic event types
     * (e.g. TRANSFERS includes TRANSFER/CONTRACT_RENEWAL/PLAYER_DEPARTURE,
     *  INJURIES includes INJURY/SUSPENSION, RESULTS includes MATCH_RESULT/UPSET/DERBY_MATCH/WIN_STREAK).
     */
    @Query("""
        SELECT * FROM news_events
        WHERE (
            :category IS NULL 
            OR :category = '' 
            OR :category = 'ALL'
            OR category = :category
            OR (:category = 'TRANSFERS' AND type IN ('TRANSFER', 'CONTRACT_RENEWAL', 'PLAYER_DEPARTURE'))
            OR (:category = 'INJURIES' AND type IN ('INJURY', 'SUSPENSION'))
            OR (:category = 'RESULTS' AND type IN ('MATCH_RESULT', 'UPSET', 'DERBY_MATCH', 'WIN_STREAK'))
            OR (:category = 'MY_LEAGUE' AND type IN ('TITLE_RACE', 'RELEGATION_BATTLE'))
            OR (:category = 'WORLD' AND type IN ('AWARD', 'MILESTONE'))
        )
        ORDER BY matchday DESC, timestamp DESC
    """)
    fun getNewsFilteredByCategory(category: String?): Flow<List<NewsEventEntity>>

    /**
     * Query news events with category and club filter parameters executed directly in SQLite.
     */
    @Query("""
        SELECT * FROM news_events
        WHERE (
            (:category IS NULL OR :category = '' OR :category = 'ALL' OR category = :category
                OR (:category = 'TRANSFERS' AND type IN ('TRANSFER', 'CONTRACT_RENEWAL', 'PLAYER_DEPARTURE'))
                OR (:category = 'INJURIES' AND type IN ('INJURY', 'SUSPENSION'))
                OR (:category = 'RESULTS' AND type IN ('MATCH_RESULT', 'UPSET', 'DERBY_MATCH', 'WIN_STREAK'))
                OR (:category = 'MY_LEAGUE' AND type IN ('TITLE_RACE', 'RELEGATION_BATTLE'))
                OR (:category = 'WORLD' AND type IN ('AWARD', 'MILESTONE'))
            )
            AND (:clubId IS NULL OR :clubId = '' OR primaryClubId = :clubId OR secondaryClubId = :clubId OR :category != 'MY_CLUB')
        )
        ORDER BY matchday DESC, timestamp DESC
    """)
    fun getNewsFiltered(category: String?, clubId: String? = null): Flow<List<NewsEventEntity>>

    @Query("""
        SELECT * FROM news_events
        WHERE category IN (:categories)
        ORDER BY matchday DESC, timestamp DESC
    """)
    fun getNewsByCategories(categories: List<String>): Flow<List<NewsEventEntity>>

    @Query("SELECT * FROM news_events WHERE id = :id LIMIT 1")
    suspend fun getNewsById(id: String): NewsEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNews(event: NewsEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<NewsEventEntity>)

    @Query("UPDATE news_events SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: String)

    @Query("SELECT COUNT(*) FROM news_events WHERE isRead = 0")
    fun getUnreadCount(): Flow<Int>

    @Query("DELETE FROM news_events")
    suspend fun clearAll()
}
