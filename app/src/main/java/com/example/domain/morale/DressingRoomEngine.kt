package com.example.domain.morale

import com.example.data.model.Club
import com.example.data.model.DressingRoomAtmosphere
import com.example.data.model.ManagerResponseOption
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerHappiness
import com.example.data.model.PlayerPromise
import com.example.data.model.PlayerRequest
import com.example.data.model.PromiseStatus
import com.example.data.model.PromiseType
import kotlin.random.Random

object DressingRoomEngine {

    /**
     * Evaluates happiness and morale factors for an individual player.
     */
    fun calculatePlayerHappiness(
        player: Player,
        club: Club,
        isStarter: Boolean,
        teamFormRating: Float = 7.0f,
        activePromises: List<PlayerPromise> = emptyList()
    ): PlayerHappiness {
        // 1. Playing time satisfaction
        val expectedStartsRatio = when (player.role.lowercase()) {
            "key player", "star player" -> 0.85
            "regular starter", "important player" -> 0.70
            "rotation", "squad player" -> 0.40
            "youth prospect", "fringe" -> 0.15
            else -> 0.50
        }

        // Ratio of appearances to matchday
        val totalApps = player.stats.appearances
        val playingTimeScore = if (isStarter) {
            90
        } else if (player.role.contains("Key", ignoreCase = true) || player.role.contains("Regular", ignoreCase = true)) {
            50
        } else {
            75
        }

        // 2. Wage satisfaction
        val expectedWage = (player.overall * player.overall * 2.2).toLong().coerceAtLeast(1000L)
        val wageRatio = if (player.effectiveWeeklyWage >= expectedWage) {
            1.0
        } else {
            player.effectiveWeeklyWage.toDouble() / expectedWage.toDouble()
        }
        val wageScore = (wageRatio * 85).toInt().coerceIn(30, 100)

        // 3. Ambition & Team Form
        val ambitionDelta = when (player.personality) {
            Personality.AMBITIOUS -> if (teamFormRating >= 7.2f) 10 else -10
            Personality.MODEL_PROFESSIONAL -> 5
            Personality.CASUAL -> 0
            else -> 0
        }
        val ambitionScore = ((teamFormRating / 10f * 85f) + ambitionDelta).toInt().coerceIn(25, 98)

        // 4. Broken/fulfilled promises impact
        val playerPromises = activePromises.filter { it.playerId == player.id }
        var promiseImpact = 0
        playerPromises.forEach { promise ->
            if (promise.status == PromiseStatus.FULFILLED) promiseImpact += 15
            if (promise.status == PromiseStatus.BROKEN) promiseImpact -= 25
        }

        // 5. Injury impact
        val injuryPenalty = if (player.injury.isInjured && player.injury.weeksRemaining > 3) -12 else 0

        val totalMorale = ((playingTimeScore * 0.35) + (wageScore * 0.25) + (ambitionScore * 0.25) + (player.morale * 0.15) + promiseImpact + injuryPenalty)
            .toInt()
            .coerceIn(15, 99)

        val moraleLabel = when {
            totalMorale >= 85 -> "Superb"
            totalMorale >= 72 -> "Good"
            totalMorale >= 55 -> "Content"
            totalMorale >= 40 -> "Dissatisfied"
            else -> "Unhappy"
        }

        val primaryConcern = when {
            injuryPenalty < 0 -> "Frustrated with recurring injury setbacks"
            playingTimeScore < 55 -> "Upset with lack of first-team starts"
            wageScore < 50 -> "Feels underpaid compared to squad peers"
            ambitionScore < 45 -> "Questions the team's competitiveness"
            promiseImpact < 0 -> "Disillusioned by broken managerial promises"
            else -> null
        }

        return PlayerHappiness(
            playerId = player.id,
            playingTimeScore = playingTimeScore,
            wageScore = wageScore,
            ambitionScore = ambitionScore,
            relationshipScore = 80 + (player.personality.professionalism / 5),
            overallMorale = totalMorale,
            moraleLabel = moraleLabel,
            primaryConcern = primaryConcern
        )
    }

