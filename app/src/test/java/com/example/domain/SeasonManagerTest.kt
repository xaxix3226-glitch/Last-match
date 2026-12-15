package com.example.domain

import com.example.data.DefaultDataFactory
import com.example.domain.season.SeasonManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonManagerTest {

    @Test
    fun testUserMatchCannotBeSkippedAndSimulatesCorrectly() {
        val state = DefaultDataFactory.createInitialGameState()
        assertEquals("Initial matchday must be 1", 1, state.currentMatchday)

        val nextFixture = state.nextUserFixture
        assertNotNull("Must have scheduled match for user on matchday 1", nextFixture)
        assertEquals("Scheduled match must be matchday 1", 1, nextFixture?.matchday)

        // Simulate user match
        val matchResult = SeasonManager.simulateUserMatch(state, seed = 12345L)
        assertNotNull(matchResult)
        assertEquals(nextFixture?.id, matchResult.fixtureId)

        // Commit results
        val advancedState = SeasonManager.commitMatchdayResults(state, matchResult, cpuSeed = 54321L)

        // Verify matchday incremented
        assertEquals("Current matchday must advance to 2", 2, advancedState.currentMatchday)

        // Verify all 10 fixtures of matchday 1 are committed
        val md1Fixtures = advancedState.fixtures.filter { it.matchday == 1 }
        assertEquals(10, md1Fixtures.size)
        assertTrue("All 10 fixtures of matchday 1 must be played", md1Fixtures.all { it.isPlayed })

        // Verify user fixture in matchday 1 has the exact result
        val committedUserFix = md1Fixtures.first { it.id == matchResult.fixtureId }
        assertEquals(matchResult.homeScore, committedUserFix.result?.homeScore)
        assertEquals(matchResult.awayScore, committedUserFix.result?.awayScore)
    }

    @Test
    fun testUnplayedUserMatchPreventsSeasonAdvancement() {
        val state = DefaultDataFactory.createInitialGameState()
        // If an invalid lineup is passed, simulateUserMatch must throw
        val brokenClub = state.userClub.copy(startingLineupIds = emptyList())
        val brokenState = state.copy(clubs = state.clubs.map { if (it.id == brokenClub.id) brokenClub else it })

        var threw = false
        try {
            SeasonManager.simulateUserMatch(brokenState)
        } catch (_: IllegalStateException) {
            threw = true
        }
        assertTrue("Cannot simulate or advance user match with invalid lineup", threw)
    }
}
