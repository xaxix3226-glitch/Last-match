package com.example.domain

import com.example.data.DefaultDataFactory
import com.example.data.model.Fixture
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.domain.league.LeagueTableCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeagueTableCalculatorTest {

    @Test
    fun testPointsAndGoalsCalculatedAccurately() {
        val clubs = DefaultDataFactory.createAllClubs().take(2)
        val clubA = clubs[0]
        val clubB = clubs[1]

        val match1 = MatchResult(
            fixtureId = "fix_1",
            homeClubId = clubA.id,
            awayClubId = clubB.id,
            homeTeamName = clubA.name,
            awayTeamName = clubB.name,
            homeScore = 3,
            awayScore = 1,
            events = listOf(
                MatchEvent(10, MatchEventType.GOAL, "Goal A1", clubA.id, true),
                MatchEvent(25, MatchEventType.GOAL, "Goal A2", clubA.id, true),
                MatchEvent(60, MatchEventType.GOAL, "Goal B1", clubB.id, false),
                MatchEvent(80, MatchEventType.GOAL, "Goal A3", clubA.id, true)
            )
        )

        val fixtures = listOf(
            Fixture("fix_1", matchday = 1, homeClubId = clubA.id, awayClubId = clubB.id, result = match1)
        )

        val standings = LeagueTableCalculator.calculateStandings(clubs, fixtures, clubA.id)
        val standingA = standings.first { it.clubId == clubA.id }
        val standingB = standings.first { it.clubId == clubB.id }

        assertEquals("Club A played 1", 1, standingA.played)
        assertEquals("Club A won 1", 1, standingA.won)
        assertEquals("Club A points 3", 3, standingA.points)
        assertEquals("Club A GF 3", 3, standingA.goalsFor)
        assertEquals("Club A GA 1", 1, standingA.goalsAgainst)
        assertEquals("Club A GD +2", 2, standingA.goalDifference)

        assertEquals("Club B played 1", 1, standingB.played)
        assertEquals("Club B lost 1", 1, standingB.lost)
        assertEquals("Club B points 0", 0, standingB.points)
        assertEquals("Club B GF 1", 1, standingB.goalsFor)
        assertEquals("Club B GA 3", 3, standingB.goalsAgainst)
        assertEquals("Club B GD -2", -2, standingB.goalDifference)
    }

    @Test
    fun testDuplicateFixturesAreNotDoubleCounted() {
        val clubs = DefaultDataFactory.createAllClubs().take(2)
        val clubA = clubs[0]
        val clubB = clubs[1]

        val match1 = MatchResult(
            fixtureId = "fix_1",
            homeClubId = clubA.id,
            awayClubId = clubB.id,
            homeTeamName = clubA.name,
            awayTeamName = clubB.name,
            homeScore = 2,
            awayScore = 0,
            events = listOf(
                MatchEvent(10, MatchEventType.GOAL, "Goal A1", clubA.id, true),
                MatchEvent(20, MatchEventType.GOAL, "Goal A2", clubA.id, true)
            )
        )

        val fixture = Fixture("fix_1", matchday = 1, homeClubId = clubA.id, awayClubId = clubB.id, result = match1)
        // Pass duplicate fixture with same ID
        val duplicateFixtures = listOf(fixture, fixture, fixture)

        val standings = LeagueTableCalculator.calculateStandings(clubs, duplicateFixtures, clubA.id)
        val standingA = standings.first { it.clubId == clubA.id }

        assertEquals("Played should be 1 despite duplicate entries", 1, standingA.played)
        assertEquals("Points should be 3, not double counted", 3, standingA.points)
    }

    @Test
    fun testStandingsSortByPointsGoalDifferenceAndGoalsFor() {
        val clubs = DefaultDataFactory.createAllClubs().take(3)
        val clubA = clubs[0]
        val clubB = clubs[1]
        val clubC = clubs[2]

        // Club A: 3 pts, GD +2 (GF 3, GA 1)
        // Club B: 3 pts, GD +1 (GF 2, GA 1)
        // Club C: 0 pts, GD -3 (GF 1, GA 4)
        val fixtures = listOf(
            Fixture(
                "fix_1", 1, clubA.id, clubC.id,
                result = MatchResult(
                    "fix_1", clubA.id, clubC.id, clubA.name, clubC.name, 3, 1,
                    events = listOf(
                        MatchEvent(10, MatchEventType.GOAL, "A1", clubA.id, true),
                        MatchEvent(20, MatchEventType.GOAL, "A2", clubA.id, true),
                        MatchEvent(30, MatchEventType.GOAL, "C1", clubC.id, false),
                        MatchEvent(40, MatchEventType.GOAL, "A3", clubA.id, true)
                    )
                )
            ),
            Fixture(
                "fix_2", 1, clubB.id, clubC.id,
                result = MatchResult(
                    "fix_2", clubB.id, clubC.id, clubB.name, clubC.name, 2, 1,
                    events = listOf(
                        MatchEvent(15, MatchEventType.GOAL, "B1", clubB.id, true),
                        MatchEvent(25, MatchEventType.GOAL, "B2", clubB.id, true),
                        MatchEvent(35, MatchEventType.GOAL, "C2", clubC.id, false)
                    )
                )
            )
        )

        val standings = LeagueTableCalculator.calculateStandings(clubs, fixtures, clubA.id)
        assertEquals("Club A should be 1st due to superior GD", clubA.id, standings[0].clubId)
        assertEquals("Club B should be 2nd", clubB.id, standings[1].clubId)
        assertEquals("Club C should be 3rd", clubC.id, standings[2].clubId)
    }
}
