package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.CustomFormation
import com.example.data.model.Fixture
import com.example.data.model.Formation
import com.example.data.model.FormationSlot
import com.example.data.model.ClubRivalry
import com.example.data.model.FanSentiment
import com.example.data.model.GameState
import com.example.data.model.ManagerResponseOption
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.MatchStats
import com.example.data.model.Mentality
import com.example.data.model.NewsCategory
import com.example.data.model.Player
import com.example.data.model.PlayerPromise
import com.example.data.model.PlayerRequest
import com.example.data.model.Position
import com.example.data.model.PromiseStatus
import com.example.data.model.PromiseType
import com.example.data.model.WorldEvent
import com.example.data.model.WorldEventType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

class LocalSaveRepository(private val context: Context) {

    private val saveFileName = "football_manager_save_v1.json"
    private val tempFileName = "football_manager_save_v1.tmp"

    fun hasSavedGame(): Boolean {
        val saveFile = File(context.filesDir, saveFileName)
        return saveFile.exists() && saveFile.length() > 0
    }

    fun initCareerWithWorldClub(
        worldClub: com.example.world.model.WorldClub,
        worldDatabase: com.example.world.model.WorldDatabase,
        challengeType: String = "choose_your_club"
    ): GameState {
        val divisionWorldClubs = worldDatabase.getClubsForCompetition(worldClub.competitionId)
        val clubs = divisionWorldClubs.map { wc ->
            val squadPlayers = wc.playerIds.mapNotNull { pId ->
                worldDatabase.players[pId]?.let { wp ->
                    val demonym = worldDatabase.nationalities[wp.nationalityId]?.demonym ?: "English"
                    wp.toPlayer(demonym)
                }
            }
            val isUser = wc.id == worldClub.id
            val starters = com.example.domain.lineup.LineupValidator.createAutoLineup(squadPlayers, Formation.F_4_4_2)
            val subs = com.example.domain.lineup.LineupValidator.createAutoSubstitutes(squadPlayers, starters, 7)
            val comp = worldDatabase.competitions[wc.competitionId]
            val divName = comp?.name ?: "Premier Championship"
            val objective = when {
                comp?.tier == 1 && wc.reputation >= 85 -> "Fight for Championship Title"
                comp?.tier == 1 && wc.reputation >= 70 -> "Top 6 Finish"
                comp?.tier == 1 -> "Avoid Relegation"
                comp?.tier == 2 && wc.reputation >= 65 -> "Achieve Automatic Promotion"
                comp?.tier == 2 -> "Mid-Table Stability"
                wc.reputation >= 50 -> "Battle for Promotion"
                else -> "Avoid Relegation"
            }
            val captainId = starters.maxByOrNull { sId -> squadPlayers.find { it.id == sId }?.overall ?: 0 }

            Club(
                id = wc.id,
                name = wc.name,
                shortName = wc.shortName,
                primaryColor = wc.primaryColor,
                secondaryColor = wc.secondaryColor,
                isUserControlled = isUser,
                squad = squadPlayers,
                formation = Formation.F_4_4_2,
                mentality = Mentality.BALANCED,
                startingLineupIds = starters,
                divisionName = divName,
                reputation = wc.reputation,
                balance = wc.finances.balance,
                transferBudget = wc.finances.transferBudget,
                weeklyWageBudget = wc.finances.weeklyWageBudget,
                seasonObjective = objective,
                captainPlayerId = captainId,
                substituteIds = subs,
                officialName = wc.officialName,
                abbreviation = wc.abbreviation,
                countryId = wc.countryId,
                countryName = worldDatabase.countries[wc.countryId]?.name ?: "England",
                competitionId = wc.competitionId,
                badgeAssetRef = wc.badgeAssetRef,
                staff = com.example.domain.staff.StaffGenerator.generateClubStaff(wc.id, wc.reputation)
            )
        }

        val fixtures = com.example.domain.league.FixtureGenerator.generateSchedule(clubs)
        val rivalries = com.example.domain.fans.FanSentimentEngine.initializeRivalries(clubs)
        val initialSentiments = clubs.associate { club ->
            club.id to FanSentiment(
                clubId = club.id,
                approvalRating = 75,
                sentimentLabel = "Delighted",
                boardConfidence = 80,
                expectationsSummary = club.seasonObjective,
                keyFanQuotes = listOf("\"Excited for the new campaign under the manager!\"")
            )
        }

        val gameState = GameState(
            version = 1,
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = worldClub.id,
            clubs = clubs,
            fixtures = fixtures,
            activeMatchResult = null,
            calendarDate = "2026-08-08",
            processedTransitionSeasons = emptyList(),
            retiredPlayers = emptyList(),
            selectedChallenge = challengeType,
            clubRivalries = rivalries,
            clubFanSentiments = initialSentiments,
            staffCandidates = com.example.domain.staff.StaffGenerator.generateCandidatePool(25)
        )

        saveGameState(gameState)
        return gameState
    }

    fun loadGameState(): GameState {
        val saveFile = File(context.filesDir, saveFileName)
        if (!saveFile.exists()) {
            return DefaultDataFactory.createInitialGameState()
        }

        return try {
            val jsonString = saveFile.readText(StandardCharsets.UTF_8)
            val json = JSONObject(jsonString)
            deserializeGameState(json)
        } catch (e: Exception) {
            Log.e("LocalSaveRepository", "Failed to load game save file, falling back to default new game", e)
            DefaultDataFactory.createInitialGameState()
        }
    }

    fun saveGameState(gameState: GameState): Boolean {
        return try {
            val json = serializeGameState(gameState)
            val jsonString = json.toString(2)

            val tempFile = File(context.filesDir, tempFileName)
            val targetFile = File(context.filesDir, saveFileName)

            FileOutputStream(tempFile).use { output ->
                output.write(jsonString.toByteArray(StandardCharsets.UTF_8))
                output.flush()
            }

            // Atomic rename
            if (tempFile.renameTo(targetFile)) {
                true
            } else {
                // Fallback copy if renameTo is unsupported on specific file systems
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
                true
            }
        } catch (e: Exception) {
            Log.e("LocalSaveRepository", "Failed to save game state", e)
            false
        }
    }

    fun resetToNewGame(): GameState {
        val saveFile = File(context.filesDir, saveFileName)
        if (saveFile.exists()) {
            saveFile.delete()
        }
        val newState = DefaultDataFactory.createInitialGameState()
        saveGameState(newState)
        return newState
    }

    // --- JSON Serialization ---

