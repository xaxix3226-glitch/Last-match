package com.example.domain.service

import com.example.data.local.PlayerDao
import com.example.data.local.PlayerEntity
import com.example.data.model.Club
import com.example.data.model.MatchResult
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

data class PlayerFatigueReport(
    val playerId: String,
    val playerName: String,
    val minutesPlayed: Int,
    val stamina: Int,
    val fatigueBefore: Float,
    val fatigueAdded: Float,
    val fatigueAfter: Float,
    val conditionPercentage: Int
)

/**
 * Service responsible for calculating, persisting, and tracking player stamina and fatigue
 * levels after simulated matches.
 */
class PlayerFatigueService(
    private val playerDao: PlayerDao
) {

    /**
     * Calculates the fatigue points accumulated during a match based on minutes played,
     * the player's intrinsic stamina attribute (1-100), and team tactical instructions.
     */
    fun calculateMatchFatigue(
        minutesPlayed: Int,
        stamina: Int,
        pressingIntensity: String? = null,
        tempo: String? = null
    ): Float {
        if (minutesPlayed <= 0) return 0f

        val safeStamina = stamina.coerceIn(1, 100)
        // Baseline fatigue for a full 90-minute match at stamina 70 is ~26.0 points
        val baseFatigue = 26.0f

        // Stamina multiplier: Higher stamina players resist fatigue significantly better
        // Stamina 100 -> factor ~0.40; Stamina 70 -> factor 1.00; Stamina 40 -> factor ~1.60
        val staminaMultiplier = (120f - safeStamina) / 50.0f

        // Minutes played ratio
        val minutesRatio = (minutesPlayed.toFloat() / 90.0f).coerceIn(0.05f, 1.33f)

        // Tactical workload modifiers
        val pressingModifier = when (pressingIntensity?.lowercase()) {
            "gegenpress" -> 1.30f
            "high press" -> 1.15f
            "low block" -> 0.85f
            else -> 1.00f
        }

        val tempoModifier = when (tempo?.lowercase()) {
            "higher" -> 1.12f
            "lower" -> 0.88f
            else -> 1.00f
        }

        val totalCalculated = baseFatigue * minutesRatio * staminaMultiplier * pressingModifier * tempoModifier
        return ((totalCalculated * 10).roundToInt() / 10.0f).coerceIn(1.0f, 65.0f)
    }

    /**
     * Synchronizes a club's squad with the Room database, inserting any missing players
     * while retaining existing tracked fatigue states.
     */
    suspend fun syncClubSquad(club: Club) {
        val existingMap = playerDao.getPlayersByIds(club.squad.map { it.id }).associateBy { it.id }
        val entitiesToSave = club.squad.map { player ->
            val existing = existingMap[player.id]
            PlayerEntity(
                id = player.id,
                name = player.name,
                clubId = club.id,
                position = player.position.name,
                stamina = player.stamina,
                pace = player.pace,
                passing = player.passing,
                shooting = player.shooting,
                defending = player.defending,
                overall = player.overall,
                currentAbility = player.currentAbility,
                potentialAbility = player.potentialAbility,
                fatigue = existing?.fatigue ?: 0f,
                minutesPlayedLastMatch = existing?.minutesPlayedLastMatch ?: 0,
                matchFatigueAccumulated = existing?.matchFatigueAccumulated ?: 0f,
                assignedRole = player.role
            )
        }
        playerDao.insertAll(entitiesToSave)
    }

    /**
     * Tracks fatigue levels for all participating players following a simulated match.
     * Computes individual minutes, factors in player stamina and team tactics, and updates Room.
     */
    suspend fun trackMatchFatigue(
        matchResult: MatchResult,
        homeClub: Club,
        awayClub: Club
    ): List<PlayerFatigueReport> {
        syncClubSquad(homeClub)
        syncClubSquad(awayClub)

        val reports = mutableListOf<PlayerFatigueReport>()

        // Process Home Club
        reports.addAll(processClubMatchFatigue(homeClub, matchResult, isHome = true))
        // Process Away Club
        reports.addAll(processClubMatchFatigue(awayClub, matchResult, isHome = false))

        return reports
    }

    private suspend fun processClubMatchFatigue(
        club: Club,
        matchResult: MatchResult,
        isHome: Boolean
    ): List<PlayerFatigueReport> {
        val starters = club.startingLineupIds
        val clubTactics = club.tactics

        val playerByName = club.squad.associateBy { it.name }
        val playerById = club.squad.associateBy { it.id }

        // Find substitution events for this club to calculate accurate minutes played
        val subEvents = matchResult.events.filter { evt ->
            evt.type == com.example.data.model.MatchEventType.SUBSTITUTION &&
                    (evt.clubId == club.id || (isHome && evt.isHomeTeam) || (!isHome && !evt.isHomeTeam))
        }

        // Minutes played map: default 90 for starters, 0 for bench
        val minutesMap = mutableMapOf<String, Int>()
        starters.forEach { pid -> minutesMap[pid] = 90 }

        // If substitution events occurred, adjust minutes
        subEvents.forEach { subEvt ->
            val subMinute = subEvt.minute
            val outPlayer = subEvt.playerName?.let { name -> playerByName[name] ?: playerById[name] }
            val inPlayer = subEvt.assistPlayerName?.let { name -> playerByName[name] ?: playerById[name] }

            outPlayer?.let { out ->
                minutesMap[out.id] = subMinute.coerceIn(1, 90)
            }
            inPlayer?.let { inp ->
                minutesMap[inp.id] = (90 - subMinute).coerceIn(1, 89)
            }
        }

        val reports = mutableListOf<PlayerFatigueReport>()
        val playerEntities = playerDao.getPlayersByIds(minutesMap.keys.toList()).associateBy { it.id }

        for ((playerId, minutes) in minutesMap) {
            val entity = playerEntities[playerId] ?: continue
            val fatigueAdded = calculateMatchFatigue(
                minutesPlayed = minutes,
                stamina = entity.stamina,
                pressingIntensity = clubTactics.pressingIntensity,
                tempo = clubTactics.tempo
            )

            val newFatigue = (entity.fatigue + fatigueAdded).coerceIn(0f, 100f)

            playerDao.updatePlayerFatigue(
                playerId = playerId,
                fatigue = newFatigue,
                minutes = minutes,
                matchFatigue = fatigueAdded
            )

            reports.add(
                PlayerFatigueReport(
                    playerId = playerId,
                    playerName = entity.name,
                    minutesPlayed = minutes,
                    stamina = entity.stamina,
                    fatigueBefore = entity.fatigue,
                    fatigueAdded = fatigueAdded,
                    fatigueAfter = newFatigue,
                    conditionPercentage = (100f - newFatigue).toInt().coerceIn(0, 100)
                )
            )
        }

        return reports
    }

    /**
     * Applies rest and natural physical recovery across the club's squad between fixtures.
     * Each day of recovery restores approx 8.0 fatigue points.
     */
    suspend fun applyRecovery(clubId: String, daysOfRest: Int = 3): Float {
        val recoveryPoints = (daysOfRest * 8.0f).coerceAtLeast(0f)
        playerDao.applyRecovery(clubId, recoveryPoints)
        return recoveryPoints
    }

    /**
     * Observes real-time player entities and their current condition / fatigue ratings from Room.
     */
    fun observeClubPlayers(clubId: String): Flow<List<PlayerEntity>> {
        return playerDao.getPlayersByClub(clubId)
    }

    suspend fun getPlayerFatigue(playerId: String): PlayerEntity? {
        return playerDao.getPlayerById(playerId)
    }
}
