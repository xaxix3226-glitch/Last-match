package com.example.domain.league

import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.LeagueStanding
import com.example.domain.competition.CompetitionRules
import com.example.domain.competition.TieBreaker
import com.example.world.model.WorldClub

object LeagueTableCalculator {

    class MutableClubStats(
        val clubId: String,
        val clubName: String,
        val shortName: String,
        val primaryColor: Long,
        val isUserClub: Boolean
    ) {
        var played: Int = 0
        var won: Int = 0
        var drawn: Int = 0
        var lost: Int = 0
        var goalsFor: Int = 0
        var goalsAgainst: Int = 0
        var points: Int = 0

        val goalDifference: Int
            get() = goalsFor - goalsAgainst

        fun toStanding() = LeagueStanding(
            clubId = clubId,
            clubName = clubName,
            shortName = shortName,
            primaryColor = primaryColor,
            played = played,
            won = won,
            drawn = drawn,
            lost = lost,
            goalsFor = goalsFor,
            goalsAgainst = goalsAgainst,
            points = points,
            isUserClub = isUserClub
        )
    }

    /**
     * Calculates sorted league standings given all clubs, current fixtures, and optional competition rules.
     * Only completed fixtures (isPlayed == true) are counted.
     * Duplicate fixtures with identical IDs are deduplicated to prevent double-counting.
     */
    fun calculateStandings(
        clubs: List<Club>,
        fixtures: List<Fixture>,
        userClubId: String,
        rules: CompetitionRules? = null
    ): List<LeagueStanding> {
        val statsMap = clubs.associate { club ->
            club.id to MutableClubStats(
                clubId = club.id,
                clubName = club.name,
                shortName = club.shortName,
                primaryColor = club.primaryColor,
                isUserClub = club.id == userClubId
            )
        }

        val winPoints = rules?.pointsForWin ?: 3
        val drawPoints = rules?.pointsForDraw ?: 1
        val lossPoints = rules?.pointsForLoss ?: 0

        val distinctPlayedFixtures = fixtures
            .distinctBy { it.id }
            .filter { it.isPlayed && it.result != null }

        for (fixture in distinctPlayedFixtures) {
            val result = fixture.result ?: continue
            val homeStats = statsMap[fixture.homeClubId]
            val awayStats = statsMap[fixture.awayClubId]

            if (homeStats != null && awayStats != null) {
                homeStats.played++
                awayStats.played++

                homeStats.goalsFor += result.homeScore
                homeStats.goalsAgainst += result.awayScore

                awayStats.goalsFor += result.awayScore
                awayStats.goalsAgainst += result.homeScore

                when {
                    result.homeScore > result.awayScore -> {
                        homeStats.won++
                        homeStats.points += winPoints
                        awayStats.lost++
                        awayStats.points += lossPoints
                    }
                    result.homeScore < result.awayScore -> {
                        awayStats.won++
                        awayStats.points += winPoints
                        homeStats.lost++
                        homeStats.points += lossPoints
                    }
                    else -> {
                        homeStats.drawn++
                        homeStats.points += drawPoints
                        awayStats.drawn++
                        awayStats.points += drawPoints
                    }
                }
            }
        }

        val tieBreakers = rules?.tieBreakers ?: listOf(
            TieBreaker.GOAL_DIFFERENCE,
            TieBreaker.GOALS_FOR,
            TieBreaker.ALPHABETICAL
        )

        // Comparator based on configured tie breakers
        val comparator = Comparator<MutableClubStats> { a, b ->
            if (a.points != b.points) {
                return@Comparator b.points.compareTo(a.points)
            }
            for (tb in tieBreakers) {
                val cmp = when (tb) {
                    TieBreaker.GOAL_DIFFERENCE -> b.goalDifference.compareTo(a.goalDifference)
                    TieBreaker.GOALS_FOR -> b.goalsFor.compareTo(a.goalsFor)
                    TieBreaker.HEAD_TO_HEAD -> {
                        // Compare head to head between a and b in distinctPlayedFixtures
                        val h2hFixtures = distinctPlayedFixtures.filter {
                            (it.homeClubId == a.clubId && it.awayClubId == b.clubId) ||
                            (it.homeClubId == b.clubId && it.awayClubId == a.clubId)
                        }
                        var aH2hPts = 0
                        var bH2hPts = 0
                        for (f in h2hFixtures) {
                            val res = f.result ?: continue
                            if (f.homeClubId == a.clubId) {
                                if (res.homeScore > res.awayScore) aH2hPts += 3
                                else if (res.homeScore < res.awayScore) bH2hPts += 3
                                else { aH2hPts++; bH2hPts++ }
                            } else {
                                if (res.awayScore > res.homeScore) aH2hPts += 3
                                else if (res.awayScore < res.homeScore) bH2hPts += 3
                                else { aH2hPts++; bH2hPts++ }
                            }
                        }
                        bH2hPts.compareTo(aH2hPts)
                    }
                    TieBreaker.ALPHABETICAL -> a.clubName.compareTo(b.clubName)
                }
                if (cmp != 0) return@Comparator cmp
            }
            a.clubName.compareTo(b.clubName)
        }

        return statsMap.values.sortedWith(comparator).map { it.toStanding() }
    }

    /**
     * Standings calculation overload for WorldClub instances
     */
    fun calculateWorldStandings(
        worldClubs: List<WorldClub>,
        fixtures: List<Fixture>,
        userClubId: String = "",
        rules: CompetitionRules? = null
    ): List<LeagueStanding> {
        val dummyClubs = worldClubs.map { wc ->
            Club(
                id = wc.id,
                name = wc.name,
                shortName = wc.shortName,
                primaryColor = wc.primaryColor,
                secondaryColor = wc.secondaryColor,
                squad = emptyList(),
                startingLineupIds = emptyList()
            )
        }
        return calculateStandings(dummyClubs, fixtures, userClubId, rules)
    }
}