    private fun serializeGameState(state: GameState): JSONObject {
        val root = JSONObject()
        root.put("version", state.version)
        root.put("seasonYear", state.seasonYear)
        root.put("currentMatchday", state.currentMatchday)
        root.put("userClubId", state.userClubId)
        root.put("calendarDate", state.calendarDate)
        root.put("selectedChallenge", state.selectedChallenge)

        val transArr = JSONArray()
        state.processedTransitionSeasons.forEach { transArr.put(it) }
        root.put("processedTransitionSeasons", transArr)

        // Clubs
        val clubsArray = JSONArray()
        for (club in state.clubs) {
            val clubObj = JSONObject()
            clubObj.put("id", club.id)
            clubObj.put("name", club.name)
            clubObj.put("shortName", club.shortName)
            clubObj.put("primaryColor", club.primaryColor)
            clubObj.put("secondaryColor", club.secondaryColor)
            clubObj.put("isUserControlled", club.isUserControlled)
            clubObj.put("formation", club.formation.name)
            clubObj.put("mentality", club.mentality.name)
            clubObj.put("divisionName", club.divisionName)
            clubObj.put("reputation", club.reputation)
            clubObj.put("balance", club.balance)
            clubObj.put("transferBudget", club.transferBudget)
            clubObj.put("weeklyWageBudget", club.weeklyWageBudget)
            clubObj.put("seasonObjective", club.seasonObjective)
            if (club.captainPlayerId != null) clubObj.put("captainPlayerId", club.captainPlayerId)

            val subsArray = JSONArray()
            club.substituteIds.forEach { subsArray.put(it) }
            clubObj.put("substituteIds", subsArray)
            clubObj.put("teamTrainingIntensity", club.teamTrainingIntensity)
            clubObj.put("teamTrainingFocus", club.teamTrainingFocus)

            if (club.activeCustomFormationId != null) clubObj.put("activeCustomFormationId", club.activeCustomFormationId)
            val customFormationsArr = JSONArray()
            for (cf in club.customFormations) {
                val cfObj = JSONObject()
                cfObj.put("id", cf.id)
                cfObj.put("name", cf.name)
                cfObj.put("baseTemplate", cf.baseTemplate.name)
                val slotsArr = JSONArray()
                for (s in cf.slots) {
                    val sObj = JSONObject()
                    sObj.put("slotIndex", s.slotIndex)
                    sObj.put("label", s.label)
                    sObj.put("preferredPosition", s.preferredPosition.name)
                    sObj.put("xPercent", s.xPercent.toDouble())
                    sObj.put("yPercent", s.yPercent.toDouble())
                    slotsArr.put(sObj)
                }
                cfObj.put("slots", slotsArr)
                customFormationsArr.put(cfObj)
            }
            clubObj.put("customFormations", customFormationsArr)

            val startersArray = JSONArray()
            club.startingLineupIds.forEach { startersArray.put(it) }
            clubObj.put("startingLineupIds", startersArray)

            val medStaffObj = JSONObject()
            medStaffObj.put("headPhysioRating", club.medicalStaff.headPhysioRating)
            medStaffObj.put("sportsScientistRating", club.medicalStaff.sportsScientistRating)
            medStaffObj.put("rehabFacilityLevel", club.medicalStaff.rehabFacilityLevel)
            clubObj.put("medicalStaff", medStaffObj)

            val squadArray = JSONArray()
            for (p in club.squad) {
                val pObj = JSONObject()
                pObj.put("id", p.id)
                pObj.put("name", p.name)
                pObj.put("age", p.age)
                pObj.put("position", p.position.name)
                pObj.put("pace", p.pace)
                pObj.put("passing", p.passing)
                pObj.put("shooting", p.shooting)
                pObj.put("defending", p.defending)
                pObj.put("stamina", p.stamina)
                pObj.put("morale", p.morale)
                pObj.put("moraleReason", p.moraleReason)
                pObj.put("currentAbility", p.currentAbility)
                pObj.put("potentialAbility", p.potentialAbility)
                pObj.put("personality", p.personality.name)
                pObj.put("formRating", p.formRating.toDouble())
                pObj.put("birthYear", p.birthYear)
                pObj.put("birthMonth", p.birthMonth)
                pObj.put("birthDay", p.birthDay)
                pObj.put("isRetired", p.isRetired)
                pObj.put("contractExpiryYear", p.contractExpiryYear)
                pObj.put("role", p.role)
                pObj.put("trainingFocus", p.trainingFocus)
                pObj.put("trainingIntensity", p.trainingIntensity)

                pObj.put("weeklyWage", p.weeklyWage)
                if (p.loanedFromClubId != null) pObj.put("loanedFromClubId", p.loanedFromClubId)
                if (p.loanExpiryYear != null) pObj.put("loanExpiryYear", p.loanExpiryYear)
                if (p.loanAgreementId != null) pObj.put("loanAgreementId", p.loanAgreementId)
                if (p.originalWeeklyWage > 0L) pObj.put("originalWeeklyWage", p.originalWeeklyWage)

                val injObj = JSONObject()
                injObj.put("isInjured", p.injury.isInjured)
                if (p.injury.injuryName != null) injObj.put("injuryName", p.injury.injuryName)
                injObj.put("weeksRemaining", p.injury.weeksRemaining)
                injObj.put("injuryProneness", p.injury.injuryProneness)
                injObj.put("condition", p.injury.condition)
                injObj.put("matchSharpness", p.injury.matchSharpness)
                injObj.put("fatigue", p.injury.fatigue)
                injObj.put("cautiousReturn", p.injury.cautiousReturn)

                val active = p.injury.activeInjury
                if (active != null) {
                    val actObj = JSONObject()
                    actObj.put("id", active.id)
                    actObj.put("injuryName", active.injuryName)
                    actObj.put("severity", active.severity.name)
                    actObj.put("bodyArea", active.bodyArea.name)
                    actObj.put("occurrenceDate", active.occurrenceDate)
                    actObj.put("initialEstimatedDays", active.initialEstimatedDays)
                    actObj.put("currentEstimatedDays", active.currentEstimatedDays)
                    actObj.put("uncertaintyDays", active.uncertaintyDays)
                    actObj.put("daysElapsed", active.daysElapsed)
                    actObj.put("progress", active.progress.toDouble())
                    actObj.put("phase", active.phase.name)
                    actObj.put("treatment", active.treatment.name)
                    actObj.put("reinjuryRiskPercentage", active.reinjuryRiskPercentage)
                    actObj.put("cautiousReturn", active.cautiousReturn)
                    if (active.lingeringAttributePenalty != null) actObj.put("lingeringAttributePenalty", active.lingeringAttributePenalty)
                    actObj.put("isResolved", active.isResolved)
                    actObj.put("notes", active.notes)
                    injObj.put("activeInjury", actObj)
                }

                val histArr = JSONArray()
                for (rec in p.injury.medicalHistory) {
                    val recObj = JSONObject()
                    recObj.put("id", rec.id)
                    recObj.put("injuryName", rec.injuryName)
                    recObj.put("severity", rec.severity.name)
                    recObj.put("bodyArea", rec.bodyArea.name)
                    recObj.put("occurrenceDate", rec.occurrenceDate)
                    recObj.put("initialEstimatedDays", rec.initialEstimatedDays)
                    recObj.put("currentEstimatedDays", rec.currentEstimatedDays)
                    recObj.put("uncertaintyDays", rec.uncertaintyDays)
                    recObj.put("daysElapsed", rec.daysElapsed)
                    recObj.put("progress", rec.progress.toDouble())
                    recObj.put("phase", rec.phase.name)
                    recObj.put("treatment", rec.treatment.name)
                    recObj.put("reinjuryRiskPercentage", rec.reinjuryRiskPercentage)
                    recObj.put("cautiousReturn", rec.cautiousReturn)
                    if (rec.lingeringAttributePenalty != null) recObj.put("lingeringAttributePenalty", rec.lingeringAttributePenalty)
                    recObj.put("isResolved", rec.isResolved)
                    recObj.put("notes", rec.notes)
                    histArr.put(recObj)
                }
                injObj.put("medicalHistory", histArr)
                pObj.put("injury", injObj)

                val physObj = JSONObject()
                physObj.put("heightCm", p.physical.heightCm)
                physObj.put("weightKg", p.physical.weightKg)
                physObj.put("preferredFoot", p.physical.preferredFoot)
                pObj.put("physical", physObj)

                val statsObj = JSONObject()
                statsObj.put("appearances", p.stats.appearances)
                statsObj.put("goals", p.stats.goals)
                statsObj.put("assists", p.stats.assists)
                statsObj.put("cleanSheets", p.stats.cleanSheets)
                statsObj.put("yellowCards", p.stats.yellowCards)
                statsObj.put("redCards", p.stats.redCards)
                statsObj.put("averageRating", p.stats.averageRating.toDouble())
                pObj.put("stats", statsObj)

                val devArr = JSONArray()
                for (dev in p.developmentHistory) {
                    val dObj = JSONObject()
                    dObj.put("matchday", dev.matchday)
                    dObj.put("seasonYear", dev.seasonYear)
                    dObj.put("currentAbility", dev.currentAbility)
                    dObj.put("delta", dev.delta)
                    dObj.put("reason", dev.reason)
                    devArr.put(dObj)
                }
                pObj.put("developmentHistory", devArr)

                val awdArr = JSONArray()
                for (awd in p.awards) {
                    val aObj = JSONObject()
                    aObj.put("id", awd.id)
                    aObj.put("title", awd.title)
                    aObj.put("year", awd.year)
                    aObj.put("competitionName", awd.competitionName)
                    aObj.put("description", awd.description)
                    awdArr.put(aObj)
                }
                pObj.put("awards", awdArr)

                val chArr = JSONArray()
                for (ch in p.careerHistory) {
                    val chObj = JSONObject()
                    chObj.put("seasonYear", ch.seasonYear)
                    chObj.put("clubId", ch.clubId)
                    chObj.put("clubName", ch.clubName)
                    chObj.put("competitionId", ch.competitionId)
                    chObj.put("competitionName", ch.competitionName)
                    chObj.put("appearances", ch.appearances)
                    chObj.put("starts", ch.starts)
                    chObj.put("substituteAppearances", ch.substituteAppearances)
                    chObj.put("minutesPlayed", ch.minutesPlayed)
                    chObj.put("goals", ch.goals)
                    chObj.put("assists", ch.assists)
                    chObj.put("cleanSheets", ch.cleanSheets)
                    chObj.put("yellowCards", ch.yellowCards)
                    chObj.put("redCards", ch.redCards)
                    chObj.put("averageRating", ch.averageRating.toDouble())
                    chArr.put(chObj)
                }
                pObj.put("careerHistory", chArr)

                squadArray.put(pObj)
            }
            clubObj.put("squad", squadArray)

            // Team Tactics
            val tacObj = JSONObject()
            tacObj.put("passingStyle", club.tactics.passingStyle)
            tacObj.put("tempo", club.tactics.tempo)
            tacObj.put("width", club.tactics.width)
            tacObj.put("pressingIntensity", club.tactics.pressingIntensity)
            tacObj.put("defensiveLine", club.tactics.defensiveLine)
            tacObj.put("tacklingIntensity", club.tactics.tacklingIntensity)
            tacObj.put("counterAttack", club.tactics.counterAttack)
            tacObj.put("buildUpApproach", club.tactics.buildUpApproach)
            tacObj.put("chanceCreation", club.tactics.chanceCreation)
            tacObj.put("goalkeeperDistribution", club.tactics.goalkeeperDistribution)
            clubObj.put("tactics", tacObj)

            // Club Honours
            val honArr = JSONArray()
            for (h in club.honours) {
                val hObj = JSONObject()
                hObj.put("id", h.id)
                hObj.put("title", h.title)
                hObj.put("year", h.year)
                hObj.put("competitionName", h.competitionName)
                honArr.put(hObj)
            }
            clubObj.put("honours", honArr)

            // Club Season History
            val shArr = JSONArray()
            for (sh in club.seasonHistory) {
                val shObj = JSONObject()
                shObj.put("seasonYear", sh.seasonYear)
                shObj.put("competitionId", sh.competitionId)
                shObj.put("competitionName", sh.competitionName)
                shObj.put("divisionName", sh.divisionName)
                shObj.put("position", sh.position)
                shObj.put("played", sh.played)
                shObj.put("won", sh.won)
                shObj.put("drawn", sh.drawn)
                shObj.put("lost", sh.lost)
                shObj.put("goalsFor", sh.goalsFor)
                shObj.put("goalsAgainst", sh.goalsAgainst)
                shObj.put("points", sh.points)
                if (sh.achievement != null) shObj.put("achievement", sh.achievement)
                shArr.put(shObj)
            }
            clubObj.put("seasonHistory", shArr)

            val staffArray = JSONArray()
            for (st in club.staff) {
                staffArray.put(serializeStaffMember(st))
            }
            clubObj.put("staff", staffArray)

            clubsArray.put(clubObj)
        }
        root.put("clubs", clubsArray)

        // Fixtures
        val fixturesArray = JSONArray()
        for (f in state.fixtures) {
            val fObj = JSONObject()
            fObj.put("id", f.id)
            fObj.put("matchday", f.matchday)
            fObj.put("homeClubId", f.homeClubId)
            fObj.put("awayClubId", f.awayClubId)

            if (f.result != null) {
                val rObj = JSONObject()
                rObj.put("fixtureId", f.result.fixtureId)
                rObj.put("homeClubId", f.result.homeClubId)
                rObj.put("awayClubId", f.result.awayClubId)
                rObj.put("homeTeamName", f.result.homeTeamName)
                rObj.put("awayTeamName", f.result.awayTeamName)
                rObj.put("homeScore", f.result.homeScore)
                rObj.put("awayScore", f.result.awayScore)

                val statsObj = JSONObject()
                statsObj.put("homePossession", f.result.stats.homePossession)
                statsObj.put("awayPossession", f.result.stats.awayPossession)
                statsObj.put("homeShots", f.result.stats.homeShots)
                statsObj.put("awayShots", f.result.stats.awayShots)
                statsObj.put("homeShotsOnTarget", f.result.stats.homeShotsOnTarget)
                statsObj.put("awayShotsOnTarget", f.result.stats.awayShotsOnTarget)
                statsObj.put("homeCorners", f.result.stats.homeCorners)
                statsObj.put("awayCorners", f.result.stats.awayCorners)
                statsObj.put("homeFouls", f.result.stats.homeFouls)
                statsObj.put("awayFouls", f.result.stats.awayFouls)
                statsObj.put("homeYellowCards", f.result.stats.homeYellowCards)
                statsObj.put("awayYellowCards", f.result.stats.awayYellowCards)
                statsObj.put("homeRedCards", f.result.stats.homeRedCards)
                statsObj.put("awayRedCards", f.result.stats.awayRedCards)
                statsObj.put("homeSaves", f.result.stats.homeSaves)
                statsObj.put("awaySaves", f.result.stats.awaySaves)
                statsObj.put("homeBlockedShots", f.result.stats.homeBlockedShots)
                statsObj.put("awayBlockedShots", f.result.stats.awayBlockedShots)
                rObj.put("stats", statsObj)

                val eventsArray = JSONArray()
                for (e in f.result.events) {
                    val eObj = JSONObject()
                    eObj.put("minute", e.minute)
                    eObj.put("type", e.type.name)
                    eObj.put("description", e.description)
                    eObj.put("clubId", e.clubId)
                    eObj.put("isHomeTeam", e.isHomeTeam)
                    if (e.playerName != null) eObj.put("playerName", e.playerName)
                    if (e.assistPlayerName != null) eObj.put("assistPlayerName", e.assistPlayerName)
                    eObj.put("xG", e.xG.toDouble())
                    eventsArray.put(eObj)
                }
                rObj.put("events", eventsArray)
                fObj.put("result", rObj)
            }
            fixturesArray.put(fObj)
        }
        root.put("fixtures", fixturesArray)

        // Shortlisted Players
        val shortlistArr = JSONArray()
        state.shortlistedPlayerIds.forEach { shortlistArr.put(it) }
        root.put("shortlistedPlayerIds", shortlistArr)

        // Scouting Reports
        val scoutObj = JSONObject()
        for ((pId, report) in state.scoutReports) {
            val repObj = JSONObject()
            repObj.put("playerId", report.playerId)
            repObj.put("scoutedDate", report.scoutedDate)
            repObj.put("estimatedCaMin", report.estimatedCaMin)
            repObj.put("estimatedCaMax", report.estimatedCaMax)
            repObj.put("estimatedPaMin", report.estimatedPaMin)
            repObj.put("estimatedPaMax", report.estimatedPaMax)
            repObj.put("grade", report.grade.name)
            repObj.put("recommendation", report.recommendation.name)
            repObj.put("formationSuitabilityScore", report.formationSuitabilityScore)
            repObj.put("formationSuitabilityDescription", report.formationSuitabilityDescription)
            val stArr = JSONArray()
            report.strengths.forEach { stArr.put(it) }
            repObj.put("strengths", stArr)
            val wkArr = JSONArray()
            report.weaknesses.forEach { wkArr.put(it) }
            repObj.put("weaknesses", wkArr)
            repObj.put("estimatedValue", report.estimatedValue)
            repObj.put("estimatedValueFormatted", report.estimatedValueFormatted)
            repObj.put("scoutComment", report.scoutComment)
            scoutObj.put(pId, repObj)
        }
        root.put("scoutReports", scoutObj)

        val revArr = JSONArray()
        state.revealedTalentPlayerIds.forEach { revArr.put(it) }
        root.put("revealedTalentPlayerIds", revArr)

        // Active Negotiations
        val negArr = JSONArray()
        for (neg in state.activeNegotiations) {
            val nObj = JSONObject()
            nObj.put("id", neg.id)
            nObj.put("playerId", neg.playerId)
            nObj.put("playerName", neg.playerName)
            nObj.put("playerAge", neg.playerAge)
            nObj.put("playerPosition", neg.playerPosition.name)
            nObj.put("fromClubId", neg.fromClubId)
            nObj.put("fromClubName", neg.fromClubName)
            nObj.put("toClubId", neg.toClubId)
            nObj.put("toClubName", neg.toClubName)
            nObj.put("type", neg.type.name)
            nObj.put("stage", neg.stage.name)
            nObj.put("statusMessage", neg.statusMessage)
            nObj.put("dateInitiated", neg.dateInitiated)
            if (neg.dateResolved != null) nObj.put("dateResolved", neg.dateResolved)

            val coObj = JSONObject()
            coObj.put("upfrontFee", neg.clubOffer.upfrontFee)
            coObj.put("instalmentsFee", neg.clubOffer.instalmentsFee)
            coObj.put("instalmentMonths", neg.clubOffer.instalmentMonths)
            coObj.put("performanceBonus", neg.clubOffer.performanceBonus)
            coObj.put("performanceCondition", neg.clubOffer.performanceCondition)
            coObj.put("sellOnClausePercent", neg.clubOffer.sellOnClausePercent)
            coObj.put("loanDurationMonths", neg.clubOffer.loanDurationMonths)
            coObj.put("loanWageContributionPercent", neg.clubOffer.loanWageContributionPercent)
            if (neg.clubOffer.loanOptionalPurchaseFee != null) {
                coObj.put("loanOptionalPurchaseFee", neg.clubOffer.loanOptionalPurchaseFee)
            }
            nObj.put("clubOffer", coObj)

            if (neg.clubCounterOffer != null) {
                val ccoObj = JSONObject()
                ccoObj.put("upfrontFee", neg.clubCounterOffer.upfrontFee)
                ccoObj.put("instalmentsFee", neg.clubCounterOffer.instalmentsFee)
                ccoObj.put("instalmentMonths", neg.clubCounterOffer.instalmentMonths)
                ccoObj.put("performanceBonus", neg.clubCounterOffer.performanceBonus)
                ccoObj.put("performanceCondition", neg.clubCounterOffer.performanceCondition)
                ccoObj.put("sellOnClausePercent", neg.clubCounterOffer.sellOnClausePercent)
                ccoObj.put("loanDurationMonths", neg.clubCounterOffer.loanDurationMonths)
                ccoObj.put("loanWageContributionPercent", neg.clubCounterOffer.loanWageContributionPercent)
                if (neg.clubCounterOffer.loanOptionalPurchaseFee != null) {
                    ccoObj.put("loanOptionalPurchaseFee", neg.clubCounterOffer.loanOptionalPurchaseFee)
                }
                nObj.put("clubCounterOffer", ccoObj)
            }

            if (neg.personalTerms != null) {
                val ptObj = JSONObject()
                ptObj.put("weeklyWage", neg.personalTerms.weeklyWage)
                ptObj.put("contractLengthYears", neg.personalTerms.contractLengthYears)
                ptObj.put("signingBonus", neg.personalTerms.signingBonus)
                ptObj.put("appearanceBonus", neg.personalTerms.appearanceBonus)
                ptObj.put("goalCleanSheetBonus", neg.personalTerms.goalCleanSheetBonus)
                ptObj.put("squadRole", neg.personalTerms.squadRole)
                nObj.put("personalTerms", ptObj)
            }

            if (neg.playerCounterTerms != null) {
                val pctObj = JSONObject()
                pctObj.put("weeklyWage", neg.playerCounterTerms.weeklyWage)
                pctObj.put("contractLengthYears", neg.playerCounterTerms.contractLengthYears)
                pctObj.put("signingBonus", neg.playerCounterTerms.signingBonus)
                pctObj.put("appearanceBonus", neg.playerCounterTerms.appearanceBonus)
                pctObj.put("goalCleanSheetBonus", neg.playerCounterTerms.goalCleanSheetBonus)
                pctObj.put("squadRole", neg.playerCounterTerms.squadRole)
                nObj.put("playerCounterTerms", pctObj)
            }

            negArr.put(nObj)
        }
        root.put("activeNegotiations", negArr)

        // Transfer History
        val histArr = JSONArray()
        for (h in state.transferHistory) {
            val hObj = JSONObject()
            hObj.put("id", h.id)
            hObj.put("playerId", h.playerId)
            hObj.put("playerName", h.playerName)
            hObj.put("fromClubId", h.fromClubId)
            hObj.put("fromClubName", h.fromClubName)
            hObj.put("toClubId", h.toClubId)
            hObj.put("toClubName", h.toClubName)
            hObj.put("fee", h.fee)
            hObj.put("type", h.type.name)
            hObj.put("date", h.date)
            hObj.put("seasonYear", h.seasonYear)
            hObj.put("details", h.details)
            histArr.put(hObj)
        }
        root.put("transferHistory", histArr)

        // Scout Missions
        val smArr = JSONArray()
        for (m in state.scoutMissions) {
            val mObj = JSONObject()
            mObj.put("id", m.id)
            mObj.put("scoutName", m.scoutName)
            mObj.put("regionId", m.regionId)
            mObj.put("regionName", m.regionName)
            if (m.focusCategory != null) mObj.put("focusCategory", m.focusCategory.name)
            mObj.put("durationWeeks", m.durationWeeks)
            mObj.put("startMatchday", m.startMatchday)
            mObj.put("completedMatchday", m.completedMatchday)
            mObj.put("startDate", m.startDate)
            mObj.put("isCompleted", m.isCompleted)
            mObj.put("summaryReport", m.summaryReport)
            val dpArr = JSONArray()
            m.discoveredPlayerIds.forEach { dpArr.put(it) }
            mObj.put("discoveredPlayerIds", dpArr)
            smArr.put(mObj)
        }
        root.put("scoutMissions", smArr)

        // AI Decision Logs
        val aiArr = JSONArray()
        for (d in state.aiDecisionLogs.take(50)) {
            val dObj = JSONObject()
            dObj.put("id", d.id)
            dObj.put("matchday", d.matchday)
            dObj.put("date", d.date)
            dObj.put("clubId", d.clubId)
            dObj.put("clubName", d.clubName)
            dObj.put("actionType", d.actionType.name)
            dObj.put("targetPlayerId", d.targetPlayerId)
            dObj.put("targetPlayerName", d.targetPlayerName)
            dObj.put("financialTerms", d.financialTerms)
            dObj.put("decisionReason", d.decisionReason)
            aiArr.put(dObj)
        }
        root.put("aiDecisionLogs", aiArr)

        // All-Time Records
        val recordsArr = JSONArray()
        for (r in state.allTimeRecords) {
            val rObj = JSONObject()
            rObj.put("id", r.id)
            rObj.put("category", r.category.name)
            rObj.put("title", r.title)
            rObj.put("holderName", r.holderName)
            rObj.put("secondaryInfo", r.secondaryInfo)
            rObj.put("valueFormatted", r.valueFormatted)
            rObj.put("seasonYear", r.seasonYear)
            rObj.put("dateRecorded", r.dateRecorded)
            recordsArr.put(rObj)
        }
        root.put("allTimeRecords", recordsArr)

        // Award Ceremonies
        val ceremoniesArr = JSONArray()
        for (c in state.awardCeremonies) {
            val cObj = JSONObject()
            cObj.put("awardTitle", c.awardTitle)
            cObj.put("seasonYear", c.seasonYear)
            cObj.put("competitionName", c.competitionName)
            cObj.put("description", c.description)

            val winObj = JSONObject()
            winObj.put("playerId", c.winner.playerId)
            winObj.put("playerName", c.winner.playerName)
            winObj.put("clubName", c.winner.clubName)
            winObj.put("position", c.winner.position)
            winObj.put("headlineStat", c.winner.headlineStat)
            winObj.put("rating", c.winner.rating.toDouble())
            winObj.put("votesOrPoints", c.winner.votesOrPoints)
            cObj.put("winner", winObj)

            val ruArr = JSONArray()
            for (ru in c.runnersUp) {
                val ruObj = JSONObject()
                ruObj.put("playerId", ru.playerId)
                ruObj.put("playerName", ru.playerName)
                ruObj.put("clubName", ru.clubName)
                ruObj.put("position", ru.position)
                ruObj.put("headlineStat", ru.headlineStat)
                ruObj.put("rating", ru.rating.toDouble())
                ruObj.put("votesOrPoints", ru.votesOrPoints)
                ruArr.put(ruObj)
            }
            cObj.put("runnersUp", ruArr)
            ceremoniesArr.put(cObj)
        }
        root.put("awardCeremonies", ceremoniesArr)

        // World Events (keep up to 100 recent)
        val eventsArr = JSONArray()
        for (evt in state.worldEvents.take(100)) {
            val eObj = JSONObject()
            eObj.put("id", evt.id)
            eObj.put("date", evt.date)
            eObj.put("seasonYear", evt.seasonYear)
            eObj.put("matchday", evt.matchday)
            eObj.put("type", evt.type.name)
            eObj.put("category", evt.category.name)
            eObj.put("headline", evt.headline)
            eObj.put("body", evt.body)
            if (evt.primaryClubId != null) eObj.put("primaryClubId", evt.primaryClubId)
            if (evt.secondaryClubId != null) eObj.put("secondaryClubId", evt.secondaryClubId)
            if (evt.playerId != null) eObj.put("playerId", evt.playerId)
            eObj.put("importance", evt.importance)
            eObj.put("isRead", evt.isRead)
            eventsArr.put(eObj)
        }
        root.put("worldEvents", eventsArr)

        // Active Promises
        val promisesArr = JSONArray()
        for (p in state.activePromises) {
            val pObj = JSONObject()
            pObj.put("id", p.id)
            pObj.put("playerId", p.playerId)
            pObj.put("playerName", p.playerName)
            pObj.put("type", p.type.name)
            pObj.put("description", p.description)
            pObj.put("createdMatchday", p.createdMatchday)
            pObj.put("deadlineMatchday", p.deadlineMatchday)
            pObj.put("targetCount", p.targetCount)
            pObj.put("currentCount", p.currentCount)
            pObj.put("status", p.status.name)
            promisesArr.put(pObj)
        }
        root.put("activePromises", promisesArr)

        // Pending Player Requests
        val requestsArr = JSONArray()
        for (req in state.pendingPlayerRequests) {
            val reqObj = JSONObject()
            reqObj.put("id", req.id)
            reqObj.put("playerId", req.playerId)
            reqObj.put("playerName", req.playerName)
            reqObj.put("playerPosition", req.playerPosition)
            reqObj.put("playerOverall", req.playerOverall)
            reqObj.put("subject", req.subject)
            reqObj.put("message", req.message)
            reqObj.put("urgencyLevel", req.urgencyLevel)

            val optsArr = JSONArray()
            for (opt in req.availableResponses) {
                val oObj = JSONObject()
                oObj.put("id", opt.id)
                oObj.put("text", opt.text)
                oObj.put("outcomeDescription", opt.outcomeDescription)
                oObj.put("immediateMoraleDelta", opt.immediateMoraleDelta)
                if (opt.createdPromise != null) {
                    val cpObj = JSONObject()
                    cpObj.put("id", opt.createdPromise.id)
                    cpObj.put("playerId", opt.createdPromise.playerId)
                    cpObj.put("playerName", opt.createdPromise.playerName)
                    cpObj.put("type", opt.createdPromise.type.name)
                    cpObj.put("description", opt.createdPromise.description)
                    cpObj.put("createdMatchday", opt.createdPromise.createdMatchday)
                    cpObj.put("deadlineMatchday", opt.createdPromise.deadlineMatchday)
                    cpObj.put("targetCount", opt.createdPromise.targetCount)
                    cpObj.put("currentCount", opt.createdPromise.currentCount)
                    cpObj.put("status", opt.createdPromise.status.name)
                    oObj.put("createdPromise", cpObj)
                }
                optsArr.put(oObj)
            }
            reqObj.put("availableResponses", optsArr)
            requestsArr.put(reqObj)
        }
        root.put("pendingPlayerRequests", requestsArr)

        // Fan Sentiments
        val fanObj = JSONObject()
        for ((cId, fs) in state.clubFanSentiments) {
            val fsObj = JSONObject()
            fsObj.put("clubId", fs.clubId)
            fsObj.put("approvalRating", fs.approvalRating)
            fsObj.put("sentimentLabel", fs.sentimentLabel)
            fsObj.put("boardConfidence", fs.boardConfidence)
            fsObj.put("expectationsSummary", fs.expectationsSummary)
            if (fs.recentMatchReaction != null) fsObj.put("recentMatchReaction", fs.recentMatchReaction)

            val quotesArr = JSONArray()
            for (q in fs.keyFanQuotes) {
                quotesArr.put(q)
            }
            fsObj.put("keyFanQuotes", quotesArr)
            fanObj.put(cId, fsObj)
        }
        root.put("clubFanSentiments", fanObj)

        // Club Rivalries
        val rivArr = JSONArray()
        for (riv in state.clubRivalries) {
            val rivObj = JSONObject()
            rivObj.put("clubId1", riv.clubId1)
            rivObj.put("clubId2", riv.clubId2)
            rivObj.put("rivalryName", riv.rivalryName)
            rivObj.put("derbyName", riv.derbyName)
            rivObj.put("intensity", riv.intensity)
            rivArr.put(rivObj)
        }
        root.put("clubRivalries", rivArr)

        // Processed Event IDs
        val procArr = JSONArray()
        for (pId in state.processedEventIds.takeLast(200)) {
            procArr.put(pId)
        }
        root.put("processedEventIds", procArr)

        // Active Loans
        val loansArr = JSONArray()
        for (loan in state.activeLoans) {
            val lObj = JSONObject()
            lObj.put("id", loan.id)
            lObj.put("playerId", loan.playerId)
            lObj.put("playerName", loan.playerName)
            lObj.put("playerPosition", loan.playerPosition.name)
            lObj.put("playerAge", loan.playerAge)
            lObj.put("parentClubId", loan.parentClubId)
            lObj.put("parentClubName", loan.parentClubName)
            lObj.put("borrowingClubId", loan.borrowingClubId)
            lObj.put("borrowingClubName", loan.borrowingClubName)
            lObj.put("startDate", loan.startDate)
            lObj.put("endDate", loan.endDate)
            lObj.put("seasonYear", loan.seasonYear)
            lObj.put("durationType", loan.durationType.name)
            lObj.put("durationMonths", loan.durationMonths)
            lObj.put("upfrontFee", loan.upfrontFee)
            lObj.put("wageContributionPercent", loan.wageContributionPercent)
            lObj.put("canRecallEarly", loan.canRecallEarly)
            lObj.put("canBeExtended", loan.canBeExtended)
            lObj.put("purchaseOptionType", loan.purchaseOptionType.name)
            lObj.put("purchaseOptionPrice", loan.purchaseOptionPrice)
            lObj.put("status", loan.status.name)
            lObj.put("appearancesOnLoan", loan.appearancesOnLoan)
            lObj.put("startsOnLoan", loan.startsOnLoan)
            lObj.put("minutesOnLoan", loan.minutesOnLoan)
            lObj.put("goalsOnLoan", loan.goalsOnLoan)
            lObj.put("assistsOnLoan", loan.assistsOnLoan)
            lObj.put("cleanSheetsOnLoan", loan.cleanSheetsOnLoan)
            lObj.put("averageRatingOnLoan", loan.averageRatingOnLoan.toDouble())
            lObj.put("initialCa", loan.initialCa)
            lObj.put("currentCa", loan.currentCa)
            lObj.put("pa", loan.pa)
            val notesArr = JSONArray()
            loan.developmentNotes.forEach { notesArr.put(it) }
            lObj.put("developmentNotes", notesArr)
            loansArr.put(lObj)
        }
        root.put("activeLoans", loansArr)

        val candidatesArr = JSONArray()
        for (c in state.staffCandidates) {
            candidatesArr.put(serializeStaffMember(c))
        }
        root.put("staffCandidates", candidatesArr)

        val boardReqArr = JSONArray()
        for (r in state.pendingBoardRequests) {
            boardReqArr.put(serializeBoardStaffRequest(r))
        }
        root.put("pendingBoardRequests", boardReqArr)

        val interArr = JSONArray()
        for (i in state.staffInteractions) {
            interArr.put(serializeStaffInteraction(i))
        }
        root.put("staffInteractions", interArr)

        val relsObj = JSONObject()
        for ((pId, rel) in state.playerRelationships) {
            val r = JSONObject()
            r.put("playerId", rel.playerId)
            r.put("trustScore", rel.trustScore)
            r.put("relationshipLevel", rel.relationshipLevel)
            r.put("morale", rel.morale)
            r.put("confidence", rel.confidence)
            r.put("loyalty", rel.loyalty)
            r.put("contractSatisfaction", rel.contractSatisfaction)
            r.put("transferRequestActive", rel.transferRequestActive)
            r.put("brokenPromisesCount", rel.brokenPromisesCount)
            r.put("fulfilledPromisesCount", rel.fulfilledPromisesCount)
            r.put("lastInteractionMatchday", rel.lastInteractionMatchday)
            r.put("sentimentSummary", rel.sentimentSummary)
            relsObj.put(pId, r)
        }
        root.put("playerRelationships", relsObj)

        val interactionHistArr = JSONArray()
        for (h in state.playerInteractionHistory) {
            val hObj = JSONObject()
            hObj.put("id", h.id)
            hObj.put("playerId", h.playerId)
            hObj.put("playerName", h.playerName)
            hObj.put("matchday", h.matchday)
            hObj.put("seasonYear", h.seasonYear)
            hObj.put("topicTitle", h.topicTitle)
            hObj.put("managerChoiceText", h.managerChoiceText)
            hObj.put("playerResponseText", h.playerResponseText)
            hObj.put("outcomeSummary", h.outcomeSummary)
            hObj.put("relationshipDelta", h.relationshipDelta)
            hObj.put("moraleDelta", h.moraleDelta)
            interactionHistArr.put(hObj)
        }
        root.put("playerInteractionHistory", interactionHistArr)

        return root
    }

