package com.example.domain.fans

import com.example.data.model.Club
import com.example.data.model.ClubRivalry
import com.example.data.model.FanSentiment
import com.example.data.model.Fixture
import com.example.data.model.LeagueStanding

object FanSentimentEngine {

    /**
     * Initializes default rivalries between clubs based on local derbies and historical competitive matchups.
     */
    fun initializeRivalries(clubs: List<Club>): List<ClubRivalry> {
        val rivalries = mutableListOf<ClubRivalry>()

        // Search for known derby pairs by name substring
        fun find(vararg keywords: String): Club? {
            return clubs.firstOrNull { club ->
                keywords.any { k -> club.name.contains(k, ignoreCase = true) || club.shortName.contains(k, ignoreCase = true) }
            }
        }

        val arsenal = find("Arsenal")
        val tottenham = find("Tottenham", "Spurs")
        if (arsenal != null && tottenham != null) {
            rivalries.add(ClubRivalry(arsenal.id, tottenham.id, "North London Rivalry", "North London Derby", 10))
        }

        val manCity = find("Manchester City", "Man City")
        val manUtd = find("Manchester United", "Man Utd", "Manchester Red")
        if (manCity != null && manUtd != null) {
            rivalries.add(ClubRivalry(manCity.id, manUtd.id, "Manchester Derby", "Manchester Derby", 10))
        }

        val liverpool = find("Liverpool")
        val everton = find("Everton")
        if (liverpool != null && everton != null) {
            rivalries.add(ClubRivalry(liverpool.id, everton.id, "Merseyside Rivalry", "Merseyside Derby", 9))
        }

        val chelsea = find("Chelsea")
        if (chelsea != null && arsenal != null && !rivalries.any { it.involvesBoth(chelsea.id, arsenal.id) }) {
            rivalries.add(ClubRivalry(chelsea.id, arsenal.id, "London Rivalry", "London Derby", 8))
        }

        // If no known pairings found or only generic clubs, pair adjacent clubs by reputation
        if (rivalries.isEmpty() && clubs.size >= 2) {
            val sorted = clubs.sortedByDescending { it.reputation }
            for (i in 0 until (sorted.size - 1) step 2) {
                val c1 = sorted[i]
                val c2 = sorted[i + 1]
                rivalries.add(
                    ClubRivalry(
                        clubId1 = c1.id,
                        clubId2 = c2.id,
                        rivalryName = "${c1.shortName} vs ${c2.shortName} Competitive Rivalry",
                        derbyName = "${c1.shortName} - ${c2.shortName} Clash",
                        intensity = 8
                    )
                )
            }
        }

        return rivalries
    }

    /**
     * Finds if a given fixture is an intense rivalry/derby match.
     */
    fun findRivalryForFixture(fixture: Fixture, rivalries: List<ClubRivalry>): ClubRivalry? {
        return rivalries.firstOrNull { it.involvesBoth(fixture.homeClubId, fixture.awayClubId) }
    }

    /**
     * Calculates updated fan sentiment and board confidence for a club after matchday updates.
     */
    fun calculateSentiment(
        club: Club,
        standings: List<LeagueStanding>,
        recentFixtures: List<Fixture>,
        rivalries: List<ClubRivalry>,
        currentMatchday: Int
    ): FanSentiment {
        val standing = standings.firstOrNull { it.clubId == club.id }
        val position = if (standing != null) standings.indexOf(standing) + 1 else 10
        val totalTeams = standings.size.coerceAtLeast(1)

        // 1. Performance vs Objective
        // Target position based on reputation
        val targetPos = when {
            club.reputation >= 85 -> 2
            club.reputation >= 75 -> 5
            club.reputation >= 65 -> 10
            club.reputation >= 50 -> 15
            else -> 18
        }.coerceAtMost(totalTeams)

        val positionDiff = targetPos - position // positive if outperforming, negative if underperforming
        val positionScore = (60 + (positionDiff * 5)).coerceIn(20, 95)

        // 2. Recent form over last 4 played matches
        val clubRecent = recentFixtures
            .filter { it.isPlayed && (it.homeClubId == club.id || it.awayClubId == club.id) }
            .sortedByDescending { it.matchday }
            .take(4)

        var formBonus = 0
        var recentReaction: String? = null
        var lastDerbyWin: Boolean? = null

        if (clubRecent.isNotEmpty()) {
            val lastMatch = clubRecent.first()
            val isHome = lastMatch.homeClubId == club.id
            val scored = if (isHome) lastMatch.result?.homeScore ?: 0 else lastMatch.result?.awayScore ?: 0
            val conceded = if (isHome) lastMatch.result?.awayScore ?: 0 else lastMatch.result?.homeScore ?: 0
            val isWin = scored > conceded
            val isLoss = scored < conceded
            val isDraw = scored == conceded

            val isRivalry = rivalries.any { it.involvesBoth(lastMatch.homeClubId, lastMatch.awayClubId) }

            if (isWin) {
                formBonus += 10
                if (isRivalry) {
                    formBonus += 15
                    lastDerbyWin = true
                    recentReaction = "Fans are ecstatic after celebrating an unforgettable derby victory!"
                } else if (scored >= 3) {
                    recentReaction = "Supporters were singing at full voice following an emphatic $scored-$conceded triumph."
                } else {
                    recentReaction = "Solid 3 points that put smiles on the supporters' faces."
                }
            } else if (isLoss) {
                formBonus -= 12
                if (isRivalry) {
                    formBonus -= 18
                    lastDerbyWin = false
                    recentReaction = "Devastating defeat in the derby has sparked anger and despair on the terraces."
                } else if (conceded >= 3) {
                    recentReaction = "Dismayed supporters vented frustration after conceding $conceded goals."
                } else {
                    recentReaction = "Disappointing result leaves fans demanding immediate tactical response."
                }
            } else {
                formBonus += 2
                recentReaction = "A hard-fought draw. Fans showed appreciation for the commitment."
            }
        }

        // 3. Financial health factor
        val financialBonus = if (club.weeklyWageSpend > club.weeklyWageBudget) -8 else if (club.balance > 10_000_000L) 5 else 0

        val totalApproval = (positionScore + formBonus + financialBonus).coerceIn(10, 98)
        val boardConfidence = (65 + (positionDiff * 6) + (formBonus / 2) + (financialBonus * 2)).coerceIn(15, 99)

        val sentimentLabel = when {
            totalApproval >= 88 -> "Ecstatic"
            totalApproval >= 75 -> "Delighted"
            totalApproval >= 60 -> "Content"
            totalApproval >= 45 -> "Anxious"
            totalApproval >= 30 -> "Restless"
            else -> "Furious"
        }

        val quotes = mutableListOf<String>()
        if (lastDerbyWin == true) {
            quotes.add("\"The city belongs to us! Absolute tactical masterclass in the derby!\"")
        } else if (lastDerbyWin == false) {
            quotes.add("\"Unacceptable performance in the biggest game of our season. We need passion!\"")
        }

        if (position <= 3) {
            quotes.add("\"We are dreaming of silverware this year. Keep this momentum going!\"")
        } else if (position > totalTeams - 3) {
            quotes.add("\"Alarm bells are ringing in the relegation zone. Every match is now a final!\"")
        } else {
            quotes.add("\"Progress is steady, but we want to see more attacking bravery.\"")
        }

        return FanSentiment(
            clubId = club.id,
            approvalRating = totalApproval,
            sentimentLabel = sentimentLabel,
            boardConfidence = boardConfidence,
            expectationsSummary = club.seasonObjective,
            keyFanQuotes = quotes,
            recentMatchReaction = recentReaction
        )
    }
}
