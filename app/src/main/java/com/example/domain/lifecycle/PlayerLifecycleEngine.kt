package com.example.domain.lifecycle

import com.example.data.model.Club
import com.example.data.model.DevelopmentSnapshot
import com.example.data.model.GameState
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerAward
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.league.FixtureGenerator
import com.example.domain.league.LeagueTableCalculator
import com.example.domain.lineup.LineupValidator
import com.example.world.model.Nationality
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import java.util.Random
import kotlin.math.roundToInt

/**
 * Highly configurable parameters governing ageing, retirement probability curves,
 * youth intake distributions, and season transitions.
 */
data class LifecycleConfig(
    val minRetirementAge: Int = 30,
    val standardRetirementAgeCeiling: Int = 40,
    val youthIntakeMinAge: Int = 12,
    val youthIntakeMaxAge: Int = 18,
    val youthIntakeCountPerClub: Int = 4,
    // Base probability by age (from 30 onward)
    val baseRetirementProbabilities: Map<Int, Double> = mapOf(
        30 to 0.02,
        31 to 0.04,
        32 to 0.07,
        33 to 0.12,
        34 to 0.22,
        35 to 0.35,
        36 to 0.52,
        37 to 0.70,
        38 to 0.82,
        39 to 0.90,
        40 to 0.95,
        41 to 0.98,
        42 to 0.99
    ),
    val highInjuryRateModifier: Double = 0.12,
    val activeInjuryModifier: Double = 0.10,
    val lowPlayingTimeModifier: Double = 0.10, // < 5 appearances
    val highStaminaModifier: Double = -0.10,   // >= 75 stamina
    val eliteAbilityModifier: Double = -0.12,  // CA >= 80
    val professionalPersonalityModifier: Double = -0.06, // Model Professional or Resolute
    val goalkeeperLongevityModifier: Double = -0.08      // Goalkeepers enjoy longer careers
)

data class SeasonTransitionResult(
    val updatedGameState: GameState,
    val updatedWorldDatabase: WorldDatabase,
    val newlyRetiredPlayers: List<Player>,
    val newlyGeneratedYouth: List<Player>,
    val seasonAwards: List<PlayerAward>
)

object PlayerLifecycleEngine {

    /**
     * Calculates the deterministic retirement probability for a player based on age,
     * injury history, current fitness, playing time, personality, position and overall ability.
     */
    fun calculateRetirementProbability(
        player: Player,
        config: LifecycleConfig = LifecycleConfig()
    ): Double {
        if (player.age < config.minRetirementAge) return 0.0
        if (player.age >= 43) return 0.999

        val baseProb = config.baseRetirementProbabilities[player.age]
            ?: (0.95 + (player.age - 40) * 0.01)

        var probability = baseProb

        // Injury history / proneness modifier
        if (player.injury.injuryProneness >= 12) {
            probability += config.highInjuryRateModifier
        }
        if (player.injury.isInjured) {
            probability += config.activeInjuryModifier
        }

        // Playing time modifier: fringe players with few appearances retire earlier
        if (player.stats.appearances < 5) {
            probability += config.lowPlayingTimeModifier
        }

        // High fitness & stamina slows retirement
        if (player.stamina >= 75) {
            probability += config.highStaminaModifier
        }

        // Elite ability slows retirement (legendary players linger)
        if (player.overall >= 80) {
            probability += config.eliteAbilityModifier
        }

        // Goalkeepers enjoy greater longevity in professional football
        if (player.position.category == PositionCategory.GOALKEEPER) {
            probability += config.goalkeeperLongevityModifier
        }

        // High professionalism & determination slows retirement
        if (player.personality == Personality.MODEL_PROFESSIONAL ||
            player.personality == Personality.RESOLUTE ||
            player.personality == Personality.DRIVEN
        ) {
            probability += config.professionalPersonalityModifier
        }

        return probability.coerceIn(0.005, 0.995)
    }