    // --- JSON Deserialization ---

    private fun deserializeGameState(json: JSONObject): GameState {
        val version = json.optInt("version", 1)
        val seasonYear = json.optInt("seasonYear", 2026)
        val currentMatchday = json.optInt("currentMatchday", 1)
        val userClubId = json.optString("userClubId", DefaultDataFactory.USER_CLUB_ID)
        val calendarDate = json.optString("calendarDate", "2026-08-08")
        val selectedChallenge = json.optString("selectedChallenge", "choose_your_club")

        val ptsList = mutableListOf<Int>()
        val ptsArr = json.optJSONArray("processedTransitionSeasons") ?: JSONArray()
        for (i in 0 until ptsArr.length()) {
            ptsList.add(ptsArr.getInt(i))
        }

        val clubs = mutableListOf<Club>()
        val clubsArray = json.optJSONArray("clubs") ?: JSONArray()
        for (i in 0 until clubsArray.length()) {
            val cObj = clubsArray.getJSONObject(i)
            val cId = cObj.getString("id")
            val cName = cObj.getString("name")
            val shortName = cObj.getString("shortName")
            val primaryColor = cObj.getLong("primaryColor")
            val secondaryColor = cObj.getLong("secondaryColor")
            val isUserControlled = cObj.optBoolean("isUserControlled", false)
            val formationStr = cObj.optString("formation", "F_4_4_2")
            val mentalityStr = cObj.optString("mentality", "BALANCED")

            val formation = Formation.fromName(formationStr)
            val mentality = Mentality.fromName(mentalityStr)

            val starters = mutableListOf<String>()
            val startersArray = cObj.optJSONArray("startingLineupIds") ?: JSONArray()
            for (s in 0 until startersArray.length()) {
                starters.add(startersArray.getString(s))
            }

            val squad = mutableListOf<Player>()
            val squadArray = cObj.optJSONArray("squad") ?: JSONArray()
            for (p in 0 until squadArray.length()) {
                val pObj = squadArray.getJSONObject(p)
                val posStr = pObj.optString("position", "CM")
                val pos = try { Position.valueOf(posStr) } catch (_: Exception) { Position.CM }
                val ca = pObj.optInt("currentAbility", 0)
                val pa = pObj.optInt("potentialAbility", 0)
                val persStr = pObj.optString("personality", "BALANCED_PERSONALITY")
                val pers = try { com.example.data.model.Personality.valueOf(persStr) } catch (_: Exception) { com.example.data.model.Personality.BALANCED_PERSONALITY }
                val form = pObj.optDouble("formRating", 7.0).toFloat()

                val physObj = pObj.optJSONObject("physical")
                val phys = if (physObj != null) {
                    com.example.data.model.PlayerPhysicalProfile(
                        heightCm = physObj.optInt("heightCm", 182),
                        weightKg = physObj.optInt("weightKg", 76),
                        preferredFoot = physObj.optString("preferredFoot", "Right")
                    )
                } else com.example.data.model.PlayerPhysicalProfile()

                val statsObj = pObj.optJSONObject("stats")
                val stats = if (statsObj != null) {
                    com.example.data.model.PlayerCareerStats(
                        appearances = statsObj.optInt("appearances", 0),
                        goals = statsObj.optInt("goals", 0),
                        assists = statsObj.optInt("assists", 0),
                        cleanSheets = statsObj.optInt("cleanSheets", 0),
                        yellowCards = statsObj.optInt("yellowCards", 0),
                        redCards = statsObj.optInt("redCards", 0),
                        averageRating = statsObj.optDouble("averageRating", 7.0).toFloat()
                    )
                } else com.example.data.model.PlayerCareerStats()

                val devHistory = mutableListOf<com.example.data.model.DevelopmentSnapshot>()
                val devArr = pObj.optJSONArray("developmentHistory") ?: org.json.JSONArray()
                for (d in 0 until devArr.length()) {
                    val dObj = devArr.getJSONObject(d)
                    devHistory.add(
                        com.example.data.model.DevelopmentSnapshot(
                            matchday = dObj.optInt("matchday", 1),
                            seasonYear = dObj.optInt("seasonYear", 2026),
                            currentAbility = dObj.optInt("currentAbility", 70),
                            delta = dObj.optInt("delta", 0),
                            reason = dObj.optString("reason", "Training")
                        )
                    )
                }

                val awards = mutableListOf<com.example.data.model.PlayerAward>()
                val awdArr = pObj.optJSONArray("awards") ?: org.json.JSONArray()
                for (a in 0 until awdArr.length()) {
                    val aObj = awdArr.getJSONObject(a)
                    awards.add(
                        com.example.data.model.PlayerAward(
                            id = aObj.optString("id", "awd_$a"),
                            title = aObj.optString("title", "Award"),
                            year = aObj.optInt("year", 2025),
                            competitionName = aObj.optString("competitionName", "League"),
                            description = aObj.optString("description", "")
                        )
                    )
                }

                val bYear = pObj.optInt("birthYear", 0)
                val bMonth = pObj.optInt("birthMonth", 6)
                val bDay = pObj.optInt("birthDay", 15)
                val isRet = pObj.optBoolean("isRetired", false)
                val cExpiry = pObj.optInt("contractExpiryYear", 2028)
                val role = pObj.optString("role", "Standard")
                val pTrainingFocus = pObj.optString("trainingFocus", "Balanced")
                val pTrainingIntensity = pObj.optString("trainingIntensity", "Normal")
                val weeklyWage = pObj.optLong("weeklyWage", 0L)
                val loanedFromClubId = if (pObj.has("loanedFromClubId") && !pObj.isNull("loanedFromClubId")) pObj.getString("loanedFromClubId") else null
                val loanExpiryYear = if (pObj.has("loanExpiryYear") && !pObj.isNull("loanExpiryYear")) pObj.getInt("loanExpiryYear") else null
                val loanAgreementId = if (pObj.has("loanAgreementId") && !pObj.isNull("loanAgreementId")) pObj.getString("loanAgreementId") else null
                val originalWeeklyWage = pObj.optLong("originalWeeklyWage", 0L)

                val chHistory = mutableListOf<com.example.domain.history.PlayerSeasonStats>()
                val chArr = pObj.optJSONArray("careerHistory") ?: org.json.JSONArray()
                for (c in 0 until chArr.length()) {
                    val chObj = chArr.getJSONObject(c)
                    chHistory.add(
                        com.example.domain.history.PlayerSeasonStats(
                            seasonYear = chObj.optInt("seasonYear", 2026),
                            clubId = chObj.optString("clubId", ""),
                            clubName = chObj.optString("clubName", ""),
                            competitionId = chObj.optString("competitionId", ""),
                            competitionName = chObj.optString("competitionName", ""),
                            appearances = chObj.optInt("appearances", 0),
                            starts = chObj.optInt("starts", 0),
                            substituteAppearances = chObj.optInt("substituteAppearances", 0),
                            minutesPlayed = chObj.optInt("minutesPlayed", 0),
                            goals = chObj.optInt("goals", 0),
                            assists = chObj.optInt("assists", 0),
                            cleanSheets = chObj.optInt("cleanSheets", 0),
                            yellowCards = chObj.optInt("yellowCards", 0),
                            redCards = chObj.optInt("redCards", 0),
                            averageRating = chObj.optDouble("averageRating", 7.0).toFloat()
                        )
                    )
                }

                val injObj = pObj.optJSONObject("injury")
                val parsedInjury = if (injObj != null) {
                    val actObj = injObj.optJSONObject("activeInjury")
                    val activeRec = if (actObj != null) {
                        com.example.domain.medical.InjuryRecord(
                            id = actObj.optString("id", "inj_rec"),
                            injuryName = actObj.optString("injuryName", "Muscle Strain"),
                            severity = try { com.example.domain.medical.InjurySeverity.valueOf(actObj.optString("severity", "MINOR")) } catch (_: Exception) { com.example.domain.medical.InjurySeverity.MINOR },
                            bodyArea = try { com.example.domain.medical.BodyArea.valueOf(actObj.optString("bodyArea", "HAMSTRING")) } catch (_: Exception) { com.example.domain.medical.BodyArea.HAMSTRING },
                            occurrenceDate = actObj.optString("occurrenceDate", "2026-08-15"),
                            initialEstimatedDays = actObj.optInt("initialEstimatedDays", 14),
                            currentEstimatedDays = actObj.optInt("currentEstimatedDays", 14),
                            uncertaintyDays = actObj.optInt("uncertaintyDays", 2),
                            daysElapsed = actObj.optInt("daysElapsed", 0),
                            progress = actObj.optDouble("progress", 0.0).toFloat(),
                            phase = try { com.example.domain.medical.RecoveryPhase.valueOf(actObj.optString("phase", "LIGHT_REHAB")) } catch (_: Exception) { com.example.domain.medical.RecoveryPhase.LIGHT_REHAB },
                            treatment = try { com.example.domain.medical.TreatmentType.valueOf(actObj.optString("treatment", "CONSERVATIVE_REST")) } catch (_: Exception) { com.example.domain.medical.TreatmentType.CONSERVATIVE_REST },
                            reinjuryRiskPercentage = actObj.optInt("reinjuryRiskPercentage", 20),
                            cautiousReturn = actObj.optBoolean("cautiousReturn", false),
                            lingeringAttributePenalty = if (actObj.has("lingeringAttributePenalty")) actObj.optString("lingeringAttributePenalty") else null,
                            isResolved = actObj.optBoolean("isResolved", false),
                            notes = actObj.optString("notes", "")
                        )
                    } else null

                    val histArr = injObj.optJSONArray("medicalHistory") ?: JSONArray()
                    val histList = mutableListOf<com.example.domain.medical.InjuryRecord>()
                    for (h in 0 until histArr.length()) {
                        val hObj = histArr.getJSONObject(h)
                        histList.add(
                            com.example.domain.medical.InjuryRecord(
                                id = hObj.optString("id", "inj_h"),
                                injuryName = hObj.optString("injuryName", "Past Injury"),
                                severity = try { com.example.domain.medical.InjurySeverity.valueOf(hObj.optString("severity", "MINOR")) } catch (_: Exception) { com.example.domain.medical.InjurySeverity.MINOR },
                                bodyArea = try { com.example.domain.medical.BodyArea.valueOf(hObj.optString("bodyArea", "HAMSTRING")) } catch (_: Exception) { com.example.domain.medical.BodyArea.HAMSTRING },
                                occurrenceDate = hObj.optString("occurrenceDate", "2026-08-15"),
                                initialEstimatedDays = hObj.optInt("initialEstimatedDays", 14),
                                currentEstimatedDays = hObj.optInt("currentEstimatedDays", 0),
                                uncertaintyDays = 0,
                                daysElapsed = hObj.optInt("daysElapsed", 14),
                                progress = 1.0f,
                                phase = com.example.domain.medical.RecoveryPhase.MATCH_FIT,
                                treatment = try { com.example.domain.medical.TreatmentType.valueOf(hObj.optString("treatment", "CONSERVATIVE_REST")) } catch (_: Exception) { com.example.domain.medical.TreatmentType.CONSERVATIVE_REST },
                                reinjuryRiskPercentage = 5,
                                lingeringAttributePenalty = if (hObj.has("lingeringAttributePenalty")) hObj.optString("lingeringAttributePenalty") else null,
                                isResolved = true,
                                notes = hObj.optString("notes", "")
                            )
                        )
                    }

                    com.example.data.model.PlayerInjury(
                        isInjured = injObj.optBoolean("isInjured", false),
                        injuryName = if (injObj.has("injuryName") && !injObj.isNull("injuryName")) injObj.optString("injuryName") else null,
                        weeksRemaining = injObj.optInt("weeksRemaining", 0),
                        injuryProneness = injObj.optInt("injuryProneness", 5),
                        activeInjury = activeRec,
                        medicalHistory = histList,
                        condition = injObj.optInt("condition", 100),
                        matchSharpness = injObj.optInt("matchSharpness", 75),
                        fatigue = injObj.optInt("fatigue", 20),
                        cautiousReturn = injObj.optBoolean("cautiousReturn", false)
                    )
                } else {
                    com.example.data.model.PlayerInjury()
                }

                squad.add(
                    Player(
                        id = pObj.getString("id"),
                        name = pObj.getString("name"),
                        age = pObj.getInt("age"),
                        position = pos,
                        pace = pObj.getInt("pace"),
                        passing = pObj.getInt("passing"),
                        shooting = pObj.getInt("shooting"),
                        defending = pObj.getInt("defending"),
                        stamina = pObj.getInt("stamina"),
                        morale = pObj.getInt("morale"),
                        currentAbility = ca,
                        potentialAbility = pa,
                        personality = pers,
                        physical = phys,
                        injury = parsedInjury,
                        stats = stats,
                        formRating = form,
                        developmentHistory = devHistory,
                        awards = awards,
                        birthYear = bYear,
                        birthMonth = bMonth,
                        birthDay = bDay,
                        isRetired = isRet,
                        contractExpiryYear = cExpiry,
                        role = role,
                        trainingFocus = pTrainingFocus,
                        trainingIntensity = pTrainingIntensity,
                        weeklyWage = weeklyWage,
                        loanedFromClubId = loanedFromClubId,
                        loanExpiryYear = loanExpiryYear,
                        loanAgreementId = loanAgreementId,
                        originalWeeklyWage = originalWeeklyWage,
                        careerHistory = chHistory,
                        moraleReason = pObj.optString("moraleReason", "")
                    )
                )
            }

            val divName = cObj.optString("divisionName", "Premier Championship")
            val rep = cObj.optInt("reputation", 75)
            val bal = cObj.optLong("balance", 25_000_000L)
            val tb = cObj.optLong("transferBudget", 15_000_000L)
            val wb = cObj.optLong("weeklyWageBudget", 600_000L)
            val obj = cObj.optString("seasonObjective", "Fight for the Title")
            val cap = if (cObj.has("captainPlayerId") && !cObj.isNull("captainPlayerId")) cObj.getString("captainPlayerId") else null
            val subs = mutableListOf<String>()
            val subsArr = cObj.optJSONArray("substituteIds") ?: JSONArray()
            for (s in 0 until subsArr.length()) subs.add(subsArr.getString(s))
            val tIntensity = cObj.optString("teamTrainingIntensity", "Normal")
            val tFocus = cObj.optString("teamTrainingFocus", "Balanced")

            val tacObj = cObj.optJSONObject("tactics")
            val tactics = if (tacObj != null) {
                com.example.domain.tactics.TeamTactics(
                    passingStyle = tacObj.optString("passingStyle", "Mixed"),
                    tempo = tacObj.optString("tempo", "Standard"),
                    width = tacObj.optString("width", "Standard"),
                    pressingIntensity = tacObj.optString("pressingIntensity", "Standard"),
                    defensiveLine = tacObj.optString("defensiveLine", "Standard"),
                    tacklingIntensity = tacObj.optString("tacklingIntensity", "Normal"),
                    counterAttack = tacObj.optBoolean("counterAttack", true),
                    buildUpApproach = tacObj.optString("buildUpApproach", "Balanced"),
                    chanceCreation = tacObj.optString("chanceCreation", "Work into Box"),
                    goalkeeperDistribution = tacObj.optString("goalkeeperDistribution", "Roll Out")
                )
            } else com.example.domain.tactics.TeamTactics()

            val honoursList = mutableListOf<com.example.domain.history.ClubHonour>()
            val honArr = cObj.optJSONArray("honours") ?: org.json.JSONArray()
            for (h in 0 until honArr.length()) {
                val hObj = honArr.getJSONObject(h)
                honoursList.add(
                    com.example.domain.history.ClubHonour(
                        id = hObj.optString("id", "hon_$h"),
                        title = hObj.optString("title", "Champions"),
                        year = hObj.optInt("year", 2026),
                        competitionName = hObj.optString("competitionName", "Premier Championship")
                    )
                )
            }

            val shList = mutableListOf<com.example.domain.history.ClubSeasonHistory>()
            val shArr = cObj.optJSONArray("seasonHistory") ?: org.json.JSONArray()
            for (sh in 0 until shArr.length()) {
                val shObj = shArr.getJSONObject(sh)
                shList.add(
                    com.example.domain.history.ClubSeasonHistory(
                        seasonYear = shObj.optInt("seasonYear", 2026),
                        competitionId = shObj.optString("competitionId", ""),
                        competitionName = shObj.optString("competitionName", ""),
                        divisionName = shObj.optString("divisionName", ""),
                        position = shObj.optInt("position", 1),
                        played = shObj.optInt("played", 0),
                        won = shObj.optInt("won", 0),
                        drawn = shObj.optInt("drawn", 0),
                        lost = shObj.optInt("lost", 0),
                        goalsFor = shObj.optInt("goalsFor", 0),
                        goalsAgainst = shObj.optInt("goalsAgainst", 0),
                        points = shObj.optInt("points", 0),
                        achievement = if (shObj.has("achievement")) shObj.getString("achievement") else null
                    )
                )
            }

            val medStaffObj = cObj.optJSONObject("medicalStaff")
            val parsedMedicalStaff = if (medStaffObj != null) {
                com.example.domain.medical.MedicalStaff(
                    headPhysioRating = medStaffObj.optInt("headPhysioRating", 14),
                    sportsScientistRating = medStaffObj.optInt("sportsScientistRating", 14),
                    rehabFacilityLevel = medStaffObj.optInt("rehabFacilityLevel", 14)
                )
            } else com.example.domain.medical.MedicalStaff()

            val staffList = mutableListOf<com.example.domain.staff.StaffMember>()
            val staffArr = cObj.optJSONArray("staff")
            if (staffArr != null && staffArr.length() > 0) {
                for (s in 0 until staffArr.length()) {
                    staffList.add(deserializeStaffMember(staffArr.getJSONObject(s)))
                }
            } else {
                staffList.addAll(com.example.domain.staff.StaffGenerator.generateClubStaff(cId, rep))
            }

            val activeCustomId = if (cObj.has("activeCustomFormationId")) cObj.getString("activeCustomFormationId") else null
            val customFormationsList = mutableListOf<CustomFormation>()
            val cfArr = cObj.optJSONArray("customFormations") ?: JSONArray()
            for (cfIdx in 0 until cfArr.length()) {
                val cfObj = cfArr.getJSONObject(cfIdx)
                val cfId = cfObj.optString("id", "cf_$cfIdx")
                val cfName = cfObj.optString("name", "Custom Formation")
                val baseTpl = Formation.fromName(cfObj.optString("baseTemplate", "F_4_3_3"))
                val slotsList = mutableListOf<FormationSlot>()
                val slotsArr = cfObj.optJSONArray("slots") ?: JSONArray()
                for (sIdx in 0 until slotsArr.length()) {
                    val sObj = slotsArr.getJSONObject(sIdx)
                    val idx = sObj.optInt("slotIndex", sIdx)
                    val label = sObj.optString("label", "POS")
                    val prefPos = try { Position.valueOf(sObj.optString("preferredPosition", "CM")) } catch (_: Exception) { Position.CM }
                    val x = sObj.optDouble("xPercent", 0.5).toFloat()
                    val y = sObj.optDouble("yPercent", 0.5).toFloat()
                    slotsList.add(FormationSlot(idx, label, prefPos, setOf(prefPos), x, y))
                }
                customFormationsList.add(CustomFormation(cfId, cfName, if (slotsList.size == 11) slotsList else baseTpl.slots, baseTpl))
            }

            clubs.add(
                Club(
                    id = cId,
                    name = cName,
                    shortName = shortName,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    isUserControlled = isUserControlled,
                    squad = squad,
                    formation = formation,
                    mentality = mentality,
                    startingLineupIds = starters,
                    divisionName = divName,
                    reputation = rep,
                    balance = bal,
                    transferBudget = tb,
                    weeklyWageBudget = wb,
                    seasonObjective = obj,
                    captainPlayerId = cap,
                    substituteIds = subs,
                    teamTrainingIntensity = tIntensity,
                    teamTrainingFocus = tFocus,
                    tactics = tactics,
                    honours = honoursList,
                    seasonHistory = shList,
                    medicalStaff = parsedMedicalStaff,
                    staff = staffList,
                    customFormations = customFormationsList,
                    activeCustomFormationId = activeCustomId
                )
            )
        }

        val fixtures = mutableListOf<Fixture>()
        val fixturesArray = json.optJSONArray("fixtures") ?: JSONArray()
        for (i in 0 until fixturesArray.length()) {
            val fObj = fixturesArray.getJSONObject(i)
            val fId = fObj.getString("id")
            val md = fObj.getInt("matchday")
            val homeId = fObj.getString("homeClubId")
            val awayId = fObj.getString("awayClubId")

            var matchResult: MatchResult? = null
            if (fObj.has("result") && !fObj.isNull("result")) {
                val rObj = fObj.getJSONObject("result")
                val rFixId = rObj.getString("fixtureId")
                val rHomeId = rObj.getString("homeClubId")
                val rAwayId = rObj.getString("awayClubId")
                val homeName = rObj.getString("homeTeamName")
                val awayName = rObj.getString("awayTeamName")
                val homeScore = rObj.getInt("homeScore")
                val awayScore = rObj.getInt("awayScore")

                val stats = if (rObj.has("stats")) {
                    val sObj = rObj.getJSONObject("stats")
                    MatchStats(
                        homePossession = sObj.optInt("homePossession", 50),
                        awayPossession = sObj.optInt("awayPossession", 50),
                        homeShots = sObj.optInt("homeShots", 0),
                        awayShots = sObj.optInt("awayShots", 0),
                        homeShotsOnTarget = sObj.optInt("homeShotsOnTarget", 0),
                        awayShotsOnTarget = sObj.optInt("awayShotsOnTarget", 0),
                        homeCorners = sObj.optInt("homeCorners", 0),
                        awayCorners = sObj.optInt("awayCorners", 0),
                        homeFouls = sObj.optInt("homeFouls", 0),
                        awayFouls = sObj.optInt("awayFouls", 0),
                        homeYellowCards = sObj.optInt("homeYellowCards", 0),
                        awayYellowCards = sObj.optInt("awayYellowCards", 0),
                        homeRedCards = sObj.optInt("homeRedCards", 0),
                        awayRedCards = sObj.optInt("awayRedCards", 0),
                        homeSaves = sObj.optInt("homeSaves", 0),
                        awaySaves = sObj.optInt("awaySaves", 0),
                        homeBlockedShots = sObj.optInt("homeBlockedShots", 0),
                        awayBlockedShots = sObj.optInt("awayBlockedShots", 0)
                    )
                } else MatchStats()

                val events = mutableListOf<MatchEvent>()
                val eventsArray = rObj.optJSONArray("events") ?: JSONArray()
                for (e in 0 until eventsArray.length()) {
                    val eObj = eventsArray.getJSONObject(e)
                    val minute = eObj.getInt("minute")
                    val typeStr = eObj.getString("type")
                    val type = try { MatchEventType.valueOf(typeStr) } catch (_: Exception) { MatchEventType.PASSING_PHASE }
                    val desc = eObj.getString("description")
                    val clubId = eObj.getString("clubId")
                    val isHome = eObj.getBoolean("isHomeTeam")
                    val pName = if (eObj.has("playerName") && !eObj.isNull("playerName")) eObj.getString("playerName") else null
                    val aName = if (eObj.has("assistPlayerName") && !eObj.isNull("assistPlayerName")) eObj.getString("assistPlayerName") else null
                    val xG = eObj.optDouble("xG", 0.0).toFloat()

                    events.add(
                        MatchEvent(
                            minute = minute,
                            type = type,
                            description = desc,
                            clubId = clubId,
                            isHomeTeam = isHome,
                            playerName = pName,
                            assistPlayerName = aName,
                            xG = xG
                        )
                    )
                }

                matchResult = MatchResult(
                    fixtureId = rFixId,
                    homeClubId = rHomeId,
                    awayClubId = rAwayId,
                    homeTeamName = homeName,
                    awayTeamName = awayName,
                    homeScore = homeScore,
                    awayScore = awayScore,
                    events = events,
                    stats = stats
                )
            }

            fixtures.add(
                Fixture(
                    id = fId,
                    matchday = md,
                    homeClubId = homeId,
                    awayClubId = awayId,
                    result = matchResult
                )
            )
        }

        val shortlist = mutableListOf<String>()
        val shortlistArr = json.optJSONArray("shortlistedPlayerIds") ?: JSONArray()
        for (i in 0 until shortlistArr.length()) {
            shortlist.add(shortlistArr.getString(i))
        }

        val revealedTalentsList = mutableListOf<String>()
        val revArr = json.optJSONArray("revealedTalentPlayerIds") ?: JSONArray()
        for (i in 0 until revArr.length()) {
            revealedTalentsList.add(revArr.getString(i))
        }

        val scoutMap = mutableMapOf<String, com.example.domain.scouting.ScoutingReport>()
        val scoutObj = json.optJSONObject("scoutReports")
        if (scoutObj != null) {
            val keys = scoutObj.keys()
            while (keys.hasNext()) {
                val pId = keys.next()
                val rObj = scoutObj.optJSONObject(pId)
                if (rObj != null) {
                    val sDate = rObj.optString("scoutedDate", "2026-08-08")
                    val caMin = rObj.optInt("estimatedCaMin", 70)
                    val caMax = rObj.optInt("estimatedCaMax", 75)
                    val paMin = rObj.optInt("estimatedPaMin", 75)
                    val paMax = rObj.optInt("estimatedPaMax", 82)
                    val gradeStr = rObj.optString("grade", "B")
                    val grade = try { com.example.domain.scouting.ScoutingGrade.valueOf(gradeStr) } catch (_: Exception) { com.example.domain.scouting.ScoutingGrade.B }
                    val recStr = rObj.optString("recommendation", "ROTATION_OPTION")
                    val rec = try { com.example.domain.scouting.ScoutingRecommendation.valueOf(recStr) } catch (_: Exception) { com.example.domain.scouting.ScoutingRecommendation.ROTATION_OPTION }
                    val formScore = rObj.optInt("formationSuitabilityScore", 80)
                    val formDesc = rObj.optString("formationSuitabilityDescription", "Tactical fit")
                    val strengths = mutableListOf<String>()
                    val stArr = rObj.optJSONArray("strengths") ?: JSONArray()
                    for (s in 0 until stArr.length()) { strengths.add(stArr.getString(s)) }
                    val weaknesses = mutableListOf<String>()
                    val wkArr = rObj.optJSONArray("weaknesses") ?: JSONArray()
                    for (w in 0 until wkArr.length()) { weaknesses.add(wkArr.getString(w)) }
                    val estVal = rObj.optLong("estimatedValue", 5_000_000L)
                    val estValFmt = rObj.optString("estimatedValueFormatted", "£5.0M")
                    val sComment = rObj.optString("scoutComment", "Solid player")

                    scoutMap[pId] = com.example.domain.scouting.ScoutingReport(
                        playerId = pId,
                        scoutedDate = sDate,
                        estimatedCaMin = caMin,
                        estimatedCaMax = caMax,
                        estimatedPaMin = paMin,
                        estimatedPaMax = paMax,
                        grade = grade,
                        recommendation = rec,
                        formationSuitabilityScore = formScore,
                        formationSuitabilityDescription = formDesc,
                        strengths = strengths,
                        weaknesses = weaknesses,
                        estimatedValue = estVal,
                        estimatedValueFormatted = estValFmt,
                        scoutComment = sComment
                    )
                }
            }
        }

        val negotiationsList = mutableListOf<com.example.domain.transfer.TransferNegotiation>()
        val negArr = json.optJSONArray("activeNegotiations") ?: JSONArray()
        for (i in 0 until negArr.length()) {
            val nObj = negArr.getJSONObject(i)
            val nId = nObj.getString("id")
            val pId = nObj.getString("playerId")
            val pName = nObj.getString("playerName")
            val pAge = nObj.optInt("playerAge", 24)
            val posStr = nObj.optString("playerPosition", "CM")
            val pos = try { Position.valueOf(posStr) } catch (_: Exception) { Position.CM }
            val fClubId = nObj.getString("fromClubId")
            val fClubName = nObj.getString("fromClubName")
            val tClubId = nObj.getString("toClubId")
            val tClubName = nObj.getString("toClubName")
            val typeStr = nObj.optString("type", "PERMANENT")
            val type = try { com.example.domain.transfer.TransferType.valueOf(typeStr) } catch (_: Exception) { com.example.domain.transfer.TransferType.PERMANENT }
            val stageStr = nObj.optString("stage", "OFFER_SUBMITTED")
            val stage = try { com.example.domain.transfer.DealStage.valueOf(stageStr) } catch (_: Exception) { com.example.domain.transfer.DealStage.OFFER_SUBMITTED }
            val sMsg = nObj.optString("statusMessage", "")
            val dInit = nObj.optString("dateInitiated", "2026-08-08")
            val dRes = if (nObj.has("dateResolved") && !nObj.isNull("dateResolved")) nObj.getString("dateResolved") else null

            fun parseClubTerms(cObj: JSONObject?): com.example.domain.transfer.ClubOfferTerms {
                if (cObj == null) return com.example.domain.transfer.ClubOfferTerms(0L)
                return com.example.domain.transfer.ClubOfferTerms(
                    upfrontFee = cObj.optLong("upfrontFee", 0L),
                    instalmentsFee = cObj.optLong("instalmentsFee", 0L),
                    instalmentMonths = cObj.optInt("instalmentMonths", 0),
                    performanceBonus = cObj.optLong("performanceBonus", 0L),
                    performanceCondition = cObj.optString("performanceCondition", ""),
                    sellOnClausePercent = cObj.optInt("sellOnClausePercent", 0),
                    loanDurationMonths = cObj.optInt("loanDurationMonths", 12),
                    loanWageContributionPercent = cObj.optInt("loanWageContributionPercent", 100),
                    loanOptionalPurchaseFee = if (cObj.has("loanOptionalPurchaseFee") && !cObj.isNull("loanOptionalPurchaseFee")) cObj.getLong("loanOptionalPurchaseFee") else null
                )
            }

            fun parsePersonalTerms(ptObj: JSONObject?): com.example.domain.transfer.PersonalTerms? {
                if (ptObj == null) return null
                return com.example.domain.transfer.PersonalTerms(
                    weeklyWage = ptObj.optLong("weeklyWage", 10_000L),
                    contractLengthYears = ptObj.optInt("contractLengthYears", 3),
                    signingBonus = ptObj.optLong("signingBonus", 0L),
                    appearanceBonus = ptObj.optLong("appearanceBonus", 0L),
                    goalCleanSheetBonus = ptObj.optLong("goalCleanSheetBonus", 0L),
                    squadRole = ptObj.optString("squadRole", "First Team Regular")
                )
            }

            val co = parseClubTerms(nObj.optJSONObject("clubOffer"))
            val cco = if (nObj.has("clubCounterOffer")) parseClubTerms(nObj.optJSONObject("clubCounterOffer")) else null
            val pt = parsePersonalTerms(nObj.optJSONObject("personalTerms"))
            val pct = parsePersonalTerms(nObj.optJSONObject("playerCounterTerms"))

            negotiationsList.add(
                com.example.domain.transfer.TransferNegotiation(
                    id = nId,
                    playerId = pId,
                    playerName = pName,
                    playerAge = pAge,
                    playerPosition = pos,
                    fromClubId = fClubId,
                    fromClubName = fClubName,
                    toClubId = tClubId,
                    toClubName = tClubName,
                    type = type,
                    stage = stage,
                    clubOffer = co,
                    clubCounterOffer = cco,
                    personalTerms = pt,
                    playerCounterTerms = pct,
                    statusMessage = sMsg,
                    dateInitiated = dInit,
                    dateResolved = dRes
                )
            )
        }

        val historyList = mutableListOf<com.example.domain.transfer.TransferHistoryRecord>()
        val histArr = json.optJSONArray("transferHistory") ?: JSONArray()
        for (i in 0 until histArr.length()) {
            val hObj = histArr.getJSONObject(i)
            val hId = hObj.getString("id")
            val pId = hObj.getString("playerId")
            val pName = hObj.getString("playerName")
            val fClubId = hObj.getString("fromClubId")
            val fClubName = hObj.getString("fromClubName")
            val tClubId = hObj.getString("toClubId")
            val tClubName = hObj.getString("toClubName")
            val fee = hObj.optLong("fee", 0L)
            val typeStr = hObj.optString("type", "PERMANENT")
            val type = try { com.example.domain.transfer.TransferType.valueOf(typeStr) } catch (_: Exception) { com.example.domain.transfer.TransferType.PERMANENT }
            val date = hObj.optString("date", "2026-08-08")
            val seasonYear = hObj.optInt("seasonYear", 2026)
            val details = hObj.optString("details", "")

            historyList.add(
                com.example.domain.transfer.TransferHistoryRecord(
                    id = hId,
                    playerId = pId,
                    playerName = pName,
                    fromClubId = fClubId,
                    fromClubName = fClubName,
                    toClubId = tClubId,
                    toClubName = tClubName,
                    fee = fee,
                    type = type,
                    date = date,
                    seasonYear = seasonYear,
                    details = details
                )
            )
        }

        // Scout Missions
        val scoutMissionsList = mutableListOf<com.example.domain.scouting.ScoutAssignment>()
        val smArr = json.optJSONArray("scoutMissions") ?: JSONArray()
        for (i in 0 until smArr.length()) {
            val mObj = smArr.getJSONObject(i)
            val focusStr = if (mObj.has("focusCategory") && !mObj.isNull("focusCategory")) mObj.getString("focusCategory") else null
            val focus = if (!focusStr.isNullOrBlank()) {
                try { com.example.data.model.PositionCategory.valueOf(focusStr) } catch (_: Exception) { null }
            } else null
            val dpArr = mObj.optJSONArray("discoveredPlayerIds") ?: JSONArray()
            val dpList = mutableListOf<String>()
            for (j in 0 until dpArr.length()) {
                dpList.add(dpArr.getString(j))
            }

            scoutMissionsList.add(
                com.example.domain.scouting.ScoutAssignment(
                    id = mObj.getString("id"),
                    scoutName = mObj.optString("scoutName", "Chief Scout"),
                    regionId = mObj.getString("regionId"),
                    regionName = mObj.optString("regionName", ""),
                    focusCategory = focus,
                    durationWeeks = mObj.optInt("durationWeeks", 4),
                    startMatchday = mObj.optInt("startMatchday", 1),
                    completedMatchday = mObj.optInt("completedMatchday", 5),
                    startDate = mObj.optString("startDate", "2026-08-08"),
                    isCompleted = mObj.optBoolean("isCompleted", false),
                    discoveredPlayerIds = dpList,
                    summaryReport = mObj.optString("summaryReport", "")
                )
            )
        }

        // AI Decision Logs
        val aiDecisionsList = mutableListOf<com.example.domain.ai.AiTransferDecision>()
        val aiArr = json.optJSONArray("aiDecisionLogs") ?: JSONArray()
        for (i in 0 until aiArr.length()) {
            val dObj = aiArr.getJSONObject(i)
            val actionStr = dObj.optString("actionType", "RENEW_CONTRACT")
            val action = try { com.example.domain.ai.AiActionType.valueOf(actionStr) } catch (_: Exception) { com.example.domain.ai.AiActionType.RENEW_CONTRACT }

            aiDecisionsList.add(
                com.example.domain.ai.AiTransferDecision(
                    id = dObj.getString("id"),
                    matchday = dObj.optInt("matchday", 1),
                    date = dObj.optString("date", "2026-08-08"),
                    clubId = dObj.getString("clubId"),
                    clubName = dObj.getString("clubName"),
                    actionType = action,
                    targetPlayerId = dObj.getString("targetPlayerId"),
                    targetPlayerName = dObj.getString("targetPlayerName"),
                    financialTerms = dObj.optString("financialTerms", ""),
                    decisionReason = dObj.optString("decisionReason", "")
                )
            )
        }

        // All-Time Records
        val recordsList = mutableListOf<com.example.domain.history.AllTimeRecord>()
        val recArr = json.optJSONArray("allTimeRecords") ?: JSONArray()
        for (r in 0 until recArr.length()) {
            val rObj = recArr.getJSONObject(r)
            val catStr = rObj.optString("category", "MOST_GOALS_CAREER")
            val cat = try { com.example.domain.history.RecordCategory.valueOf(catStr) } catch (_: Exception) { com.example.domain.history.RecordCategory.MOST_GOALS_CAREER }
            recordsList.add(
                com.example.domain.history.AllTimeRecord(
                    id = rObj.optString("id", "rec_$r"),
                    category = cat,
                    title = rObj.optString("title", ""),
                    holderName = rObj.optString("holderName", ""),
                    secondaryInfo = rObj.optString("secondaryInfo", ""),
                    valueFormatted = rObj.optString("valueFormatted", ""),
                    seasonYear = rObj.optInt("seasonYear", 2026),
                    dateRecorded = rObj.optString("dateRecorded", "")
                )
            )
        }

        // Award Ceremonies
        val ceremoniesList = mutableListOf<com.example.domain.history.AwardCeremonyData>()
        val cerArr = json.optJSONArray("awardCeremonies") ?: JSONArray()
        for (c in 0 until cerArr.length()) {
            val cObj = cerArr.getJSONObject(c)
            val winObj = cObj.optJSONObject("winner")
            if (winObj != null) {
                val winner = com.example.domain.history.AwardNominee(
                    playerId = winObj.optString("playerId", ""),
                    playerName = winObj.optString("playerName", ""),
                    clubName = winObj.optString("clubName", ""),
                    position = winObj.optString("position", ""),
                    headlineStat = winObj.optString("headlineStat", ""),
                    rating = winObj.optDouble("rating", 7.0).toFloat(),
                    votesOrPoints = winObj.optInt("votesOrPoints", 0)
                )
                val ruList = mutableListOf<com.example.domain.history.AwardNominee>()
                val ruArr = cObj.optJSONArray("runnersUp") ?: JSONArray()
                for (ru in 0 until ruArr.length()) {
                    val ruObj = ruArr.getJSONObject(ru)
                    ruList.add(
                        com.example.domain.history.AwardNominee(
                            playerId = ruObj.optString("playerId", ""),
                            playerName = ruObj.optString("playerName", ""),
                            clubName = ruObj.optString("clubName", ""),
                            position = ruObj.optString("position", ""),
                            headlineStat = ruObj.optString("headlineStat", ""),
                            rating = ruObj.optDouble("rating", 7.0).toFloat(),
                            votesOrPoints = ruObj.optInt("votesOrPoints", 0)
                        )
                    )
                }
                ceremoniesList.add(
                    com.example.domain.history.AwardCeremonyData(
                        awardTitle = cObj.optString("awardTitle", ""),
                        seasonYear = cObj.optInt("seasonYear", 2026),
                        competitionName = cObj.optString("competitionName", ""),
                        description = cObj.optString("description", ""),
                        winner = winner,
                        runnersUp = ruList
                    )
                )
            }
        }

        // World Events
        val eventsList = mutableListOf<WorldEvent>()
        val evtsArr = json.optJSONArray("worldEvents") ?: JSONArray()
        for (i in 0 until evtsArr.length()) {
            val eObj = evtsArr.getJSONObject(i)
            val typeStr = eObj.optString("type", "MATCH_RESULT")
            val type = try { WorldEventType.valueOf(typeStr) } catch (_: Exception) { WorldEventType.MATCH_RESULT }
            val catStr = eObj.optString("category", "ALL")
            val cat = try { NewsCategory.valueOf(catStr) } catch (_: Exception) { NewsCategory.ALL }

            eventsList.add(
                WorldEvent(
                    id = eObj.optString("id", "evt_$i"),
                    date = eObj.optString("date", calendarDate),
                    seasonYear = eObj.optInt("seasonYear", seasonYear),
                    matchday = eObj.optInt("matchday", currentMatchday),
                    type = type,
                    category = cat,
                    headline = eObj.optString("headline", ""),
                    body = eObj.optString("body", ""),
                    primaryClubId = if (eObj.has("primaryClubId")) eObj.getString("primaryClubId") else null,
                    secondaryClubId = if (eObj.has("secondaryClubId")) eObj.getString("secondaryClubId") else null,
                    playerId = if (eObj.has("playerId")) eObj.getString("playerId") else null,
                    importance = eObj.optInt("importance", 1),
                    isRead = eObj.optBoolean("isRead", false)
                )
            )
        }

        // Active Promises
        val promisesList = mutableListOf<PlayerPromise>()
        val promArr = json.optJSONArray("activePromises") ?: JSONArray()
        for (i in 0 until promArr.length()) {
            val pObj = promArr.getJSONObject(i)
            val typeStr = pObj.optString("type", "MORE_PLAYING_TIME")
            val type = try { PromiseType.valueOf(typeStr) } catch (_: Exception) { PromiseType.MORE_PLAYING_TIME }
            val statStr = pObj.optString("status", "ACTIVE")
            val status = try { PromiseStatus.valueOf(statStr) } catch (_: Exception) { PromiseStatus.ACTIVE }

            promisesList.add(
                PlayerPromise(
                    id = pObj.optString("id", "prom_$i"),
                    playerId = pObj.optString("playerId", ""),
                    playerName = pObj.optString("playerName", ""),
                    type = type,
                    description = pObj.optString("description", ""),
                    createdMatchday = pObj.optInt("createdMatchday", 1),
                    deadlineMatchday = pObj.optInt("deadlineMatchday", 5),
                    targetCount = pObj.optInt("targetCount", 0),
                    currentCount = pObj.optInt("currentCount", 0),
                    status = status
                )
            )
        }

        // Pending Player Requests
        val requestsList = mutableListOf<PlayerRequest>()
        val reqsArr = json.optJSONArray("pendingPlayerRequests") ?: JSONArray()
        for (i in 0 until reqsArr.length()) {
            val rObj = reqsArr.getJSONObject(i)
            val optsList = mutableListOf<ManagerResponseOption>()
            val optsArr = rObj.optJSONArray("availableResponses") ?: JSONArray()
            for (j in 0 until optsArr.length()) {
                val oObj = optsArr.getJSONObject(j)
                val cpObj = oObj.optJSONObject("createdPromise")
                val createdPromise = if (cpObj != null) {
                    val pTypeStr = cpObj.optString("type", "MORE_PLAYING_TIME")
                    val pType = try { PromiseType.valueOf(pTypeStr) } catch (_: Exception) { PromiseType.MORE_PLAYING_TIME }
                    val pStatStr = cpObj.optString("status", "ACTIVE")
                    val pStatus = try { PromiseStatus.valueOf(pStatStr) } catch (_: Exception) { PromiseStatus.ACTIVE }
                    PlayerPromise(
                        id = cpObj.optString("id", ""),
                        playerId = cpObj.optString("playerId", ""),
                        playerName = cpObj.optString("playerName", ""),
                        type = pType,
                        description = cpObj.optString("description", ""),
                        createdMatchday = cpObj.optInt("createdMatchday", 1),
                        deadlineMatchday = cpObj.optInt("deadlineMatchday", 5),
                        targetCount = cpObj.optInt("targetCount", 0),
                        currentCount = cpObj.optInt("currentCount", 0),
                        status = pStatus
                    )
                } else null

                optsList.add(
                    ManagerResponseOption(
                        id = oObj.optString("id", ""),
                        text = oObj.optString("text", ""),
                        outcomeDescription = oObj.optString("outcomeDescription", ""),
                        immediateMoraleDelta = oObj.optInt("immediateMoraleDelta", 0),
                        createdPromise = createdPromise
                    )
                )
            }

            requestsList.add(
                PlayerRequest(
                    id = rObj.optString("id", ""),
                    playerId = rObj.optString("playerId", ""),
                    playerName = rObj.optString("playerName", ""),
                    playerPosition = rObj.optString("playerPosition", ""),
                    playerOverall = rObj.optInt("playerOverall", 70),
                    subject = rObj.optString("subject", ""),
                    message = rObj.optString("message", ""),
                    urgencyLevel = rObj.optInt("urgencyLevel", 1),
                    availableResponses = optsList
                )
            )
        }

        // Fan Sentiments
        val fanMap = mutableMapOf<String, FanSentiment>()
        val fanObj = json.optJSONObject("clubFanSentiments")
        if (fanObj != null) {
            val keys = fanObj.keys()
            while (keys.hasNext()) {
                val cId = keys.next()
                val fsObj = fanObj.getJSONObject(cId)
                val quotesList = mutableListOf<String>()
                val qArr = fsObj.optJSONArray("keyFanQuotes") ?: JSONArray()
                for (q in 0 until qArr.length()) {
                    quotesList.add(qArr.getString(q))
                }

                fanMap[cId] = FanSentiment(
                    clubId = cId,
                    approvalRating = fsObj.optInt("approvalRating", 75),
                    sentimentLabel = fsObj.optString("sentimentLabel", "Delighted"),
                    boardConfidence = fsObj.optInt("boardConfidence", 80),
                    expectationsSummary = fsObj.optString("expectationsSummary", ""),
                    keyFanQuotes = quotesList,
                    recentMatchReaction = if (fsObj.has("recentMatchReaction")) fsObj.getString("recentMatchReaction") else null
                )
            }
        }

        // Club Rivalries
        val rivalriesList = mutableListOf<ClubRivalry>()
        val rivsArr = json.optJSONArray("clubRivalries") ?: JSONArray()
        for (i in 0 until rivsArr.length()) {
            val rivObj = rivsArr.getJSONObject(i)
            rivalriesList.add(
                ClubRivalry(
                    clubId1 = rivObj.optString("clubId1", ""),
                    clubId2 = rivObj.optString("clubId2", ""),
                    rivalryName = rivObj.optString("rivalryName", ""),
                    derbyName = rivObj.optString("derbyName", ""),
                    intensity = rivObj.optInt("intensity", 8)
                )
            )
        }

        // Processed Event IDs
        val procEventsList = mutableListOf<String>()
        val peArr = json.optJSONArray("processedEventIds") ?: JSONArray()
        for (i in 0 until peArr.length()) {
            procEventsList.add(peArr.getString(i))
        }

        // Active Loans
        val loansList = mutableListOf<com.example.domain.loan.LoanAgreement>()
        val lArr = json.optJSONArray("activeLoans") ?: JSONArray()
        for (i in 0 until lArr.length()) {
            val lObj = lArr.getJSONObject(i)
            val posStr = lObj.optString("playerPosition", "CM")
            val pos = try { Position.valueOf(posStr) } catch (_: Exception) { Position.CM }
            val durStr = lObj.optString("durationType", "FULL_SEASON")
            val durType = try { com.example.domain.loan.LoanDurationType.valueOf(durStr) } catch (_: Exception) { com.example.domain.loan.LoanDurationType.FULL_SEASON }
            val potStr = lObj.optString("purchaseOptionType", "NONE")
            val poType = try { com.example.domain.loan.PurchaseOptionType.valueOf(potStr) } catch (_: Exception) { com.example.domain.loan.PurchaseOptionType.NONE }
            val statStr = lObj.optString("status", "ACTIVE")
            val status = try { com.example.domain.loan.LoanStatus.valueOf(statStr) } catch (_: Exception) { com.example.domain.loan.LoanStatus.ACTIVE }

            val notesList = mutableListOf<String>()
            val nArr = lObj.optJSONArray("developmentNotes") ?: JSONArray()
            for (j in 0 until nArr.length()) {
                notesList.add(nArr.getString(j))
            }

            loansList.add(
                com.example.domain.loan.LoanAgreement(
                    id = lObj.optString("id", "loan_${i}"),
                    playerId = lObj.optString("playerId", ""),
                    playerName = lObj.optString("playerName", ""),
                    playerPosition = pos,
                    playerAge = lObj.optInt("playerAge", 20),
                    parentClubId = lObj.optString("parentClubId", ""),
                    parentClubName = lObj.optString("parentClubName", ""),
                    borrowingClubId = lObj.optString("borrowingClubId", ""),
                    borrowingClubName = lObj.optString("borrowingClubName", ""),
                    startDate = lObj.optString("startDate", "2026-08-08"),
                    endDate = lObj.optString("endDate", "2027-05-31"),
                    seasonYear = lObj.optInt("seasonYear", seasonYear),
                    durationType = durType,
                    durationMonths = lObj.optInt("durationMonths", 12),
                    upfrontFee = lObj.optLong("upfrontFee", 0L),
                    wageContributionPercent = lObj.optInt("wageContributionPercent", 100),
                    canRecallEarly = lObj.optBoolean("canRecallEarly", true),
                    canBeExtended = lObj.optBoolean("canBeExtended", true),
                    purchaseOptionType = poType,
                    purchaseOptionPrice = lObj.optLong("purchaseOptionPrice", 0L),
                    status = status,
                    appearancesOnLoan = lObj.optInt("appearancesOnLoan", 0),
                    startsOnLoan = lObj.optInt("startsOnLoan", 0),
                    minutesOnLoan = lObj.optInt("minutesOnLoan", 0),
                    goalsOnLoan = lObj.optInt("goalsOnLoan", 0),
                    assistsOnLoan = lObj.optInt("assistsOnLoan", 0),
                    cleanSheetsOnLoan = lObj.optInt("cleanSheetsOnLoan", 0),
                    averageRatingOnLoan = lObj.optDouble("averageRatingOnLoan", 7.0).toFloat(),
                    initialCa = lObj.optInt("initialCa", 70),
                    currentCa = lObj.optInt("currentCa", 70),
                    pa = lObj.optInt("pa", 80),
                    developmentNotes = notesList
                )
            )
        }

        val candidatesList = mutableListOf<com.example.domain.staff.StaffMember>()
        val cArr = json.optJSONArray("staffCandidates")
        if (cArr != null && cArr.length() > 0) {
            for (i in 0 until cArr.length()) {
                candidatesList.add(deserializeStaffMember(cArr.getJSONObject(i)))
            }
        } else {
            candidatesList.addAll(com.example.domain.staff.StaffGenerator.generateCandidatePool(25))
        }

        val boardReqList = mutableListOf<com.example.domain.staff.BoardStaffRequest>()
        val bArr = json.optJSONArray("pendingBoardRequests")
        if (bArr != null) {
            for (i in 0 until bArr.length()) {
                boardReqList.add(deserializeBoardStaffRequest(bArr.getJSONObject(i)))
            }
        }

        val interactionsList = mutableListOf<com.example.domain.staff.StaffInteraction>()
        val iArr = json.optJSONArray("staffInteractions")
        if (iArr != null) {
            for (i in 0 until iArr.length()) {
                interactionsList.add(deserializeStaffInteraction(iArr.getJSONObject(i)))
            }
        }

        val relsMap = mutableMapOf<String, com.example.data.model.PlayerRelationship>()
        val relsObj = json.optJSONObject("playerRelationships")
        if (relsObj != null) {
            val keys = relsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val rObj = relsObj.getJSONObject(k)
                relsMap[k] = com.example.data.model.PlayerRelationship(
                    playerId = rObj.optString("playerId", k),
                    trustScore = rObj.optInt("trustScore", 75),
                    relationshipLevel = rObj.optInt("relationshipLevel", 75),
                    morale = rObj.optInt("morale", 75),
                    confidence = rObj.optInt("confidence", 75),
                    loyalty = rObj.optInt("loyalty", 70),
                    contractSatisfaction = rObj.optInt("contractSatisfaction", 75),
                    transferRequestActive = rObj.optBoolean("transferRequestActive", false),
                    brokenPromisesCount = rObj.optInt("brokenPromisesCount", 0),
                    fulfilledPromisesCount = rObj.optInt("fulfilledPromisesCount", 0),
                    lastInteractionMatchday = rObj.optInt("lastInteractionMatchday", 0),
                    sentimentSummary = rObj.optString("sentimentSummary", "Content with managerial direction")
                )
            }
        }

