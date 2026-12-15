package com.example.domain

import com.example.data.model.Club
import com.example.data.model.ClubRivalry
import com.example.data.model.FanSentiment
import com.example.data.model.Fixture
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.data.model.ManagerResponseOption
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.MatchStats
import com.example.data.model.Mentality
import com.example.data.model.NewsCategory
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.PlayerPromise
import com.example.data.model.PlayerRequest
import com.example.data.model.Position
import com.example.data.model.PromiseStatus
import com.example.data.model.PromiseType
import com.example.data.model.WorldEvent
import com.example.data.model.WorldEventType
import com.example.domain.events.WorldEventEngine
import com.example.domain.fans.FanSentimentEngine
import com.example.domain.history.AwardCeremonyData
import com.example.domain.history.AwardNominee
import com.example.domain.morale.DressingRoomEngine
import com.example.domain.transfer.TransferHistoryRecord
import com.example.domain.transfer.TransferType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldEventAndDressingRoomTest {

    private fun createTestPlayer(
        id: String,
        name: String,
        position: Position,
        overall: Int = 78,
        role: String = "Regular Starter",
        morale: Int = 75,
        wage: Long = 40_000L,
        personality: Personality = Personality.MODEL_PROFESSIONAL,
        isInjured: Boolean = false
    ): Player {
        return Player(
            id = id,
            name = name,
            position = position,
            currentAbility = overall,
            potentialAbility = 85,
            age = 25,
            role = role,
            stats = PlayerCareerStats(appearances = 10, goals = 4, assists = 3),
            pace = 78,
            passing = 78,
            shooting = 78,
            defending = 78,
            stamina = 78,
            morale = morale,
            weeklyWage = wage,
            personality = personality,
            physical = PlayerPhysicalProfile(),
            injury = PlayerInjury(isInjured = isInjured, injuryName = if (isInjured) "Hamstring Strain" else null, weeksRemaining = if (isInjured) 4 else 0)
        )
    }

    private fun createTestClub(id: String, name: String, rep: Int = 75): Club {
        val squad = (1..16).map { idx ->
            createTestPlayer(
                id = "$id-p$idx",
                name = "$name Player $idx",
                position = if (idx == 1) Position.GK else if (idx <= 5) Position.CB else if (idx <= 10) Position.CM else Position.ST,
                overall = if (idx <= 11) 78 else 74,
                role = if (idx <= 11) "Regular Starter" else "Squad Player"
            )
        }
        val starters = squad.take(11).map { it.id }
        val subs = squad.drop(11).take(5).map { it.id }

        return Club(
            id = id,
            name = name,
            shortName = name.take(3).uppercase(),
            primaryColor = 0xFFD00000L,
            secondaryColor = 0xFFFFFFFFL,
            reputation = rep,
            squad = squad,
            startingLineupIds = starters,
            substituteIds = subs,
            captainPlayerId = starters.first(),
            balance = 30_000_000L,
            weeklyWageBudget = 1_000_000L
        )
    }

    @Test
    fun testWorldEventGenerationForDerbyAndUpset() {
        val clubA = createTestClub("c_arsenal", "Arsenal", rep = 88)
        val clubB = createTestClub("c_tottenham", "Tottenham", rep = 84)
        val clubC = createTestClub("c_underdog", "Underdog FC", rep = 60)

        val rivalries = listOf(
            ClubRivalry(clubA.id, clubB.id, "North London Rivalry", "North London Derby", 10)
        )

        val derbyResult = MatchResult(
            fixtureId = "fix_derby_1",
            homeClubId = clubA.id,
            awayClubId = clubB.id,
            homeTeamName = clubA.name,
            awayTeamName = clubB.name,
            homeScore = 3,
            awayScore = 2,
            events = listOf(
                MatchEvent(minute = 15, type = MatchEventType.GOAL, description = "Goal!", clubId = clubA.id, isHomeTeam = true, playerName = "Saka"),
                MatchEvent(minute = 30, type = MatchEventType.GOAL, description = "Goal!", clubId = clubA.id, isHomeTeam = true, playerName = "Rice"),
                MatchEvent(minute = 45, type = MatchEventType.GOAL, description = "Goal!", clubId = clubA.id, isHomeTeam = true, playerName = "Havertz"),
                MatchEvent(minute = 60, type = MatchEventType.GOAL, description = "Goal!", clubId = clubB.id, isHomeTeam = false, playerName = "Son"),
                MatchEvent(minute = 75, type = MatchEventType.GOAL, description = "Goal!", clubId = clubB.id, isHomeTeam = false, playerName = "Maddison")
            ),
            stats = MatchStats(homeShots = 12, awayShots = 10)
        )

        val upsetResult = MatchResult(
            fixtureId = "fix_upset_1",
            homeClubId = clubA.id,
            awayClubId = clubC.id,
            homeTeamName = clubA.name,
            awayTeamName = clubC.name,
            homeScore = 0,
            awayScore = 2,
            events = listOf(
                MatchEvent(minute = 55, type = MatchEventType.GOAL, description = "Goal!", clubId = clubC.id, isHomeTeam = false, playerName = "Hero 1"),
                MatchEvent(minute = 75, type = MatchEventType.GOAL, description = "Goal!", clubId = clubC.id, isHomeTeam = false, playerName = "Hero 2")
            ),
            stats = MatchStats(homeShots = 6, awayShots = 8)
        )

        val fixtures = listOf(
            Fixture(id = "fix_derby_1", matchday = 5, homeClubId = clubA.id, awayClubId = clubB.id, result = derbyResult),
            Fixture(id = "fix_upset_1", matchday = 5, homeClubId = clubA.id, awayClubId = clubC.id, result = upsetResult)
        )

        val standings = listOf(
            LeagueStanding("c_arsenal", "Arsenal", "ARS", 0xFFD00000L, 5, 3, 1, 1, 9, 5, 10),
            LeagueStanding("c_tottenham", "Tottenham", "TOT", 0xFFFFFFFFL, 5, 2, 1, 2, 7, 7, 7),
            LeagueStanding("c_underdog", "Underdog FC", "UND", 0xFF0000FFL, 5, 2, 0, 3, 5, 8, 6)
        )

        val gameState = GameState(
            seasonYear = 2026,
            currentMatchday = 5,
            userClubId = clubA.id,
            clubs = listOf(clubA, clubB, clubC),
            fixtures = fixtures,
            clubRivalries = rivalries
        )

        val events = WorldEventEngine.generateMatchdayEvents(
            gameState = gameState,
            playedFixtures = fixtures,
            standings = standings,
            rivalries = rivalries
        )

        // Must have generated derby event
        val derbyEvent = events.firstOrNull { it.type == WorldEventType.DERBY_MATCH }
        assertNotNull("Derby event should be generated", derbyEvent)
        assertTrue(derbyEvent!!.headline.contains("North London Derby"))
        assertTrue(derbyEvent.body.contains("Arsenal"))
        assertTrue(derbyEvent.body.contains("3-2"))

        // Must have generated upset event
        val upsetEvent = events.firstOrNull { it.type == WorldEventType.UPSET }
        assertNotNull("Upset event should be generated", upsetEvent)
        assertTrue(upsetEvent!!.headline.contains("Underdog FC Stun Arsenal"))
    }

    @Test
    fun testTransferAndAwardNewsGeneration() {
        val transferRecord = TransferHistoryRecord(
            id = "tr_001",
            playerId = "p_star",
            playerName = "Jude Bellingham",
            fromClubId = "c_dortmund",
            fromClubName = "Dortmund",
            toClubId = "c_madrid",
            toClubName = "Real Madrid",
            fee = 105_000_000L,
            type = TransferType.PERMANENT,
            date = "2026-08-15",
            seasonYear = 2026,
            details = "5-year contract at £250,000/wk"
        )

        val transferEvent = WorldEventEngine.generateTransferEvent(
            record = transferRecord,
            date = "2026-08-15",
            seasonYear = 2026,
            matchday = 2,
            userClubId = "c_other"
        )

        assertEquals(WorldEventType.TRANSFER, transferEvent.type)
        assertEquals(NewsCategory.TRANSFERS, transferEvent.category)
        assertTrue(transferEvent.headline.contains("Jude Bellingham"))
        assertTrue(transferEvent.headline.contains("£105M"))
        assertEquals(3, transferEvent.importance)

        // Award Ceremony news
        val ceremony = AwardCeremonyData(
            awardTitle = "Ballon d'Or",
            seasonYear = 2026,
            competitionName = "World Football",
            description = "Best player in the world",
            winner = AwardNominee(
                playerId = "p_star",
                playerName = "Jude Bellingham",
                clubName = "Real Madrid",
                position = "CM",
                headlineStat = "38 apps, 22 goals",
                rating = 8.1f,
                votesOrPoints = 120
            ),
            runnersUp = emptyList()
        )

        val awardEvents = WorldEventEngine.generateAwardsEvents(
            ceremonies = listOf(ceremony),
            date = "2026-08-01",
            seasonYear = 2026,
            userClubId = "c_other"
        )

        assertEquals(1, awardEvents.size)
        val awardEvent = awardEvents.first()
        assertEquals(WorldEventType.AWARD, awardEvent.type)
        assertTrue(awardEvent.headline.contains("Ballon d'Or Winner: Jude Bellingham"))
        assertTrue(awardEvent.body.contains("Real Madrid"))
    }

    @Test
    fun testPlayerHappinessAndDressingRoomDynamics() {
        val club = createTestClub("c1", "Manchester Red")
        val starter = club.squad.first()
        val benchPlayer = createTestPlayer(
            id = "p_benched",
            name = "Frustrated Star",
            position = Position.ST,
            overall = 82,
            role = "Key Player",
            morale = 60
        )

        // Starter should have high happiness
        val starterHappiness = DressingRoomEngine.calculatePlayerHappiness(
            player = starter,
            club = club,
            isStarter = true,
            teamFormRating = 7.5f
        )
        assertTrue("Starter playing time score should be high", starterHappiness.playingTimeScore >= 80)
        assertTrue(starterHappiness.overallMorale >= 70)

        // Benched Key Player should have lower satisfaction and a clear concern
        val benchedHappiness = DressingRoomEngine.calculatePlayerHappiness(
            player = benchPlayer,
            club = club,
            isStarter = false,
            teamFormRating = 7.0f
        )
        assertTrue("Benched key player should be dissatisfied with playing time", benchedHappiness.playingTimeScore <= 60)
        assertNotNull(benchedHappiness.primaryConcern)
        assertTrue(benchedHappiness.primaryConcern!!.contains("first-team starts", ignoreCase = true))

        // Atmosphere
        val atmosphere = DressingRoomEngine.calculateAtmosphere(club)
        assertTrue(atmosphere.harmonyScore in 40..95)
        assertTrue(atmosphere.teamLeaders.isNotEmpty())
    }

    @Test
    fun testPlayerRequestGenerationAndPromiseTracking() {
        val benchedStar = createTestPlayer(
            id = "benched_star_1",
            name = "Raheem",
            position = Position.LW,
            overall = 80,
            role = "Regular Starter"
        )
        val club = createTestClub("c1", "Chelsea").copy(
            squad = listOf(benchedStar) + createTestClub("c1", "Chelsea").squad.drop(1),
            startingLineupIds = createTestClub("c1", "Chelsea").squad.drop(1).take(11).map { it.id }
        )

        // Generate player requests (with fixed seed for determinism)
        val requests = DressingRoomEngine.checkAndGenerateRequests(
            club = club,
            currentMatchday = 3,
            activePromises = emptyList(),
            existingRequests = emptyList(),
            seed = 42L
        )

        assertFalse("Requests should be generated for benched star", requests.isEmpty())
        val req = requests.first()
        assertEquals(benchedStar.id, req.playerId)
        assertTrue(req.availableResponses.isNotEmpty())

        // Choose promise option (opt1)
        val promiseOption = req.availableResponses.first { it.createdPromise != null }
        val createdPromise = promiseOption.createdPromise!!
        assertEquals(PromiseType.MORE_PLAYING_TIME, createdPromise.type)
        assertEquals(2, createdPromise.targetCount)
        assertEquals(PromiseStatus.ACTIVE, createdPromise.status)

        // Simulate 2 starts delivered before deadline
        val clubWithStarStarting = club.copy(startingLineupIds = listOf(benchedStar.id) + club.startingLineupIds.drop(1))
        val (promisesAfterMatch1, _) = DressingRoomEngine.evaluatePromises(
            promises = listOf(createdPromise),
            club = clubWithStarStarting,
            currentMatchday = 4
        )
        assertEquals(1, promisesAfterMatch1.first().currentCount)
        assertEquals(PromiseStatus.ACTIVE, promisesAfterMatch1.first().status)

        val (promisesAfterMatch2, notifications) = DressingRoomEngine.evaluatePromises(
            promises = promisesAfterMatch1,
            club = clubWithStarStarting,
            currentMatchday = 5
        )
        assertEquals(2, promisesAfterMatch2.first().currentCount)
        assertEquals(PromiseStatus.FULFILLED, promisesAfterMatch2.first().status)
        assertTrue(notifications.any { it.contains("Promise Kept", ignoreCase = true) })
    }

    @Test
    fun testBrokenPromiseImpactsMorale() {
        val player = createTestPlayer("p1", "Declan", Position.CM)
        val club = createTestClub("c1", "Arsenal").copy(squad = listOf(player))
        val promise = PlayerPromise(
            id = "prom_test",
            playerId = player.id,
            playerName = player.name,
            type = PromiseType.MORE_PLAYING_TIME,
            description = "Start next 2 matches",
            createdMatchday = 1,
            deadlineMatchday = 3,
            targetCount = 2,
            currentCount = 0,
            status = PromiseStatus.ACTIVE
        )

        // Evaluated at deadline matchday 3 without starts -> Broken
        val (brokenPromises, notifications) = DressingRoomEngine.evaluatePromises(
            promises = listOf(promise),
            club = club.copy(startingLineupIds = emptyList()),
            currentMatchday = 3
        )
        assertEquals(PromiseStatus.BROKEN, brokenPromises.first().status)
        assertTrue(notifications.any { it.contains("Promise Broken", ignoreCase = true) })

        // Broken promise reduces player happiness
        val happinessWithBrokenPromise = DressingRoomEngine.calculatePlayerHappiness(
            player = player,
            club = club,
            isStarter = false,
            activePromises = brokenPromises
        )
        assertTrue(happinessWithBrokenPromise.overallMorale < 60)
        assertNotNull(happinessWithBrokenPromise.primaryConcern)
    }

    @Test
    fun testFanSentimentAndRivalryReactions() {
        val club1 = createTestClub("c1", "Liverpool", rep = 88)
        val club2 = createTestClub("c2", "Everton", rep = 76)
        val rivalries = listOf(ClubRivalry(club1.id, club2.id, "Merseyside Rivalry", "Merseyside Derby", 9))

        val derbyWinFixture = Fixture(
            id = "derby_win",
            matchday = 6,
            homeClubId = club1.id,
            awayClubId = club2.id,
            result = MatchResult(
                fixtureId = "derby_win",
                homeClubId = club1.id,
                awayClubId = club2.id,
                homeTeamName = club1.name,
                awayTeamName = club2.name,
                homeScore = 2,
                awayScore = 0,
                events = listOf(
                    MatchEvent(minute = 30, type = MatchEventType.GOAL, description = "Goal!", clubId = club1.id, isHomeTeam = true, playerName = "Salah"),
                    MatchEvent(minute = 75, type = MatchEventType.GOAL, description = "Goal!", clubId = club1.id, isHomeTeam = true, playerName = "Nunez")
                ),
                stats = MatchStats(10, 5)
            )
        )

        val standings = listOf(
            LeagueStanding("c1", "Liverpool", "LIV", 0xFFD00000L, 6, 5, 1, 0, 14, 3, 16),
            LeagueStanding("c2", "Everton", "EVE", 0xFF0000FFL, 6, 2, 1, 3, 6, 9, 7)
        )

        val sentiment = FanSentimentEngine.calculateSentiment(
            club = club1,
            standings = standings,
            recentFixtures = listOf(derbyWinFixture),
            rivalries = rivalries,
            currentMatchday = 6
        )

        // Liverpool won derby and is top of league -> high approval
        assertTrue("Approval rating should be high after derby triumph", sentiment.approvalRating >= 80)
        assertTrue("Board confidence should be high", sentiment.boardConfidence >= 80)
        assertNotNull(sentiment.recentMatchReaction)
        assertTrue(sentiment.recentMatchReaction!!.contains("derby", ignoreCase = true))
    }
}
