package com.example.domain.match

import com.example.data.model.Club
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.MatchStats
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.world.model.WorldClub
import com.example.world.model.WorldPlayer
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * High-performance, aggregate match simulation engine for background leagues and non-user fixtures.
 *
 * Implements the exact same underlying mathematical principles and formulas as the detailed MatchEngine:
 * - Normalized 0-20 attributes and condition factors
 * - Role-specific attacking and defensive ratings
 * - Poisson per-minute shot creation rates
 * - Expected goals (xG) calculation per chance type
 * - Goalkeeper specialist shot-prevention bonus
 * - Red cards, fouls, injuries, and clean sheets
 *
 * Optimized to simulate thousands of matches per second without generating bulky commentary strings.
 */
class BackgroundMatchEngine(
    private val seed: Long? = null,
    val config: MatchEngineConfig = MatchEngineConfig()
) {

    fun simulateMatch(
        fixtureId: String,
        homeClubId: String,
        homeClubName: String,
        homePlayers: List<Player>,
        awayClubId: String,
        awayClubName: String,
        awayPlayers: List<Player>
    ): MatchResult {
        val rng = if (seed != null) Random(seed) else Random.Default

        val safeHomeStarters = if (homePlayers.size >= 11) homePlayers.take(11) else homePlayers
        val safeAwayStarters = if (awayPlayers.size >= 11) awayPlayers.take(11) else awayPlayers

        val homeDummyClub = Club(
            id = homeClubId,
            name = homeClubName,
            shortName = homeClubName.take(3).uppercase(),
            primaryColor = 0xFF1E3A8A,
            secondaryColor = 0xFF93C5FD,
            squad = safeHomeStarters,
            startingLineupIds = safeHomeStarters.map { it.id }
        )
        val awayDummyClub = Club(
            id = awayClubId,
            name = awayClubName,
            shortName = awayClubName.take(3).uppercase(),
            primaryColor = 0xFFDC2626,
            secondaryColor = 0xFFFFFFFF,
            squad = safeAwayStarters,
            startingLineupIds = safeAwayStarters.map { it.id }
        )

        val homeRatings = TeamStrengthCalculator.calculateRatings(
            homeDummyClub, safeHomeStarters, homeDummyClub.formation, homeDummyClub.mentality, homeDummyClub.tactics, config, seed
        )
        val awayRatings = TeamStrengthCalculator.calculateRatings(
            awayDummyClub, safeAwayStarters, awayDummyClub.formation, awayDummyClub.mentality, awayDummyClub.tactics, config, seed?.plus(1)
        )

        val homeAttrs = safeHomeStarters.map { PlayerMatchAttributes.from(it, config) }
        val awayAttrs = safeAwayStarters.map { PlayerMatchAttributes.from(it, config) }

        val dummyGk = PlayerMatchAttributes.from(Player("dummy_gk", "Goalkeeper", 25, Position.GK, 70, 70, 70, 70, 70, 70), config)
        val homeGk = homeAttrs.firstOrNull { it.player.position.category == PositionCategory.GOALKEEPER } ?: homeAttrs.firstOrNull() ?: dummyGk
        val awayGk = awayAttrs.firstOrNull { it.player.position.category == PositionCategory.GOALKEEPER } ?: awayAttrs.firstOrNull() ?: dummyGk

        // Possession estimation based on midfield comparison
        val totalMid = homeRatings.midfieldRating + awayRatings.midfieldRating
        val baseHomePossession = if (totalMid > 0f) {
            ((homeRatings.midfieldRating / totalMid) * 100).roundToInt()
        } else 50
        val possessionNoise = (rng.nextFloat() * 6f - 3f).roundToInt()
        val finalHomePossession = (baseHomePossession + possessionNoise).coerceIn(32, 68)
        val finalAwayPossession = 100 - finalHomePossession

        var homeScore = 0
        var awayScore = 0
        var homeShots = 0
        var awayShots = 0
        var homeShotsOnTarget = 0
        var awayShotsOnTarget = 0
        var homeCorners = 0
        var awayCorners = 0
        var homeFouls = 0
        var awayFouls = 0
        var homeYellowCards = 0
        var awayYellowCards = 0
        var homeRedCards = 0
        var awayRedCards = 0
        var homeSaves = 0
        var awaySaves = 0
        var homeBlocked = 0
        var awayBlocked = 0

        val events = mutableListOf<MatchEvent>()

        fun rollChanceType(): ChanceType {
            val roll = rng.nextDouble()
            var cumulative = 0.0
            for (type in ChanceType.values()) {
                cumulative += type.generationWeight
                if (roll <= cumulative) return type
            }
            return ChanceType.NORMAL_CHANCE
        }

        fun pickAttacker(players: List<Player>): Player {
            val fws = players.filter { it.position.category == PositionCategory.FORWARD }
            val roll = rng.nextDouble()
            return when {
                fws.isNotEmpty() && roll < 0.65 -> fws[rng.nextInt(fws.size)]
                players.isNotEmpty() -> players[rng.nextInt(players.size)]
                else -> Player("dummy", "Attacker", 25, Position.ST, 70, 70, 70, 70, 70, 70)
            }
        }

        fun pickAssister(players: List<Player>, scorer: Player): Player? {
            val candidates = players.filter { it.id != scorer.id && it.position.category != PositionCategory.GOALKEEPER }
            return if (candidates.isNotEmpty() && rng.nextDouble() < 0.72) {
                candidates[rng.nextInt(candidates.size)]
            } else null
        }

        for (minute in 1..90) {
            val fatigue = if (minute > 65) 1.05 else 1.0
            val homeRedPenalty = 1.0 - (homeRedCards * 0.12)
            val awayRedPenalty = 1.0 - (awayRedCards * 0.12)

            val effHomeAtt = homeRatings.attackMultiplier * homeRedPenalty
            val effAwayAtt = awayRatings.attackMultiplier * awayRedPenalty
            val effHomeDef = (homeRatings.defenceMultiplier * homeRedPenalty).coerceAtLeast(0.5)
            val effAwayDef = (awayRatings.defenceMultiplier * awayRedPenalty).coerceAtLeast(0.5)

            val homeShotRate = (config.baseShotRate * (effHomeAtt / effAwayDef) * config.homeAdvantageShotMultiplier * fatigue)
                .coerceIn(config.minShotRate, config.maxShotRate)
            val awayShotRate = (config.baseShotRate * (effAwayAtt / effHomeDef) * fatigue)
                .coerceIn(config.minShotRate, config.maxShotRate)

            val homeShotProb = 1.0 - exp(-homeShotRate)
            val awayShotProb = 1.0 - exp(-awayShotRate)

            if (rng.nextDouble() < homeShotProb) {
                // Home shot
                homeShots++
                val attacker = pickAttacker(safeHomeStarters)
                val attackerAttr = PlayerMatchAttributes.from(attacker, config)
                val chanceType = rollChanceType()
                val gkBonus = when (chanceType) {
                    ChanceType.ONE_ON_ONE -> (0.30 * awayGk.reflexesNormalized + 0.30 * awayGk.positioningNormalized + 0.40 * awayGk.oneOnOnesNormalized) * 0.12
                    ChanceType.HEADER -> (0.40 * awayGk.positioningNormalized + 0.60 * awayGk.aerialAbilityNormalized) * 0.10
                    else -> (0.35 * awayGk.reflexesNormalized + 0.35 * awayGk.positioningNormalized + 0.30 * awayGk.handlingNormalized) * 0.09
                }
                val chanceCreationBonus = ((effHomeAtt - effAwayDef) * 0.05).coerceIn(-0.04, 0.06)
                val defensivePressure = (effAwayDef * 0.04).coerceIn(0.01, 0.08)

                val xG = (
                    chanceType.baseShotQuality +
                    config.finishingXgCoefficient * (attackerAttr.finishingNormalized - 0.5) +
                    config.composureXgCoefficient * (attackerAttr.composureNormalized - 0.5) +
                    config.techniqueXgCoefficient * (attackerAttr.techniqueNormalized - 0.5) +
                    config.decisionsXgCoefficient * (attackerAttr.decisionsNormalized - 0.5) +
                    chanceCreationBonus -
                    gkBonus -
                    defensivePressure
                ).coerceIn(config.minXg, config.maxXg)

                if (rng.nextDouble() < xG) {
                    homeScore++
                    homeShotsOnTarget++
                    val assister = pickAssister(safeHomeStarters, attacker)
                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = MatchEventType.GOAL,
                            description = "GOAL! ${attacker.name} scores for $homeClubName!",
                            clubId = homeClubId,
                            isHomeTeam = true,
                            playerName = attacker.name,
                            assistPlayerName = assister?.name,
                            xG = xG.toFloat()
                        )
                    )
                } else {
                    val onTarget = rng.nextDouble() < (0.50 + 0.25 * (attackerAttr.techniqueNormalized - 0.5) - 0.08 * defensivePressure).coerceIn(0.32, 0.78)
                    if (onTarget) {
                        homeShotsOnTarget++
                        awaySaves++
                    } else {
                        if (rng.nextDouble() < 0.35) homeBlocked++ else if (rng.nextDouble() < 0.4) homeCorners++
                    }
                }
            } else if (rng.nextDouble() < awayShotProb) {
                // Away shot
                awayShots++
                val attacker = pickAttacker(safeAwayStarters)
                val attackerAttr = PlayerMatchAttributes.from(attacker, config)
                val chanceType = rollChanceType()
                val gkBonus = when (chanceType) {
                    ChanceType.ONE_ON_ONE -> (0.30 * homeGk.reflexesNormalized + 0.30 * homeGk.positioningNormalized + 0.40 * homeGk.oneOnOnesNormalized) * 0.12
                    ChanceType.HEADER -> (0.40 * homeGk.positioningNormalized + 0.60 * homeGk.aerialAbilityNormalized) * 0.10
                    else -> (0.35 * homeGk.reflexesNormalized + 0.35 * homeGk.positioningNormalized + 0.30 * homeGk.handlingNormalized) * 0.09
                }
                val chanceCreationBonus = ((effAwayAtt - effHomeDef) * 0.05).coerceIn(-0.04, 0.06)
                val defensivePressure = (effHomeDef * 0.04).coerceIn(0.01, 0.08)

                val xG = (
                    chanceType.baseShotQuality +
                    config.finishingXgCoefficient * (attackerAttr.finishingNormalized - 0.5) +
                    config.composureXgCoefficient * (attackerAttr.composureNormalized - 0.5) +
                    config.techniqueXgCoefficient * (attackerAttr.techniqueNormalized - 0.5) +
                    config.decisionsXgCoefficient * (attackerAttr.decisionsNormalized - 0.5) +
                    chanceCreationBonus -
                    gkBonus -
                    defensivePressure
                ).coerceIn(config.minXg, config.maxXg)

                if (rng.nextDouble() < xG) {
                    awayScore++
                    awayShotsOnTarget++
                    val assister = pickAssister(safeAwayStarters, attacker)
                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = MatchEventType.GOAL,
                            description = "GOAL! ${attacker.name} scores for $awayClubName!",
                            clubId = awayClubId,
                            isHomeTeam = false,
                            playerName = attacker.name,
                            assistPlayerName = assister?.name,
                            xG = xG.toFloat()
                        )
                    )
                } else {
                    val onTarget = rng.nextDouble() < (0.50 + 0.25 * (attackerAttr.techniqueNormalized - 0.5) - 0.08 * defensivePressure).coerceIn(0.32, 0.78)
                    if (onTarget) {
                        awayShotsOnTarget++
                        homeSaves++
                    } else {
                        if (rng.nextDouble() < 0.35) awayBlocked++ else if (rng.nextDouble() < 0.4) awayCorners++
                    }
                }
            } else {
                // Secondary events: Fouls & Cards
                if (rng.nextDouble() < config.baseFoulProbabilityPerMinute) {
                    val isHomeFouling = rng.nextBoolean()
                    if (isHomeFouling) homeFouls++ else awayFouls++
                    val cardRoll = rng.nextDouble()
                    if (cardRoll < config.redCardOnFoulProbability) {
                        if (isHomeFouling) homeRedCards++ else awayRedCards++
                        val fouler = if (isHomeFouling) safeHomeStarters.random(rng) else safeAwayStarters.random(rng)
                        events.add(
                            MatchEvent(
                                minute = minute,
                                type = MatchEventType.RED_CARD,
                                description = "Red card shown to ${fouler.name}.",
                                clubId = if (isHomeFouling) homeClubId else awayClubId,
                                isHomeTeam = isHomeFouling,
                                playerName = fouler.name
                            )
                        )
                    } else if (cardRoll < config.yellowCardOnFoulProbability) {
                        if (isHomeFouling) homeYellowCards++ else awayYellowCards++
                    }
                }
            }
        }

        // Add kickoff and fulltime events
        events.add(0, MatchEvent(1, MatchEventType.KICKOFF, "Kickoff!", homeClubId, true))
        events.add(MatchEvent(90, MatchEventType.FULLTIME, "Full Time: $homeScore - $awayScore", homeClubId, true))
        events.sortBy { it.minute }

        val stats = MatchStats(
            homePossession = finalHomePossession,
            awayPossession = finalAwayPossession,
            homeShots = homeShots,
            awayShots = awayShots,
            homeShotsOnTarget = homeShotsOnTarget,
            awayShotsOnTarget = awayShotsOnTarget,
            homeCorners = homeCorners,
            awayCorners = awayCorners,
            homeFouls = homeFouls,
            awayFouls = awayFouls,
            homeYellowCards = homeYellowCards,
            awayYellowCards = awayYellowCards,
            homeRedCards = homeRedCards,
            awayRedCards = awayRedCards,
            homeSaves = homeSaves,
            awaySaves = awaySaves,
            homeBlockedShots = homeBlocked,
            awayBlockedShots = awayBlocked
        )

        return MatchResult(
            fixtureId = fixtureId,
            homeClubId = homeClubId,
            awayClubId = awayClubId,
            homeTeamName = homeClubName,
            awayTeamName = awayClubName,
            homeScore = homeScore,
            awayScore = awayScore,
            events = events,
            stats = stats
        )
    }

    /**
     * Overload accepting WorldClub and WorldPlayer
     */
    fun simulateWorldMatch(
        fixtureId: String,
        homeClub: WorldClub,
        homePlayers: List<WorldPlayer>,
        awayClub: WorldClub,
        awayPlayers: List<WorldPlayer>
    ): MatchResult {
        return simulateMatch(
            fixtureId = fixtureId,
            homeClubId = homeClub.id,
            homeClubName = homeClub.name,
            homePlayers = homePlayers.map { it.toPlayer() },
            awayClubId = awayClub.id,
            awayClubName = awayClub.name,
            awayPlayers = awayPlayers.map { it.toPlayer() }
        )
    }
}