    /**
     * Determines which players in a squad retire, using deterministic randomness if seed provided.
     */
    fun processRetirementsForSquad(
        squad: List<Player>,
        seasonYear: Int,
        config: LifecycleConfig = LifecycleConfig(),
        seed: Long? = null
    ): Pair<List<Player>, List<Player>> {
        val activePlayers = mutableListOf<Player>()
        val retiredPlayers = mutableListOf<Player>()

        squad.forEachIndexed { idx, player ->
            if (player.age < config.minRetirementAge) {
                activePlayers.add(player)
            } else {
                val playerSeed = seed?.let { it + player.id.hashCode() + idx }
                val rng = Random(playerSeed ?: (seasonYear * 1000L + player.id.hashCode()))
                val prob = calculateRetirementProbability(player, config)
                val willRetire = rng.nextDouble() < prob

                if (willRetire) {
                    val retiredPlayer = player.copy(
                        isRetired = true,
                        developmentHistory = player.developmentHistory + DevelopmentSnapshot(
                            matchday = 38,
                            seasonYear = seasonYear,
                            currentAbility = player.overall,
                            delta = 0,
                            reason = "Announced retirement from professional football at age ${player.age}"
                        )
                    )
                    retiredPlayers.add(retiredPlayer)
                } else {
                    activePlayers.add(player)
                }
            }
        }

        return Pair(activePlayers, retiredPlayers)
    }

