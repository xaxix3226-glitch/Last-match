package com.example.domain.world

import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.Player
import com.example.data.model.PlayerAward
import com.example.data.model.Position
import com.example.domain.league.FixtureGenerator
import com.example.domain.league.LeagueTableCalculator
import com.example.domain.lifecycle.LifecycleConfig
import com.example.domain.lifecycle.PlayerLifecycleEngine
import com.example.domain.lifecycle.SeasonTransitionResult
import com.example.domain.lineup.LineupValidator
import com.example.domain.match.BackgroundMatchEngine
import com.example.domain.match.MatchEngineConfig
import com.example.domain.season.HistoricalSeasonRecord
import com.example.world.data.EnglandPyramidConfig
import com.example.world.model.Competition
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import java.util.Random

object WorldSimulationEngine {

    /**
     * Initializes fixture schedules for all competitions in the world database
     * if they have not been generated yet.
     */
    fun initializeWorldSchedules(
        worldDatabase: WorldDatabase
    ): WorldDatabase {
        if (worldDatabase.competitionFixtures.isNotEmpty()) {
            return worldDatabase
        }

        val fixtureMap = mutableMapOf<String, List<Fixture>>()
        for (comp in worldDatabase.competitions.values) {
            val compClubs = worldDatabase.getClubsForCompetition(comp.id)
            if (compClubs.size >= 2 && compClubs.size % 2 == 0) {
                val schedule = FixtureGenerator.generateScheduleForWorldClubs(compClubs, comp.id)
                fixtureMap[comp.id] = schedule
            }
        }

        return worldDatabase.copy(
            competitionFixtures = fixtureMap
        )
    }

    /**
     * Advances all background competitions to match the user's progress.
     * Uses BackgroundMatchEngine with exact mathematical principles for high performance.
     */
    fun simulateBackgroundMatchday(
        worldDatabase: WorldDatabase,
        activeCompetitionId: String,
        matchday: Int,
        seed: Long? = null
    ): WorldDatabase {
        val initializedWorld = initializeWorldSchedules(worldDatabase)
        val rng = if (seed != null) Random(seed) else Random()

        val updatedFixturesMap = initializedWorld.competitionFixtures.toMutableMap()
        val updatedPlayersMap = initializedWorld.players.toMutableMap()
        val backgroundEngine = BackgroundMatchEngine(seed = seed)

        for (comp in initializedWorld.competitions.values) {
            if (comp.id == activeCompetitionId) continue // User's active competition is managed separately

            val compFixtures = updatedFixturesMap[comp.id].orEmpty().toMutableList()
            if (compFixtures.isEmpty()) continue

            // Determine max matchdays for this background competition
            val maxMd = compFixtures.maxOfOrNull { it.matchday } ?: 1
            // Scale matchday proportionally if background competition has more rounds (e.g. 46 vs 38)
            val targetMd = ((matchday.toDouble() / 38.0) * maxMd).toInt().coerceIn(1, maxMd)

            for (i in compFixtures.indices) {
                val f = compFixtures[i]
                if (f.matchday <= targetMd && !f.isPlayed) {
                    val homeClub = initializedWorld.clubs[f.homeClubId] ?: continue
                    val awayClub = initializedWorld.clubs[f.awayClubId] ?: continue

                    val homeWorldPlayers = initializedWorld.getPlayersForClub(homeClub.id)
                    val awayWorldPlayers = initializedWorld.getPlayersForClub(awayClub.id)

                    val matchResult = backgroundEngine.simulateWorldMatch(
                        fixtureId = f.id,
                        homeClub = homeClub,
                        homePlayers = homeWorldPlayers,
                        awayClub = awayClub,
                        awayPlayers = awayWorldPlayers
                    )

                    compFixtures[i] = f.copy(result = matchResult)

                    // Update player statistics
                    applyMatchResultToWorldPlayers(matchResult, homeWorldPlayers, awayWorldPlayers, updatedPlayersMap)
                }
            }
            updatedFixturesMap[comp.id] = compFixtures
        }

        return initializedWorld.copy(
            competitionFixtures = updatedFixturesMap,
            players = updatedPlayersMap
        )
    }

