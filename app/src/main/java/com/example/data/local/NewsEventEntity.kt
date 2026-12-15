package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.NewsCategory
import com.example.data.model.WorldEvent
import com.example.data.model.WorldEventType

@Entity(tableName = "news_events")
data class NewsEventEntity(
    @PrimaryKey
    val id: String,
    val date: String,
    val seasonYear: Int,
    val matchday: Int,
    val type: String,
    val category: String,
    val headline: String,
    val body: String,
    val primaryClubId: String?,
    val secondaryClubId: String?,
    val playerId: String?,
    val importance: Int,
    val isRead: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toWorldEvent(): WorldEvent {
        val parsedType = try {
            WorldEventType.valueOf(type)
        } catch (_: Exception) {
            WorldEventType.MATCH_RESULT
        }
        val parsedCat = try {
            NewsCategory.valueOf(category)
        } catch (_: Exception) {
            NewsCategory.ALL
        }

        return WorldEvent(
            id = id,
            date = date,
            seasonYear = seasonYear,
            matchday = matchday,
            type = parsedType,
            category = parsedCat,
            headline = headline,
            body = body,
            primaryClubId = primaryClubId,
            secondaryClubId = secondaryClubId,
            playerId = playerId,
            importance = importance,
            isRead = isRead
        )
    }

    companion object {
        fun fromWorldEvent(event: WorldEvent, timestamp: Long = System.currentTimeMillis()): NewsEventEntity {
            return NewsEventEntity(
                id = event.id,
                date = event.date,
                seasonYear = event.seasonYear,
                matchday = event.matchday,
                type = event.type.name,
                category = event.category.name,
                headline = event.headline,
                body = event.body,
                primaryClubId = event.primaryClubId,
                secondaryClubId = event.secondaryClubId,
                playerId = event.playerId,
                importance = event.importance,
                isRead = event.isRead,
                timestamp = timestamp
            )
        }
    }
}
