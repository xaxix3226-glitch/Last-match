package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Player

/**
 * Room entity representing a football player with physical stamina and tracked fatigue levels.
 */
@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val clubId: String,
    val position: String,
    val stamina: Int, // Explicitly required stamina field (1 - 100)
    val pace: Int = 70,
    val passing: Int = 70,
    val shooting: Int = 70,
    val defending: Int = 70,
    val overall: Int = 70,
    val currentAbility: Int = 70,
    val potentialAbility: Int = 80,
    val fatigue: Float = 0f, // Fatigue level 0.0f (fully fresh) to 100.0f (exhausted)
    val minutesPlayedLastMatch: Int = 0,
    val matchFatigueAccumulated: Float = 0f,
    val assignedRole: String = "Standard",
    val lastUpdated: Long = System.currentTimeMillis()
) {
    /**
     * Condition rating percentage (100% is peak fitness, decreases as fatigue increases)
     */
    val conditionPercentage: Int
        get() = (100f - fatigue).coerceIn(0f, 100f).toInt()

    val isExhausted: Boolean
        get() = fatigue >= 65f

    companion object {
        fun fromPlayer(player: Player, clubId: String, currentFatigue: Float = 0f): PlayerEntity {
            return PlayerEntity(
                id = player.id,
                name = player.name,
                clubId = clubId,
                position = player.position.name,
                stamina = player.stamina,
                pace = player.pace,
                passing = player.passing,
                shooting = player.shooting,
                defending = player.defending,
                overall = player.overall,
                currentAbility = player.currentAbility,
                potentialAbility = player.potentialAbility,
                fatigue = currentFatigue,
                assignedRole = player.role
            )
        }
    }
}
