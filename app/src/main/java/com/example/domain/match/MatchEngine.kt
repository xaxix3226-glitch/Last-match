package com.example.domain.match

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.MatchStats
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import com.example.domain.tactics.TeamTactics
import java.util.Random
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Advanced tactical match simulation engine.
 *
 * Implements:
 * 1. TeamTactics (pressing, defensive line, passing style, tempo, width, tackling, counterattacks)
 * 2. Role suitability calculations (bounded 0.92 - 1.08 performance influence)
 * 3. In-match management: live adjustments, substitutions (up to 5), formation changes
 * 4. AI Managerial tactical identity and situational adaptations (trailing/leading/red cards)
 * 5. Deterministic, mathematically bounded xG and Poisson chance distributions
 */
class MatchEngine(
    private val seed: Long? = null,
    val config: MatchEngineConfig = MatchEngineConfig()
) {

    fun createLiveSession(
        fixtureId: String,
        homeClub: Club,
        homeStarters: List<Player>,
        awayClub: Club,
        awayStarters: List<Player>
    ): LiveMatchSession {
        return LiveMatchSession(
            fixtureId = fixtureId,
            homeClub = homeClub,
            initialHomeStarters = if (homeStarters.isNotEmpty()) homeStarters else homeClub.squad.take(11),
            awayClub = awayClub,
            initialAwayStarters = if (awayStarters.isNotEmpty()) awayStarters else awayClub.squad.take(11),
            seed = seed,
            config = config
        )
    }

    fun simulateMatch(
        fixtureId: String,
        homeClub: Club,
        homeStarters: List<Player>,
        awayClub: Club,
        awayStarters: List<Player>
    ): MatchResult {
        val session = createLiveSession(fixtureId, homeClub, homeStarters, awayClub, awayStarters)
        return session.runAll()
    }
}

/**
 * Stateful live match session allowing stepwise in-match management and tactical changes.
 */
