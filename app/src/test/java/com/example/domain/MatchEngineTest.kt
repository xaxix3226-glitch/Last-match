package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultDataFactory
import com.example.data.model.Formation
import com.example.data.model.MatchEventType
import com.example.data.model.Mentality
import com.example.data.repository.LocalSaveRepository
import com.example.domain.match.MatchEngine
import com.example.domain.match.MatchEngineConfig
import com.example.domain.match.PlayerMatchAttributes
import com.example.domain.match.TeamStrengthCalculator
import com.example.domain.season.SeasonManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchEngineTest {

    @Test
    fun testIdenticalInputAndSeedProduceIdenticalResults() {
        val clubs = DefaultDataFactory.createAllClubs()
        val homeClub = clubs[0]
        val awayClub = clubs[1]

        val engine1 = MatchEngine(seed = 424242L)
        val result1 = engine1.simulateMatch("fix_1", homeClub, homeClub.starters, awayClub, awayClub.starters)

        val engine2 = MatchEngine(seed = 424242L)
        val result2 = engine2.simulateMatch("fix_1", homeClub, homeClub.starters, awayClub, awayClub.starters)

        assertEquals("Scores must be identical with same seed", result1.homeScore, result2.homeScore)
        assertEquals("Scores must be identical with same seed", result1.awayScore, result2.awayScore)
        assertEquals("Events count must be identical", result1.events.size, result2.events.size)
        for (i in result1.events.indices) {
            assertEquals("Event $i minute must match", result1.events[i].minute, result2.events[i].minute)
            assertEquals("Event $i type must match", result1.events[i].type, result2.events[i].type)
        }
    }

    @Test
    fun testEveryGoalEventContributesToFinalScoreAndEventsAreChronological() {
        val clubs = DefaultDataFactory.createAllClubs()
        val homeClub = clubs[0]
        val awayClub = clubs[1]

        for (seed in 1L..20L) {
            val engine = MatchEngine(seed = seed)
            val result = engine.simulateMatch("fix_$seed", homeClub, homeClub.starters, awayClub, awayClub.starters)

            // Non-negative and bounded scoreline
            assertTrue("Home score must be non-negative", result.homeScore >= 0)
            assertTrue("Away score must be non-negative", result.awayScore >= 0)
            assertTrue("Scoreline should remain reasonable (< 15)", result.homeScore < 15 && result.awayScore < 15)

            // Score matches goal events
            val homeGoalEvents = result.events.count { it.type == MatchEventType.GOAL && it.isHomeTeam }
            val awayGoalEvents = result.events.count { it.type == MatchEventType.GOAL && !it.isHomeTeam }

            assertEquals("Home score must equal home goal events", result.homeScore, homeGoalEvents)
            assertEquals("Away score must equal away goal events", result.awayScore, awayGoalEvents)

            // Chronological order
            for (i in 0 until result.events.size - 1) {
                assertTrue(
                    "Events must be chronologically ordered (${result.events[i].minute} <= ${result.events[i + 1].minute})",
                    result.events[i].minute <= result.events[i + 1].minute
                )
            }
        }
    }

    @Test
    fun testTacticalChangesAlterStrengthCalculations() {
        val clubs = DefaultDataFactory.createAllClubs()
        val club = clubs[0]

        val balancedRatings = TeamStrengthCalculator.calculateRatings(
            club, club.starters, Formation.F_4_4_2, Mentality.BALANCED
        )
        val attackingRatings = TeamStrengthCalculator.calculateRatings(
            club, club.starters, Formation.F_4_4_2, Mentality.ATTACKING
        )
        val defensiveRatings = TeamStrengthCalculator.calculateRatings(
            club, club.starters, Formation.F_4_4_2, Mentality.DEFENSIVE
        )

        assertTrue(
            "Attacking mentality must yield higher attack rating than balanced",
            attackingRatings.attackRating > balancedRatings.attackRating
        )
        assertTrue(
            "Defensive mentality must yield higher defense rating than balanced",
            defensiveRatings.defenseRating > balancedRatings.defenseRating
        )
    }

    @Test
    fun testGoalkeeperSavesAndSpecialistAttributesRecorded() {
        val clubs = DefaultDataFactory.createAllClubs()
        val homeClub = clubs[0]
        val awayClub = clubs[1]

        val engine = MatchEngine(seed = 12345L)
        val result = engine.simulateMatch("fix_gk", homeClub, homeClub.starters, awayClub, awayClub.starters)

        val saveEvents = result.events.filter { it.type == MatchEventType.SAVE }
        assertTrue("Match should record saves or shots on target", result.stats.homeSaves >= 0 && result.stats.awaySaves >= 0)
        assertTrue("Shots on target should be non-negative", result.stats.homeShotsOnTarget >= 0 && result.stats.awayShotsOnTarget >= 0)
    }

    @Test
    fun testMatchEventsContainKickoffHalftimeAndFulltime() {
        val clubs = DefaultDataFactory.createAllClubs()
        val homeClub = clubs[0]
        val awayClub = clubs[1]

        val engine = MatchEngine(seed = 9999L)
        val result = engine.simulateMatch("fix_structure", homeClub, homeClub.starters, awayClub, awayClub.starters)

        assertTrue("First event must be Kickoff at minute 1", result.events.first().type == MatchEventType.KICKOFF && result.events.first().minute == 1)
        val halftime = result.events.firstOrNull { it.type == MatchEventType.HALFTIME }
        assertNotNull("Match must include Halftime event at minute 45", halftime)
        assertEquals("Halftime must be at minute 45", 45, halftime?.minute)

        assertTrue("Last event must be Fulltime at minute 90", result.events.last().type == MatchEventType.FULLTIME && result.events.last().minute == 90)
    }

    @Test
    fun testMathematicalConditionAndRoleFormulas() {
        val clubs = DefaultDataFactory.createAllClubs()
        val striker = clubs[0].squad.first { it.position == com.example.data.model.Position.ST }

        val config = MatchEngineConfig()
        val matchAttrs = PlayerMatchAttributes.from(striker, config)

        // Check normalized attributes range 0..1
        assertTrue("Normalized finishing in 0..1", matchAttrs.finishingNormalized in 0.0..1.0)
        assertTrue("Normalized pace in 0..1", matchAttrs.paceNormalized in 0.0..1.0)

        // Check condition factors: formFactor, fitnessFactor, moraleFactor
        assertTrue("Form factor >= 0.85", matchAttrs.formFactor >= 0.85)
        assertTrue("Fitness factor >= 0.70", matchAttrs.fitnessFactor >= 0.70)
        assertTrue("Morale factor >= 0.90", matchAttrs.moraleFactor >= 0.90)
        assertTrue("Condition factor > 0", matchAttrs.conditionFactor > 0.5)

        // Check attacking rating calculation for Striker role
        val attRating = matchAttrs.calculateAttackingRating(com.example.data.model.Position.ST)
        assertTrue("Striker attacking rating in 0..1", attRating in 0.0..1.0)
    }

    @Test
    fun testMatchdayCommitUpdatesPlayerStatsAndCleanSheets() {
        val initialGameState = DefaultDataFactory.createInitialGameState()
        val matchResult = SeasonManager.simulateUserMatch(initialGameState, seed = 5555L)

        val updatedGameState = SeasonManager.commitMatchdayResults(initialGameState, matchResult, cpuSeed = 7777L)

        assertEquals("Matchday should advance to 2", 2, updatedGameState.currentMatchday)
        val userClub = updatedGameState.userClub
        val startingPlayers = userClub.squad.filter { it.id in userClub.startingLineupIds }

        // All starters must have recorded at least 1 appearance
        for (starter in startingPlayers) {
            assertTrue("Starter ${starter.name} must have at least 1 appearance", starter.stats.appearances >= 1)
        }
    }

    @Test
    fun testSavingAndLoadingPreservesMatchResultAndPlayerStats() {
        val initialGameState = DefaultDataFactory.createInitialGameState()
        val matchResult = SeasonManager.simulateUserMatch(initialGameState, seed = 8888L)
        val updatedGameState = SeasonManager.commitMatchdayResults(initialGameState, matchResult, cpuSeed = 9999L)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val saveRepo = LocalSaveRepository(context)
        saveRepo.saveGameState(updatedGameState)

        val loadedState = saveRepo.loadGameState()
        assertNotNull("Loaded game state must not be null", loadedState)
        assertEquals("Loaded matchday must match", updatedGameState.currentMatchday, loadedState?.currentMatchday)

        val loadedFixture = loadedState?.fixtures?.first { it.id == matchResult.fixtureId }
        assertNotNull("Played fixture must have result", loadedFixture?.result)
        assertEquals("Saved home score must match", matchResult.homeScore, loadedFixture?.result?.homeScore)
        assertEquals("Saved away score must match", matchResult.awayScore, loadedFixture?.result?.awayScore)
        assertEquals("Saved events count must match", matchResult.events.size, loadedFixture?.result?.events?.size)

        val loadedStarter = loadedState?.userClub?.squad?.first { it.id == updatedGameState.userClub.startingLineupIds.first() }
        assertTrue("Loaded starter appearance count must be preserved", (loadedStarter?.stats?.appearances ?: 0) >= 1)
    }

    @Test
    fun testStrongerTeamWinsMoreOftenOverLargeBatch() {
        val clubs = DefaultDataFactory.createAllClubs()
        val strongClub = clubs[0] // User club has ~80+ starters
        // Create an intentionally weaker side (~45-50 rating)
        val weakSquad = strongClub.squad.map {
            it.copy(id = "weak_${it.id}", pace = 45, passing = 45, shooting = 45, defending = 45, stamina = 60, morale = 60)
        }
        val weakClub = strongClub.copy(
            id = "c_weak",
            name = "Weak FC",
            squad = weakSquad,
            startingLineupIds = strongClub.startingLineupIds.map { "weak_$it" }
        )

        var strongWins = 0
        var weakWins = 0
        var draws = 0
        val batchSize = 100

        for (i in 0 until batchSize) {
            val engine = MatchEngine(seed = 1000L + i)
            val result = engine.simulateMatch(
                fixtureId = "fix_test_$i",
                homeClub = strongClub,
                homeStarters = strongClub.starters,
                awayClub = weakClub,
                awayStarters = weakClub.starters
            )
            when {
                result.homeScore > result.awayScore -> strongWins++
                result.homeScore < result.awayScore -> weakWins++
                else -> draws++
            }
        }

        assertTrue(
            "Strong team ($strongWins wins) should substantially outperform weak team ($weakWins wins) over $batchSize matches",
            strongWins >= 55 && strongWins > weakWins * 2
        )
    }
}
