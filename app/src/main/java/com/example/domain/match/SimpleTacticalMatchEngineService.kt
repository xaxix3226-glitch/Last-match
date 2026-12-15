package com.example.domain.match

import com.example.data.model.Club
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.MatchStats
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import java.util.Random
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.random.asKotlinRandom

/**
 * A lightweight tactical match engine service that calculates match outcomes
 * using player stamina, assigned tactical roles, and player skill attributes
 * combined with calibrated random chance.
 */
class SimpleTacticalMatchEngineService(
    private val seed: Long? = null
) {

    data class TeamMatchRating(
        val attackPower: Double,
        val midfieldControl: Double,
        val defenseResistance: Double,
        val averageStamina: Double,
        val roleEfficiency: Double
    )

    fun calculateMatchOutcome(
        fixtureId: String,
        homeClub: Club,
        homeStarters: List<Player>,
        awayClub: Club,
        awayStarters: List<Player>
    ): MatchResult {
        val rng = if (seed != null) Random(seed + fixtureId.hashCode()) else Random()

        val safeHomeStarters = if (homeStarters.size >= 11) homeStarters.take(11) else (homeStarters + homeClub.squad).distinctBy { it.id }.take(11)
        val safeAwayStarters = if (awayStarters.size >= 11) awayStarters.take(11) else (awayStarters + awayClub.squad).distinctBy { it.id }.take(11)

        // 1. Calculate tactical ratings incorporating skill attributes, stamina and roles
        val homeRating = evaluateTeamRating(safeHomeStarters, isHome = true)
        val awayRating = evaluateTeamRating(safeAwayStarters, isHome = false)

        // 2. Possession calculation influenced by midfield skill and stamina
        val midfieldDiff = homeRating.midfieldControl - awayRating.midfieldControl
        val staminaDiff = (homeRating.averageStamina - awayRating.averageStamina) * 0.15
        val homePossession = (50.0 + (midfieldDiff * 0.35) + staminaDiff + rng.nextGaussian() * 3.0)
            .roundToInt().coerceIn(32, 68)
        val awayPossession = 100 - homePossession

        // 3. Expected goals (xG) calculation
        // Modified by:
        // - Attacking skill attributes vs opposition defensive resistance
        // - Role suitability multipliers (e.g. 0.92 to 1.08)
        // - Stamina decay: lower stamina reduces attacking sharpness in late phases
        val homeAttackAdvantage = (homeRating.attackPower * homeRating.roleEfficiency) - (awayRating.defenseResistance * 0.85)
        val awayAttackAdvantage = (awayRating.attackPower * awayRating.roleEfficiency) - (homeRating.defenseResistance * 0.85)

        val homeStaminaFactor = (homeRating.averageStamina / 75.0).coerceIn(0.85, 1.15)
        val awayStaminaFactor = (awayRating.averageStamina / 75.0).coerceIn(0.85, 1.15)

        // Base expected goals per match around 1.35
        val homeXg = (1.35 + (homeAttackAdvantage * 0.04) * homeStaminaFactor + (homePossession - 50) * 0.02)
            .coerceIn(0.25, 4.50)
        val awayXg = (1.10 + (awayAttackAdvantage * 0.04) * awayStaminaFactor + (awayPossession - 50) * 0.02)
            .coerceIn(0.20, 4.20)

        // Sample goals using Poisson distributions modified by random chance
        val homeGoals = samplePoisson(homeXg, rng).coerceIn(0, 7)
        val awayGoals = samplePoisson(awayXg, rng).coerceIn(0, 7)

        // Generate events and match statistics
        val events = mutableListOf<MatchEvent>()
        val homeScorers = safeHomeStarters.filter { it.position.category != PositionCategory.GOALKEEPER }
        val awayScorers = safeAwayStarters.filter { it.position.category != PositionCategory.GOALKEEPER }

        val kRng = rng.asKotlinRandom()

        // Generate Home Goal Events
        for (g in 0 until homeGoals) {
            val minute = rng.nextInt(86) + 5
            val scorer = homeScorers.randomOrNull(kRng) ?: safeHomeStarters.first()
            val assist = safeHomeStarters.filter { it.id != scorer.id }.randomOrNull(kRng)
            events.add(
                MatchEvent(
                    minute = minute,
                    type = MatchEventType.GOAL,
                    description = "GOAL! ${scorer.name} strikes for ${homeClub.name}!",
                    clubId = homeClub.id,
                    isHomeTeam = true,
                    playerName = scorer.name,
                    assistPlayerName = assist?.name,
                    xG = (homeXg / (homeGoals + 1)).toFloat()
                )
            )
        }

        // Generate Away Goal Events
        for (g in 0 until awayGoals) {
            val minute = rng.nextInt(86) + 5
            val scorer = awayScorers.randomOrNull(kRng) ?: safeAwayStarters.first()
            val assist = safeAwayStarters.filter { it.id != scorer.id }.randomOrNull(kRng)
            events.add(
                MatchEvent(
                    minute = minute,
                    type = MatchEventType.GOAL,
                    description = "GOAL! ${scorer.name} finishes clinically for ${awayClub.name}!",
                    clubId = awayClub.id,
                    isHomeTeam = false,
                    playerName = scorer.name,
                    assistPlayerName = assist?.name,
                    xG = (awayXg / (awayGoals + 1)).toFloat()
                )
            )
        }

        // Sort events chronologically
        events.sortBy { it.minute }

        val homeShots = (homeGoals + rng.nextInt(4, 10) + (homePossession / 10)).coerceAtLeast(homeGoals)
        val awayShots = (awayGoals + rng.nextInt(3, 9) + (awayPossession / 10)).coerceAtLeast(awayGoals)
        val homeTarget = (homeGoals + rng.nextInt(1, 4)).coerceAtMost(homeShots)
        val awayTarget = (awayGoals + rng.nextInt(1, 3)).coerceAtMost(awayShots)

        val stats = MatchStats(
            homePossession = homePossession,
            awayPossession = awayPossession,
            homeShots = homeShots,
            awayShots = awayShots,
            homeShotsOnTarget = homeTarget,
            awayShotsOnTarget = awayTarget,
            homeCorners = rng.nextInt(2, 8),
            awayCorners = rng.nextInt(2, 7),
            homeFouls = rng.nextInt(6, 14),
            awayFouls = rng.nextInt(6, 14),
            homeYellowCards = rng.nextInt(0, 3),
            awayYellowCards = rng.nextInt(0, 3),
            homeSaves = (awayTarget - awayGoals).coerceAtLeast(0),
            awaySaves = (homeTarget - homeGoals).coerceAtLeast(0)
        )

        return MatchResult(
            fixtureId = fixtureId,
            homeClubId = homeClub.id,
            awayClubId = awayClub.id,
            homeTeamName = homeClub.name,
            awayTeamName = awayClub.name,
            homeScore = homeGoals,
            awayScore = awayGoals,
            events = events,
            stats = stats
        )
    }

    private fun evaluateTeamRating(starters: List<Player>, isHome: Boolean): TeamMatchRating {
        var totalAttack = 0.0
        var totalMidfield = 0.0
        var totalDefense = 0.0
        var totalStamina = 0.0
        var roleMultiplierSum = 0.0

        starters.forEach { player ->
            totalStamina += player.stamina

            // Evaluate Role Suitability Multiplier (0.92 to 1.08)
            val role = PlayerRole.fromRoleString(player.role, player.position)
            val suitability = RoleSuitabilityCalculator.calculateSuitability(player, role)
            roleMultiplierSum += suitability.performanceMultiplier

            when (player.position.category) {
                PositionCategory.FORWARD -> {
                    totalAttack += (player.shooting * 0.45 + player.pace * 0.35 + player.stamina * 0.20)
                    totalMidfield += player.passing * 0.30
                }
                PositionCategory.MIDFIELDER -> {
                    totalAttack += (player.passing * 0.35 + player.shooting * 0.35 + player.pace * 0.30)
                    totalMidfield += (player.passing * 0.45 + player.stamina * 0.30 + player.defending * 0.25)
                    totalDefense += player.defending * 0.30
                }
                PositionCategory.DEFENDER -> {
                    totalDefense += (player.defending * 0.55 + player.stamina * 0.25 + player.pace * 0.20)
                    totalMidfield += player.passing * 0.25
                }
                PositionCategory.GOALKEEPER -> {
                    totalDefense += (player.defending * 0.65 + player.stamina * 0.35)
                }
            }
        }

        val count = starters.size.coerceAtLeast(1)
        val homeAdvantage = if (isHome) 3.5 else 0.0

        return TeamMatchRating(
            attackPower = (totalAttack / count) + homeAdvantage,
            midfieldControl = (totalMidfield / count) + homeAdvantage,
            defenseResistance = (totalDefense / count) + homeAdvantage,
            averageStamina = totalStamina / count,
            roleEfficiency = roleMultiplierSum / count
        )
    }

    private fun samplePoisson(lambda: Double, rng: Random): Int {
        val l = exp(-lambda)
        var k = 0
        var p = 1.0
        do {
            k++
            p *= rng.nextDouble()
        } while (p > l)
        return k - 1
    }
}