        val histList = mutableListOf<com.example.data.model.PlayerInteractionRecord>()
        val interactionHistArr = json.optJSONArray("playerInteractionHistory")
        if (interactionHistArr != null) {
            for (i in 0 until interactionHistArr.length()) {
                val h = interactionHistArr.getJSONObject(i)
                histList.add(
                    com.example.data.model.PlayerInteractionRecord(
                        id = h.optString("id", "rec_$i"),
                        playerId = h.optString("playerId", ""),
                        playerName = h.optString("playerName", ""),
                        matchday = h.optInt("matchday", 1),
                        seasonYear = h.optInt("seasonYear", 2026),
                        topicTitle = h.optString("topicTitle", ""),
                        managerChoiceText = h.optString("managerChoiceText", ""),
                        playerResponseText = h.optString("playerResponseText", ""),
                        outcomeSummary = h.optString("outcomeSummary", ""),
                        relationshipDelta = h.optInt("relationshipDelta", 0),
                        moraleDelta = h.optInt("moraleDelta", 0)
                    )
                )
            }
        }

        return GameState(
            version = version,
            seasonYear = seasonYear,
            currentMatchday = currentMatchday,
            userClubId = userClubId,
            clubs = clubs,
            fixtures = fixtures,
            activeMatchResult = null,
            calendarDate = calendarDate,
            processedTransitionSeasons = ptsList,
            selectedChallenge = selectedChallenge,
            shortlistedPlayerIds = shortlist,
            scoutReports = scoutMap,
            activeNegotiations = negotiationsList,
            transferHistory = historyList,
            scoutMissions = scoutMissionsList,
            revealedTalentPlayerIds = revealedTalentsList,
            aiDecisionLogs = aiDecisionsList,
            allTimeRecords = recordsList,
            awardCeremonies = ceremoniesList,
            worldEvents = eventsList,
            activePromises = promisesList,
            pendingPlayerRequests = requestsList,
            clubFanSentiments = fanMap,
            clubRivalries = rivalriesList,
            processedEventIds = procEventsList,
            activeLoans = loansList,
            staffCandidates = candidatesList,
            pendingBoardRequests = boardReqList,
            staffInteractions = interactionsList,
            playerRelationships = relsMap,
            playerInteractionHistory = histList
        )
    }

    private fun serializeStaffMember(st: com.example.domain.staff.StaffMember): JSONObject {
        val stObj = JSONObject()
        stObj.put("id", st.id)
        stObj.put("name", st.name)
        stObj.put("age", st.age)
        stObj.put("nationality", st.nationality)
        stObj.put("position", st.position.name)
        stObj.put("personality", st.personality.name)
        stObj.put("reputation", st.reputation)
        stObj.put("weeklySalary", st.weeklySalary)
        stObj.put("contractExpiryYear", st.contractExpiryYear)
        stObj.put("currentAbility", st.currentAbility)
        stObj.put("potentialAbility", st.potentialAbility)
        stObj.put("relationshipWithManager", st.relationshipWithManager)
        val attrObj = JSONObject()
        st.attributes.forEach { (k, v) -> attrObj.put(k, v) }
        stObj.put("attributes", attrObj)
        val histArr = JSONArray()
        for (h in st.employmentHistory) {
            val hObj = JSONObject()
            hObj.put("clubName", h.clubName)
            hObj.put("positionTitle", h.positionTitle)
            hObj.put("startYear", h.startYear)
            if (h.endYear != null) hObj.put("endYear", h.endYear)
            hObj.put("achievements", h.achievements)
            histArr.put(hObj)
        }
        stObj.put("employmentHistory", histArr)
        return stObj
    }

    private fun deserializeStaffMember(stObj: JSONObject): com.example.domain.staff.StaffMember {
        val posStr = stObj.optString("position", "ASSISTANT_MANAGER")
        val pos = try { com.example.domain.staff.StaffPosition.valueOf(posStr) } catch (_: Exception) { com.example.domain.staff.StaffPosition.ASSISTANT_MANAGER }
        val persStr = stObj.optString("personality", "BALANCED_PERSONALITY")
        val pers = try { com.example.data.model.Personality.valueOf(persStr) } catch (_: Exception) { com.example.data.model.Personality.BALANCED_PERSONALITY }

        val attrMap = mutableMapOf<String, Int>()
        val attrObj = stObj.optJSONObject("attributes")
        if (attrObj != null) {
            for (key in attrObj.keys()) {
                attrMap[key] = attrObj.optInt(key, 10).coerceIn(0, 20)
            }
        }
        pos.attributeNames.forEach { attrName ->
            if (!attrMap.containsKey(attrName)) {
                attrMap[attrName] = 12
            }
        }

        val historyList = mutableListOf<com.example.domain.staff.StaffEmploymentRecord>()
        val hArr = stObj.optJSONArray("employmentHistory") ?: JSONArray()
        for (i in 0 until hArr.length()) {
            val hObj = hArr.getJSONObject(i)
            historyList.add(
                com.example.domain.staff.StaffEmploymentRecord(
                    clubName = hObj.optString("clubName", "Club"),
                    positionTitle = hObj.optString("positionTitle", pos.title),
                    startYear = hObj.optInt("startYear", 2024),
                    endYear = if (hObj.has("endYear") && !hObj.isNull("endYear")) hObj.getInt("endYear") else null,
                    achievements = hObj.optString("achievements", "")
                )
            )
        }

        val fullName = if (stObj.has("name")) {
            stObj.getString("name")
        } else {
            "${stObj.optString("firstName", "John")} ${stObj.optString("lastName", "Doe")}"
        }

        return com.example.domain.staff.StaffMember(
            id = stObj.optString("id", "stf_${System.currentTimeMillis()}"),
            name = fullName,
            age = stObj.optInt("age", 45),
            nationality = stObj.optString("nationality", "English"),
            position = pos,
            attributes = attrMap,
            personality = pers,
            reputation = stObj.optInt("reputation", 65),
            weeklySalary = stObj.optLong("weeklySalary", 3500L),
            contractExpiryYear = stObj.optInt("contractExpiryYear", 2028),
            currentAbility = stObj.optInt("currentAbility", 120),
            potentialAbility = stObj.optInt("potentialAbility", 130),
            relationshipWithManager = stObj.optInt("relationshipWithManager", stObj.optInt("managerRelationship", 70)),
            employmentHistory = historyList
        )
    }

    private fun serializeBoardStaffRequest(req: com.example.domain.staff.BoardStaffRequest): JSONObject {
        val rObj = JSONObject()
        rObj.put("id", req.id)
        rObj.put("requestType", req.requestType.name)
        rObj.put("targetStaffMember", serializeStaffMember(req.targetStaffMember))
        rObj.put("proposedSalary", req.proposedSalary)
        rObj.put("proposedContractYears", req.proposedContractYears)
        rObj.put("requestedMatchday", req.requestedMatchday)
        rObj.put("dateSubmitted", req.dateSubmitted)
        rObj.put("isProcessed", req.isProcessed)
        if (req.result != null) {
            val resObj = JSONObject()
            resObj.put("isApproved", req.result.isApproved)
            resObj.put("decisionTitle", req.result.decisionTitle)
            resObj.put("explanation", req.result.explanation)
            resObj.put("financialImpact", req.result.financialImpact)
            resObj.put("projectedWeeklySpend", req.result.projectedWeeklySpend)
            resObj.put("boardSatisfactionDelta", req.result.boardSatisfactionDelta)
            rObj.put("result", resObj)
        }
        return rObj
    }

    private fun deserializeBoardStaffRequest(rObj: JSONObject): com.example.domain.staff.BoardStaffRequest {
        val candidate = deserializeStaffMember(rObj.getJSONObject("targetStaffMember"))
        val resObj = rObj.optJSONObject("result")
        val result = if (resObj != null) {
            com.example.domain.staff.BoardApprovalResult(
                isApproved = resObj.optBoolean("isApproved", false),
                decisionTitle = resObj.optString("decisionTitle", "Board Decision"),
                explanation = resObj.optString("explanation", ""),
                financialImpact = resObj.optLong("financialImpact", 0L),
                projectedWeeklySpend = resObj.optLong("projectedWeeklySpend", 0L),
                boardSatisfactionDelta = resObj.optInt("boardSatisfactionDelta", 0)
            )
        } else null
        val typeStr = rObj.optString("requestType", "HIRE")
        val type = try { com.example.domain.staff.BoardStaffRequestType.valueOf(typeStr) } catch (_: Exception) { com.example.domain.staff.BoardStaffRequestType.HIRE }
        return com.example.domain.staff.BoardStaffRequest(
            id = rObj.optString("id", "req_1"),
            requestType = type,
            targetStaffMember = candidate,
            proposedSalary = rObj.optLong("proposedSalary", 5000L),
            proposedContractYears = rObj.optInt("proposedContractYears", 2),
            requestedMatchday = rObj.optInt("requestedMatchday", 1),
            dateSubmitted = rObj.optString("dateSubmitted", "2026-08-08"),
            isProcessed = rObj.optBoolean("isProcessed", false),
            result = result
        )
    }

    private fun serializeStaffInteraction(interaction: com.example.domain.staff.StaffInteraction): JSONObject {
        val iObj = JSONObject()
        iObj.put("id", interaction.id)
        iObj.put("staffId", interaction.staffId)
        iObj.put("staffName", interaction.staffName)
        iObj.put("staffPosition", interaction.staffPosition.name)
        iObj.put("type", interaction.type.name)
        iObj.put("subject", interaction.subject)
        iObj.put("message", interaction.message)
        iObj.put("matchday", interaction.matchday)
        iObj.put("date", interaction.date)
        if (interaction.selectedOptionId != null) iObj.put("selectedOptionId", interaction.selectedOptionId)
        iObj.put("isResolved", interaction.isResolved)

        val optArr = JSONArray()
        for (opt in interaction.options) {
            val oObj = JSONObject()
            oObj.put("id", opt.id)
            oObj.put("label", opt.label)
            oObj.put("description", opt.description)
            oObj.put("effectDescription", opt.effectDescription)
            oObj.put("financialCost", opt.financialCost)
            optArr.put(oObj)
        }
        iObj.put("options", optArr)
        return iObj
    }

    private fun deserializeStaffInteraction(iObj: JSONObject): com.example.domain.staff.StaffInteraction {
        val posStr = iObj.optString("staffPosition", "ASSISTANT_MANAGER")
        val pos = try { com.example.domain.staff.StaffPosition.valueOf(posStr) } catch (_: Exception) { com.example.domain.staff.StaffPosition.ASSISTANT_MANAGER }
        val typeStr = iObj.optString("type", "TACTICAL_ADVICE")
        val type = try { com.example.domain.staff.StaffInteractionType.valueOf(typeStr) } catch (_: Exception) { com.example.domain.staff.StaffInteractionType.TACTICAL_ADVICE }

        val optList = mutableListOf<com.example.domain.staff.StaffInteractionOption>()
        val optArr = iObj.optJSONArray("options") ?: JSONArray()
        for (k in 0 until optArr.length()) {
            val oObj = optArr.getJSONObject(k)
            optList.add(
                com.example.domain.staff.StaffInteractionOption(
                    id = oObj.optString("id", "opt_$k"),
                    label = oObj.optString("label", ""),
                    description = oObj.optString("description", ""),
                    effectDescription = oObj.optString("effectDescription", ""),
                    financialCost = oObj.optLong("financialCost", 0L)
                )
            )
        }

        return com.example.domain.staff.StaffInteraction(
            id = iObj.optString("id", "inter_1"),
            staffId = iObj.optString("staffId", ""),
            staffName = iObj.optString("staffName", ""),
            staffPosition = pos,
            type = type,
            subject = iObj.optString("subject", ""),
            message = iObj.optString("message", iObj.optString("detail", "")),
            matchday = iObj.optInt("matchday", 1),
            date = iObj.optString("date", ""),
            options = optList,
            selectedOptionId = if (iObj.has("selectedOptionId") && !iObj.isNull("selectedOptionId")) iObj.getString("selectedOptionId") else null,
            isResolved = iObj.optBoolean("isResolved", false)
        )
    }
}
