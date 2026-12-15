package com.example.domain

import com.example.data.DefaultDataFactory
import com.example.domain.lineup.LineupValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LineupValidatorTest {

    @Test
    fun testAcceptsValid11Starters() {
        val clubs = DefaultDataFactory.createAllClubs()
        val userClub = clubs.first { it.id == DefaultDataFactory.USER_CLUB_ID }

        val result = LineupValidator.validateLineup(userClub)
        assertTrue("Valid 11 starters must be accepted", result.isValid)
        assertTrue("Valid lineup should have no fatal errors", result.errors.isEmpty())
    }

    @Test
    fun testRejectsFewerThan11Starters() {
        val clubs = DefaultDataFactory.createAllClubs()
        val userClub = clubs.first { it.id == DefaultDataFactory.USER_CLUB_ID }
        val shortLineup = userClub.startingLineupIds.take(10)

        val result = LineupValidator.validateLineup(userClub, startingLineupIds = shortLineup)
        assertFalse("Lineup with 10 players must be rejected", result.isValid)
        assertTrue(result.errors.any { it.contains("exactly 11 players") })
    }

    @Test
    fun testRejectsMoreThan11Starters() {
        val clubs = DefaultDataFactory.createAllClubs()
        val userClub = clubs.first { it.id == DefaultDataFactory.USER_CLUB_ID }
        val twelfthPlayerId = userClub.squad.first { it.id !in userClub.startingLineupIds }.id
        val longLineup = userClub.startingLineupIds + twelfthPlayerId

        val result = LineupValidator.validateLineup(userClub, startingLineupIds = longLineup)
        assertFalse("Lineup with 12 players must be rejected", result.isValid)
    }

    @Test
    fun testRejectsDuplicatePlayerIds() {
        val clubs = DefaultDataFactory.createAllClubs()
        val userClub = clubs.first { it.id == DefaultDataFactory.USER_CLUB_ID }
        val duplicatedLineup = userClub.startingLineupIds.toMutableList()
        duplicatedLineup[1] = duplicatedLineup[0] // duplicate player 0

        val result = LineupValidator.validateLineup(userClub, startingLineupIds = duplicatedLineup)
        assertFalse("Lineup with duplicate player must be rejected", result.isValid)
        assertTrue(result.errors.any { it.contains("Duplicate players") })
    }

    @Test
    fun testRejectsIdsNotPresentInSquad() {
        val clubs = DefaultDataFactory.createAllClubs()
        val userClub = clubs.first { it.id == DefaultDataFactory.USER_CLUB_ID }
        val badLineup = userClub.startingLineupIds.toMutableList()
        badLineup[0] = "unknown_ghost_player_id"

        val result = LineupValidator.validateLineup(userClub, startingLineupIds = badLineup)
        assertFalse("Lineup with unknown player ID must be rejected", result.isValid)
        assertTrue(result.errors.any { it.contains("not found in club squad") })
    }
}
