package com.example.domain.history

import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.data.model.MatchResult
import com.example.data.model.Player
import com.example.data.model.PlayerAward
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import java.util.UUID
import kotlin.math.roundToInt

object AwardsEngine {

    /**
     * Conducts auditable, deterministic calculations for all seasonal football awards.
     */
    fun calculateSeasonAwards(
        gameState: GameState,
        standings: List<LeagueStanding>
    ): List<AwardCeremonyData> {
        val currentSeason = gameState.seasonYear
        val allPlayersWithClub = gameState.clubs.flatMap { club ->
            club.squad.map { player -> Pair(player, club) }
        }

        val allPlayers = allPlayersWithClub.map { it.first }
        val championClub = standings.firstOrNull()?.let { s -> gameState.clubs.firstOrNull { it.id == s.clubId } }

        val ceremonies = mutableListOf<AwardCeremonyData>()

        // 1. Golden Boot: Top goalscorer
        val scorers = allPlayersWithClub
            .filter { it.first.stats.goals > 0 }
            .sortedWith(compareByDescending<Pair<Player, Club>> { it.first.stats.goals }.thenByDescending { it.first.formRating })

        if (scorers.isNotEmpty()) {
            val winner = scorers.first()
            val runnersUp = scorers.drop(1).take(2)
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "Golden Boot",
                    seasonYear = currentSeason,
                    competitionName = championClub?.divisionName ?: "Championship",
                    description = "Awarded to the competition's top goalscorer.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = winner.first.position.shortName,
                        headlineStat = "${winner.first.stats.goals} Goals (${winner.first.stats.appearances} Apps)",
                        rating = winner.first.formRating,
                        votesOrPoints = winner.first.stats.goals * 10
                    ),
                    runnersUp = runnersUp.map {
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = it.first.position.shortName,
                            headlineStat = "${it.first.stats.goals} Goals",
                            rating = it.first.formRating,
                            votesOrPoints = it.first.stats.goals * 10
                        )
                    }
                )
            )
        }

        // 2. Player of the Season
        val potyCandidates = allPlayersWithClub
            .filter { it.first.stats.appearances >= 12 }
            .sortedWith(compareByDescending<Pair<Player, Club>> { it.first.formRating }.thenByDescending { it.first.stats.goals + it.first.stats.assists })

        if (potyCandidates.isNotEmpty()) {
            val winner = potyCandidates.first()
            val runnersUp = potyCandidates.drop(1).take(2)
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "Player of the Season",
                    seasonYear = currentSeason,
                    competitionName = championClub?.divisionName ?: "Championship",
                    description = "Awarded to the league's most outstanding performer across the entire season.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = winner.first.position.shortName,
                        headlineStat = "${"%.2f".format(winner.first.formRating)} Avg Rating (${winner.first.stats.goals}G, ${winner.first.stats.assists}A)",
                        rating = winner.first.formRating,
                        votesOrPoints = (winner.first.formRating * 100).toInt()
                    ),
                    runnersUp = runnersUp.map {
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = it.first.position.shortName,
                            headlineStat = "${"%.2f".format(it.first.formRating)} Avg Rating",
                            rating = it.first.formRating,
                            votesOrPoints = (it.first.formRating * 100).toInt()
                        )
                    }
                )
            )
        }

        // 3. Young Player of the Season (Age <= 21)
        val ypotyCandidates = allPlayersWithClub
            .filter { it.first.age <= 21 && it.first.stats.appearances >= 8 }
            .sortedWith(compareByDescending<Pair<Player, Club>> { it.first.formRating }.thenByDescending { it.first.pa })

        if (ypotyCandidates.isNotEmpty()) {
            val winner = ypotyCandidates.first()
            val runnersUp = ypotyCandidates.drop(1).take(2)
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "Young Player of the Season",
                    seasonYear = currentSeason,
                    competitionName = championClub?.divisionName ?: "Championship",
                    description = "Awarded to the most promising breakthrough talent aged 21 or under.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = winner.first.position.shortName,
                        headlineStat = "Age ${winner.first.age} • ${"%.2f".format(winner.first.formRating)} Avg Rating",
                        rating = winner.first.formRating,
                        votesOrPoints = (winner.first.formRating * 95).toInt()
                    ),
                    runnersUp = runnersUp.map {
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = it.first.position.shortName,
                            headlineStat = "Age ${it.first.age} • ${"%.2f".format(it.first.formRating)} Rating",
                            rating = it.first.formRating,
                            votesOrPoints = (it.first.formRating * 95).toInt()
                        )
                    }
                )
            )
        }

        // 4. Goalkeeper of the Season / Golden Glove
        val gkCandidates = allPlayersWithClub
            .filter { it.first.position.category == PositionCategory.GOALKEEPER && it.first.stats.appearances >= 10 }
            .sortedWith(compareByDescending<Pair<Player, Club>> { it.first.stats.cleanSheets }.thenByDescending { it.first.formRating })

        if (gkCandidates.isNotEmpty()) {
            val winner = gkCandidates.first()
            val runnersUp = gkCandidates.drop(1).take(2)
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "Goalkeeper of the Season",
                    seasonYear = currentSeason,
                    competitionName = championClub?.divisionName ?: "Championship",
                    description = "Recognizing the league's top clean-sheet keeper and defensive commander.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = "GK",
                        headlineStat = "${winner.first.stats.cleanSheets} Clean Sheets (${winner.first.stats.appearances} Apps)",
                        rating = winner.first.formRating,
                        votesOrPoints = winner.first.stats.cleanSheets * 15 + (winner.first.formRating * 10).toInt()
                    ),
                    runnersUp = runnersUp.map {
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = "GK",
                            headlineStat = "${it.first.stats.cleanSheets} Clean Sheets",
                            rating = it.first.formRating,
                            votesOrPoints = it.first.stats.cleanSheets * 15 + (it.first.formRating * 10).toInt()
                        )
                    }
                )
            )
        }

        // 5. Golden Glove (Clean Sheets Leader)
        val cleanSheetLeaders = allPlayersWithClub
            .filter { it.first.position.category == PositionCategory.GOALKEEPER && it.first.stats.cleanSheets > 0 }
            .sortedWith(compareByDescending<Pair<Player, Club>> { it.first.stats.cleanSheets }.thenByDescending { it.first.formRating })

        if (cleanSheetLeaders.isNotEmpty()) {
            val winner = cleanSheetLeaders.first()
            val runnersUp = cleanSheetLeaders.drop(1).take(2)
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "Golden Glove",
                    seasonYear = currentSeason,
                    competitionName = championClub?.divisionName ?: "Premier League",
                    description = "Awarded to the goalkeeper who records the most clean sheets in the competition.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = "GK",
                        headlineStat = "${winner.first.stats.cleanSheets} Clean Sheets in ${winner.first.stats.appearances} Games",
                        rating = winner.first.formRating,
                        votesOrPoints = winner.first.stats.cleanSheets * 20
                    ),
                    runnersUp = runnersUp.map {
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = "GK",
                            headlineStat = "${it.first.stats.cleanSheets} Clean Sheets",
                            rating = it.first.formRating,
                            votesOrPoints = it.first.stats.cleanSheets * 20
                        )
                    }
                )
            )
        }

        // 6. European Golden Shoe (Tier-weighted league goalscorer)
        val goldenShoeCandidates = allPlayersWithClub
            .filter { it.first.stats.goals > 0 }
            .sortedByDescending {
                val tierMultiplier = 2.0 // Top flight multiplier
                it.first.stats.goals * tierMultiplier
            }

        if (goldenShoeCandidates.isNotEmpty()) {
            val winner = goldenShoeCandidates.first()
            val runnersUp = goldenShoeCandidates.drop(1).take(2)
            val points = (winner.first.stats.goals * 2.0).toInt()
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "European Golden Shoe",
                    seasonYear = currentSeason,
                    competitionName = "European Continental Accolade",
                    description = "Awarded to the leading goalscorer in league matches across European domestic divisions.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = winner.first.position.shortName,
                        headlineStat = "${winner.first.stats.goals} League Goals ($points Pts)",
                        rating = winner.first.formRating,
                        votesOrPoints = points
                    ),
                    runnersUp = runnersUp.map {
                        val pts = (it.first.stats.goals * 2.0).toInt()
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = it.first.position.shortName,
                            headlineStat = "${it.first.stats.goals} League Goals ($pts Pts)",
                            rating = it.first.formRating,
                            votesOrPoints = pts
                        )
                    }
                )
            )
        }

        // 7. Ballon d'Or (Global Elite Player Award)
        val ballonCandidates = allPlayersWithClub
            .filter { it.first.stats.appearances >= 14 }
            .sortedByDescending {
                val p = it.first
                val isChamp = it.second.id == championClub?.id
                p.formRating * 15f + p.stats.goals * 2.0f + p.stats.assists * 1.5f +
                        p.stats.cleanSheets * 2.5f + (p.ca / 4f) + (if (isChamp) 12f else 0f)
            }

        if (ballonCandidates.isNotEmpty()) {
            val winner = ballonCandidates.first()
            val runnersUp = ballonCandidates.drop(1).take(3)
            val winnerPoints = (winner.first.formRating * 40 + winner.first.stats.goals * 8 + winner.first.stats.assists * 6 + (if (winner.second.id == championClub?.id) 150 else 0)).toInt()

            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "Ballon d'Or",
                    seasonYear = currentSeason,
                    competitionName = "World Football Accolade",
                    description = "The most prestigious individual trophy in football, voted by global coaches and media.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = winner.first.position.shortName,
                        headlineStat = "${winner.first.stats.goals}G, ${winner.first.stats.assists}A • ${"%.2f".format(winner.first.formRating)} Form",
                        rating = winner.first.formRating,
                        votesOrPoints = winnerPoints
                    ),
                    runnersUp = runnersUp.map {
                        val pts = (it.first.formRating * 38 + it.first.stats.goals * 7 + it.first.stats.assists * 5 + (if (it.second.id == championClub?.id) 120 else 0)).toInt()
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = it.first.position.shortName,
                            headlineStat = "${it.first.stats.goals}G, ${it.first.stats.assists}A",
                            rating = it.first.formRating,
                            votesOrPoints = pts
                        )
                    }
                )
            )
        }

        // 8. The Best FIFA Men's Player
        if (ballonCandidates.isNotEmpty()) {
            val winner = ballonCandidates.first()
            val runnersUp = ballonCandidates.drop(1).take(2)
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "The Best FIFA Men's Player",
                    seasonYear = currentSeason,
                    competitionName = "FIFA World Football Accolade",
                    description = "Honoring the year's most outstanding player as voted by national team captains, coaches, and journalists.",
                    winner = AwardNominee(
                        playerId = winner.first.id,
                        playerName = winner.first.name,
                        clubName = winner.second.name,
                        position = winner.first.position.shortName,
                        headlineStat = "${"%.2f".format(winner.first.formRating)} Form • ${winner.first.stats.goals}G, ${winner.first.stats.assists}A",
                        rating = winner.first.formRating,
                        votesOrPoints = (winner.first.formRating * 88).toInt()
                    ),
                    runnersUp = runnersUp.map {
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = it.first.position.shortName,
                            headlineStat = "${"%.2f".format(it.first.formRating)} Form",
                            rating = it.first.formRating,
                            votesOrPoints = (it.first.formRating * 80).toInt()
                        )
                    }
                )
            )
        }

        // 9. Team of the Season (TOTS Best XI: 1 GK, 4 DEF, 3 MID, 3 ATT)
        val bestGk = allPlayersWithClub.filter { it.first.position.category == PositionCategory.GOALKEEPER && it.first.stats.appearances >= 8 }.maxByOrNull { it.first.formRating }
        val bestDef = allPlayersWithClub.filter { it.first.position.category == PositionCategory.DEFENDER && it.first.stats.appearances >= 8 }.sortedByDescending { it.first.formRating }.take(4)
        val bestMid = allPlayersWithClub.filter { it.first.position.category == PositionCategory.MIDFIELDER && it.first.stats.appearances >= 8 }.sortedByDescending { it.first.formRating }.take(3)
        val bestAtt = allPlayersWithClub.filter { it.first.position.category == PositionCategory.FORWARD && it.first.stats.appearances >= 8 }.sortedByDescending { it.first.formRating }.take(3)

        val tots11 = listOfNotNull(bestGk) + bestDef + bestMid + bestAtt
        if (tots11.isNotEmpty()) {
            val totsCaptain = tots11.maxByOrNull { it.first.formRating } ?: tots11.first()
            val otherTots = tots11.filter { it.first.id != totsCaptain.first.id }
            ceremonies.add(
                AwardCeremonyData(
                    awardTitle = "Team of the Season",
                    seasonYear = currentSeason,
                    competitionName = championClub?.divisionName ?: "Premier League",
                    description = "The prestigious 11-man all-star lineup selected as the season's finest across all positions.",
                    winner = AwardNominee(
                        playerId = totsCaptain.first.id,
                        playerName = "${totsCaptain.first.name} (TOTS Captain)",
                        clubName = totsCaptain.second.name,
                        position = totsCaptain.first.position.shortName,
                        headlineStat = "4-3-3 TOTS Captain • ${"%.2f".format(totsCaptain.first.formRating)} Form",
                        rating = totsCaptain.first.formRating,
                        votesOrPoints = 100
                    ),
                    runnersUp = otherTots.map {
                        AwardNominee(
                            playerId = it.first.id,
                            playerName = it.first.name,
                            clubName = it.second.name,
                            position = it.first.position.shortName,
                            headlineStat = "${it.first.position.shortName} • ${"%.2f".format(it.first.formRating)} Form",
                            rating = it.first.formRating,
                            votesOrPoints = 90
                        )
                    }
                )
            )
        }

        return ceremonies
    }

    /**
     * Converts ceremony winners into PlayerAward models to attach to player profile cards.
     */
    fun createPlayerAwardsFromCeremonies(ceremonies: List<AwardCeremonyData>): List<PlayerAward> {
        return ceremonies.map { ceremony ->
            PlayerAward(
                id = "awd_${ceremony.awardTitle.lowercase().replace(" ", "_")}_${ceremony.seasonYear}_${ceremony.winner.playerId}",
                title = ceremony.awardTitle,
                year = ceremony.seasonYear,
                competitionName = ceremony.competitionName,
                description = "${ceremony.description} Recorded: ${ceremony.winner.headlineStat}"
            )
        }
    }
}