class LiveMatchSession(
    val fixtureId: String,
    val homeClub: Club,
    initialHomeStarters: List<Player>,
    val awayClub: Club,
    initialAwayStarters: List<Player>,
    private val seed: Long? = null,
    val config: MatchEngineConfig = MatchEngineConfig()
) {
    val rng = if (seed != null) Random(seed) else Random()

    val activeHomePlayers = initialHomeStarters.toMutableList()
    val activeAwayPlayers = initialAwayStarters.toMutableList()

    val homeSubstitutes = (homeClub.substitutes.ifEmpty { homeClub.squad.filter { it.id !in activeHomePlayers.map { p -> p.id } } }).toMutableList()
    val awaySubstitutes = (awayClub.substitutes.ifEmpty { awayClub.squad.filter { it.id !in activeAwayPlayers.map { p -> p.id } } }).toMutableList()

    var homeFormation: Formation = homeClub.formation
    var awayFormation: Formation = awayClub.formation

    var homeMentality: Mentality = homeClub.mentality
    var awayMentality: Mentality = awayClub.mentality

    var homeTactics: TeamTactics = homeClub.tactics
    var awayTactics: TeamTactics = awayClub.tactics

    var homeSubsMade: Int = 0
    var awaySubsMade: Int = 0
    val maxSubs: Int = 5

    val homeRedCardedPlayerIds = mutableSetOf<String>()
    val awayRedCardedPlayerIds = mutableSetOf<String>()

    var currentMinute: Int = 0
    var isHalftime: Boolean = false
    var isFulltime: Boolean = false

    var homeScore: Int = 0
    var awayScore: Int = 0

    var homeShots: Int = 0
    var awayShots: Int = 0
    var homeShotsOnTarget: Int = 0
    var awayShotsOnTarget: Int = 0
    var homeCorners: Int = 0
    var awayCorners: Int = 0
    var homeFouls: Int = 0
    var awayFouls: Int = 0
    var homeYellowCards: Int = 0
    var awayYellowCards: Int = 0
    var homeRedCards: Int = 0
    var awayRedCards: Int = 0
    var homeSaves: Int = 0
    var awaySaves: Int = 0
    var homeBlockedShots: Int = 0
    var awayBlockedShots: Int = 0

    val events = mutableListOf<MatchEvent>()
    val matchInjuries = mutableListOf<com.example.domain.medical.MatchInjuryRecord>()
    val tacticalFeedback = mutableListOf<String>()

    private var homeRatings = TeamStrengthCalculator.calculateRatings(
        homeClub, activeHomePlayers, homeFormation, homeMentality, homeTactics, config, seed
    )
    private var awayRatings = TeamStrengthCalculator.calculateRatings(
        awayClub, activeAwayPlayers, awayFormation, awayMentality, awayTactics, config, seed?.plus(1)
    )

    init {
        // Kickoff event
        events.add(
            MatchEvent(
                minute = 1,
                type = MatchEventType.KICKOFF,
                description = "The referee blows the whistle to start the match! ${homeClub.name} host ${awayClub.name}.",
                clubId = homeClub.id,
                isHomeTeam = true
            )
        )
        currentMinute = 1
    }

    fun recalculateRatings() {
        homeRatings = TeamStrengthCalculator.calculateRatings(
            homeClub, activeHomePlayers, homeFormation, homeMentality, homeTactics, config, seed?.plus(currentMinute.toLong())
        )
        awayRatings = TeamStrengthCalculator.calculateRatings(
            awayClub, activeAwayPlayers, awayFormation, awayMentality, awayTactics, config, seed?.plus(currentMinute.toLong() + 100)
        )
    }

    fun changeMentality(isHome: Boolean, newMentality: Mentality) {
        if (isHome) {
            homeMentality = newMentality
            events.add(
                MatchEvent(
                    minute = currentMinute,
                    type = MatchEventType.TACTICAL_CHANGE,
                    description = "[TACTICS] ${homeClub.shortName} changed team mentality to ${newMentality.displayName}.",
                    clubId = homeClub.id,
                    isHomeTeam = true
                )
            )
        } else {
            awayMentality = newMentality
            events.add(
                MatchEvent(
                    minute = currentMinute,
                    type = MatchEventType.TACTICAL_CHANGE,
                    description = "[TACTICS] ${awayClub.shortName} changed team mentality to ${newMentality.displayName}.",
                    clubId = awayClub.id,
                    isHomeTeam = false
                )
            )
        }
        recalculateRatings()
    }

    fun changeTactics(isHome: Boolean, newTactics: TeamTactics) {
        if (isHome) {
            homeTactics = newTactics
            events.add(
                MatchEvent(
                    minute = currentMinute,
                    type = MatchEventType.TACTICAL_CHANGE,
                    description = "[TACTICS] ${homeClub.shortName} updated tactical instructions: Pressing: ${newTactics.pressingIntensity}, Tempo: ${newTactics.tempo}.",
                    clubId = homeClub.id,
                    isHomeTeam = true
                )
            )
        } else {
            awayTactics = newTactics
            events.add(
                MatchEvent(
                    minute = currentMinute,
                    type = MatchEventType.TACTICAL_CHANGE,
                    description = "[TACTICS] ${awayClub.shortName} updated tactical instructions.",
                    clubId = awayClub.id,
                    isHomeTeam = false
                )
            )
        }
        recalculateRatings()
    }

    fun changeFormation(isHome: Boolean, newFormation: Formation) {
        if (isHome) {
            homeFormation = newFormation
            events.add(
                MatchEvent(
                    minute = currentMinute,
                    type = MatchEventType.TACTICAL_CHANGE,
                    description = "[TACTICS] ${homeClub.shortName} switched shape to ${newFormation.displayName}.",
                    clubId = homeClub.id,
                    isHomeTeam = true
                )
            )
        } else {
            awayFormation = newFormation
            events.add(
                MatchEvent(
                    minute = currentMinute,
                    type = MatchEventType.TACTICAL_CHANGE,
                    description = "[TACTICS] ${awayClub.shortName} switched shape to ${newFormation.displayName}.",
                    clubId = awayClub.id,
                    isHomeTeam = false
                )
            )
        }
        recalculateRatings()
    }

    fun makeSubstitution(isHome: Boolean, playerOutId: String, playerInId: String): Boolean {
        val subsMade = if (isHome) homeSubsMade else awaySubsMade
        if (subsMade >= maxSubs) return false

        val activeList = if (isHome) activeHomePlayers else activeAwayPlayers
        val subList = if (isHome) homeSubstitutes else awaySubstitutes
        val club = if (isHome) homeClub else awayClub

        val outIdx = activeList.indexOfFirst { it.id == playerOutId }
        val inIdx = subList.indexOfFirst { it.id == playerInId }

        if (outIdx == -1 || inIdx == -1) return false

        val playerOut = activeList[outIdx]
        val playerIn = subList[inIdx]

        activeList[outIdx] = playerIn
        subList.removeAt(inIdx)

        if (isHome) homeSubsMade++ else awaySubsMade++

        events.add(
            MatchEvent(
                minute = currentMinute,
                type = MatchEventType.SUBSTITUTION,
                description = "[SUBSTITUTION] ${club.shortName}: ${playerIn.name} (${playerIn.position.shortName}) on for ${playerOut.name}.",
                clubId = club.id,
                isHomeTeam = isHome,
                playerName = playerIn.name
            )
        )

        recalculateRatings()
        return true
    }

    private fun aiManagerAdapt(minute: Int) {
        // Adapt home if AI controlled
        if (!homeClub.isUserControlled) {
            adaptAiTeam(isHome = true, minute)
        }
        // Adapt away if AI controlled
        if (!awayClub.isUserControlled) {
            adaptAiTeam(isHome = false, minute)
        }
    }

    private fun adaptAiTeam(isHome: Boolean, minute: Int) {
        val ownScore = if (isHome) homeScore else awayScore
        val oppScore = if (isHome) awayScore else homeScore
        val club = if (isHome) homeClub else awayClub
        val ownTactics = if (isHome) homeTactics else awayTactics
        val ownMentality = if (isHome) homeMentality else awayMentality
        val subsMade = if (isHome) homeSubsMade else awaySubsMade
        val subList = if (isHome) homeSubstitutes else awaySubstitutes
        val activeList = if (isHome) activeHomePlayers else activeAwayPlayers
        val ownRedCards = if (isHome) homeRedCardedPlayerIds.size else awayRedCardedPlayerIds.size

        // 1. Red card reaction
        if (ownRedCards > 0 && ownMentality != Mentality.DEFENSIVE && ownMentality != Mentality.VERY_DEFENSIVE) {
            if (isHome) {
                homeMentality = Mentality.DEFENSIVE
                homeTactics = homeTactics.copy(defensiveLine = "Deep", pressingIntensity = "Mid Block")
            } else {
                awayMentality = Mentality.DEFENSIVE
                awayTactics = awayTactics.copy(defensiveLine = "Deep", pressingIntensity = "Mid Block")
            }
            events.add(
                MatchEvent(
                    minute = minute,
                    type = MatchEventType.TACTICAL_CHANGE,
                    description = "[TACTICS] ${club.shortName} manager reorganises into a compact defensive block following the red card.",
                    clubId = club.id,
                    isHomeTeam = isHome
                )
            )
            recalculateRatings()
            return
        }

        // 2. Trailing in second half (minute 60+) -> Chase equaliser
        if (ownScore < oppScore && minute in listOf(62, 72, 80)) {
            val neededAggression = if (oppScore - ownScore >= 2 && minute >= 75) Mentality.VERY_ATTACKING else Mentality.ATTACKING
            if (ownMentality != neededAggression) {
                if (isHome) {
                    homeMentality = neededAggression
                    homeTactics = homeTactics.copy(pressingIntensity = "High Press", defensiveLine = "High Line", tempo = "Higher")
                } else {
                    awayMentality = neededAggression
                    awayTactics = awayTactics.copy(pressingIntensity = "High Press", defensiveLine = "High Line", tempo = "Higher")
                }
                events.add(
                    MatchEvent(
                        minute = minute,
                        type = MatchEventType.TACTICAL_CHANGE,
                        description = "[TACTICS] ${club.shortName} manager switches to High Press and ${neededAggression.displayName} mentality to chase the game.",
                        clubId = club.id,
                        isHomeTeam = isHome
                    )
                )
            }

            // AI attacking substitution
            if (subsMade < maxSubs && subList.isNotEmpty()) {
                val attackingSub = subList.firstOrNull { it.position.category == PositionCategory.FORWARD || it.position.category == PositionCategory.MIDFIELDER }
                val tiredMidOrFwd = activeList.filter { it.position.category != PositionCategory.GOALKEEPER }.minByOrNull { it.stamina }
                if (attackingSub != null && tiredMidOrFwd != null) {
                    makeSubstitution(isHome, tiredMidOrFwd.id, attackingSub.id)
                }
            }
            recalculateRatings()
        }

        // 3. Leading late in game (minute 75+) -> Protect lead
        if (ownScore > oppScore && minute == 76) {
            val protectiveMentality = Mentality.DEFENSIVE
            if (ownMentality != protectiveMentality) {
                if (isHome) {
                    homeMentality = protectiveMentality
                    homeTactics = homeTactics.copy(defensiveLine = "Deep", counterAttack = true, tempo = "Lower", pressingIntensity = "Low Block")
                } else {
                    awayMentality = protectiveMentality
                    awayTactics = awayTactics.copy(defensiveLine = "Deep", counterAttack = true, tempo = "Lower", pressingIntensity = "Low Block")
                }
                events.add(
                    MatchEvent(
                        minute = minute,
                        type = MatchEventType.TACTICAL_CHANGE,
                        description = "[TACTICS] ${club.shortName} manager shifts to a Deep Block with counter-attacking instructions to protect their lead.",
                        clubId = club.id,
                        isHomeTeam = isHome
                    )
                )
            }

            // AI defensive substitution
            if (subsMade < maxSubs && subList.isNotEmpty()) {
                val defensiveSub = subList.firstOrNull { it.position.category == PositionCategory.DEFENDER || it.position == Position.DM }
                val tiredAttacker = activeList.firstOrNull { it.position.category == PositionCategory.FORWARD }
                if (defensiveSub != null && tiredAttacker != null) {
                    makeSubstitution(isHome, tiredAttacker.id, defensiveSub.id)
                }
            }
            recalculateRatings()
        }
    }

    private fun executeShotSequence(
        minute: Int,
        isHome: Boolean,
        attackingClub: Club,
        attackingPlayers: List<Player>,
        defendingClub: Club,
        defendingPlayers: List<Player>,
        teamAttMultiplier: Double,
        opponentDefMultiplier: Double,
        isCounterAttack: Boolean = false
    ) {
        val dummyGk = PlayerMatchAttributes.from(Player("dummy_gk", "Goalkeeper", 25, Position.GK, 70, 70, 70, 70, 70, 70), config)
        val defendingGk = defendingPlayers.firstOrNull { it.position.category == PositionCategory.GOALKEEPER }
        val defendingGkAttr = if (defendingGk != null) PlayerMatchAttributes.from(defendingGk, config) else dummyGk

        val attacker = pickAttacker(attackingPlayers)
        val attackerAttr = PlayerMatchAttributes.from(attacker, config)

        // Roll chance type influenced by tactical instructions and counterattack
        val chanceType = if (isCounterAttack) {
            ChanceType.ONE_ON_ONE
        } else {
            rollChanceType(if (isHome) homeTactics else awayTactics)
        }

        if (isHome) homeShots++ else awayShots++

        // Tactical chance creation bonus
        val chanceCreationBonus = ((teamAttMultiplier - opponentDefMultiplier) * 0.05).coerceIn(-0.04, 0.06) +
                (if (isCounterAttack) 0.06 else 0.0)
        val defensivePressurePenalty = (opponentDefMultiplier * 0.04).coerceIn(0.01, 0.08)

        // Goalkeeper bonus
        val gkBonus = when (chanceType) {
            ChanceType.ONE_ON_ONE -> {
                (0.30 * defendingGkAttr.reflexesNormalized + 0.30 * defendingGkAttr.positioningNormalized + 0.40 * defendingGkAttr.oneOnOnesNormalized) * 0.12
            }
            ChanceType.HEADER -> {
                (0.40 * defendingGkAttr.positioningNormalized + 0.60 * defendingGkAttr.aerialAbilityNormalized) * 0.10
            }
            else -> {
                (0.35 * defendingGkAttr.reflexesNormalized + 0.35 * defendingGkAttr.positioningNormalized + 0.30 * defendingGkAttr.handlingNormalized) * 0.09
            }
        }

        // Explicit mathematical xG formula:
        val calculatedXg = (
            chanceType.baseShotQuality +
            config.finishingXgCoefficient * (attackerAttr.finishingNormalized - 0.5) +
            config.composureXgCoefficient * (attackerAttr.composureNormalized - 0.5) +
            config.techniqueXgCoefficient * (attackerAttr.techniqueNormalized - 0.5) +
            config.decisionsXgCoefficient * (attackerAttr.decisionsNormalized - 0.5) +
            chanceCreationBonus -
            gkBonus -
            defensivePressurePenalty
        ).coerceIn(config.minXg, config.maxXg)

        val shotRoll = rng.nextDouble()

        if (shotRoll < calculatedXg) {
            // GOAL
            if (isHome) {
                homeScore++
                homeShotsOnTarget++
            } else {
                awayScore++
                awayShotsOnTarget++
            }

            val assister = pickAssister(attackingPlayers, attacker)
            val assistText = if (assister != null) " (assisted by ${assister.name})" else ""
            val desc = when {
                isCounterAttack -> "COUNTERATTACK GOAL! Devastating break from deep, ${attacker.name} charges clear and slots it calmly into the corner$assistText! ($homeScore - $awayScore)"
                chanceType == ChanceType.ONE_ON_ONE -> "GOAL! ${attacker.name} beats the defensive line and rounds the keeper with sublime composure$assistText! ($homeScore - $awayScore)"
                chanceType == ChanceType.HEADER -> "GOAL! Towering header from ${attacker.name} into the top corner$assistText! ($homeScore - $awayScore)"
                chanceType == ChanceType.LONG_RANGE -> "WHAT A GOAL! ${attacker.name} unleashes a rocket from 25 yards out$assistText! ($homeScore - $awayScore)"
                chanceType == ChanceType.CLEAR_CHANCE -> "GOAL! ${attacker.name} arrives unmarked at the back post to tap in a clinical finish$assistText! ($homeScore - $awayScore)"
                else -> "GOAL! ${attacker.name} strikes crisply into the bottom corner$assistText! ($homeScore - $awayScore)"
            }

            events.add(
                MatchEvent(
                    minute = minute,
                    type = MatchEventType.GOAL,
                    description = desc,
                    clubId = attackingClub.id,
                    isHomeTeam = isHome,
                    playerName = attacker.name,
                    assistPlayerName = assister?.name,
                    xG = calculatedXg.toFloat()
                )
            )
        } else {
            // On target / Woodwork / Save / Blocked / Corner
            val onTargetProb = (0.50 + 0.25 * (attackerAttr.techniqueNormalized - 0.5) - 0.08 * defensivePressurePenalty).coerceIn(0.32, 0.78)
            val isOnTarget = rng.nextDouble() < onTargetProb

            if (isOnTarget) {
                if (isHome) {
                    homeShotsOnTarget++
                    awaySaves++
                } else {
                    awayShotsOnTarget++
                    homeSaves++
                }

                if (rng.nextDouble() < 0.08) {
                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = MatchEventType.WOODWORK,
                            description = "OFF THE WOODWORK! ${attacker.name}'s stinging strike rattles the post!",
                            clubId = attackingClub.id,
                            isHomeTeam = isHome,
                            playerName = attacker.name,
                            xG = calculatedXg.toFloat()
                        )
                    )
                } else {
                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = MatchEventType.SAVE,
                            description = "Superb save by ${defendingGkAttr.player.name} to deny ${attacker.name}'s goalbound shot!",
                            clubId = defendingClub.id,
                            isHomeTeam = !isHome,
                            playerName = defendingGkAttr.player.name,
                            xG = calculatedXg.toFloat()
                        )
                    )
                }
            } else {
                if (rng.nextDouble() < 0.35) {
                    val blocker = pickDefender(defendingPlayers)
                    if (isHome) homeBlockedShots++ else awayBlockedShots++
                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = MatchEventType.BLOCKED_SHOT,
                            description = "Crucial block by ${blocker.name} to deflect ${attacker.name}'s effort.",
                            clubId = defendingClub.id,
                            isHomeTeam = !isHome,
                            playerName = blocker.name
                        )
                    )
                } else if (rng.nextDouble() < 0.40) {
                    if (isHome) homeCorners++ else awayCorners++
                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = MatchEventType.CORNER,
                            description = "${attacker.name}'s shot is deflected wide for a corner kick.",
                            clubId = attackingClub.id,
                            isHomeTeam = isHome,
                            playerName = attacker.name
                        )
                    )
                } else {
                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = MatchEventType.SHOT,
                            description = "${attacker.name} fires a shot from an angle, but it flashes wide of the target.",
                            clubId = attackingClub.id,
                            isHomeTeam = isHome,
                            playerName = attacker.name
                        )
                    )
                }
            }
        }
    }

    private fun rollChanceType(tactics: TeamTactics): ChanceType {
        val roll = rng.nextDouble()
        // Tactical influence on chance type
        return when {
            tactics.passingStyle == "Long Ball" && roll < 0.35 -> ChanceType.HEADER
            tactics.chanceCreation == "Shoot on Sight" && roll < 0.30 -> ChanceType.LONG_RANGE
            roll < 0.15 -> ChanceType.ONE_ON_ONE
            roll < 0.30 -> ChanceType.HEADER
            roll < 0.50 -> ChanceType.CLEAR_CHANCE
            roll < 0.70 -> ChanceType.LONG_RANGE
            else -> ChanceType.NORMAL_CHANCE
        }
    }

    private fun pickAttacker(players: List<Player>): Player {
        val forwards = players.filter { it.position.category == PositionCategory.FORWARD }
        val midfielders = players.filter { it.position.category == PositionCategory.MIDFIELDER }
        val roll = rng.nextDouble()
        return when {
            forwards.isNotEmpty() && roll < 0.65 -> forwards[rng.nextInt(forwards.size)]
            midfielders.isNotEmpty() && roll < 0.90 -> midfielders[rng.nextInt(midfielders.size)]
            players.isNotEmpty() -> players[rng.nextInt(players.size)]
            else -> Player("dummy", "Attacker", 25, Position.ST, 70, 70, 70, 70, 70, 70)
        }
    }

    private fun pickAssister(players: List<Player>, scorer: Player): Player? {
        val candidates = players.filter { it.id != scorer.id && it.position.category != PositionCategory.GOALKEEPER }
        return if (candidates.isNotEmpty() && rng.nextDouble() < 0.75) {
            val mids = candidates.filter { it.position.category == PositionCategory.MIDFIELDER }
            if (mids.isNotEmpty() && rng.nextDouble() < 0.60) mids[rng.nextInt(mids.size)]
            else candidates[rng.nextInt(candidates.size)]
        } else null
    }

    private fun pickDefender(players: List<Player>): Player {
        val defs = players.filter { it.position.category == PositionCategory.DEFENDER }
        return if (defs.isNotEmpty()) defs[rng.nextInt(defs.size)]
        else pickAttacker(players)
    }

    fun stepMinute(): Boolean {
        if (currentMinute >= 90) {
            isFulltime = true
            return false
        }

        currentMinute++

        // Half-time event
        if (currentMinute == 45) {
            isHalftime = true
            events.add(
                MatchEvent(
                    minute = 45,
                    type = MatchEventType.HALFTIME,
                    description = "Half-Time whistle blows! ${homeClub.shortName} $homeScore - $awayScore ${awayClub.shortName}. Tactical adjustments ahead for both managers.",
                    clubId = homeClub.id,
                    isHomeTeam = true
                )
            )
        }

        // AI tactical adaptation
        aiManagerAdapt(currentMinute)

        // Fatigue factor: increases in second half, and higher if tempo/pressing is high
        val homeFatigueBonus = if (homeTactics.pressingIntensity == "Gegenpress" || homeTactics.tempo == "Higher") 0.08 else 0.0
        val awayFatigueBonus = if (awayTactics.pressingIntensity == "Gegenpress" || awayTactics.tempo == "Higher") 0.08 else 0.0
        val secondHalfFatigue = if (currentMinute > 65) 1.05 else 1.0

        val homeRedPenalty = (1.0 - (homeRedCardedPlayerIds.size * 0.12)).coerceAtLeast(0.5)
        val awayRedPenalty = (1.0 - (awayRedCardedPlayerIds.size * 0.12)).coerceAtLeast(0.5)

        val effectiveHomeAtt = homeRatings.attackMultiplier * homeRedPenalty
        val effectiveAwayAtt = awayRatings.attackMultiplier * awayRedPenalty
        val effectiveHomeDef = (homeRatings.defenceMultiplier * homeRedPenalty * (1.0 - homeFatigueBonus)).coerceAtLeast(0.4)
        val effectiveAwayDef = (awayRatings.defenceMultiplier * awayRedPenalty * (1.0 - awayFatigueBonus)).coerceAtLeast(0.4)

        // Base shot rates
        val homeTempoFactor = if (homeTactics.tempo == "Higher") 1.10 else if (homeTactics.tempo == "Lower") 0.90 else 1.0
        val awayTempoFactor = if (awayTactics.tempo == "Higher") 1.10 else if (awayTactics.tempo == "Lower") 0.90 else 1.0

        val homeShotRate = (config.baseShotRate * (effectiveHomeAtt / effectiveAwayDef) * config.homeAdvantageShotMultiplier * secondHalfFatigue * homeTempoFactor)
            .coerceIn(config.minShotRate, config.maxShotRate)
        val awayShotRate = (config.baseShotRate * (effectiveAwayAtt / effectiveHomeDef) * 1.0 * secondHalfFatigue * awayTempoFactor)
            .coerceIn(config.minShotRate, config.maxShotRate)

        val homeShotProb = 1.0 - exp(-homeShotRate)
        val awayShotProb = 1.0 - exp(-awayShotRate)

        // Counterattack trigger check:
        // If defending team plays High Line and attacking team has counterAttack = true or fast forward
        val homeExploitsAwayHighLine = awayTactics.defensiveLine == "High Line" && (homeTactics.counterAttack || activeHomePlayers.any { it.pace >= 75 })
        val awayExploitsHomeHighLine = homeTactics.defensiveLine == "High Line" && (awayTactics.counterAttack || activeAwayPlayers.any { it.pace >= 75 })

        // Check for shots
        if (rng.nextDouble() < homeShotProb) {
            val isCounter = homeExploitsAwayHighLine && rng.nextDouble() < 0.40
            executeShotSequence(
                minute = currentMinute,
                isHome = true,
                attackingClub = homeClub,
                attackingPlayers = activeHomePlayers,
                defendingClub = awayClub,
                defendingPlayers = activeAwayPlayers,
                teamAttMultiplier = effectiveHomeAtt,
                opponentDefMultiplier = effectiveAwayDef,
                isCounterAttack = isCounter
            )
        } else if (rng.nextDouble() < awayShotProb) {
            val isCounter = awayExploitsHomeHighLine && rng.nextDouble() < 0.40
            executeShotSequence(
                minute = currentMinute,
                isHome = false,
                attackingClub = awayClub,
                attackingPlayers = activeAwayPlayers,
                defendingClub = homeClub,
                defendingPlayers = activeHomePlayers,
                teamAttMultiplier = effectiveAwayAtt,
                opponentDefMultiplier = effectiveHomeDef,
                isCounterAttack = isCounter
            )
        } else {
            // Secondary match events: Pressing Turnovers, Fouls, Cards, Injuries
            val pressingTurnoverRoll = rng.nextDouble()
            val homeHighPress = homeTactics.pressingIntensity in listOf("High Press", "Gegenpress")
            val awayHighPress = awayTactics.pressingIntensity in listOf("High Press", "Gegenpress")

            if (homeHighPress && pressingTurnoverRoll < 0.05) {
                // Home team forces high turnover
                events.add(
                    MatchEvent(
                        minute = currentMinute,
                        type = MatchEventType.PASSING_PHASE,
                        description = "HIGH PRESS: ${homeClub.shortName} aggressively trap the opponent and win possession in the attacking third!",
                        clubId = homeClub.id,
                        isHomeTeam = true
                    )
                )
            } else if (awayHighPress && pressingTurnoverRoll < 0.10) {
                // Away team forces high turnover
                events.add(
                    MatchEvent(
                        minute = currentMinute,
                        type = MatchEventType.PASSING_PHASE,
                        description = "HIGH PRESS: ${awayClub.shortName} force an errant pass through aggressive Gegenpressing!",
                        clubId = awayClub.id,
                        isHomeTeam = false
                    )
                )
            } else {
                val secondaryRoll = rng.nextDouble()
                val foulChance = config.baseFoulProbabilityPerMinute * (
                    if (homeTactics.tacklingIntensity == "Aggressive" || awayTactics.tacklingIntensity == "Aggressive") 1.25 else 1.0
                )

                if (secondaryRoll < foulChance) {
                    val isHomeFouling = rng.nextBoolean()
                    val foulingClub = if (isHomeFouling) homeClub else awayClub
                    val fouledClub = if (isHomeFouling) awayClub else homeClub
                    val fouler = pickDefender(if (isHomeFouling) activeHomePlayers else activeAwayPlayers)

                    if (isHomeFouling) homeFouls++ else awayFouls++

                    val cardRoll = rng.nextDouble()
                    when {
                        cardRoll < config.redCardOnFoulProbability -> {
                            if (isHomeFouling) {
                                homeRedCards++
                                homeRedCardedPlayerIds.add(fouler.id)
                                activeHomePlayers.removeAll { it.id == fouler.id }
                            } else {
                                awayRedCards++
                                awayRedCardedPlayerIds.add(fouler.id)
                                activeAwayPlayers.removeAll { it.id == fouler.id }
                            }
                            events.add(
                                MatchEvent(
                                    minute = currentMinute,
                                    type = MatchEventType.RED_CARD,
                                    description = "STRAIGHT RED CARD! Reckless, dangerous tackle by ${fouler.name}! ${foulingClub.shortName} down to 10 men!",
                                    clubId = foulingClub.id,
                                    isHomeTeam = isHomeFouling,
                                    playerName = fouler.name
                                )
                            )
                            recalculateRatings()
                        }
                        cardRoll < config.yellowCardOnFoulProbability -> {
                            if (isHomeFouling) homeYellowCards++ else awayYellowCards++
                            events.add(
                                MatchEvent(
                                    minute = currentMinute,
                                    type = MatchEventType.YELLOW_CARD,
                                    description = "Yellow card shown to ${fouler.name} after halting an attack cynically.",
                                    clubId = foulingClub.id,
                                    isHomeTeam = isHomeFouling,
                                    playerName = fouler.name
                                )
                            )
                        }
                        else -> {
                            events.add(
                                MatchEvent(
                                    minute = currentMinute,
                                    type = MatchEventType.FOUL,
                                    description = "Foul by ${fouler.name}. Free kick awarded to ${fouledClub.shortName}.",
                                    clubId = foulingClub.id,
                                    isHomeTeam = isHomeFouling,
                                    playerName = fouler.name
                                )
                            )
                        }
                    }
                } else if (secondaryRoll < foulChance + config.injuryProbabilityPerMinute) {
                    val isHomeInjured = rng.nextBoolean()
                    val injuredClub = if (isHomeInjured) homeClub else awayClub
                    val activeList = if (isHomeInjured) activeHomePlayers else activeAwayPlayers
                    val subList = if (isHomeInjured) homeSubstitutes else awaySubstitutes
                    val subsMade = if (isHomeInjured) homeSubsMade else awaySubsMade
                    val oppTactics = if (isHomeInjured) awayTactics else homeTactics
                    val contactMod = if (oppTactics.tacklingIntensity == "Aggressive") 1.30f else 1.0f

                    if (activeList.isNotEmpty()) {
                        val victim = activeList[rng.nextInt(activeList.size)]
                        val injury = com.example.domain.medical.InjuryRiskEngine.rollMatchInjury(
                            player = victim,
                            currentMinute = currentMinute,
                            contactIntensityModifier = contactMod,
                            seed = seed?.let { it + currentMinute }
                        )

                        if (injury != null) {
                            matchInjuries.add(
                                com.example.domain.medical.MatchInjuryRecord(
                                    playerId = victim.id,
                                    playerName = victim.name,
                                    clubId = injuredClub.id,
                                    injury = injury
                                )
                            )

                            val isKnock = injury.severity == com.example.domain.medical.InjurySeverity.KNOCK
                            val desc = if (isKnock) {
                                "KNOCK: ${victim.name} (${injuredClub.shortName}) receives sideline medical treatment for ${injury.injuryName} but plays through the pain."
                            } else {
                                "INJURY: ${victim.name} (${injuredClub.shortName}) suffers ${injury.injuryName} (${injury.severity.displayName}) and cannot continue!"
                            }

                            events.add(
                                MatchEvent(
                                    minute = currentMinute,
                                    type = MatchEventType.INJURY,
                                    description = desc,
                                    clubId = injuredClub.id,
                                    isHomeTeam = isHomeInjured,
                                    playerName = victim.name
                                )
                            )

                            // For time-off injuries, substitute player off immediately
                            if (!isKnock) {
                                if (subsMade < maxSubs && subList.isNotEmpty()) {
                                    val replacement = subList.firstOrNull { it.position.category == victim.position.category }
                                        ?: subList.first()
                                    makeSubstitution(isHomeInjured, victim.id, replacement.id)
                                } else {
                                    activeList.removeAll { it.id == victim.id }
                                    events.add(
                                        MatchEvent(
                                            minute = currentMinute,
                                            type = MatchEventType.INJURY,
                                            description = "${victim.name} is stretchered off. ${injuredClub.shortName} have no remaining substitutions and must finish with 10 men!",
                                            clubId = injuredClub.id,
                                            isHomeTeam = isHomeInjured,
                                            playerName = victim.name
                                        )
                                    )
                                    recalculateRatings()
                                }
                            }
                        } else {
                            events.add(
                                MatchEvent(
                                    minute = currentMinute,
                                    type = MatchEventType.INJURY,
                                    description = "Stoppage in play: ${victim.name} goes down after a challenge, but rises quickly after physio assessment.",
                                    clubId = injuredClub.id,
                                    isHomeTeam = isHomeInjured,
                                    playerName = victim.name
                                )
                            )
                        }
                    }
                }
            }
        }

        // Full-time whistle
        if (currentMinute == 90) {
            isFulltime = true
            events.add(
                MatchEvent(
                    minute = 90,
                    type = MatchEventType.FULLTIME,
                    description = "Full-Time! The referee signals the end of the match. Final score: ${homeClub.name} $homeScore - $awayScore ${awayClub.name}.",
                    clubId = homeClub.id,
                    isHomeTeam = true
                )
            )
            return false
        }

        return true
    }

    fun stepToMinute(target: Int) {
        val safeTarget = target.coerceIn(1, 90)
        while (currentMinute < safeTarget && !isFulltime) {
            stepMinute()
        }
    }

    fun runAll(): MatchResult {
        while (!isFulltime && currentMinute < 90) {
            stepMinute()
        }
        return toMatchResult()
    }

    fun toMatchResult(): MatchResult {
        // Calculate final possession based on midfield comparison and tactical settings
        val totalMidfield = homeRatings.midfieldRating + awayRatings.midfieldRating
        val baseHomePossession = if (totalMidfield > 0f) {
            ((homeRatings.midfieldRating / totalMidfield) * 100).roundToInt()
        } else 50

        val homeTacticsPoss = if (homeTactics.passingStyle == "Short") 2 else if (homeTactics.passingStyle == "Long Ball") -3 else 0
        val awayTacticsPoss = if (awayTactics.passingStyle == "Short") 2 else if (awayTactics.passingStyle == "Long Ball") -3 else 0

        val finalHomePossession = (baseHomePossession + homeTacticsPoss - awayTacticsPoss).coerceIn(30, 70)
        val finalAwayPossession = 100 - finalHomePossession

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
            homeBlockedShots = homeBlockedShots,
            awayBlockedShots = awayBlockedShots
        )

        return MatchResult(
            fixtureId = fixtureId,
            homeClubId = homeClub.id,
            awayClubId = awayClub.id,
            homeTeamName = homeClub.name,
            awayTeamName = awayClub.name,
            homeScore = homeScore,
            awayScore = awayScore,
            events = events,
            stats = stats,
            matchInjuries = matchInjuries
        )
    }
}
