package com.example.domain.morale

import com.example.data.model.Club
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import kotlin.math.roundToInt

data class MoraleEvaluationResult(
    val updatedSquad: List<Player>,
    val squadMoraleAverage: Int,
    val highlights: List<String>,
    val significantChanges: List<PlayerMoraleChange>
)

data class PlayerMoraleChange(
    val playerId: String,
    val playerName: String,
    val oldMorale: Int,
    val newMorale: Int,
    val delta: Int,
    val reason: String
)

object PlayerMoraleEngine {

    /**
     * Evaluates and updates morale for all squad members after a match.
     * Incorporates match outcome, playing time satisfaction, team momentum/streaks,
     * and individual match contributions.
     */
    fun evaluateMatchdayMorale(
        club: Club,
        matchResult: MatchResult,
        isUserHome: Boolean,
        consecutiveWins: Int = 0,
        consecutiveLosses: Int = 0,
        unbeatenStreak: Int = 0
    ): MoraleEvaluationResult {
        val userScore = if (isUserHome) matchResult.homeScore else matchResult.awayScore
        val oppScore = if (isUserHome) matchResult.awayScore else matchResult.homeScore
        val goalDiff = userScore - oppScore
        val isWin = goalDiff > 0
        val isDraw = goalDiff == 0
        val isLoss = goalDiff < 0
        val isBigWin = goalDiff >= 3
        val isHeavyLoss = goalDiff <= -3 || oppScore >= 4
        val keptCleanSheet = oppScore == 0

        // Extract individual performance events for user club
        val goalScorers = matchResult.events
            .filter { it.type == MatchEventType.GOAL && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.playerName?.lowercase() }

        val assisters = matchResult.events
            .filter { it.type == MatchEventType.GOAL && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.assistPlayerName?.lowercase() }

        val redCards = matchResult.events
            .filter { it.type == MatchEventType.RED_CARD && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.playerName?.lowercase() }

        val startersSet = club.startingLineupIds.toSet()
        val subsSet = club.substituteIds.toSet()

        val changes = mutableListOf<PlayerMoraleChange>()
        val highlights = mutableListOf<String>()

        val updatedSquad = club.squad.map { player ->
            val pNameLower = player.name.lowercase()
            val isStarter = player.id in startersSet
            val isSubInSquad = player.id in subsSet
            val isInjured = player.injury.isInjured
            val goalsCount = goalScorers.count { it == pNameLower }
            val assistsCount = assisters.count { it == pNameLower }
            val gotRedCard = redCards.contains(pNameLower)

            var delta = 0
            val reasons = mutableListOf<String>()

            // 1. MATCH RESULT IMPACT
            when {
                isWin -> {
                    val base = if (isBigWin) 9 else 6
                    if (isStarter) {
                        delta += base
                        reasons.add(if (isBigWin) "Emphatic team victory" else "Team win")
                    } else if (isSubInSquad) {
                        delta += 4
                        reasons.add("Pleased with matchday victory")
                    } else {
                        delta += 2
                        reasons.add("Squad victory atmosphere")
                    }
                }
                isDraw -> {
                    if (isStarter) {
                        if (keptCleanSheet) {
                            delta += 2
                            reasons.add("Solid defensive clean sheet draw")
                        } else {
                            delta -= 1
                            reasons.add("Frustrated by dropped points in draw")
                        }
                    }
                }
                isLoss -> {
                    val penalty = if (isHeavyLoss) -10 else -6
                    if (isStarter) {
                        delta += penalty
                        reasons.add(if (isHeavyLoss) "Crushing team defeat" else "Disappointed with defeat")
                    } else if (isSubInSquad) {
                        delta -= 3
                        reasons.add("Frustrated watching team lose")
                    } else {
                        delta -= 2
                        reasons.add("Low spirits from team defeat")
                    }
                }
            }

            // 2. PLAYING TIME SATISFACTION
            if (!isInjured) {
                if (isStarter) {
                    delta += 4
                    reasons.add("Starting regular first-team matches")
                } else if (isSubInSquad) {
                    when {
                        player.role.contains("Key", ignoreCase = true) -> {
                            delta -= 3
                            reasons.add("Expects to start, not sit on bench")
                        }
                        player.role.contains("Regular", ignoreCase = true) -> {
                            delta -= 1
                            reasons.add("Prefers starting berth")
                        }
                        player.role.contains("Rotation", ignoreCase = true) || player.role.contains("Squad", ignoreCase = true) -> {
                            delta += 2
                            reasons.add("Satisfied being in matchday squad")
                        }
                        else -> {
                            delta += 3
                            reasons.add("Encouraged by bench spot")
                        }
                    }
                } else {
                    // Not selected in 18-man squad (Reserves)
                    when {
                        player.role.contains("Key", ignoreCase = true) -> {
                            delta -= 8
                            reasons.add("Furious at omission from matchday squad")
                        }
                        player.role.contains("Regular", ignoreCase = true) -> {
                            delta -= 5
                            reasons.add("Unhappy at being left out of squad")
                        }
                        player.role.contains("Rotation", ignoreCase = true) -> {
                            delta -= 2
                            reasons.add("Disappointed not to make squad")
                        }
                        else -> {
                            // Youth / fringe: mild patience
                            delta -= 0
                        }
                    }
                }
            } else {
                reasons.add("Focusing on recovery from injury")
            }

            // 3. INDIVIDUAL PERFORMANCE IMPACT
            if (goalsCount > 0) {
                val goalBoost = 4 * goalsCount
                delta += goalBoost
                reasons.add("Scored $goalsCount goal(s)")
            }
            if (assistsCount > 0) {
                val assistBoost = 3 * assistsCount
                delta += assistBoost
                reasons.add("Provided $assistsCount assist(s)")
            }
            if (isStarter && keptCleanSheet && (player.position.category == PositionCategory.GOALKEEPER || player.position.category == PositionCategory.DEFENDER)) {
                delta += 4
                reasons.add("Earned a clean sheet")
            }
            if (gotRedCard) {
                delta -= 8
                reasons.add("Dismayed by red card sending off")
            }

            // 4. TEAM MOMENTUM & STREAKS
            if (consecutiveWins >= 3) {
                delta += 4
                reasons.add("Confidence boosted by $consecutiveWins-game winning run")
            } else if (unbeatenStreak >= 5) {
                delta += 3
                reasons.add("High morale from $unbeatenStreak-game unbeaten streak")
            } else if (consecutiveLosses >= 3) {
                delta -= 5
                reasons.add("Morale damaged by $consecutiveLosses-game losing streak")
            }

            // Personality modifiers
            val personalityMod = when (player.personality) {
                Personality.MODEL_PROFESSIONAL -> if (delta > 0) 1 else 0
                Personality.AMBITIOUS -> if (isLoss) -2 else 1
                Personality.RESOLUTE -> if (delta < 0) 2 else 0 // Resilient bounce back quicker
                Personality.DRIVEN -> if (delta > 0) 2 else -1
                Personality.CASUAL -> if (delta < 0) 1 else 0 // Casual doesn't overthink losses
                else -> 0
            }
            delta += personalityMod

            val oldMorale = player.morale
            val newMorale = (player.morale + delta).coerceIn(1, 100)

            val summaryReason = reasons.distinct().joinToString(" • ").ifBlank {
                if (newMorale >= 80) "Thriving in current club environment" else "Standard squad mood"
            }

            if (delta != 0) {
                changes.add(
                    PlayerMoraleChange(
                        playerId = player.id,
                        playerName = player.name,
                        oldMorale = oldMorale,
                        newMorale = newMorale,
                        delta = newMorale - oldMorale,
                        reason = summaryReason
                    )
                )
            }

            player.copy(
                morale = newMorale,
                moraleReason = summaryReason
            )
        }

        val avgMorale = if (updatedSquad.isNotEmpty()) updatedSquad.map { it.morale }.average().roundToInt() else 75

        // Generate squad highlights
        if (isWin && isBigWin) {
            highlights.add("🎉 Dressing room is electric after an emphatic victory!")
        } else if (isWin) {
            highlights.add("✨ Morale boosted across the first team following the victory.")
        } else if (isHeavyLoss) {
            highlights.add("⚠️ Dressing room atmosphere plunged into gloom after heavy defeat.")
        } else if (isLoss) {
            highlights.add("📉 Squad morale dampened by the disappointing loss.")
        }

        if (consecutiveWins >= 3) {
            highlights.add("🔥 Squad is on fire with a $consecutiveWins-match winning streak!")
        } else if (consecutiveLosses >= 3) {
            highlights.add("🚨 Squad confidence in crisis: players desperate to snap $consecutiveLosses-match losing slump.")
        }

        val disgruntledKeyPlayers = updatedSquad.filter {
            it.morale < 45 && !it.injury.isInjured && (it.role.contains("Key", ignoreCase = true) || it.role.contains("Regular", ignoreCase = true))
        }
        if (disgruntledKeyPlayers.isNotEmpty()) {
            val names = disgruntledKeyPlayers.take(2).joinToString(", ") { it.name }
            highlights.add("⚠️ $names expressed frustration over playing time and recent form.")
        }

        return MoraleEvaluationResult(
            updatedSquad = updatedSquad,
            squadMoraleAverage = avgMorale,
            highlights = highlights,
            significantChanges = changes
        )
    }
}