object AllTimeRecordsTracker {

    /**
     * Recalculates and updates all-time records from matchday results, transfers, and season completions.
     */
    fun evaluateRecords(
        currentState: GameState,
        latestMatchResult: MatchResult? = null
    ): List<AllTimeRecord> {
        val records = mutableListOf<AllTimeRecord>()
        val allPlayers = currentState.clubs.flatMap { it.squad } + currentState.retiredPlayers

        // 1. Most Goals All-Time Career
        val topCareerScorer = allPlayers.maxByOrNull { it.stats.goals }
        if (topCareerScorer != null && topCareerScorer.stats.goals > 0) {
            val clubName = currentState.clubs.firstOrNull { it.squad.any { p -> p.id == topCareerScorer.id } }?.name ?: "Historical Legend"
            records.add(
                AllTimeRecord(
                    id = "rec_most_goals_career",
                    category = RecordCategory.MOST_GOALS_CAREER,
                    title = "All-Time Top Goalscorer",
                    holderName = topCareerScorer.name,
                    secondaryInfo = clubName,
                    valueFormatted = "${topCareerScorer.stats.goals} goals",
                    seasonYear = currentState.seasonYear,
                    dateRecorded = currentState.calendarDate
                )
            )
        }

        // 2. Most Appearances All-Time Career
        val topApps = allPlayers.maxByOrNull { it.stats.appearances }
        if (topApps != null && topApps.stats.appearances > 0) {
            val clubName = currentState.clubs.firstOrNull { it.squad.any { p -> p.id == topApps.id } }?.name ?: "Historical Legend"
            records.add(
                AllTimeRecord(
                    id = "rec_most_apps_career",
                    category = RecordCategory.MOST_APPEARANCES_CAREER,
                    title = "Most Career Appearances",
                    holderName = topApps.name,
                    secondaryInfo = clubName,
                    valueFormatted = "${topApps.stats.appearances} matches",
                    seasonYear = currentState.seasonYear,
                    dateRecorded = currentState.calendarDate
                )
            )
        }

        // 3. Most Clean Sheets Career (Goalkeepers)
        val topGk = allPlayers.filter { it.position.category == PositionCategory.GOALKEEPER }.maxByOrNull { it.stats.cleanSheets }
        if (topGk != null && topGk.stats.cleanSheets > 0) {
            val clubName = currentState.clubs.firstOrNull { it.squad.any { p -> p.id == topGk.id } }?.name ?: "Historical Legend"
            records.add(
                AllTimeRecord(
                    id = "rec_most_clean_sheets",
                    category = RecordCategory.MOST_CLEAN_SHEETS_CAREER,
                    title = "Most Career Clean Sheets",
                    holderName = topGk.name,
                    secondaryInfo = clubName,
                    valueFormatted = "${topGk.stats.cleanSheets} clean sheets",
                    seasonYear = currentState.seasonYear,
                    dateRecorded = currentState.calendarDate
                )
            )
        }

        // 4. Record Transfer Fee
        val recordTransfer = currentState.transferHistory.maxByOrNull { it.fee }
        if (recordTransfer != null && recordTransfer.fee > 0L) {
            records.add(
                AllTimeRecord(
                    id = "rec_transfer_fee",
                    category = RecordCategory.RECORD_TRANSFER_FEE,
                    title = "Record Transfer Fee",
                    holderName = recordTransfer.playerName,
                    secondaryInfo = "${recordTransfer.fromClubName} ➔ ${recordTransfer.toClubName}",
                    valueFormatted = "£${"%,d".format(recordTransfer.fee)}",
                    seasonYear = recordTransfer.seasonYear,
                    dateRecorded = recordTransfer.date
                )
            )
        }

        // 5. Youngest Scorer
        val scorers = allPlayers.filter { it.stats.goals > 0 }
        val youngestScorer = scorers.minByOrNull { it.age }
        if (youngestScorer != null) {
            val clubName = currentState.clubs.firstOrNull { it.squad.any { p -> p.id == youngestScorer.id } }?.name ?: "Academy Graduate"
            records.add(
                AllTimeRecord(
                    id = "rec_youngest_scorer",
                    category = RecordCategory.YOUNGEST_SCORER,
                    title = "Youngest Goalscorer",
                    holderName = youngestScorer.name,
                    secondaryInfo = clubName,
                    valueFormatted = "${youngestScorer.age} years old",
                    seasonYear = currentState.seasonYear,
                    dateRecorded = currentState.calendarDate
                )
            )
        }

        // 6. Largest Margin of Victory
        val playedFixtures = currentState.fixtures.filter { it.isPlayed && it.result != null }
        val biggestWinFix = playedFixtures.maxByOrNull {
            val r = it.result!!
            kotlin.math.abs(r.homeScore - r.awayScore)
        }
        if (biggestWinFix != null && biggestWinFix.result != null) {
            val r = biggestWinFix.result!!
            val margin = kotlin.math.abs(r.homeScore - r.awayScore)
            if (margin >= 3) {
                val winnerName = if (r.homeScore > r.awayScore) r.homeTeamName else r.awayTeamName
                val loserName = if (r.homeScore > r.awayScore) r.awayTeamName else r.homeTeamName
                val scoreline = "${kotlin.math.max(r.homeScore, r.awayScore)} - ${kotlin.math.min(r.homeScore, r.awayScore)}"
                records.add(
                    AllTimeRecord(
                        id = "rec_largest_victory",
                        category = RecordCategory.LARGEST_VICTORY,
                        title = "Largest Victory Margin",
                        holderName = "$winnerName vs $loserName",
                        secondaryInfo = "Score: $scoreline (Margin +$margin)",
                        valueFormatted = scoreline,
                        seasonYear = currentState.seasonYear,
                        dateRecorded = currentState.calendarDate
                    )
                )
            }
        }

        return records
    }
}
