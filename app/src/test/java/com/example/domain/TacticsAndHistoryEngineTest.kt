package com.example.domain

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.MatchEventType
import com.example.data.model.Mentality
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.domain.history.AllTimeRecordsTracker
import com.example.domain.history.AwardsEngine
import com.example.domain.history.RecordCategory
import com.example.domain.league.LeagueTableCalculator
import com.example.domain.lifecycle.PlayerLifecycleEngine
import com.example.domain.lineup.LineupValidator
import com.example.domain.match.LiveMatchSession
import com.example.domain.match.TeamStrengthCalculator
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import com.example.domain.tactics.TeamTactics
import com.example.world.generator.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class TacticsAndHistoryEngineTest {

    private fun createTestPlayer(
        id: String,
        name: String,
        position: Position,
        overall: Int = 75,
        potential: Int = 85,
        age: Int = 23,
        role: String = "Regular",
        stats: PlayerCareerStats = PlayerCareerStats(),
        pace: Int = 75,
        shooting: Int = 75,
        passing: Int = 75,
        defending: Int = 75,
        stamina: Int = 75,
        morale: Int = 75
    ): Player {
        return Player(
            id = id,
            name = name,
            position = position,
            currentAbility = overall,
            potentialAbility = potential,
            age = age,
            role = role,
            stats = stats,
            pace = pace,
            shooting = shooting,
            passing = passing,
            defending = defending,
            stamina = stamina,
            morale = morale,
            birthYear = 2026 - age,
            birthMonth = 5,
            birthDay = 15,
            personality = Personality.BALANCED_PERSONALITY,
            physical = PlayerPhysicalProfile(),
            injury = PlayerInjury(),
            formRating = 7.2f
        )
    }

    private fun createTestClub(
        id: String,
        name: String,
        formation: Formation = Formation.F_4_4_2,
        mentality: Mentality = Mentality.BALANCED,
        tactics: TeamTactics = TeamTactics()
    ): Club {
        val squad = mutableListOf<Player>()
        val starters = mutableListOf<String>()

        // 1 GK
        val gk = createTestPlayer("$id-gk", "$name GK", Position.GK, overall = 78, role = "Goalkeeper")
        squad.add(gk)
        starters.add(gk.id)

        // 4 DEF
        listOf(Position.LB, Position.CB, Position.CB, Position.RB).forEachIndexed { i, pos ->
            val p = createTestPlayer("$id-def-$i", "$name DEF $i", pos, overall = 76, role = "Centre-Back", defending = 80, stamina = 78)
            squad.add(p)
            starters.add(p.id)
        }

        // 4 MID
        listOf(Position.LW, Position.CM, Position.CM, Position.RW).forEachIndexed { i, pos ->
            val p = createTestPlayer("$id-mid-$i", "$name MID $i", pos, overall = 77, role = "Playmaker", passing = 82, stamina = 76)
            squad.add(p)
            starters.add(p.id)
        }

        // 2 FWD
        listOf(Position.ST, Position.ST).forEachIndexed { i, pos ->
            val p = createTestPlayer("$id-fwd-$i", "$name FWD $i", pos, overall = 80, role = "Advanced Forward", shooting = 85, pace = 82)
            squad.add(p)
            starters.add(p.id)
        }

        // 7 Subs
        listOf(Position.GK, Position.CB, Position.LB, Position.CM, Position.RW, Position.ST, Position.ST).forEachIndexed { i, pos ->
            val p = createTestPlayer("$id-sub-$i", "$name SUB $i", pos, overall = 72)
            squad.add(p)
        }

        val subIds = squad.drop(11).take(7).map { it.id }

        return Club(
            id = id,
            name = name,
            shortName = name.take(3).uppercase(),
            primaryColor = 0xFF1E3A8AL,
            secondaryColor = 0xFFFFFFFFL,
            squad = squad,
            startingLineupIds = starters,
            substituteIds = subIds,
            formation = formation,
            mentality = mentality,
            tactics = tactics
        )
    }

    @Test
    fun testAllFormationsSupportedAndValidLineups() {
        val supportedFormations = Formation.entries
        assertTrue(supportedFormations.size >= 5)
        assertTrue(supportedFormations.contains(Formation.F_4_4_2))
        assertTrue(supportedFormations.contains(Formation.F_4_3_3))
        assertTrue(supportedFormations.contains(Formation.F_4_2_3_1))
        assertTrue(supportedFormations.contains(Formation.F_3_5_2))
        assertTrue(supportedFormations.contains(Formation.F_3_4_3))

        val club = createTestClub("c1", "Arsenal", formation = Formation.F_4_4_2)
        val validation = LineupValidator.validateLineup(club)
        assertTrue("Starting XI should be valid", validation.isValid)
        assertEquals(0, validation.errors.size)

        // Duplicate player in starting XI should be flagged as invalid
        val duplicateLineup = club.startingLineupIds.toMutableList()
        duplicateLineup[1] = duplicateLineup[0]
        val invalidClub = club.copy(startingLineupIds = duplicateLineup)
        val duplicateValidation = LineupValidator.validateLineup(invalidClub)
        assertFalse("Duplicate assignments should be invalid", duplicateValidation.isValid)
        assertTrue(duplicateValidation.errors.any { it.contains("Duplicate", ignoreCase = true) })
    }

    @Test
    fun testRoleSuitabilityCalculationsAndBoundedMultipliers() {
        val forward = createTestPlayer(
            "fwd-1", "Erling", Position.ST,
            overall = 88, pace = 88, shooting = 92, stamina = 85
        )

        // Advanced Forward role
        val fwdSuitability = RoleSuitabilityCalculator.calculateSuitability(forward, PlayerRole.ADVANCED_FORWARD)
        assertTrue(fwdSuitability.suitabilityPercentage in 70..100)
        assertTrue(fwdSuitability.ratingStars >= 3.5f)
        assertTrue("Multiplier should be bounded between 0.92 and 1.08", fwdSuitability.performanceMultiplier in 0.92..1.08)
        assertTrue(fwdSuitability.keyAttributesBreakdown.containsKey("Finishing"))
        assertTrue(fwdSuitability.keyAttributesBreakdown.containsKey("Pace"))

        // Giving a Goalkeeper role to a Striker should result in low suitability
        val gkRoleSuitability = RoleSuitabilityCalculator.calculateSuitability(forward, PlayerRole.GOALKEEPER)
        assertTrue("Out of category role should have low suitability", gkRoleSuitability.suitabilityPercentage < 65)

        // Goalkeeper suitability
        val keeper = createTestPlayer("gk-1", "Alisson", Position.GK, overall = 89, defending = 88, pace = 80, passing = 80)
        val gkSuitability = RoleSuitabilityCalculator.calculateSuitability(keeper, PlayerRole.GOALKEEPER)
        assertTrue(gkSuitability.suitabilityPercentage >= 75)
        assertTrue(gkSuitability.keyAttributesBreakdown.containsKey("Reflexes"))

        // Playmaker suitability for creative midfielder
        val midfielder = createTestPlayer("mid-1", "Kevin", Position.CM, overall = 89, passing = 94)
        val pmSuitability = RoleSuitabilityCalculator.calculateSuitability(midfielder, PlayerRole.PLAYMAKER)
        assertTrue(pmSuitability.suitabilityPercentage >= 75)
        assertTrue(pmSuitability.keyAttributesBreakdown.containsKey("Passing"))

        // Ball-Winning Midfielder
        val bwmSuitability = RoleSuitabilityCalculator.calculateSuitability(midfielder, PlayerRole.BALL_WINNING_MIDFIELDER)
        assertNotNull(bwmSuitability.keyAttributesBreakdown["Tackling"])

        // Scale 0-225 conversion
        val ca225 = RoleSuitabilityCalculator.toScale225(80)
        assertEquals(180, ca225)
    }

    @Test
    fun testTacticalModifiersInTeamStrengthCalculator() {
        val homeClub = createTestClub("home", "Manchester Red", tactics = TeamTactics(
            pressingIntensity = "High Press",
            defensiveLine = "High Line",
            counterAttack = true,
            tempo = "Higher"
        ))
        val awayClub = createTestClub("away", "London Blue", tactics = TeamTactics(
            pressingIntensity = "Low Block",
            defensiveLine = "Deep",
            passingStyle = "Direct"
        ))

        val homeRatings = TeamStrengthCalculator.calculateRatings(homeClub, homeClub.starters)
        val awayRatings = TeamStrengthCalculator.calculateRatings(awayClub, awayClub.starters)

        assertTrue(homeRatings.attackRating > 0f)
        assertTrue(homeRatings.defenseRating > 0f)
        assertTrue(homeRatings.midfieldRating > 0f)
        assertTrue(awayRatings.attackRating > 0f)
        assertTrue(awayRatings.defenseRating > 0f)
    }

    @Test
    fun testLiveMatchSessionSteppingAndInMatchManagement() {
        val homeClub = createTestClub("h1", "Liverpool", mentality = Mentality.ATTACKING)
        val awayClub = createTestClub("a1", "Chelsea", mentality = Mentality.DEFENSIVE)

        val session = LiveMatchSession(
            fixtureId = "fix_test_1",
            homeClub = homeClub,
            initialHomeStarters = homeClub.starters,
            awayClub = awayClub,
            initialAwayStarters = awayClub.starters,
            seed = 42L
        )
        assertEquals(1, session.currentMinute)
        assertFalse(session.isFulltime)

        // Step 15 minutes
        session.stepToMinute(15)
        assertEquals(15, session.currentMinute)

        // In-match Mentality change
        session.changeMentality(isHome = true, newMentality = Mentality.VERY_ATTACKING)
        val tacticalEvents = session.events.filter { it.type == MatchEventType.TACTICAL_CHANGE }
        assertTrue("Mentality change event should be recorded", tacticalEvents.any { it.description.contains("Very Attacking", ignoreCase = true) })

        // In-match Substitution
        val starterOut = homeClub.startingLineupIds[2]
        val subIn = homeClub.substituteIds[0]
        val subSuccess = session.makeSubstitution(isHome = true, playerOutId = starterOut, playerInId = subIn)
        assertTrue("First substitution should succeed", subSuccess)
        assertEquals(1, session.homeSubsMade)
        assertTrue(session.events.any { it.type == MatchEventType.SUBSTITUTION })

        // Step to Full Time
        val result = session.runAll()
        assertEquals(90, session.currentMinute)
        assertTrue(session.isFulltime)
        assertTrue(result.events.any { it.type == MatchEventType.FULLTIME })
        assertTrue(result.stats.homePossession > 0)
        assertEquals(100, result.stats.homePossession + result.stats.awayPossession)
    }

    @Test
    fun testSubstitutionLimitEnforced() {
        val homeClub = createTestClub("h2", "City")
        val awayClub = createTestClub("a2", "United")
        val session = LiveMatchSession(
            fixtureId = "fix_test_2",
            homeClub = homeClub,
            initialHomeStarters = homeClub.starters,
            awayClub = awayClub,
            initialAwayStarters = awayClub.starters,
            seed = 123L
        )

        // Perform 5 substitutions (maximum allowed under competition rules)
        val subsAvailable = homeClub.substituteIds
        for (i in 0 until 5) {
            val outId = homeClub.startingLineupIds[i]
            val inId = subsAvailable[i]
            val ok = session.makeSubstitution(isHome = true, playerOutId = outId, playerInId = inId)
            assertTrue("Sub $i should succeed", ok)
        }
        assertEquals(5, session.homeSubsMade)

        // Attempting 6th substitution should be rejected
        val extraSubIn = homeClub.squad.last().id
        val extraSubOk = session.makeSubstitution(isHome = true, playerOutId = homeClub.startingLineupIds[5], playerInId = extraSubIn)
        assertFalse("6th substitution should be disallowed", extraSubOk)
    }

    @Test
    fun testAwardsEngineCalculation() {
        val striker1 = createTestPlayer("st1", "Haaland", Position.ST, overall = 91, stats = PlayerCareerStats(appearances = 36, goals = 34, assists = 8))
        val striker2 = createTestPlayer("st2", "Kane", Position.ST, overall = 89, stats = PlayerCareerStats(appearances = 35, goals = 28, assists = 10))
        val youngTalent = createTestPlayer("yt1", "Bellingham", Position.CM, overall = 88, age = 20, stats = PlayerCareerStats(appearances = 34, goals = 14, assists = 12))
        val keeper = createTestPlayer("gk1", "Courtois", Position.GK, overall = 90, stats = PlayerCareerStats(appearances = 38, cleanSheets = 20))

        val clubA = createTestClub("cA", "Man City").copy(squad = listOf(striker1, youngTalent))
        val clubB = createTestClub("cB", "Real Madrid").copy(squad = listOf(striker2, keeper))

        val gameState = GameState(
            version = 2,
            seasonYear = 2026,
            currentMatchday = 38,
            userClubId = clubA.id,
            clubs = listOf(clubA, clubB),
            fixtures = emptyList()
        )
        val standings = LeagueTableCalculator.calculateStandings(listOf(clubA, clubB), emptyList(), clubA.id)
        val ceremonies = AwardsEngine.calculateSeasonAwards(gameState, standings)

        // Golden Boot winner must be Haaland (34 goals)
        val goldenBoot = ceremonies.find { it.awardTitle == "Golden Boot" }
        assertNotNull(goldenBoot)
        assertEquals("Haaland", goldenBoot?.winner?.playerName)

        // Goalkeeper winner must be Courtois
        val gkAward = ceremonies.find { it.awardTitle == "Goalkeeper of the Season" }
        assertNotNull(gkAward)
        assertEquals("Courtois", gkAward?.winner?.playerName)

        // Young Player must be Bellingham (age 20)
        val youngAward = ceremonies.find { it.awardTitle == "Young Player of the Season" }
        assertNotNull(youngAward)
        assertEquals("Bellingham", youngAward?.winner?.playerName)

        // Ballon d'Or winner
        val ballonDor = ceremonies.find { it.awardTitle == "Ballon d'Or" }
        assertNotNull(ballonDor)
    }

    @Test
    fun testAllTimeRecordsTrackerEvaluation() {
        val p1 = createTestPlayer("p1", "Messi", Position.ST, stats = PlayerCareerStats(appearances = 750, goals = 680, assists = 310))
        val club1 = createTestClub("c1", "Barcelona").copy(squad = listOf(p1))

        val gameState = GameState(
            version = 2,
            seasonYear = 2026,
            currentMatchday = 38,
            userClubId = club1.id,
            clubs = listOf(club1),
            fixtures = emptyList()
        )

        val records = AllTimeRecordsTracker.evaluateRecords(gameState)

        assertTrue(records.isNotEmpty())
        val careerGoalsRecord = records.find { it.category == RecordCategory.MOST_GOALS_CAREER }
        assertNotNull(careerGoalsRecord)
        assertEquals("Messi", careerGoalsRecord?.holderName)
        assertEquals("680 goals", careerGoalsRecord?.valueFormatted)
    }

    @Test
    fun testSeasonTransitionArchivesCareerStatsAndPreservesHonours() {
        val player = createTestPlayer("p1", "Saka", Position.RW, age = 24, stats = PlayerCareerStats(appearances = 38, goals = 16, assists = 14))
        val club = createTestClub("c1", "Arsenal").copy(squad = listOf(player))
        val club2 = createTestClub("c2", "Chelsea")

        val gameState = GameState(
            version = 2,
            seasonYear = 2026,
            currentMatchday = 38,
            userClubId = club.id,
            clubs = listOf(club, club2),
            fixtures = emptyList()
        )

        val world = WorldGenerator(100L).generateWorld(tier1ClubCount = 6, tier2ClubCount = 6, tier3ClubCount = 6)
        val result = PlayerLifecycleEngine.processSeasonTransition(gameState, world)
        val updatedState = result.updatedGameState

        // Year must advance to 2027
        assertEquals(2027, updatedState.seasonYear)
        assertEquals(1, updatedState.currentMatchday)

        // The club's champion honour must be archived
        val updatedClub = updatedState.clubs.first { it.id == club.id }
        assertTrue(updatedClub.honours.isNotEmpty())
        assertEquals(1, updatedClub.seasonHistory.size)

        // Player's career history must contain archived 2026 season stats
        val updatedPlayer = updatedClub.squad.first { it.id == player.id }
        assertEquals(1, updatedPlayer.careerHistory.size)
        val archivedSeason = updatedPlayer.careerHistory.first()
        assertEquals(2026, archivedSeason.seasonYear)
        assertEquals(38, archivedSeason.appearances)
        assertEquals(16, archivedSeason.goals)
        assertEquals(14, archivedSeason.assists)

        // Current season stats must be reset for the new 2027 season
        assertEquals(0, updatedPlayer.stats.appearances)
        assertEquals(0, updatedPlayer.stats.goals)

        // Awards ceremony must be recorded
        assertTrue(updatedState.awardCeremonies.isNotEmpty())
    }
}