    /**
     * Generates active player requests/concerns for the manager's attention.
     * Restricts frequency to realistic situations (e.g., highly rated benched player or expiring contract).
     */
    fun checkAndGenerateRequests(
        club: Club,
        currentMatchday: Int,
        activePromises: List<PlayerPromise>,
        existingRequests: List<PlayerRequest>,
        seed: Long? = null
    ): List<PlayerRequest> {
        if (existingRequests.isNotEmpty()) return existingRequests

        val requests = mutableListOf<PlayerRequest>()
        val starterIds = club.startingLineupIds.toSet()
        val rng = Random(seed ?: (currentMatchday * 31L + club.id.hashCode()))

        // Check for benched high-ability player
        val unhappyStar = club.squad.firstOrNull { player ->
            player.id !in starterIds &&
                    player.overall >= 76 &&
                    !player.injury.isInjured &&
                    !activePromises.any { it.playerId == player.id && it.status == PromiseStatus.ACTIVE }
        }

        if (unhappyStar != null && rng.nextDouble() < 0.35) {
            val reqId = "req_pt_${unhappyStar.id}_$currentMatchday"
            val responses = listOf(
                ManagerResponseOption(
                    id = "${reqId}_opt1",
                    text = "Promise to start in the next 3 matches",
                    outcomeDescription = "Player accepts the challenge. Starts must be delivered by matchday ${currentMatchday + 3}.",
                    immediateMoraleDelta = 10,
                    createdPromise = PlayerPromise(
                        id = "prom_pt_${unhappyStar.id}_$currentMatchday",
                        playerId = unhappyStar.id,
                        playerName = unhappyStar.name,
                        type = PromiseType.MORE_PLAYING_TIME,
                        description = "Start in at least 2 of the next 3 fixtures",
                        createdMatchday = currentMatchday,
                        deadlineMatchday = currentMatchday + 3,
                        targetCount = 2,
                        currentCount = 0
                    )
                ),
                ManagerResponseOption(
                    id = "${reqId}_opt2",
                    text = "Explain squad rotation and demand patience",
                    outcomeDescription = "Player accepts your tactical rotation for now without an explicit promise.",
                    immediateMoraleDelta = -2
                ),
                ManagerResponseOption(
                    id = "${reqId}_opt3",
                    text = "Tell him to earn his place in training",
                    outcomeDescription = "Player is frustrated by your blunt reaction. Morale drops.",
                    immediateMoraleDelta = -12
                )
            )

            requests.add(
                PlayerRequest(
                    id = reqId,
                    playerId = unhappyStar.id,
                    playerName = unhappyStar.name,
                    playerPosition = unhappyStar.position.name,
                    playerOverall = unhappyStar.overall,
                    subject = "Playing Time Frustration",
                    message = "Boss, I feel I'm at the peak of my career and sitting on the bench is hurting my development. I want regular first-team football.",
                    urgencyLevel = 2,
                    availableResponses = responses
                )
            )
        }

        return requests
    }

    /**
     * Progresses and evaluates existing promises after a matchday is committed.
     */
    fun evaluatePromises(
        promises: List<PlayerPromise>,
        club: Club,
        currentMatchday: Int
    ): Pair<List<PlayerPromise>, List<String>> {
        val updatedPromises = mutableListOf<PlayerPromise>()
        val notifications = mutableListOf<String>()
        val starterIds = club.startingLineupIds.toSet()

        for (promise in promises) {
            if (promise.status != PromiseStatus.ACTIVE) {
                updatedPromises.add(promise)
                continue
            }

            var currentCount = promise.currentCount
            if (promise.type == PromiseType.MORE_PLAYING_TIME && promise.playerId in starterIds) {
                currentCount += 1
            }

            if (currentCount >= promise.targetCount) {
                // Fulfilled!
                updatedPromises.add(
                    promise.copy(
                        currentCount = currentCount,
                        status = PromiseStatus.FULFILLED
                    )
                )
                notifications.add("Promise Kept: ${promise.playerName} is delighted after you delivered on your promise of more playing time.")
            } else if (currentMatchday >= promise.deadlineMatchday) {
                // Failed/broken!
                updatedPromises.add(
                    promise.copy(
                        currentCount = currentCount,
                        status = PromiseStatus.BROKEN
                    )
                )
                notifications.add("Promise Broken: ${promise.playerName} is furious that your promise of playing time was not fulfilled.")
            } else {
                updatedPromises.add(promise.copy(currentCount = currentCount))
            }
        }

        return Pair(updatedPromises, notifications)
    }

    /**
     * Calculates the overall dressing room atmosphere and hierarchy.
     */
    fun calculateAtmosphere(club: Club): DressingRoomAtmosphere {
        val squad = club.squad
        if (squad.isEmpty()) return DressingRoomAtmosphere()

        val avgMorale = squad.map { it.morale }.average().toInt()
        val leaders = squad
            .filter { it.overall >= 78 || it.personality == Personality.MODEL_PROFESSIONAL || it.id == club.captainPlayerId }
            .sortedByDescending { it.overall }
            .take(3)
            .map { it.name }

        val influential = squad
            .filter { it.name !in leaders && (it.overall >= 74 || it.stats.appearances >= 20) }
            .take(4)
            .map { it.name }

        val label = when {
            avgMorale >= 80 -> "United & High Morale"
            avgMorale >= 65 -> "Positive & Focused"
            avgMorale >= 50 -> "Calm & Stable"
            avgMorale >= 40 -> "Undercurrent of Tension"
            else -> "Divided & Frustrated"
        }

        return DressingRoomAtmosphere(
            harmonyScore = avgMorale,
            teamConfidence = (avgMorale * 0.9f + 10f).toInt().coerceIn(20, 99),
            atmosphereLabel = label,
            teamLeaders = leaders,
            influentialPlayers = influential
        )
    }
}
