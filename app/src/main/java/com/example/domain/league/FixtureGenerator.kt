package com.example.domain.league

import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.world.model.WorldClub

object FixtureGenerator {

    /**
     * Generates a balanced home-and-away round-robin schedule for an even-numbered league of N clubs.
     *
     * Properties guaranteed:
     * - First half: N - 1 rounds, N/2 matches per round, N(N - 1)/2 unique fixtures.
     * - Second half: N - 1 rounds, reversed venues, N(N - 1)/2 unique fixtures.
     * - Full season: 2(N - 1) rounds, N(N - 1) total fixtures.
     * - Every club plays exactly once per matchday.
     * - No duplicate fixtures or multiple matches on the same matchday.
     */
    fun generateScheduleFromIds(
        clubIds: List<String>,
        idPrefix: String = "fix"
    ): List<Fixture> {
        val n = clubIds.size
        require(n % 2 == 0 && n >= 2) { "Club count must be even and at least 2. Provided: $n" }

        val roundsCount = n - 1 // Rounds per half-season
        val halfSize = n / 2    // Matches per round

        val fixtures = mutableListOf<Fixture>()
        var fixtureIndex = 1

        // Teams rotating in canonical circle method
        // Keep rotatingList[0] fixed, rotate rotatingList[1..n-1]
        val rotatingList = clubIds.toMutableList()

        // First half of season (Rounds 1 to N-1)
        for (round in 0 until roundsCount) {
            val matchday = round + 1

            for (i in 0 until halfSize) {
                val teamA = rotatingList[i]
                val teamB = rotatingList[n - 1 - i]

                // Alternate home and away to maintain balanced venue distribution
                val (homeId, awayId) = if ((round + i) % 2 == 0) {
                    teamA to teamB
                } else {
                    teamB to teamA
                }

                fixtures.add(
                    Fixture(
                        id = "${idPrefix}_$fixtureIndex",
                        matchday = matchday,
                        homeClubId = homeId,
                        awayClubId = awayId
                    )
                )
                fixtureIndex++
            }

            // Circle shift
            val last = rotatingList.removeAt(n - 1)
            rotatingList.add(1, last)
        }

        // Second half of season (Rounds N to 2N-2)
        // Exact reversal of home/away
        val firstHalfFixtures = fixtures.toList()
        for (f in firstHalfFixtures) {
            val secondHalfMatchday = f.matchday + roundsCount
            fixtures.add(
                Fixture(
                    id = "${idPrefix}_$fixtureIndex",
                    matchday = secondHalfMatchday,
                    homeClubId = f.awayClubId, // Reversed
                    awayClubId = f.homeClubId  // Reversed
                )
            )
            fixtureIndex++
        }

        return fixtures
    }

    fun generateSchedule(clubs: List<Club>): List<Fixture> {
        return generateScheduleFromIds(clubs.map { it.id }, "fix")
    }

    fun generateScheduleForWorldClubs(clubs: List<WorldClub>, competitionId: String): List<Fixture> {
        return generateScheduleFromIds(clubs.map { it.id }, "fix_${competitionId}")
    }
}