    /**
     * Generates a batch of new youth intake players for a club.
     * Generates players from age 12 to 18 with realistic potential distributions.
     * Clubs with higher youth academy facilities produce higher CA and elite PA prospects.
     */
    fun generateYouthIntakeForClub(
        clubId: String,
        clubName: String,
        youthAcademyRating: Int, // 1 to 20
        seasonYear: Int,
        nationalities: List<Nationality>,
        coachingQuality: Int = 14,
        clubReputation: Int = 75,
        region: String = "",
        config: LifecycleConfig = LifecycleConfig(),
        seed: Long? = null
    ): List<Player> {
        val rng = Random(seed ?: (seasonYear * 31337L + clubId.hashCode()))
        val englishNat = nationalities.firstOrNull { it.id == "nat_eng" } ?: nationalities.first()

        val youthSquad = mutableListOf<Player>()
        val positionsPool = listOf(
            Position.GK,
            Position.CB,
            Position.LB,
            Position.RB,
            Position.DM,
            Position.CM,
            Position.AM,
            Position.RW,
            Position.LW,
            Position.ST
        )

        val count = config.youthIntakeCountPerClub

        for (i in 0 until count) {
            // Guaranteed unique ID per intake batch
            val playerId = "ply_youth_${clubId}_${seasonYear}_$i"

            // Position distributed across roles
            val pos = positionsPool[i % positionsPool.size]

            // Nationality: domestic preference with international scouting exposure
            val nat = if (rng.nextFloat() < 0.75f) {
                englishNat
            } else {
                nationalities[rng.nextInt(nationalities.size)]
            }

            val fName = nat.firstNames[rng.nextInt(nat.firstNames.size)]
            val sName = nat.surnames[rng.nextInt(nat.surnames.size)]

            // Age: 12 to 18
            val minAge = config.youthIntakeMinAge.coerceAtLeast(12)
            val maxAge = config.youthIntakeMaxAge.coerceAtMost(18)
            val age = minAge + rng.nextInt((maxAge - minAge + 1).coerceAtLeast(1))
            val birthYear = seasonYear - age
            val birthMonth = 1 + rng.nextInt(12)
            val birthDay = 1 + rng.nextInt(28)

            // Current Ability scaled by youth academy (1-20) and coaching
            val facilityCaBoost = (youthAcademyRating / 20.0) * 6.5 + (coachingQuality / 20.0) * 3.5
            val targetOverall = (36 + facilityCaBoost + (rng.nextGaussian() * 3.5)).roundToInt().coerceIn(30, 68)

            // Potential Ability: Stronger recruitment & reputation gives higher potential
            val facilityPaBoost = (youthAcademyRating / 20.0) * 18.0 + (clubReputation / 100.0) * 6.0
            val talentRoll = rng.nextDouble()
            val potential = when {
                talentRoll < 0.08 -> (86 + (youthAcademyRating / 2) + rng.nextInt(6)).coerceIn(86, 99) // Generational prodigy (rare)
                talentRoll < 0.35 -> (73 + facilityPaBoost.toInt() / 2 + rng.nextInt(10)).coerceIn(73, 92) // High potential
                else -> (targetOverall + 14 + (rng.nextGaussian() * 6).roundToInt()).coerceIn(targetOverall + 5, 84) // Average prospect
            }.coerceIn(targetOverall, 99)

            val pace = (targetOverall + (rng.nextGaussian() * 5).roundToInt() + if (pos.category == PositionCategory.FORWARD) 6 else 0).coerceIn(30, 95)
            val passing = (targetOverall + (rng.nextGaussian() * 5).roundToInt() + if (pos.category == PositionCategory.MIDFIELDER) 6 else 0).coerceIn(30, 95)
            val shooting = (targetOverall + (rng.nextGaussian() * 5).roundToInt() + if (pos == Position.ST) 7 else -8).coerceIn(25, 95)
            val defending = (targetOverall + (rng.nextGaussian() * 5).roundToInt() + if (pos.category == PositionCategory.DEFENDER || pos == Position.GK) 8 else -10).coerceIn(25, 95)
            val stamina = (65 + rng.nextInt(20)).coerceIn(50, 90)
            val morale = (80 + rng.nextInt(15)).coerceIn(60, 99)

            val personality = Personality.entries[rng.nextInt(Personality.entries.size)]
            val height = when (pos.category) {
                PositionCategory.GOALKEEPER -> 184 + rng.nextInt(10)
                PositionCategory.DEFENDER -> 178 + rng.nextInt(12)
                PositionCategory.MIDFIELDER -> 172 + rng.nextInt(12)
                PositionCategory.FORWARD -> 174 + rng.nextInt(14)
            }
            val weight = (height - 108 + rng.nextInt(10)).coerceIn(58, 88)
            val foot = if (rng.nextInt(10) < 2) "Left" else "Right"

            val youthPlayer = Player(
                id = playerId,
                name = "$fName $sName",
                age = age,
                position = pos,
                pace = pace,
                passing = passing,
                shooting = shooting,
                defending = defending,
                stamina = stamina,
                morale = morale,
                nationality = nat.demonym,
                currentAbility = targetOverall,
                potentialAbility = potential,
                personality = personality,
                physical = PlayerPhysicalProfile(heightCm = height, weightKg = weight, preferredFoot = foot),
                stats = PlayerCareerStats(),
                formRating = 7.0f,
                developmentHistory = listOf(
                    DevelopmentSnapshot(
                        matchday = 1,
                        seasonYear = seasonYear,
                        currentAbility = targetOverall,
                        delta = 0,
                        reason = "Annual youth intake class of $seasonYear ($clubName Academy: $youthAcademyRating/20)"
                    )
                ),
                awards = emptyList(),
                birthYear = birthYear,
                birthMonth = birthMonth,
                birthDay = birthDay,
                isRetired = false,
                contractExpiryYear = seasonYear + 3,
                role = "Youth Prospect",
                trainingFocus = "Balanced",
                trainingIntensity = "Normal"
            )

            youthSquad.add(youthPlayer)
        }

        return youthSquad
    }

