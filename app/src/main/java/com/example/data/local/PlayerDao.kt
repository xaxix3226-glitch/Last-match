package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {

    @Query("SELECT * FROM players WHERE clubId = :clubId ORDER BY overall DESC")
    fun getPlayersByClub(clubId: String): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE id = :playerId LIMIT 1")
    suspend fun getPlayerById(playerId: String): PlayerEntity?

    @Query("SELECT * FROM players WHERE id IN (:playerIds)")
    suspend fun getPlayersByIds(playerIds: List<String>): List<PlayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayer(player: PlayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(players: List<PlayerEntity>)

    @Query("""
        UPDATE players 
        SET fatigue = :fatigue, 
            minutesPlayedLastMatch = :minutes, 
            matchFatigueAccumulated = :matchFatigue, 
            lastUpdated = :timestamp 
        WHERE id = :playerId
    """)
    suspend fun updatePlayerFatigue(
        playerId: String,
        fatigue: Float,
        minutes: Int,
        matchFatigue: Float,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE players SET assignedRole = :role WHERE id = :playerId")
    suspend fun updateAssignedRole(playerId: String, role: String)

    @Query("""
        UPDATE players 
        SET fatigue = CASE WHEN (fatigue - :recoveryAmount) < 0.0 THEN 0.0 ELSE (fatigue - :recoveryAmount) END,
            lastUpdated = :timestamp 
        WHERE clubId = :clubId
    """)
    suspend fun applyRecovery(
        clubId: String,
        recoveryAmount: Float,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("SELECT COUNT(*) FROM players WHERE clubId = :clubId")
    suspend fun getPlayerCountByClub(clubId: String): Int

    @Query("DELETE FROM players WHERE clubId = :clubId")
    suspend fun deleteClubPlayers(clubId: String)
}
