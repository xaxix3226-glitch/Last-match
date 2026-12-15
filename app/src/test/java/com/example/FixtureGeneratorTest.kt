package com.example.domain

import com.example.data.DefaultDataFactory
import com.example.domain.league.FixtureGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FixtureGeneratorTest {

    @Test
    fun testScheduleGeneratesExactly380FixturesFor20Clubs() {
        val clubs = DefaultDataFactory.createAllClubs()
        assertEquals("Must have exactly 20 clubs", 20, clubs.size)

        val fixtures = FixtureGenerator.generateSchedule(clubs)
        assertEquals("Schedule must contain exactly 380 fixtures", 380, fixtures.size)
    }

    @Test
    fun testEachMatchdayContainsExactly10FixturesAndEveryClubPlaysOnce() {
        val clubs = DefaultDataFactory.createAllClubs()
        val fixtures = FixtureGenerator.generateSchedule(clubs)

        val matchdays = fixtures.groupBy { it.matchday }
        assertEquals("Must have 38 matchdays", 38, matchdays.size)

        for (md in 1..38) {
            val mdFixtures = matchdays[md] ?: emptyList()
            assertEquals("Matchday $md must contain exactly 10 fixtures", 10, mdFixtures.size)

            val participatingClubs = mutableSetOf<String>()
            for (f in mdFixtures) {
                assertNotEquals("Club cannot play against itself", f.homeClubId, f.awayClubId)
                assertTrue("Club ${f.homeClubId} appears multiple times in matchday $md", participatingClubs.add(f.homeClubId))
                assertTrue("Club ${f.awayClubId} appears multiple times in matchday $md", participatingClubs.add(f.awayClubId))
            }
            assertEquals("All 20 clubs must play in matchday $md", 20, participatingClubs.size)
        }
    }

    @Test
    fun testEveryPairOfClubsMeetsTwiceWithReversedHomeAway() {
        val clubs = DefaultDataFactory.createAllClubs()
        val fixtures = FixtureGenerator.generateSchedule(clubs)

        val pairings = fixtures.groupBy {
            val sortedPair = listOf(it.homeClubId, it.awayClubId).sorted()
            sortedPair[0] to sortedPair[1]
        }

        // 20 choose 2 = 190 unique pairs
        assertEquals("Must have 190 unique club pairings", 190, pairings.size)

        for ((pair, pairFixtures) in pairings) {
            assertEquals("Pair $pair must meet exactly twice", 2, pairFixtures.size)
            val matchA = pairFixtures[0]
            val matchB = pairFixtures[1]

            // Verify reversed home & away
            assertEquals("Match B must reverse home from Match A", matchA.homeClubId, matchB.awayClubId)
            assertEquals("Match B must reverse away from Match A", matchA.awayClubId, matchB.homeClubId)
        }
    }
}