    private fun applyMatchResultToWorldPlayers(
        result: MatchResult,
        homePlayers: List<WorldPlayer>,
        awayPlayers: List<WorldPlayer>,
        playersMap: MutableMap<String, WorldPlayer>
    ) {
        val homeScorers = result.events.filter { it.type == MatchEventType.GOAL && it.isHomeTeam }.mapNotNull { it.playerName }
        val awayScorers = result.events.filter { it.type == MatchEventType.GOAL && !it.isHomeTeam }.mapNotNull { it.playerName }
        val homeAssisters = result.events.filter { it.type == MatchEventType.GOAL && it.isHomeTeam }.mapNotNull { it.assistPlayerName }
        val awayAssisters = result.events.filter { it.type == MatchEventType.GOAL && !it.isHomeTeam }.mapNotNull { it.assistPlayerName }

        val homeCleanSheet = result.awayScore == 0
        val awayCleanSheet = result.homeScore == 0

        // Home starters
        homePlayers.take(11).forEach { p ->
            val scored = homeScorers.count { it.equals(p.name, ignoreCase = true) }
            val assisted = homeAssisters.count { it.equals(p.name, ignoreCase = true) }
            val cs = if (homeCleanSheet && (p.position.category == com.example.data.model.PositionCategory.GOALKEEPER || p.position.category == com.example.data.model.PositionCategory.DEFENDER)) 1 else 0

            playersMap[p.id] = p.copy(
                stats = p.stats.copy(
                    appearances = p.stats.appearances + 1,
                    goals = p.stats.goals + scored,
                    assists = p.stats.assists + assisted,
                    cleanSheets = p.stats.cleanSheets + cs
                )
            )
        }

        // Away starters
        awayPlayers.take(11).forEach { p ->
            val scored = awayScorers.count { it.equals(p.name, ignoreCase = true) }
            val assisted = awayAssisters.count { it.equals(p.name, ignoreCase = true) }
            val cs = if (awayCleanSheet && (p.position.category == com.example.data.model.PositionCategory.GOALKEEPER || p.position.category == com.example.data.model.PositionCategory.DEFENDER)) 1 else 0

            playersMap[p.id] = p.copy(
                stats = p.stats.copy(
                    appearances = p.stats.appearances + 1,
                    goals = p.stats.goals + scored,
                    assists = p.stats.assists + assisted,
                    cleanSheets = p.stats.cleanSheets + cs
                )
            )
        }
    }

    /**
     * Resolves all remaining fixtures across all competitions at the end of the season
     * so that complete standings, champions, promotions and relegations can be processed.
     */
    fun resolveAllUnplayedWorldFixtures(
        worldDatabase: WorldDatabase,
        seed: Long? = null
    ): WorldDatabase {
        val initializedWorld = initializeWorldSchedules(worldDatabase)
        val backgroundEngine = BackgroundMatchEngine(seed = seed)
        val updatedFixturesMap = initializedWorld.competitionFixtures.toMutableMap()
        val updatedPlayersMap = initializedWorld.players.toMutableMap()

        for ((compId, fixtures) in updatedFixturesMap) {
            val mutableList = fixtures.toMutableList()
            for (i in mutableList.indices) {
                val f = mutableList[i]
                if (!f.isPlayed) {
                    val homeClub = initializedWorld.clubs[f.homeClubId] ?: continue
                    val awayClub = initializedWorld.clubs[f.awayClubId] ?: continue

                    val homePlayers = initializedWorld.getPlayersForClub(homeClub.id)
                    val awayPlayers = initializedWorld.getPlayersForClub(awayClub.id)

                    val matchResult = backgroundEngine.simulateWorldMatch(
                        fixtureId = f.id,
                        homeClub = homeClub,
                        homePlayers = homePlayers,
                        awayClub = awayClub,
                        awayPlayers = awayPlayers
                    )
                    mutableList[i] = f.copy(result = matchResult)
                    applyMatchResultToWorldPlayers(matchResult, homePlayers, awayPlayers, updatedPlayersMap)
                }
            }
            updatedFixturesMap[compId] = mutableList
        }

        return initializedWorld.copy(
            competitionFixtures = updatedFixturesMap,
            players = updatedPlayersMap
        )
    }

