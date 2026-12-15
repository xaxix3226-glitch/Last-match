package com.example.domain.season

import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.GameState
import com.example.data.model.MatchResult
import com.example.domain.lineup.LineupValidator
import com.example.domain.match.MatchEngine

object SeasonManager {

    /**
     * Prepares and simulates the user's match for the current matchday.
     * Returns the simulated MatchResult without committing it to the season state yet.
     * Throws IllegalStateException if the user fixture is not ready or lineup is invalid.
     */
    fun simulateUserMatch(
        gameState: GameState,
        seed: Long? = null
    ): MatchResult {
        val userClub = gameState.userClub
        val validation = LineupValidator.validateLineup(userClub)
        check(validation.isValid) {
            "Cannot play match with invalid lineup: ${validation.errors.joinToString()}"
        }

        val fixture = gameState.nextUserFixture
            ?: throw IllegalStateException("No scheduled fixture found for matchday ${gameState.currentMatchday}")

        val homeClub = gameState.clubs.first { it.id == fixture.homeClubId }
        val awayClub = gameState.clubs.first { it.id == fixture.awayClubId }

        val homeStarters = if (homeClub.isUserControlled) {
            homeClub.starters
        } else {
            ensureCpuStarters(homeClub)
        }

        val awayStarters = if (awayClub.isUserControlled) {
            awayClub.starters
        } else {
            ensureCpuStarters(awayClub)
        }

        val engine = MatchEngine(seed)
        return engine.simulateMatch(
            fixtureId = fixture.id,
            homeClub = homeClub,
            homeStarters = homeStarters,
            awayClub = awayClub,
            awayStarters = awayStarters
        )
    }

