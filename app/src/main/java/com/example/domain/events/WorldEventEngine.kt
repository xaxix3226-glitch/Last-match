package com.example.domain.events

import com.example.data.model.Club
import com.example.data.model.ClubRivalry
import com.example.data.model.Fixture
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.data.model.NewsCategory
import com.example.data.model.WorldEvent
import com.example.data.model.WorldEventType
import com.example.domain.history.AwardCeremonyData
import com.example.domain.transfer.TransferHistoryRecord

object WorldEventEngine {

    /**
     * Generates a coherent list of dynamic world news events from actual in-game occurrences on a matchday.
     */
    fun generateMatchdayEvents(
        gameState: GameState,
        playedFixtures: List<Fixture>,
        standings: List<LeagueStanding>,
        rivalries: List<ClubRivalry>
    ): List<WorldEvent> {
        val newEvents = mutableListOf<WorldEvent>()
        val currentMd = gameState.currentMatchday
        val seasonYear = gameState.seasonYear
        val currentDate = gameState.calendarDate
        val userClubId = gameState.userClubId

        for (fixture in playedFixtures) {
            val result = fixture.result ?: continue
            val homeClub = gameState.clubs.firstOrNull { it.id == fixture.homeClubId } ?: continue
            val awayClub = gameState.clubs.firstOrNull { it.id == fixture.awayClubId } ?: continue

            val isUserMatch = homeClub.id == userClubId || awayClub.id == userClubId
            val rivalry = rivalries.firstOrNull { it.involvesBoth(homeClub.id, awayClub.id) }

            // 1. Derby / Rivalry Clash
            if (rivalry != null) {
                val winner = if (result.homeScore > result.awayScore) homeClub
                    else if (result.awayScore > result.homeScore) awayClub
                    else null

                val eventId = "evt_derby_${fixture.id}"
                if (!gameState.processedEventIds.contains(eventId)) {
                    val headline = if (winner != null) {
                        "${rivalry.derbyName}: ${winner.name} Claim Derby Glory!"
                    } else {
                        "Spoils Shared in Fierce ${rivalry.derbyName}"
                    }
                    val body = "${homeClub.name} ${result.homeScore}-${result.awayScore} ${awayClub.name}. " +
                            if (winner != null) {
                                "${winner.name} supporters celebrated into the night as bragging rights were secured in dramatic fashion."
                            } else {
                                "Neither side could find a decisive breakthrough in a fiercely contested local derby."
                            }

                    newEvents.add(
                        WorldEvent(
                            id = eventId,
                            date = currentDate,
                            seasonYear = seasonYear,
                            matchday = currentMd,
                            type = WorldEventType.DERBY_MATCH,
                            category = if (isUserMatch) NewsCategory.MY_CLUB else NewsCategory.RESULTS,
                            headline = headline,
                            body = body,
                            primaryClubId = homeClub.id,
                            secondaryClubId = awayClub.id,
                            importance = if (isUserMatch) 3 else 2
                        )
                    )
                }
            }

            // 2. Giant Killings / Upsets (Difference in reputation >= 15)
            val isUpset = (homeClub.reputation - awayClub.reputation >= 15 && result.awayScore > result.homeScore) ||
                    (awayClub.reputation - homeClub.reputation >= 15 && result.homeScore > result.awayScore)

            if (isUpset) {
                val victor = if (result.homeScore > result.awayScore) homeClub else awayClub
                val beaten = if (victor.id == homeClub.id) awayClub else homeClub
                val eventId = "evt_upset_${fixture.id}"

                if (!gameState.processedEventIds.contains(eventId)) {
                    newEvents.add(
                        WorldEvent(
                            id = eventId,
                            date = currentDate,
                            seasonYear = seasonYear,
                            matchday = currentMd,
                            type = WorldEventType.UPSET,
                            category = if (isUserMatch) NewsCategory.MY_CLUB else NewsCategory.RESULTS,
                            headline = "Shock Result: ${victor.name} Stun ${beaten.name}!",
                            body = "In one of the biggest surprises of matchday $currentMd, ${victor.name} pulled off a stunning upset over heavy favourites ${beaten.name} with a final score of ${result.homeScore}-${result.awayScore}.",
                            primaryClubId = victor.id,
                            secondaryClubId = beaten.id,
                            importance = 2
                        )
                    )
                }
            }

            // 3. High scoring thrillers (>= 5 goals total)
            if (result.homeScore + result.awayScore >= 5) {
                val eventId = "evt_thriller_${fixture.id}"
                if (!gameState.processedEventIds.contains(eventId)) {
                    newEvents.add(
                        WorldEvent(
                            id = eventId,
                            date = currentDate,
                            seasonYear = seasonYear,
                            matchday = currentMd,
                            type = WorldEventType.MATCH_RESULT,
                            category = if (isUserMatch) NewsCategory.MY_CLUB else NewsCategory.RESULTS,
                            headline = "Goal Fest: ${homeClub.name} & ${awayClub.name} Trade ${result.homeScore + result.awayScore} Goals!",
                            body = "Spectators were treated to an exhilarating encounter ending ${homeClub.name} ${result.homeScore}-${result.awayScore} ${awayClub.name}.",
                            primaryClubId = homeClub.id,
                            secondaryClubId = awayClub.id,
                            importance = 1
                        )
                    )
                }
            }

            // 4. In-match injuries
            result.events.filter { it.type == com.example.data.model.MatchEventType.INJURY }.forEach { injEvent ->
                val pName = injEvent.playerName ?: "Key Player"
                val club = if (injEvent.isHomeTeam) homeClub else awayClub
                val eventId = "evt_inj_${fixture.id}_${pName.hashCode()}"

                if (!gameState.processedEventIds.contains(eventId)) {
                    newEvents.add(
                        WorldEvent(
                            id = eventId,
                            date = currentDate,
                            seasonYear = seasonYear,
                            matchday = currentMd,
                            type = WorldEventType.INJURY,
                            category = if (club.id == userClubId) NewsCategory.MY_CLUB else NewsCategory.INJURIES,
                            headline = "Injury Blow: $pName Forced Off for ${club.shortName}",
                            body = "$pName was substituted after picking up an injury during the match against ${if (injEvent.isHomeTeam) awayClub.shortName else homeClub.shortName}. Medical staff are evaluating recovery time.",
                            primaryClubId = club.id,
                            importance = if (club.id == userClubId) 3 else 1
                        )
                    )
                }
            }
        }

        // 5. Title Race & Relegation Battle narratives (Every 5 matchdays)
        if (currentMd >= 10 && currentMd % 5 == 0 && standings.size >= 4) {
            val leader = standings[0]
            val second = standings[1]
            val pointGap = leader.points - second.points

            val eventId = "evt_titlerace_md$currentMd"
            if (!gameState.processedEventIds.contains(eventId)) {
                val leadClub = gameState.clubs.firstOrNull { it.id == leader.clubId }
                val secondClub = gameState.clubs.firstOrNull { it.id == second.clubId }

                if (leadClub != null && secondClub != null) {
                    val headline = if (pointGap <= 2) {
                        "Title Race Goes to the Wire: ${leadClub.shortName} & ${secondClub.shortName} Separated by $pointGap Pt!"
                    } else {
                        "${leadClub.name} Open Up $pointGap-Point Cushion at the Summit"
                    }
                    newEvents.add(
                        WorldEvent(
                            id = eventId,
                            date = currentDate,
                            seasonYear = seasonYear,
                            matchday = currentMd,
                            type = WorldEventType.TITLE_RACE,
                            category = NewsCategory.MY_LEAGUE,
                            headline = headline,
                            body = "With ${gameState.maxMatchdays - currentMd} matches remaining, the championship battle is heating up as ${leadClub.name} lead with ${leader.points} points, pursued closely by ${secondClub.name} (${second.points} pts).",
                            primaryClubId = leadClub.id,
                            secondaryClubId = secondClub.id,
                            importance = 2
                        )
                    )
                }
            }
        }

        return newEvents
    }