    /**
     * Processes full season transition across the living football world:
     * 1. Resolves all competitions
     * 2. Calculates standings, awards, champions
     * 3. Executes promotion and relegation between Tier 1, 2, and 3
     * 4. Archives HistoricalSeasonRecord
     * 5. Processes player ageing, retirement, and youth intake
     * 6. Generates new fixture schedules for the next season
     */
    fun processFullWorldSeasonTransition(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        config: LifecycleConfig = LifecycleConfig(),
        seed: Long? = null
    ): SeasonTransitionResult {
        val currentSeason = gameState.seasonYear
        check(currentSeason !in gameState.processedTransitionSeasons) {
            "Season $currentSeason has already been transitioned. Duplicate transition prevented."
        }

        val rng = if (seed != null) Random(seed) else Random()

        // 1. Resolve all unplayed background matches
        val resolvedWorld = resolveAllUnplayedWorldFixtures(worldDatabase, seed = rng.nextLong())

        // Sync active user league fixtures into world
        val allFixturesMap = resolvedWorld.competitionFixtures.toMutableMap()
        allFixturesMap[gameState.competitionId] = gameState.fixtures

        // 2. Calculate standings and historical records for each competition
        val historicalRecords = mutableListOf<HistoricalSeasonRecord>()
        val compStandings = mutableMapOf<String, List<LeagueStanding>>()

        for (comp in resolvedWorld.competitions.values) {
            val compClubs = resolvedWorld.getClubsForCompetition(comp.id)
            val compFixtures = allFixturesMap[comp.id].orEmpty()
            val standings = LeagueTableCalculator.calculateWorldStandings(
                worldClubs = compClubs,
                fixtures = compFixtures,
                userClubId = gameState.userClubId
            )
            compStandings[comp.id] = standings

            val champion = standings.firstOrNull()
            val rule = comp.rules

            val promotedIds = mutableListOf<String>()
            val promotedNames = mutableListOf<String>()
            val relegatedIds = mutableListOf<String>()
            val relegatedNames = mutableListOf<String>()

            // Relegation
            if (rule.autoRelegationSpots > 0) {
                val relegated = standings.takeLast(rule.autoRelegationSpots)
                relegatedIds.addAll(relegated.map { it.clubId })
                relegatedNames.addAll(relegated.map { it.clubName })
            }

            // Promotion (Automatic + Playoff winner)
            if (rule.autoPromotionSpots > 0) {
                val autoPromoted = standings.take(rule.autoPromotionSpots)
                promotedIds.addAll(autoPromoted.map { it.clubId })
                promotedNames.addAll(autoPromoted.map { it.clubName })

                if (rule.playoffSpots > 0 && standings.size >= rule.autoPromotionSpots + rule.playoffSpots) {
                    val playoffCandidates = standings.subList(
                        rule.autoPromotionSpots,
                        rule.autoPromotionSpots + rule.playoffSpots
                    )
                    // Playoff winner (randomized weighted by league position)
                    val winner = playoffCandidates[rng.nextInt(playoffCandidates.size)]
                    promotedIds.add(winner.clubId)
                    promotedNames.add(winner.clubName)
                }
            }

            // Top scorer in competition
            val compPlayers = compClubs.flatMap { resolvedWorld.getPlayersForClub(it.id) }
            val topScorer = compPlayers.maxByOrNull { it.stats.goals }

            historicalRecords.add(
                HistoricalSeasonRecord(
                    seasonYear = currentSeason,
                    competitionId = comp.id,
                    competitionName = comp.name,
                    standings = standings,
                    championClubId = champion?.clubId ?: "",
                    championClubName = champion?.clubName ?: "Champion",
                    promotedClubIds = promotedIds,
                    promotedClubNames = promotedNames,
                    relegatedClubIds = relegatedIds,
                    relegatedClubNames = relegatedNames,
                    topScorerName = topScorer?.name,
                    topScorerGoals = topScorer?.stats?.goals ?: 0,
                    playerOfTheSeasonName = champion?.clubName?.let { "$it MVP" },
                    goalkeeperOfTheSeasonName = compPlayers.filter { it.position == Position.GK }.maxByOrNull { it.stats.cleanSheets }?.name
                )
            )
        }

        // 3. Execute Promotion & Relegation in WorldClub mapping
        val mutableClubsMap = resolvedWorld.clubs.toMutableMap()

        // Tier 1 to Tier 2 swaps
        val t1Relegated = historicalRecords.firstOrNull { it.competitionId == EnglandPyramidConfig.TIER_1_ID }?.relegatedClubIds.orEmpty()
        val t2Promoted = historicalRecords.firstOrNull { it.competitionId == EnglandPyramidConfig.TIER_2_ID }?.promotedClubIds.orEmpty()

        for (cId in t1Relegated) {
            mutableClubsMap[cId]?.let {
                mutableClubsMap[cId] = it.copy(competitionId = EnglandPyramidConfig.TIER_2_ID)
            }
        }
        for (cId in t2Promoted) {
            mutableClubsMap[cId]?.let {
                mutableClubsMap[cId] = it.copy(competitionId = EnglandPyramidConfig.TIER_1_ID)
            }
        }

        // Tier 2 to Tier 3 swaps
        val t2Relegated = historicalRecords.firstOrNull { it.competitionId == EnglandPyramidConfig.TIER_2_ID }?.relegatedClubIds.orEmpty()
        val t3Promoted = historicalRecords.firstOrNull { it.competitionId == EnglandPyramidConfig.TIER_3_ID }?.promotedClubIds.orEmpty()

        for (cId in t2Relegated) {
            mutableClubsMap[cId]?.let {
                mutableClubsMap[cId] = it.copy(competitionId = EnglandPyramidConfig.TIER_3_ID)
            }
        }
        for (cId in t3Promoted) {
            mutableClubsMap[cId]?.let {
                mutableClubsMap[cId] = it.copy(competitionId = EnglandPyramidConfig.TIER_2_ID)
            }
        }

        // 4. Ageing, Retirements, and Youth Intake for all players in the world
        val newSeasonYear = currentSeason + 1
        val newCalendarDate = "$newSeasonYear-08-08"

        val allWorldPlayers = resolvedWorld.players.toMutableMap()
        val newlyRetiredWorld = mutableListOf<Player>()
        val newlyIntakeWorld = mutableListOf<Player>()

        // Update player ages
        for ((pId, wp) in allWorldPlayers) {
            val newAge = wp.calculateAgeAt(calendarYear = newSeasonYear, calendarMonth = 8, calendarDay = 8)
            allWorldPlayers[pId] = wp.copy(age = newAge)
        }

        // Retirements & Youth Intake per club
        val natsList = resolvedWorld.nationalities.values.toList()

        for (wClub in mutableClubsMap.values) {
            val clubPlayers = wClub.playerIds.mapNotNull { allWorldPlayers[it] }

            for (p in clubPlayers) {
                if (!p.isRetired && p.age >= config.minRetirementAge) {
                    val pModel = p.toPlayer()
                    val retProb = PlayerLifecycleEngine.calculateRetirementProbability(pModel, config)
                    if (rng.nextDouble() < retProb) {
                        allWorldPlayers[p.id] = p.copy(isRetired = true)
                        newlyRetiredWorld.add(pModel)
                    }
                }
            }

            // Youth Intake
            val youthSquad = PlayerLifecycleEngine.generateYouthIntakeForClub(
                clubId = wClub.id,
                clubName = wClub.name,
                youthAcademyRating = wClub.facilities.youthAcademy,
                seasonYear = newSeasonYear,
                nationalities = natsList,
                config = config,
                seed = rng.nextLong()
            )
            for (yp in youthSquad) {
                newlyIntakeWorld.add(yp)
                val wp = WorldPlayer(
                    id = yp.id,
                    name = yp.name,
                    age = yp.age,
                    nationalityId = resolvedWorld.nationalities.values.firstOrNull { it.demonym == yp.nationality }?.id ?: "nat_eng",
                    clubId = wClub.id,
                    position = yp.position,
                    pace = yp.pace,
                    passing = yp.passing,
                    shooting = yp.shooting,
                    defending = yp.defending,
                    stamina = yp.stamina,
                    morale = yp.morale,
                    potential = yp.pa,
                    currentAbility = yp.ca,
                    personality = yp.personality,
                    physical = yp.physical,
                    stats = yp.stats,
                    formRating = yp.formRating,
                    developmentHistory = yp.developmentHistory,
                    awards = yp.awards,
                    birthYear = yp.birthYear,
                    birthMonth = yp.birthMonth,
                    birthDay = yp.birthDay,
                    isRetired = false,
                    contractExpiryYear = yp.contractExpiryYear
                )
                allWorldPlayers[wp.id] = wp
            }

            // Update club playerIds (exclude retired, include youth)
            val updatedClubPlayerIds = (clubPlayers.filter { allWorldPlayers[it.id]?.isRetired == false }.map { it.id } + youthSquad.map { it.id }).distinct()
            mutableClubsMap[wClub.id] = wClub.copy(playerIds = updatedClubPlayerIds)
        }

        // 5. Generate fresh home-and-away round-robin schedules for the new season
        val newSchedules = mutableMapOf<String, List<Fixture>>()
        for (comp in resolvedWorld.competitions.values) {
            val clubsInComp = mutableClubsMap.values.filter { it.competitionId == comp.id }
            if (clubsInComp.size >= 2 && clubsInComp.size % 2 == 0) {
                newSchedules[comp.id] = FixtureGenerator.generateScheduleForWorldClubs(clubsInComp, comp.id)
            }
        }

        // 6. Update user's active GameState
        // Check if user's club was promoted or relegated
        val userClubWorld = mutableClubsMap[gameState.userClubId]
        val userNewCompId = userClubWorld?.competitionId ?: gameState.competitionId

        // Active league clubs
        val activeWorldClubs = mutableClubsMap.values.filter { it.competitionId == userNewCompId }
        val updatedGameClubs = activeWorldClubs.map { wc ->
            val squad = wc.playerIds.mapNotNull { allWorldPlayers[it]?.toPlayer() }
            val existingClub = gameState.clubs.firstOrNull { it.id == wc.id }
            val formation = existingClub?.formation ?: com.example.data.model.Formation.F_4_4_2
            val mentality = existingClub?.mentality ?: com.example.data.model.Mentality.BALANCED
            val starters = LineupValidator.createAutoLineup(squad, formation)

            Club(
                id = wc.id,
                name = wc.name,
                shortName = wc.shortName,
                primaryColor = wc.primaryColor,
                secondaryColor = wc.secondaryColor,
                squad = squad,
                formation = formation,
                mentality = mentality,
                startingLineupIds = starters,
                reputation = wc.reputation,
                balance = wc.finances.balance,
                transferBudget = wc.finances.transferBudget,
                weeklyWageBudget = wc.finances.weeklyWageBudget,
                seasonObjective = if (userNewCompId == EnglandPyramidConfig.TIER_1_ID) "Fight for Title" else "Secure Promotion"
            )
        }

        val activeNewFixtures = newSchedules[userNewCompId] ?: FixtureGenerator.generateSchedule(updatedGameClubs)

        val updatedGameState = gameState.copy(
            seasonYear = newSeasonYear,
            currentMatchday = 1,
            clubs = updatedGameClubs,
            fixtures = activeNewFixtures,
            activeMatchResult = null,
            calendarDate = newCalendarDate,
            processedTransitionSeasons = gameState.processedTransitionSeasons + currentSeason,
            retiredPlayers = gameState.retiredPlayers + newlyRetiredWorld,
            competitionId = userNewCompId,
            historicalRecords = gameState.historicalRecords + historicalRecords
        )

        val updatedWorldDatabase = resolvedWorld.copy(
            clubs = mutableClubsMap,
            players = allWorldPlayers,
            competitionFixtures = newSchedules,
            historicalRecords = resolvedWorld.historicalRecords + historicalRecords
        )

        return SeasonTransitionResult(
            updatedGameState = updatedGameState,
            updatedWorldDatabase = updatedWorldDatabase,
            newlyRetiredPlayers = newlyRetiredWorld,
            newlyGeneratedYouth = newlyIntakeWorld,
            seasonAwards = emptyList()
        )
    }
}