    /**
     * Commits the user match result and simulates the remaining CPU fixtures for the current matchday,
     * then increments currentMatchday by 1.
     */
    fun commitMatchdayResults(
        gameState: GameState,
        userMatchResult: MatchResult,
        cpuSeed: Long? = null
    ): GameState {
        val currentMd = gameState.currentMatchday
        val fixtureMap = gameState.fixtures.associateBy { it.id }.toMutableMap()

        // 1. Commit the user fixture
        val userFixture = fixtureMap[userMatchResult.fixtureId]
            ?: throw IllegalArgumentException("User fixture ${userMatchResult.fixtureId} not found in schedule")

        fixtureMap[userFixture.id] = userFixture.copy(result = userMatchResult)

        // 2. Simulate other fixtures in current matchday
        val cpuEngine = MatchEngine(cpuSeed)
        val clubMap = gameState.clubs.associateBy { it.id }

        val cpuFixtures = gameState.fixtures.filter { it.matchday == currentMd && it.id != userFixture.id }

        for (cpuFix in cpuFixtures) {
            if (cpuFix.isPlayed) continue // already simulated/committed

            val homeClub = clubMap[cpuFix.homeClubId] ?: continue
            val awayClub = clubMap[cpuFix.awayClubId] ?: continue

            val homeStarters = ensureCpuStarters(homeClub)
            val awayStarters = ensureCpuStarters(awayClub)

            val cpuResult = cpuEngine.simulateMatch(
                fixtureId = cpuFix.id,
                homeClub = homeClub,
                homeStarters = homeStarters,
                awayClub = awayClub,
                awayStarters = awayStarters
            )
            fixtureMap[cpuFix.id] = cpuFix.copy(result = cpuResult)
        }

        val nextMatchday = (currentMd + 1).coerceAtMost(39)

        // 3. Update player statistics and run development engine on user club's squad
        val userClub = gameState.userClub
        val isUserHome = userFixture.homeClubId == userClub.id
        val goalsConceded = if (isUserHome) userMatchResult.awayScore else userMatchResult.homeScore
        val keptCleanSheet = goalsConceded == 0
        val isUserWin = if (isUserHome) userMatchResult.homeScore > userMatchResult.awayScore else userMatchResult.awayScore > userMatchResult.homeScore

        val goalScorers = userMatchResult.events
            .filter { it.type == com.example.data.model.MatchEventType.GOAL && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.playerName }

        val assisters = userMatchResult.events
            .filter { it.type == com.example.data.model.MatchEventType.GOAL && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.assistPlayerName }

        val yellowCardRecipients = userMatchResult.events
            .filter { it.type == com.example.data.model.MatchEventType.YELLOW_CARD && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.playerName }

        val redCardRecipients = userMatchResult.events
            .filter { it.type == com.example.data.model.MatchEventType.RED_CARD && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.playerName }

        val injuredPlayers = userMatchResult.events
            .filter { it.type == com.example.data.model.MatchEventType.INJURY && ((isUserHome && it.isHomeTeam) || (!isUserHome && !it.isHomeTeam)) }
            .mapNotNull { it.playerName }

        val starterIds = userClub.startingLineupIds.toSet()

        val nextCalendarDate = try {
            java.time.LocalDate.parse(gameState.calendarDate).plusDays(7).toString()
        } catch (_: Exception) {
            "2026-08-15"
        }

        val coachingReport = com.example.domain.staff.StaffEffectEngine.evaluateCoachingEffectiveness(userClub)
        val youthQuality = com.example.domain.staff.StaffEffectEngine.calculateYouthDevelopmentPercentage(userClub)
        val userMedStaff = com.example.domain.staff.StaffEffectEngine.getEffectiveMedicalStaff(userClub)

        val devContext = com.example.domain.development.PlayerDevelopmentEngine.DevelopmentContext(
            trainingFacilities = 16,
            youthAcademy = 16,
            coachingQuality = coachingReport.overallCoachingQuality,
            attackingCoachingScore = coachingReport.attackingTrainingScore,
            defensiveCoachingScore = coachingReport.defensiveTrainingScore,
            technicalCoachingScore = coachingReport.technicalTrainingScore,
            physicalCoachingScore = coachingReport.physicalTrainingScore,
            youthDevelopmentQuality = youthQuality,
            currentMatchday = currentMd,
            seasonYear = gameState.seasonYear,
            calendarDate = nextCalendarDate,
            teamTrainingFocus = userClub.teamTrainingFocus,
            teamTrainingIntensity = userClub.teamTrainingIntensity,
            seed = cpuSeed
        )

        val updatedSquad = userClub.squad.map { player ->
            val isStarter = player.id in starterIds
            val scoredCount = goalScorers.count { it.equals(player.name, ignoreCase = true) }
            val assistCount = assisters.count { it.equals(player.name, ignoreCase = true) }
            val yellowCount = yellowCardRecipients.count { it.equals(player.name, ignoreCase = true) }
            val redCount = redCardRecipients.count { it.equals(player.name, ignoreCase = true) }
            val hasInjury = injuredPlayers.any { it.equals(player.name, ignoreCase = true) }
            val getsCleanSheet = isStarter && keptCleanSheet && (player.position.category == com.example.data.model.PositionCategory.GOALKEEPER || player.position.category == com.example.data.model.PositionCategory.DEFENDER)

            val newApps = player.stats.appearances + if (isStarter) 1 else 0
            val newGoals = player.stats.goals + scoredCount
            val newAssists = player.stats.assists + assistCount
            val newCleanSheets = player.stats.cleanSheets + if (getsCleanSheet) 1 else 0
            val newYellows = player.stats.yellowCards + yellowCount
            val newReds = player.stats.redCards + redCount

            // Form rating adjustment
            val formDelta = if (isStarter) {
                if (isUserWin) 0.3f else if (goalsConceded > 2) -0.3f else 0.0f
            } else 0.0f
            val newForm = (player.formRating + formDelta + (scoredCount * 0.4f) + (assistCount * 0.2f)).coerceIn(5.5f, 9.5f)

            val wasInjured = player.injury.isInjured
            val previousInjuryName = player.injury.injuryName ?: "Injury"

            val matchInj = userMatchResult.matchInjuries.firstOrNull { it.playerId == player.id || it.playerName.equals(player.name, ignoreCase = true) }
            val advancedPlayer = com.example.domain.medical.MedicalRecoveryEngine.advancePlayerMedical(
                player = player,
                medicalStaff = userMedStaff,
                days = 7,
                seed = cpuSeed?.let { it + player.id.hashCode() }
            )
            val justRecovered = wasInjured && !advancedPlayer.injury.isInjured

            // Check if player suffered a new training injury during weekly sessions
            var trainingInjuryRecord: com.example.domain.medical.InjuryRecord? = null
            val updatedInjury = if (matchInj != null) {
                advancedPlayer.injury.copy(
                    isInjured = true,
                    injuryName = matchInj.injury.injuryName,
                    weeksRemaining = (matchInj.injury.currentEstimatedDays + 6) / 7,
                    activeInjury = matchInj.injury
                )
            } else if (hasInjury && !advancedPlayer.injury.isInjured) {
                val record = com.example.domain.medical.InjuryRiskEngine.generateInjuryRecord(
                    player = advancedPlayer,
                    forceKnock = false,
                    calendarDate = nextCalendarDate,
                    rng = java.util.Random((cpuSeed ?: 42L) + advancedPlayer.id.hashCode())
                )
                advancedPlayer.injury.copy(
                    isInjured = true,
                    injuryName = record.injuryName,
                    weeksRemaining = (record.currentEstimatedDays + 6) / 7,
                    activeInjury = record
                )
            } else if (!advancedPlayer.injury.isInjured) {
                // Roll training injury chance based on team training intensity, player fatigue, and injury proneness
                val rolledTrainingInjury = com.example.domain.medical.InjuryRiskEngine.rollTrainingInjury(
                    player = advancedPlayer,
                    trainingIntensity = userClub.teamTrainingIntensity,
                    calendarDate = nextCalendarDate,
                    seed = cpuSeed?.let { it + player.id.hashCode() + 107L }
                )
                if (rolledTrainingInjury != null) {
                    trainingInjuryRecord = rolledTrainingInjury
                    advancedPlayer.injury.copy(
                        isInjured = true,
                        injuryName = rolledTrainingInjury.injuryName,
                        weeksRemaining = (rolledTrainingInjury.currentEstimatedDays + 6) / 7,
                        activeInjury = rolledTrainingInjury
                    )
                } else {
                    advancedPlayer.injury
                }
            } else {
                advancedPlayer.injury
            }

            // Adjust base morale for recovery (+8) or training injury (-8)
            val adjustedBaseMorale = when {
                justRecovered -> (advancedPlayer.morale + 8).coerceAtMost(100)
                trainingInjuryRecord != null -> (advancedPlayer.morale - 8).coerceAtLeast(1)
                else -> advancedPlayer.morale
            }
            val adjustedMoraleReason = when {
                justRecovered -> "Delighted to return from $previousInjuryName to full squad training"
                trainingInjuryRecord != null -> "Frustrated with training injury (${trainingInjuryRecord.injuryName})"
                else -> advancedPlayer.moraleReason
            }

            val updatedPlayer = advancedPlayer.copy(
                morale = adjustedBaseMorale,
                moraleReason = adjustedMoraleReason,
                formRating = newForm,
                injury = updatedInjury,
                stats = player.stats.copy(
                    appearances = newApps,
                    goals = newGoals,
                    assists = newAssists,
                    cleanSheets = newCleanSheets,
                    yellowCards = newYellows,
                    redCards = newReds
                )
            )

            // Run development check with match minutes
            val playerDevContext = devContext.copy(
                isStarter = isStarter,
                matchMinutesPlayed = if (isStarter) 90 else 0
            )
            com.example.domain.development.PlayerDevelopmentEngine.developPlayer(updatedPlayer, playerDevContext)
        }

        // Calculate user club form streaks (win streak, unbeaten streak, losing streak)
        val userPlayedFixtures = fixtureMap.values
            .filter { it.isPlayed && (it.homeClubId == userClub.id || it.awayClubId == userClub.id) }
            .sortedBy { it.matchday }

        var winStreak = 0
        var lossStreak = 0
        var unbeatenStreak = 0
        for (fix in userPlayedFixtures.reversed()) {
            val res = fix.result ?: break
            val isHome = fix.homeClubId == userClub.id
            val uScore = if (isHome) res.homeScore else res.awayScore
            val oScore = if (isHome) res.awayScore else res.homeScore
            if (uScore > oScore) {
                if (lossStreak == 0) winStreak++
                unbeatenStreak++
            } else if (uScore == oScore) {
                unbeatenStreak++
                break
            } else {
                if (winStreak == 0) lossStreak++
                break
            }
        }

        // Run full dynamic Player Morale Engine on user squad
        val interimUserClub = userClub.copy(squad = updatedSquad)
        val moraleEvalResult = com.example.domain.morale.PlayerMoraleEngine.evaluateMatchdayMorale(
            club = interimUserClub,
            matchResult = userMatchResult,
            isUserHome = isUserHome,
            consecutiveWins = winStreak,
            consecutiveLosses = lossStreak,
            unbeatenStreak = unbeatenStreak
        )

        val updatedUserClub = interimUserClub.copy(
            squad = moraleEvalResult.updatedSquad,
            balance = (userClub.balance - userClub.weeklyWageSpend).coerceAtLeast(0L)
        )

        // Background-simulated CPU clubs also update stats, medical, and develop naturally on matchdays
        val updatedClubsList = gameState.clubs.map { club ->
            if (club.id == updatedUserClub.id) {
                updatedUserClub
            } else {
                val matchingFix = cpuFixtures.mapNotNull { fixtureMap[it.id] }.firstOrNull { it.homeClubId == club.id || it.awayClubId == club.id }
                val matchRes = matchingFix?.result

                val effectiveStaff = if (club.staff.isNotEmpty()) club.staff else com.example.domain.staff.StaffGenerator.generateClubStaff(club.id, club.reputation)
                val clubWithStaff = if (club.staff.isEmpty()) club.copy(staff = effectiveStaff) else club
                val cpuMedStaff = com.example.domain.staff.StaffEffectEngine.getEffectiveMedicalStaff(clubWithStaff)

                if (matchingFix != null && matchRes != null) {
                    val isHome = matchingFix.homeClubId == club.id
                    val cpuStarters = (if (club.startingLineupIds.size == 11) club.startingLineupIds else ensureCpuStarters(club).map { it.id }).toSet()
                    val cpuGoalsConceded = if (isHome) matchRes.awayScore else matchRes.homeScore
                    val cpuCleanSheet = cpuGoalsConceded == 0

                    val cpuGoalScorers = matchRes.events
                        .filter { it.type == com.example.data.model.MatchEventType.GOAL && ((isHome && it.isHomeTeam) || (!isHome && !it.isHomeTeam)) }
                        .mapNotNull { it.playerName }
                    val cpuAssisters = matchRes.events
                        .filter { it.type == com.example.data.model.MatchEventType.GOAL && ((isHome && it.isHomeTeam) || (!isHome && !it.isHomeTeam)) }
                        .mapNotNull { it.assistPlayerName }

                    // Advance medical recovery for CPU squad
                    val cpuMedSquad = club.squad.map { p ->
                        com.example.domain.medical.MedicalRecoveryEngine.advancePlayerMedical(
                            player = p,
                            medicalStaff = cpuMedStaff,
                            days = 7,
                            seed = cpuSeed?.let { it + p.id.hashCode() + club.id.hashCode() }
                        )
                    }

                    // Apply any injuries from this CPU fixture
                    val cpuMatchInjs = matchRes.matchInjuries.filter { it.clubId == club.id }

                    val statsUpdatedSquad = cpuMedSquad.map { p ->
                        val isStarter = p.id in cpuStarters
                        val scored = cpuGoalScorers.count { it.equals(p.name, ignoreCase = true) }
                        val assisted = cpuAssisters.count { it.equals(p.name, ignoreCase = true) }
                        val cleanSheet = isStarter && cpuCleanSheet && (p.position.category == com.example.data.model.PositionCategory.GOALKEEPER || p.position.category == com.example.data.model.PositionCategory.DEFENDER)
                        val matchInj = cpuMatchInjs.firstOrNull { it.playerId == p.id || it.playerName.equals(p.name, ignoreCase = true) }

                        val injState = if (matchInj != null) {
                            p.injury.copy(
                                isInjured = true,
                                injuryName = matchInj.injury.injuryName,
                                weeksRemaining = (matchInj.injury.currentEstimatedDays + 6) / 7,
                                activeInjury = matchInj.injury
                            )
                        } else {
                            p.injury
                        }

                        val statPlayer = if (isStarter || scored > 0 || assisted > 0 || matchInj != null) {
                            p.copy(
                                stats = p.stats.copy(
                                    appearances = p.stats.appearances + if (isStarter) 1 else 0,
                                    goals = p.stats.goals + scored,
                                    assists = p.stats.assists + assisted,
                                    cleanSheets = p.stats.cleanSheets + if (cleanSheet) 1 else 0
                                ),
                                formRating = (p.formRating + (scored * 0.4f) + (assisted * 0.2f)).coerceIn(5.5f, 9.5f),
                                injury = injState
                            )
                        } else {
                            p.copy(injury = injState)
                        }
                        statPlayer
                    }

                    // Auto-replace any injured starters in CPU club lineups
                    val validCpuStarters = LineupValidator.createAutoLineup(statsUpdatedSquad, club.formation)

                    val cpuCoachingQuality = com.example.domain.staff.StaffEffectEngine.calculateFirstTeamCoachingRating(clubWithStaff)
                    val cpuDevContext = com.example.domain.development.PlayerDevelopmentEngine.DevelopmentContext(
                        trainingFacilities = 14,
                        youthAcademy = 14,
                        coachingQuality = cpuCoachingQuality,
                        currentMatchday = currentMd,
                        seasonYear = gameState.seasonYear,
                        calendarDate = nextCalendarDate,
                        teamTrainingFocus = club.teamTrainingFocus,
                        teamTrainingIntensity = club.teamTrainingIntensity,
                        seed = cpuSeed?.let { it + club.id.hashCode() }
                    )
                    val developedCpuClub = com.example.domain.development.PlayerDevelopmentEngine.developClubSquad(
                        club = clubWithStaff.copy(squad = statsUpdatedSquad, startingLineupIds = validCpuStarters),
                        context = cpuDevContext,
                        matchdayStarterIds = cpuStarters,
                        seed = cpuSeed
                    )
                    val newBal = (developedCpuClub.balance - developedCpuClub.weeklyWageSpend).coerceAtLeast(0L)
                    developedCpuClub.copy(balance = newBal)
                } else {
                    // Even without match, advance medical recovery
                    val medSquad = club.squad.map { p ->
                        com.example.domain.medical.MedicalRecoveryEngine.advancePlayerMedical(
                            player = p,
                            medicalStaff = cpuMedStaff,
                            days = 7,
                            seed = cpuSeed?.let { it + p.id.hashCode() }
                        )
                    }
                    val validStarters = LineupValidator.createAutoLineup(medSquad, club.formation)
                    val newBal = (clubWithStaff.balance - clubWithStaff.weeklyWageSpend).coerceAtLeast(0L)
                    clubWithStaff.copy(squad = medSquad, startingLineupIds = validStarters, balance = newBal)
                }
            }
        }

        val allFixturesList = fixtureMap.values.toList()
        val currentStandings = com.example.domain.league.LeagueTableCalculator.calculateStandings(
            clubs = updatedClubsList,
            fixtures = allFixturesList,
            userClubId = gameState.userClubId
        )
        val interimState = gameState.copy(
            clubs = updatedClubsList,
            fixtures = allFixturesList
        )
        val evaluatedRecords = com.example.domain.history.AllTimeRecordsTracker.evaluateRecords(
            currentState = interimState
        )

        // 4. Rivalries and Fan Sentiment
        val rivalries = if (gameState.clubRivalries.isNotEmpty()) gameState.clubRivalries
            else com.example.domain.fans.FanSentimentEngine.initializeRivalries(updatedClubsList)

        val updatedSentiments = updatedClubsList.associate { club ->
            club.id to com.example.domain.fans.FanSentimentEngine.calculateSentiment(
                club = club,
                standings = currentStandings,
                recentFixtures = allFixturesList,
                rivalries = rivalries,
                currentMatchday = currentMd
            )
        }

        // 5. World Events and Dynamic News
        val playedThisMd = allFixturesList.filter { it.matchday == currentMd && it.isPlayed }
        val generatedNews = com.example.domain.events.WorldEventEngine.generateMatchdayEvents(
            gameState = interimState,
            playedFixtures = playedThisMd,
            standings = currentStandings,
            rivalries = rivalries
        ).toMutableList()

        moraleEvalResult.highlights.take(2).forEachIndexed { idx, highlight ->
            generatedNews.add(
                com.example.data.model.WorldEvent(
                    id = "event_morale_${currentMd}_${System.currentTimeMillis()}_$idx",
                    date = nextCalendarDate,
                    seasonYear = gameState.seasonYear,
                    matchday = currentMd,
                    type = com.example.data.model.WorldEventType.PLAYER_CONCERN,
                    category = com.example.data.model.NewsCategory.MY_CLUB,
                    headline = "Dressing Room Report: Squad Atmosphere",
                    body = highlight,
                    primaryClubId = updatedUserClub.id,
                    importance = 2
                )
            )
        }

        val allWorldEvents = (generatedNews + gameState.worldEvents).take(100)
        val allProcessedEventIds = (gameState.processedEventIds + generatedNews.map { it.id }).takeLast(200)

        // 6. Promises & Dressing Room
        val (updatedPromises, _) = com.example.domain.morale.DressingRoomEngine.evaluatePromises(
            promises = gameState.activePromises,
            club = updatedUserClub,
            currentMatchday = currentMd
        )

        val updatedRequests = com.example.domain.morale.DressingRoomEngine.checkAndGenerateRequests(
            club = updatedUserClub,
            currentMatchday = nextMatchday,
            activePromises = updatedPromises,
            existingRequests = gameState.pendingPlayerRequests,
            seed = cpuSeed
        )

        // 7. Backroom Staff Interactions
        val newStaffInteractions = com.example.domain.staff.StaffInteractionEngine.evaluateStaffInteractions(
            club = updatedUserClub,
            currentMatchday = nextMatchday,
            calendarDate = nextCalendarDate,
            recentMatchResult = userMatchResult,
            existingInteractions = gameState.staffInteractions,
            seed = cpuSeed
        )

        return gameState.copy(
            currentMatchday = nextMatchday,
            calendarDate = nextCalendarDate,
            clubs = updatedClubsList,
            fixtures = allFixturesList,
            activeMatchResult = userMatchResult,
            allTimeRecords = evaluatedRecords,
            clubRivalries = rivalries,
            clubFanSentiments = updatedSentiments,
            worldEvents = allWorldEvents,
            processedEventIds = allProcessedEventIds,
            activePromises = updatedPromises,
            pendingPlayerRequests = updatedRequests,
            staffInteractions = newStaffInteractions
        )
    }

    fun ensureCpuStarters(club: Club): List<com.example.data.model.Player> {
        return if (club.startingLineupIds.size == 11) {
            club.starters
        } else {
            val autoIds = LineupValidator.createAutoLineup(club.squad, club.formation)
            val map = club.squad.associateBy { it.id }
            autoIds.mapNotNull { map[it] }
        }
    }
}