    /**
     * Generates news when a transfer is finalized.
     */
    fun generateTransferEvent(
        record: TransferHistoryRecord,
        date: String,
        seasonYear: Int,
        matchday: Int,
        userClubId: String
    ): WorldEvent {
        val isUserInvolved = record.fromClubId == userClubId || record.toClubId == userClubId
        val feeFormatted = if (record.fee > 0) "£${record.fee / 1_000_000}M" else "Free Transfer"

        val headline = if (record.fromClubName.isNotBlank()) {
            "Official: ${record.playerName} Signs for ${record.toClubName} ($feeFormatted)"
        } else {
            "New Signing: ${record.playerName} Joins ${record.toClubName} as Free Agent"
        }

        val body = "${record.toClubName} have completed the acquisition of ${record.playerName} from ${if (record.fromClubName.isNotBlank()) record.fromClubName else "Free Agency"}. " +
                "The player put pen to paper after agreeing personal terms (${record.details})."

        return WorldEvent(
            id = "evt_tr_${record.id}",
            date = date,
            seasonYear = seasonYear,
            matchday = matchday,
            type = WorldEventType.TRANSFER,
            category = if (isUserInvolved) NewsCategory.MY_CLUB else NewsCategory.TRANSFERS,
            headline = headline,
            body = body,
            primaryClubId = record.toClubId,
            secondaryClubId = record.fromClubId,
            playerId = record.playerId,
            importance = if (isUserInvolved || record.fee >= 25_000_000L) 3 else 1
        )
    }

    /**
     * Generates news for awards ceremonies and individual honours.
     */
    fun generateAwardsEvents(
        ceremonies: List<AwardCeremonyData>,
        date: String,
        seasonYear: Int,
        userClubId: String
    ): List<WorldEvent> {
        return ceremonies.map { ceremony ->
            val winner = ceremony.winner
            WorldEvent(
                id = "evt_award_${ceremony.awardTitle.replace(" ", "_")}_$seasonYear",
                date = date,
                seasonYear = seasonYear,
                matchday = 38,
                type = WorldEventType.AWARD,
                category = NewsCategory.WORLD,
                headline = "${ceremony.awardTitle} Winner: ${winner.playerName} Crowned!",
                body = "${winner.playerName} (${winner.clubName}) has officially claimed the prestigious ${ceremony.awardTitle} after an outstanding campaign (${winner.headlineStat}).",
                playerId = winner.playerId,
                importance = 3
            )
        }
    }
}