    /**
     * Executes the complete season transition in a safe, repeatable, and idempotent order:
     * 1. Check duplicate prevention: error if season already transitioned
     * 2. Finish competitions and record awards and statistics
     * 3. Advance calendar date to the new season
     * 4. Age all players via Date of Birth
     * 5. Process retirements from age 30 onward and preserve retired records
     * 6. Process contracts and squad departures
     * 7. Generate annual youth intake and replenish squad vacancies
     * 8. Update starting lineups to guarantee valid 11 starters
     * 9. Generate new season schedule
     * 10. Record season transition as completed
     */
    fun processSeasonTransition(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        config: LifecycleConfig = LifecycleConfig(),
        seed: Long? = null
    ): SeasonTransitionResult {
        val currentSeason = gameState.seasonYear

        // 1. Duplicate prevention
        if (gameState.processedTransitionSeasons.contains(currentSeason)) {
            throw IllegalStateException("Season $currentSeason has already been transitioned. Duplicate transition prevented.")
        }

        val rng = Random(seed ?: (currentSeason * 65537L + 12345L))

        // 2. Finish competitions & record awards
        val standings = LeagueTableCalculator.calculateStandings(
            clubs = gameState.clubs,
            fixtures = gameState.fixtures,
            userClubId = gameState.userClubId
        )

        // 2. Compute season awards and award ceremonies using AwardsEngine
        val awardCeremonies = com.example.domain.history.AwardsEngine.calculateSeasonAwards(gameState, standings)
        val newAwards = mutableListOf<PlayerAward>()
        awardCeremonies.forEach { ceremony ->
            newAwards.add(
                PlayerAward(
                    id = "awd_${ceremony.awardTitle.replace(" ", "_").lowercase()}_${currentSeason}_${ceremony.winner.playerId}",
                    title = ceremony.awardTitle,
                    year = currentSeason,
                    competitionName = ceremony.competitionName,
                    description = "${ceremony.description} (${ceremony.winner.headlineStat})"
                )
            )
        }

        val awardsMap = newAwards.groupBy { it.id.substringAfterLast("_") }

        // Evaluate all-time records
        val allTimeRecords = com.example.domain.history.AllTimeRecordsTracker.evaluateRecords(gameState)

        // 3. Advance calendar date
        val newSeasonYear = currentSeason + 1
        val newCalendarDate = "$newSeasonYear-08-08"

        // Process expired loans at season transition (mandatory purchases or returning players to parent clubs)
        val loanExpiryResult = com.example.domain.loan.LoanExecutionEngine.processExpiredLoans(
            gameState = gameState,
            worldDatabase = worldDatabase,
            currentCalendarDate = newCalendarDate
        )
        val activeGameState = loanExpiryResult.updatedGameState
        val activeWorldDb = loanExpiryResult.updatedWorldDatabase

        // Nationalities list for youth intake
        val natsList = activeWorldDb.nationalities.values.toList()

        val allNewlyRetired = mutableListOf<Player>()
        val allNewlyIntake = mutableListOf<Player>()
        val allStaffProgressionEvents = mutableListOf<com.example.data.model.WorldEvent>()
        val updatedClubs = mutableListOf<Club>()

        // 4, 5, 6, 7 & 8: Ageing, Retirement, Youth Intake, and Lineup validation per club
        for (club in activeGameState.clubs) {
            // Get facility ratings from world database if available, or default
            val worldClub = activeWorldDb.clubs[club.id]
            val youthAcademy = worldClub?.facilities?.youthAcademy ?: 14
            val coaching = worldClub?.facilities?.trainingFacilities ?: 14
            val reputation = worldClub?.reputation ?: club.reputation
            val clubRegion = worldClub?.countryId ?: ""

            // Calculate club standing and historical season record
            val clubStanding = standings.firstOrNull { it.clubId == club.id }
            val clubPos = (standings.indexOfFirst { it.clubId == club.id } + 1).coerceAtLeast(1)
            val achievement = when (clubPos) {
                1 -> "League Champions"
                2 -> "Runners-up"
                in 3..4 -> "Play-off Qualifiers"
                in (standings.size - 2)..standings.size -> "Relegated"
                else -> "Mid-table Finish"
            }
            val clubSeasonHistoryEntry = com.example.domain.history.ClubSeasonHistory(
                seasonYear = currentSeason,
                competitionId = gameState.competitionId,
                competitionName = club.divisionName,
                divisionName = club.divisionName,
                position = clubPos,
                played = clubStanding?.played ?: 0,
                won = clubStanding?.won ?: 0,
                drawn = clubStanding?.drawn ?: 0,
                lost = clubStanding?.lost ?: 0,
                goalsFor = clubStanding?.goalsFor ?: 0,
                goalsAgainst = clubStanding?.goalsAgainst ?: 0,
                points = clubStanding?.points ?: 0,
                achievement = achievement
            )
            val updatedClubHistory = club.seasonHistory + clubSeasonHistoryEntry
            val updatedHonours = if (clubPos == 1) {
                club.honours + com.example.domain.history.ClubHonour(
                    id = "hon_${currentSeason}_${club.id}",
                    title = "League Champions",
                    year = currentSeason,
                    competitionName = club.divisionName
                )
            } else club.honours

            // Age players using Date of Birth and calendar date, and archive career stats
            val agedSquad = club.squad.map { player ->
                val newAge = player.calculateAgeAt(calendarYear = newSeasonYear, calendarMonth = 8, calendarDay = 8)
                val playerAwards = player.awards + (awardsMap[player.id].orEmpty())

                // Archive completed season stats into careerHistory
                val seasonStatsEntry = com.example.domain.history.PlayerSeasonStats(
                    seasonYear = currentSeason,
                    clubId = club.id,
                    clubName = club.name,
                    competitionId = gameState.competitionId,
                    competitionName = club.divisionName,
                    appearances = player.stats.appearances,
                    starts = player.stats.appearances,
                    substituteAppearances = 0,
                    minutesPlayed = player.stats.appearances * 90,
                    goals = player.stats.goals,
                    assists = player.stats.assists,
                    cleanSheets = player.stats.cleanSheets,
                    yellowCards = player.stats.yellowCards,
                    redCards = player.stats.redCards,
                    averageRating = player.formRating
                )
                val updatedCareerHistory = player.careerHistory + seasonStatsEntry

                // Process contract expiry: if contract expired at end of current season,
                // extend key players or release fringe players
                val newExpiry = if (player.contractExpiryYear <= currentSeason) {
                    if (player.ca >= 70 || player.pa >= 78) newSeasonYear + 2 else player.contractExpiryYear
                } else {
                    player.contractExpiryYear
                }

                player.copy(
                    age = newAge,
                    contractExpiryYear = newExpiry,
                    awards = playerAwards,
                    careerHistory = updatedCareerHistory,
                    stats = PlayerCareerStats() // Reset current season counters for new season
                )
            }

            // Process retirements (retired players preserve their complete careerHistory and awards)
            val (activeSquad, retiredSquad) = processRetirementsForSquad(
                squad = agedSquad,
                seasonYear = currentSeason,
                config = config,
                seed = rng.nextLong()
            )
            allNewlyRetired.addAll(retiredSquad)

            // Generate annual youth intake
            val youthPlayers = generateYouthIntakeForClub(
                clubId = club.id,
                clubName = club.name,
                youthAcademyRating = youthAcademy,
                seasonYear = newSeasonYear,
                nationalities = natsList,
                coachingQuality = coaching,
                clubReputation = reputation,
                region = clubRegion,
                config = config,
                seed = rng.nextLong()
            )
            allNewlyIntake.addAll(youthPlayers)

            var combinedSquad = activeSquad + youthPlayers

            // Prevent squad vacancies if retirement reduced squad below minimum 20 players
            if (combinedSquad.size < 20) {
                val needed = 20 - combinedSquad.size
                val emergencyYouth = generateYouthIntakeForClub(
                    clubId = "${club.id}_vac",
                    clubName = club.name,
                    youthAcademyRating = youthAcademy,
                    seasonYear = newSeasonYear,
                    nationalities = natsList,
                    coachingQuality = coaching,
                    clubReputation = reputation,
                    region = clubRegion,
                    config = config.copy(youthIntakeCountPerClub = needed),
                    seed = rng.nextLong()
                )
                combinedSquad = combinedSquad + emergencyYouth
                allNewlyIntake.addAll(emergencyYouth)
            } else if (combinedSquad.size > 28) {
                // Prevent runaway squad accumulation across multiple seasons:
                // Release lowest-ability surplus fringe players into free agency
                val excess = combinedSquad.size - 28
                val startersSet = club.startingLineupIds.toSet()
                val sortedFringe = combinedSquad
                    .filter { it.id !in startersSet }
                    .sortedWith(compareBy<Player> { it.ca }.thenBy { it.pa })
                val playersToRelease = sortedFringe.take(excess)
                val releaseIds = playersToRelease.map { it.id }.toSet()
                combinedSquad = combinedSquad.filter { it.id !in releaseIds }
            }

            // Ensure valid starting lineup
            val retiredIds = retiredSquad.map { it.id }.toSet()
            val filteredStarters = club.startingLineupIds.filter { it !in retiredIds }

            val validStarters = if (filteredStarters.size == 11) {
                filteredStarters
            } else {
                LineupValidator.createAutoLineup(combinedSquad, club.formation)
            }

            // Process Backroom Staff season progression (experience, decline, reputation, promotions)
            val staffProgression = com.example.domain.staff.StaffProgressionEngine.processSeasonStaffProgression(
                club = club,
                seasonYear = newSeasonYear,
                leagueFinishPosition = clubPos,
                seed = rng.nextLong()
            )

            updatedClubs.add(
                club.copy(
                    squad = combinedSquad,
                    staff = staffProgression.updatedClub.staff,
                    startingLineupIds = validStarters,
                    honours = updatedHonours,
                    seasonHistory = updatedClubHistory
                )
            )
        }

        // 9. Generate new schedule of fixtures for the new season
        val newFixtures = FixtureGenerator.generateSchedule(updatedClubs)

        val awardEvents = com.example.domain.events.WorldEventEngine.generateAwardsEvents(
            ceremonies = awardCeremonies,
            date = newCalendarDate,
            seasonYear = currentSeason,
            userClubId = gameState.userClubId
        )

        // 10. Update GameState with new season
        val updatedGameState = activeGameState.copy(
            seasonYear = newSeasonYear,
            currentMatchday = 1,
            clubs = updatedClubs,
            fixtures = newFixtures,
            activeMatchResult = null,
            calendarDate = newCalendarDate,
            processedTransitionSeasons = activeGameState.processedTransitionSeasons + currentSeason,
            retiredPlayers = activeGameState.retiredPlayers + allNewlyRetired,
            allTimeRecords = allTimeRecords,
            awardCeremonies = activeGameState.awardCeremonies + awardCeremonies,
            worldEvents = (awardEvents + allStaffProgressionEvents + activeGameState.worldEvents).take(100),
            processedEventIds = (activeGameState.processedEventIds + awardEvents.map { it.id } + allStaffProgressionEvents.map { it.id }).takeLast(200)
        )

        // Update WorldDatabase players and clubs to keep worldwide consistency
        val worldPlayersMap = activeWorldDb.players.toMutableMap()
        allNewlyRetired.forEach { p ->
            worldPlayersMap[p.id]?.let { wp ->
                worldPlayersMap[p.id] = wp.copy(isRetired = true, age = p.age)
            }
        }
        allNewlyIntake.forEach { p ->
            val wp = WorldPlayer(
                id = p.id,
                name = p.name,
                age = p.age,
                nationalityId = activeWorldDb.nationalities.values.firstOrNull { it.demonym == p.nationality }?.id ?: "nat_eng",
                clubId = updatedClubs.firstOrNull { c -> c.squad.any { it.id == p.id } }?.id ?: "",
                position = p.position,
                pace = p.pace,
                passing = p.passing,
                shooting = p.shooting,
                defending = p.defending,
                stamina = p.stamina,
                morale = p.morale,
                potential = p.pa,
                currentAbility = p.ca,
                personality = p.personality,
                physical = p.physical,
                stats = p.stats,
                formRating = p.formRating,
                developmentHistory = p.developmentHistory,
                awards = p.awards,
                birthYear = p.birthYear,
                birthMonth = p.birthMonth,
                birthDay = p.birthDay,
                isRetired = false,
                contractExpiryYear = p.contractExpiryYear
            )
            worldPlayersMap[wp.id] = wp
        }

        // Update WorldClub playerIds
        val updatedWorldClubs = activeWorldDb.clubs.mapValues { (cId, wClub) ->
            val matchingClub = updatedClubs.firstOrNull { it.id == cId }
            if (matchingClub != null) {
                wClub.copy(playerIds = matchingClub.squad.map { it.id })
            } else {
                wClub
            }
        }

        val updatedWorldDatabase = activeWorldDb.copy(
            players = worldPlayersMap,
            clubs = updatedWorldClubs
        )

        return SeasonTransitionResult(
            updatedGameState = updatedGameState,
            updatedWorldDatabase = updatedWorldDatabase,
            newlyRetiredPlayers = allNewlyRetired,
            newlyGeneratedYouth = allNewlyIntake,
            seasonAwards = newAwards
        )
    }
}
