package com.example.data.repository

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.data.model.MatchResult
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.repository.LocalSaveRepository
import com.example.domain.league.LeagueTableCalculator
import com.example.domain.season.SeasonManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameRepository(private val saveRepository: LocalSaveRepository) {

    private val _gameState = MutableStateFlow(saveRepository.loadGameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    fun updateLineup(newStarterIds: List<String>) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedClub = userClub.copy(startingLineupIds = newStarterIds)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)

        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun updateTactics(formation: Formation, mentality: Mentality) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedClub = userClub.copy(formation = formation, mentality = mentality)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)

        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun saveCustomFormation(customFormation: com.example.data.model.CustomFormation) {
        val current = _gameState.value
        val userClub = current.userClub
        val existingIndex = userClub.customFormations.indexOfFirst { it.id == customFormation.id }
        val updatedList = if (existingIndex != -1) {
            userClub.customFormations.toMutableList().apply { set(existingIndex, customFormation) }
        } else {
            userClub.customFormations + customFormation
        }
        val updatedClub = userClub.copy(
            customFormations = updatedList,
            activeCustomFormationId = customFormation.id
        )
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun deleteCustomFormation(formationId: String) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedList = userClub.customFormations.filterNot { it.id == formationId }
        val newActiveId = if (userClub.activeCustomFormationId == formationId) null else userClub.activeCustomFormationId
        val updatedClub = userClub.copy(
            customFormations = updatedList,
            activeCustomFormationId = newActiveId
        )
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun setActiveCustomFormation(formationId: String?) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedClub = userClub.copy(activeCustomFormationId = formationId)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun updateTeamTactics(tactics: com.example.domain.tactics.TeamTactics) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedClub = userClub.copy(tactics = tactics)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)

        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun updateCaptain(captainPlayerId: String) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedClub = userClub.copy(captainPlayerId = captainPlayerId)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)

        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun updateSubstitutes(substituteIds: List<String>) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedClub = userClub.copy(substituteIds = substituteIds)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)

        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun updateTeamTraining(intensity: String, focus: String) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedClub = userClub.copy(teamTrainingIntensity = intensity, teamTrainingFocus = focus)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)

        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun updatePlayerRoleAndTraining(
        playerId: String,
        role: String,
        trainingFocus: String,
        trainingIntensity: String
    ) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedSquad = userClub.squad.map { player ->
            if (player.id == playerId) {
                player.copy(
                    role = role,
                    trainingFocus = trainingFocus,
                    trainingIntensity = trainingIntensity
                )
            } else {
                player
            }
        }
        val updatedClub = userClub.copy(squad = updatedSquad)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)

        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun updatePlayerTreatment(playerId: String, treatment: com.example.domain.medical.TreatmentType) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedSquad = userClub.squad.map { player ->
            if (player.id == playerId) {
                com.example.domain.medical.MedicalRecoveryEngine.setTreatmentPlan(player, treatment)
            } else {
                player
            }
        }
        val updatedClub = userClub.copy(squad = updatedSquad)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun togglePlayerCautiousReturn(playerId: String, enabled: Boolean) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedSquad = userClub.squad.map { player ->
            if (player.id == playerId) {
                com.example.domain.medical.MedicalRecoveryEngine.toggleCautiousReturn(player, enabled)
            } else {
                player
            }
        }
        val updatedClub = userClub.copy(squad = updatedSquad)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun addPlayerToUserSquad(player: Player) {
        val current = _gameState.value
        val userClub = current.userClub
        if (userClub.squad.any { it.id == player.id }) return
        val updatedSquad = userClub.squad + player
        val updatedClub = userClub.copy(squad = updatedSquad)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun removePlayerFromUserSquad(playerId: String) {
        val current = _gameState.value
        val userClub = current.userClub
        val updatedSquad = userClub.squad.filter { it.id != playerId }
        val updatedStarters = userClub.startingLineupIds.filter { it != playerId }
        val updatedSubs = userClub.substituteIds.filter { it != playerId }
        val updatedClub = userClub.copy(
            squad = updatedSquad,
            startingLineupIds = updatedStarters,
            substituteIds = updatedSubs
        )
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun simulateUserMatch(seed: Long? = null): MatchResult {
        val current = _gameState.value
        val matchResult = SeasonManager.simulateUserMatch(current, seed)
        // Store in state as active match result
        val newState = current.copy(activeMatchResult = matchResult)
        _gameState.value = newState
        return matchResult
    }

    fun createLiveMatchSession(seed: Long? = null): com.example.domain.match.LiveMatchSession {
        val current = _gameState.value
        val fixture = current.nextUserFixture
            ?: throw IllegalStateException("No scheduled fixture found for matchday ${current.currentMatchday}")

        val homeClub = current.clubs.first { it.id == fixture.homeClubId }
        val awayClub = current.clubs.first { it.id == fixture.awayClubId }

        val homeStarters = if (homeClub.isUserControlled) homeClub.starters else SeasonManager.ensureCpuStarters(homeClub)
        val awayStarters = if (awayClub.isUserControlled) awayClub.starters else SeasonManager.ensureCpuStarters(awayClub)

        val engine = com.example.domain.match.MatchEngine(seed)
        return engine.createLiveSession(
            fixtureId = fixture.id,
            homeClub = homeClub,
            homeStarters = homeStarters,
            awayClub = awayClub,
            awayStarters = awayStarters
        )
    }

    fun commitMatchResult(
        result: MatchResult,
        worldDatabase: com.example.world.model.WorldDatabase? = null,
        cpuSeed: Long? = null
    ): MatchdayCommitResult {
        val current = _gameState.value
        var advancedState = SeasonManager.commitMatchdayResults(current, result, cpuSeed)

        var newlyCompleted = emptyList<com.example.domain.scouting.ScoutAssignment>()
        var aiDecisions = emptyList<com.example.domain.ai.AiTransferDecision>()
        var notification: String? = null
        var activeWorldDb = worldDatabase ?: com.example.world.model.WorldDatabase(
            countries = emptyMap(),
            nationalities = emptyMap(),
            competitions = emptyMap(),
            clubs = emptyMap(),
            managers = emptyMap(),
            players = emptyMap()
        )

        if (worldDatabase != null) {
            // 1. Process active regional scouting missions
            val scoutResult = com.example.domain.scouting.RegionalScoutingEngine.processMatchdayScoutMissions(
                missions = advancedState.scoutMissions,
                currentMatchday = advancedState.currentMatchday,
                currentDate = advancedState.calendarDate,
                userClub = advancedState.userClub,
                worldDatabase = activeWorldDb,
                existingScoutReports = advancedState.scoutReports,
                seed = cpuSeed
            )
            newlyCompleted = scoutResult.newlyCompletedMissions
            activeWorldDb = scoutResult.updatedWorldDatabase

            advancedState = advancedState.copy(
                scoutMissions = scoutResult.updatedMissions,
                scoutReports = scoutResult.newScoutReports
            )

            // 2. Process AI club transfer director activity (squad assessment, recruitment, bids, renewals)
            val aiResult = com.example.domain.ai.AiTransferDirectorEngine.processMatchdayTransferActivity(
                gameState = advancedState,
                worldDatabase = activeWorldDb,
                seed = cpuSeed
            )
            aiDecisions = aiResult.recordedDecisions
            notification = aiResult.userCompetingBidNotification ?: scoutResult.summaryNotification
            activeWorldDb = aiResult.updatedWorldDatabase

            val mergedLogs = (aiResult.recordedDecisions + advancedState.aiDecisionLogs).take(60)
            advancedState = aiResult.updatedGameState.copy(
                aiDecisionLogs = mergedLogs
            )

            // 2b. Process Loan Development for players on loan
            val loanDevResult = com.example.domain.loan.LoanDevelopmentEngine.processLoanDevelopment(
                gameState = advancedState,
                worldDatabase = activeWorldDb,
                seed = cpuSeed
            )
            advancedState = loanDevResult.updatedGameState

            // 2c. Process AI Loan Market Activity
            val aiLoanResult = com.example.domain.loan.AiLoanDirectorEngine.processMatchdayAiLoans(
                gameState = advancedState,
                worldDatabase = activeWorldDb,
                seed = cpuSeed
            )
            advancedState = aiLoanResult.updatedGameState
            activeWorldDb = aiLoanResult.updatedWorldDatabase
            if (aiLoanResult.notification != null) {
                notification = aiLoanResult.notification
            }
        }

        // 3. Process promises and player requests
        val promiseResult = com.example.domain.morale.PlayerInteractionEngine.evaluatePromises(
            promises = advancedState.activePromises,
            club = advancedState.userClub,
            currentMatchday = advancedState.currentMatchday,
            currentRelationships = advancedState.playerRelationships
        )
        val newRequests = com.example.domain.morale.PlayerInteractionEngine.checkAndGeneratePlayerRequests(
            club = advancedState.userClub,
            currentMatchday = advancedState.currentMatchday,
            activePromises = promiseResult.updatedPromises,
            relationships = promiseResult.updatedRelationships,
            existingRequests = advancedState.pendingPlayerRequests,
            seed = cpuSeed
        )
        val combinedPromisesNotifs = promiseResult.notifications.joinToString(" • ")
        val finalNotif = if (combinedPromisesNotifs.isNotBlank()) {
            if (notification != null) "$notification | $combinedPromisesNotifs" else combinedPromisesNotifs
        } else notification

        advancedState = advancedState.copy(
            activePromises = promiseResult.updatedPromises,
            playerRelationships = promiseResult.updatedRelationships,
            pendingPlayerRequests = newRequests
        )

        _gameState.value = advancedState
        saveRepository.saveGameState(advancedState)
        return MatchdayCommitResult(
            updatedGameState = advancedState,
            updatedWorldDatabase = activeWorldDb,
            newlyCompletedMissions = newlyCompleted,
            aiDecisionsThisWeek = aiDecisions,
            userNotification = finalNotif
        )
    }

    fun getStandings(): List<LeagueStanding> {
        val state = _gameState.value
        return LeagueTableCalculator.calculateStandings(
            clubs = state.clubs,
            fixtures = state.fixtures,
            userClubId = state.userClubId
        )
    }

    fun hasSavedGame(): Boolean = saveRepository.hasSavedGame()

    fun initCareerWithWorldClub(
        worldClub: com.example.world.model.WorldClub,
        worldDatabase: com.example.world.model.WorldDatabase,
        challengeType: String
    ): GameState {
        val newState = saveRepository.initCareerWithWorldClub(worldClub, worldDatabase, challengeType)
        _gameState.value = newState
        return newState
    }

    fun transitionToNextSeason(
        worldDatabase: com.example.world.model.WorldDatabase,
        seed: Long? = null
    ): com.example.domain.lifecycle.SeasonTransitionResult {
        val current = _gameState.value
        val result = com.example.domain.lifecycle.PlayerLifecycleEngine.processSeasonTransition(
            gameState = current,
            worldDatabase = worldDatabase,
            seed = seed
        )
        _gameState.value = result.updatedGameState
        saveRepository.saveGameState(result.updatedGameState)
        return result
    }

    fun toggleShortlist(playerId: String): Boolean {
        val current = _gameState.value
        val currentList = current.shortlistedPlayerIds.toMutableList()
        val isNowShortlisted = if (currentList.contains(playerId)) {
            currentList.remove(playerId)
            false
        } else {
            currentList.add(playerId)
            true
        }
        val newState = current.copy(shortlistedPlayerIds = currentList)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
        return isNowShortlisted
    }

    fun scoutPlayer(
        player: com.example.data.model.Player,
        formation: com.example.data.model.Formation
    ): com.example.domain.scouting.ScoutingReport {
        val current = _gameState.value
        val isOwn = player.id in current.userClub.squad.map { it.id }
        val scoutingEffect = com.example.domain.staff.StaffEffectEngine.evaluateScoutingEffectiveness(current.userClub)
        val report = com.example.domain.scouting.ScoutingEngine.generateScoutingReport(
            player = player,
            userFormation = formation,
            currentCalendarDate = current.calendarDate,
            isOwnPlayer = isOwn,
            scoutingEffectiveness = scoutingEffect
        )
        val updatedReports = current.scoutReports.toMutableMap()
        updatedReports[player.id] = report
        val newState = current.copy(scoutReports = updatedReports)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
        return report
    }

    fun resetNewGame(): GameState {
        val newState = saveRepository.resetToNewGame()
        _gameState.value = newState
        return newState
    }

    // --- Transfer & Contract Negotiations ---

    fun submitClubBid(
        player: Player,
        fromClubId: String,
        fromClubName: String,
        offer: com.example.domain.transfer.ClubOfferTerms,
        type: com.example.domain.transfer.TransferType
    ): com.example.domain.transfer.TransferNegotiation {
        val current = _gameState.value
        val userClub = current.userClub
        val negotiationId = "neg_${java.util.UUID.randomUUID().toString().take(8)}"

        if (type == com.example.domain.transfer.TransferType.FREE_AGENT) {
            val neg = com.example.domain.transfer.TransferNegotiation(
                id = negotiationId,
                playerId = player.id,
                playerName = player.name,
                playerAge = player.age,
                playerPosition = player.position,
                fromClubId = "",
                fromClubName = "Free Agent",
                toClubId = userClub.id,
                toClubName = userClub.name,
                type = type,
                stage = com.example.domain.transfer.DealStage.OFFER_ACCEPTED,
                clubOffer = offer,
                statusMessage = "${player.name} is an unattached free agent. Ready to negotiate personal terms.",
                dateInitiated = current.calendarDate
            )
            val updated = current.copy(activeNegotiations = listOf(neg) + current.activeNegotiations.filter { it.playerId != player.id })
            _gameState.value = updated
            saveRepository.saveGameState(updated)
            return neg
        }

        val sellingClub = current.clubs.firstOrNull { it.id == fromClubId }
        val result = com.example.domain.transfer.TransferEvaluationEngine.evaluateClubOffer(
            player = player,
            offer = offer,
            type = type,
            sellingClub = sellingClub,
            buyingClub = userClub,
            currentSeasonYear = current.seasonYear
        )

        val stage = when (result.decision) {
            com.example.domain.transfer.OfferDecision.ACCEPT -> com.example.domain.transfer.DealStage.OFFER_ACCEPTED
            com.example.domain.transfer.OfferDecision.COUNTEROFFER -> com.example.domain.transfer.DealStage.OFFER_COUNTERED
            com.example.domain.transfer.OfferDecision.REJECT -> com.example.domain.transfer.DealStage.OFFER_REJECTED
        }

        val neg = com.example.domain.transfer.TransferNegotiation(
            id = negotiationId,
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = fromClubId,
            fromClubName = fromClubName,
            toClubId = userClub.id,
            toClubName = userClub.name,
            type = type,
            stage = stage,
            clubOffer = offer,
            clubCounterOffer = result.counterOffer,
            statusMessage = result.reason,
            dateInitiated = current.calendarDate
        )

        val updated = current.copy(activeNegotiations = listOf(neg) + current.activeNegotiations.filter { it.playerId != player.id })
        _gameState.value = updated
        saveRepository.saveGameState(updated)
        return neg
    }

    fun respondToClubCounter(negotiationId: String, accept: Boolean): com.example.domain.transfer.TransferNegotiation? {
        val current = _gameState.value
        val target = current.activeNegotiations.firstOrNull { it.id == negotiationId } ?: return null
        val counter = target.clubCounterOffer ?: return null

        val updatedNeg = if (accept) {
            target.copy(
                clubOffer = counter,
                stage = com.example.domain.transfer.DealStage.OFFER_ACCEPTED,
                statusMessage = "Accepted ${target.fromClubName}'s counter-offer. Next: negotiate personal terms with player."
            )
        } else {
            target.copy(
                stage = com.example.domain.transfer.DealStage.CANCELLED,
                statusMessage = "Rejected ${target.fromClubName}'s counter-offer. Deal cancelled.",
                dateResolved = current.calendarDate
            )
        }

        val updatedNegotiations = current.activeNegotiations.map { if (it.id == negotiationId) updatedNeg else it }
        val updatedState = current.copy(activeNegotiations = updatedNegotiations)
        _gameState.value = updatedState
        saveRepository.saveGameState(updatedState)
        return updatedNeg
    }

    fun submitPersonalTerms(
        negotiationId: String,
        terms: com.example.domain.transfer.PersonalTerms
    ): com.example.domain.transfer.TransferNegotiation? {
        val current = _gameState.value
        val target = current.activeNegotiations.firstOrNull { it.id == negotiationId } ?: return null
        val userClub = current.userClub
        val player = userClub.squad.find { it.id == target.playerId }
            ?: current.clubs.flatMap { it.squad }.find { it.id == target.playerId }
            ?: Player(
                id = target.playerId,
                name = target.playerName,
                age = target.playerAge,
                position = target.playerPosition,
                pace = 70, passing = 70, shooting = 70, defending = 70, stamina = 70, morale = 70
            )

        val result = com.example.domain.transfer.TransferEvaluationEngine.evaluatePersonalTerms(
            player = player,
            terms = terms,
            toClub = userClub,
            isRenewal = target.type == com.example.domain.transfer.TransferType.CONTRACT_RENEWAL
        )

        val stage = when (result.decision) {
            com.example.domain.transfer.OfferDecision.ACCEPT -> com.example.domain.transfer.DealStage.TERMS_ACCEPTED
            com.example.domain.transfer.OfferDecision.COUNTEROFFER -> com.example.domain.transfer.DealStage.TERMS_COUNTERED
            com.example.domain.transfer.OfferDecision.REJECT -> com.example.domain.transfer.DealStage.TERMS_REJECTED
        }

        val updatedNeg = target.copy(
            personalTerms = terms,
            playerCounterTerms = result.counterTerms,
            stage = stage,
            statusMessage = result.reason
        )

        val updatedNegotiations = current.activeNegotiations.map { if (it.id == negotiationId) updatedNeg else it }
        val updatedState = current.copy(activeNegotiations = updatedNegotiations)
        _gameState.value = updatedState
        saveRepository.saveGameState(updatedState)
        return updatedNeg
    }

    fun respondToPlayerCounter(negotiationId: String, accept: Boolean): com.example.domain.transfer.TransferNegotiation? {
        val current = _gameState.value
        val target = current.activeNegotiations.firstOrNull { it.id == negotiationId } ?: return null
        val counter = target.playerCounterTerms ?: return null

        val updatedNeg = if (accept) {
            target.copy(
                personalTerms = counter,
                stage = com.example.domain.transfer.DealStage.TERMS_ACCEPTED,
                statusMessage = "Agreed to ${target.playerName}'s contract demands. Deal ready to finalize!"
            )
        } else {
            target.copy(
                stage = com.example.domain.transfer.DealStage.CANCELLED,
                statusMessage = "Contract negotiations collapsed. Deal cancelled.",
                dateResolved = current.calendarDate
            )
        }

        val updatedNegotiations = current.activeNegotiations.map { if (it.id == negotiationId) updatedNeg else it }
        val updatedState = current.copy(activeNegotiations = updatedNegotiations)
        _gameState.value = updatedState
        saveRepository.saveGameState(updatedState)
        return updatedNeg
    }

    fun offerContractRenewal(
        player: Player,
        terms: com.example.domain.transfer.PersonalTerms
    ): com.example.domain.transfer.TransferNegotiation {
        val current = _gameState.value
        val userClub = current.userClub
        val negotiationId = "ren_${java.util.UUID.randomUUID().toString().take(8)}"

        val result = com.example.domain.transfer.TransferEvaluationEngine.evaluatePersonalTerms(
            player = player,
            terms = terms,
            toClub = userClub,
            isRenewal = true
        )

        val stage = when (result.decision) {
            com.example.domain.transfer.OfferDecision.ACCEPT -> com.example.domain.transfer.DealStage.TERMS_ACCEPTED
            com.example.domain.transfer.OfferDecision.COUNTEROFFER -> com.example.domain.transfer.DealStage.TERMS_COUNTERED
            com.example.domain.transfer.OfferDecision.REJECT -> com.example.domain.transfer.DealStage.TERMS_REJECTED
        }

        val neg = com.example.domain.transfer.TransferNegotiation(
            id = negotiationId,
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = userClub.id,
            fromClubName = userClub.name,
            toClubId = userClub.id,
            toClubName = userClub.name,
            type = com.example.domain.transfer.TransferType.CONTRACT_RENEWAL,
            stage = stage,
            clubOffer = com.example.domain.transfer.ClubOfferTerms(upfrontFee = 0L),
            personalTerms = terms,
            playerCounterTerms = result.counterTerms,
            statusMessage = result.reason,
            dateInitiated = current.calendarDate
        )

        val updatedNegotiations = listOf(neg) + current.activeNegotiations.filter { it.playerId != player.id }
        val updatedState = current.copy(activeNegotiations = updatedNegotiations)
        _gameState.value = updatedState
        saveRepository.saveGameState(updatedState)
        return neg
    }

    fun cancelNegotiation(negotiationId: String): com.example.domain.transfer.TransferNegotiation? {
        val current = _gameState.value
        val target = current.activeNegotiations.firstOrNull { it.id == negotiationId } ?: return null
        val updatedNeg = target.copy(
            stage = com.example.domain.transfer.DealStage.CANCELLED,
            statusMessage = "Negotiation cancelled by manager.",
            dateResolved = current.calendarDate
        )
        val updatedNegotiations = current.activeNegotiations.map { if (it.id == negotiationId) updatedNeg else it }
        val updatedState = current.copy(activeNegotiations = updatedNegotiations)
        _gameState.value = updatedState
        saveRepository.saveGameState(updatedState)
        return updatedNeg
    }

    fun finalizeTransfer(
        negotiationId: String,
        worldDatabase: com.example.world.model.WorldDatabase
    ): com.example.domain.transfer.TransferExecutionResult {
        val current = _gameState.value
        val target = current.activeNegotiations.firstOrNull { it.id == negotiationId }
            ?: return com.example.domain.transfer.TransferExecutionResult(
                success = false,
                errorMessage = "Negotiation not found.",
                updatedGameState = current,
                updatedWorldDatabase = worldDatabase
            )

        val execResult = com.example.domain.transfer.TransferExecutionEngine.finalizeTransfer(
            gameState = current,
            worldDatabase = worldDatabase,
            negotiation = target
        )

        if (execResult.success) {
            _gameState.value = execResult.updatedGameState
            saveRepository.saveGameState(execResult.updatedGameState)
        }

        return execResult
    }

    fun dispatchScoutMission(
        regionId: String,
        focusCategory: com.example.data.model.PositionCategory? = null,
        durationWeeks: Int = 4,
        scoutName: String = "Lead Scout"
    ): Result<com.example.domain.scouting.ScoutAssignment> {
        val current = _gameState.value
        val userClub = current.userClub
        val region = com.example.domain.scouting.RegionalScoutingData.getRegionById(regionId)
        val totalCost = region.weeklyCost * durationWeeks

        if (userClub.balance < totalCost) {
            return Result.failure(IllegalStateException("Insufficient funds: £${totalCost / 1000}k required for $durationWeeks-week scout mission to ${region.name}."))
        }

        val activeCount = current.scoutMissions.count { !it.isCompleted }
        if (activeCount >= 4) {
            return Result.failure(IllegalStateException("Maximum active scouting assignments reached (4). Recall an active scout first."))
        }

        val mission = com.example.domain.scouting.RegionalScoutingEngine.dispatchScoutMission(
            scoutName = scoutName,
            regionId = regionId,
            focusCategory = focusCategory,
            durationWeeks = durationWeeks,
            currentMatchday = current.currentMatchday,
            currentDate = current.calendarDate
        )

        val updatedClub = userClub.copy(balance = userClub.balance - totalCost)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(
            clubs = updatedClubs,
            scoutMissions = listOf(mission) + current.scoutMissions
        )
        _gameState.value = newState
        saveRepository.saveGameState(newState)
        return Result.success(mission)
    }

    fun recallScoutMission(missionId: String) {
        val current = _gameState.value
        val updated = current.scoutMissions.filter { it.id != missionId }
        val newState = current.copy(scoutMissions = updated)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun scoutRegionWithCurrency(
        regionId: String,
        tier: com.example.domain.scouting.ScoutingPackageTier,
        focusCategory: com.example.data.model.PositionCategory?,
        worldDatabase: com.example.world.model.WorldDatabase
    ): Result<com.example.domain.scouting.RegionalScoutInstantRevealResult> {
        val current = _gameState.value
        val userClub = current.userClub
        val region = com.example.domain.scouting.RegionalScoutingData.getRegionById(regionId)
        val cost = (region.instantCost * tier.costMultiplier).toLong()

        if (userClub.balance < cost) {
            val formatted = java.text.NumberFormat.getNumberInstance().format(cost)
            return Result.failure(IllegalStateException("Insufficient funds: £$formatted required for ${tier.title} in ${region.name}."))
        }

        val revealResult = com.example.domain.scouting.RegionalScoutingEngine.scoutRegionAndRevealTalent(
            regionId = regionId,
            tier = tier,
            focusCategory = focusCategory,
            userClub = userClub,
            worldDatabase = worldDatabase,
            existingScoutReports = current.scoutReports,
            currentMatchday = current.currentMatchday,
            currentDate = current.calendarDate
        )

        val updatedClub = userClub.copy(balance = userClub.balance - cost)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val updatedRevealedIds = (current.revealedTalentPlayerIds + revealResult.revealedPlayerIds).distinct()

        val newState = current.copy(
            clubs = updatedClubs,
            scoutReports = revealResult.newScoutReports,
            revealedTalentPlayerIds = updatedRevealedIds
        )
        _gameState.value = newState
        saveRepository.saveGameState(newState)

        return Result.success(revealResult)
    }

    fun respondToPlayerRequest(requestId: String, responseOptionId: String): String? {
        val current = _gameState.value
        val request = current.pendingPlayerRequests.firstOrNull { it.id == requestId } ?: return null
        val option = request.availableResponses.firstOrNull { it.id == responseOptionId } ?: return null

        val userClub = current.userClub
        val targetPlayer = userClub.squad.firstOrNull { it.id == request.playerId }
        val updatedSquad = userClub.squad.map { player ->
            if (player.id == request.playerId) {
                val newMorale = (player.morale + option.immediateMoraleDelta).coerceIn(1, 100)
                player.copy(morale = newMorale)
            } else player
        }
        val updatedClub = userClub.copy(squad = updatedSquad)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }

        val updatedPromises = if (option.createdPromise != null) {
            current.activePromises + option.createdPromise
        } else {
            current.activePromises
        }

        val updatedRequests = current.pendingPlayerRequests.filter { it.id != requestId }

        val updatedRelationships = if (targetPlayer != null) {
            val rel = current.playerRelationships[targetPlayer.id]
                ?: com.example.domain.morale.PlayerInteractionEngine.getOrCreateRelationship(targetPlayer)
            val updatedRel = rel.copy(
                trustScore = (rel.trustScore + option.trustDelta).coerceIn(5, 100),
                relationshipLevel = (rel.relationshipLevel + option.relationshipDelta).coerceIn(5, 100),
                morale = (rel.morale + option.immediateMoraleDelta).coerceIn(5, 100),
                lastInteractionMatchday = current.currentMatchday,
                sentimentSummary = "Discussed: ${request.subject}"
            )
            current.playerRelationships + (targetPlayer.id to updatedRel)
        } else {
            current.playerRelationships
        }

        val newState = current.copy(
            clubs = updatedClubs,
            activePromises = updatedPromises,
            pendingPlayerRequests = updatedRequests,
            playerRelationships = updatedRelationships
        )
        _gameState.value = newState
        saveRepository.saveGameState(newState)
        return option.outcomeDescription
    }

    fun initiatePlayerConversation(
        playerId: String,
        topic: com.example.data.model.InteractionTopic,
        option: com.example.data.model.InteractionDialogueOption
    ): com.example.domain.morale.InteractionResult? {
        val current = _gameState.value
        val userClub = current.userClub
        val player = userClub.squad.firstOrNull { it.id == playerId } ?: return null
        val rel = current.playerRelationships[playerId] ?: com.example.domain.morale.PlayerInteractionEngine.getOrCreateRelationship(player)

        val result = com.example.domain.morale.PlayerInteractionEngine.resolveInteraction(
            player = player,
            club = userClub,
            currentRelationship = rel,
            topic = topic,
            chosenOption = option,
            currentMatchday = current.currentMatchday,
            seasonYear = current.seasonYear
        )

        // Update player's immediate morale
        val updatedSquad = userClub.squad.map { p ->
            if (p.id == playerId) p.copy(morale = result.updatedRelationship.morale) else p
        }
        val updatedClub = userClub.copy(squad = updatedSquad)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }

        val updatedPromises = if (result.newPromise != null) {
            current.activePromises + result.newPromise
        } else {
            current.activePromises
        }

        val updatedRelationships = current.playerRelationships + (playerId to result.updatedRelationship)
        val historyRecord = com.example.data.model.PlayerInteractionRecord(
            id = "chat_${playerId}_${System.currentTimeMillis()}",
            playerId = playerId,
            playerName = player.name,
            matchday = current.currentMatchday,
            seasonYear = current.seasonYear,
            topicTitle = topic.title,
            managerChoiceText = option.text,
            playerResponseText = result.playerResponseText,
            outcomeSummary = result.outcomeSummary,
            relationshipDelta = option.relationshipDelta,
            moraleDelta = option.moraleDelta
        )

        val updatedHistory = (listOf(historyRecord) + current.playerInteractionHistory).take(100)

        val newState = current.copy(
            clubs = updatedClubs,
            activePromises = updatedPromises,
            playerRelationships = updatedRelationships,
            playerInteractionHistory = updatedHistory
        )
        _gameState.value = newState
        saveRepository.saveGameState(newState)
        return result
    }

    fun holdTeamMeeting(meetingType: String): String {
        val current = _gameState.value
        val userClub = current.userClub
        val boost = when (meetingType) {
            "praise" -> 6
            "rally" -> 8
            "demand" -> 4
            else -> 5
        }
        val updatedSquad = userClub.squad.map { p ->
            p.copy(morale = (p.morale + boost).coerceIn(1, 100))
        }
        val updatedClub = userClub.copy(squad = updatedSquad)
        val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val newState = current.copy(clubs = updatedClubs)
        _gameState.value = newState
        saveRepository.saveGameState(newState)

        return "Team meeting completed: squad morale lifted by +$boost%."
    }

    fun markNewsAsRead(eventId: String) {
        val current = _gameState.value
        val updatedEvents = current.worldEvents.map {
            if (it.id == eventId) it.copy(isRead = true) else it
        }
        val newState = current.copy(worldEvents = updatedEvents)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    fun dismissPlayerRequest(requestId: String) {
        val current = _gameState.value
        val updatedRequests = current.pendingPlayerRequests.filter { it.id != requestId }
        val newState = current.copy(pendingPlayerRequests = updatedRequests)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }

    // --- Loan Operations ---

    fun executeLoanAgreement(
        playerId: String,
        parentClubId: String,
        borrowingClubId: String,
        terms: com.example.domain.loan.LoanOfferTerms,
        worldDatabase: com.example.world.model.WorldDatabase
    ): com.example.domain.loan.LoanOperationResult {
        val current = _gameState.value
        val result = com.example.domain.loan.LoanExecutionEngine.executeLoanAgreement(
            gameState = current,
            worldDatabase = worldDatabase,
            playerId = playerId,
            parentClubId = parentClubId,
            borrowingClubId = borrowingClubId,
            terms = terms
        )
        if (result.success) {
            _gameState.value = result.updatedGameState
            saveRepository.saveGameState(result.updatedGameState)
        }
        return result
    }

    fun recallPlayerFromLoan(
        agreementId: String,
        worldDatabase: com.example.world.model.WorldDatabase
    ): com.example.domain.loan.LoanOperationResult {
        val current = _gameState.value
        val result = com.example.domain.loan.LoanExecutionEngine.recallPlayerFromLoan(
            gameState = current,
            worldDatabase = worldDatabase,
            agreementId = agreementId
        )
        if (result.success) {
            _gameState.value = result.updatedGameState
            saveRepository.saveGameState(result.updatedGameState)
        }
        return result
    }

    fun extendLoanAgreement(
        agreementId: String,
        worldDatabase: com.example.world.model.WorldDatabase,
        additionalMonths: Int = 12
    ): com.example.domain.loan.LoanOperationResult {
        val current = _gameState.value
        val result = com.example.domain.loan.LoanExecutionEngine.extendLoanAgreement(
            gameState = current,
            worldDatabase = worldDatabase,
            agreementId = agreementId,
            additionalMonths = additionalMonths
        )
        if (result.success) {
            _gameState.value = result.updatedGameState
            saveRepository.saveGameState(result.updatedGameState)
        }
        return result
    }

    fun executeLoanPurchaseClause(
        agreementId: String,
        worldDatabase: com.example.world.model.WorldDatabase
    ): com.example.domain.loan.LoanOperationResult {
        val current = _gameState.value
        val result = com.example.domain.loan.LoanExecutionEngine.executePurchaseClause(
            gameState = current,
            worldDatabase = worldDatabase,
            agreementId = agreementId
        )
        if (result.success) {
            _gameState.value = result.updatedGameState
            saveRepository.saveGameState(result.updatedGameState)
        }
        return result
    }

    // --- Backroom Staff System ---

    fun requestHireStaff(
        candidate: com.example.domain.staff.StaffMember,
        offeredSalary: Int,
        contractYears: Int,
        proposedReplacementId: String? = null
    ): com.example.domain.staff.BoardApprovalResult {
        val current = _gameState.value
        val userClub = current.userClub
        val eval = com.example.domain.staff.BoardStaffManagementEngine.evaluateHireRequest(
            club = userClub,
            candidate = candidate,
            requestedSalary = offeredSalary,
            contractYears = contractYears,
            proposedReplacementId = proposedReplacementId
        )

        if (eval.isApproved) {
            val updatedClub = com.example.domain.staff.BoardStaffManagementEngine.executeHire(
                club = userClub,
                candidate = candidate,
                agreedSalary = offeredSalary,
                contractYears = contractYears,
                currentSeasonYear = current.seasonYear,
                replacementId = proposedReplacementId
            )
            val updatedCandidates = current.staffCandidates.filter { it.id != candidate.id }
            val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
            val newState = current.copy(
                clubs = updatedClubs,
                staffCandidates = updatedCandidates
            )
            _gameState.value = newState
            saveRepository.saveGameState(newState)
        }
        return eval
    }

    fun requestDismissStaff(staffId: String): com.example.domain.staff.BoardApprovalResult {
        val current = _gameState.value
        val userClub = current.userClub
        val eval = com.example.domain.staff.BoardStaffManagementEngine.evaluateDismissalRequest(
            club = userClub,
            staffId = staffId,
            currentSeasonYear = current.seasonYear
        )

        if (eval.isApproved) {
            val (updatedClub, dismissedStaff) = com.example.domain.staff.BoardStaffManagementEngine.executeDismissal(
                club = userClub,
                staffId = staffId,
                currentSeasonYear = current.seasonYear
            )
            val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
            val updatedCandidates = if (dismissedStaff != null) current.staffCandidates + dismissedStaff else current.staffCandidates
            val newState = current.copy(
                clubs = updatedClubs,
                staffCandidates = updatedCandidates
            )
            _gameState.value = newState
            saveRepository.saveGameState(newState)
        }
        return eval
    }

    fun requestRenewStaff(
        staffId: String,
        newSalary: Int,
        additionalYears: Int
    ): com.example.domain.staff.BoardApprovalResult {
        val current = _gameState.value
        val userClub = current.userClub
        val eval = com.example.domain.staff.BoardStaffManagementEngine.evaluateRenewalRequest(
            club = userClub,
            staffId = staffId,
            newSalary = newSalary,
            additionalYears = additionalYears
        )

        if (eval.isApproved) {
            val updatedClub = com.example.domain.staff.BoardStaffManagementEngine.executeRenewal(
                club = userClub,
                staffId = staffId,
                newSalary = newSalary,
                additionalYears = additionalYears
            )
            val updatedClubs = current.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
            val newState = current.copy(clubs = updatedClubs)
            _gameState.value = newState
            saveRepository.saveGameState(newState)
        }
        return eval
    }

    fun resolveStaffInteraction(interactionId: String, optionId: String): com.example.domain.staff.StaffInteraction? {
        val current = _gameState.value
        val (updatedState, resolvedInteraction) = com.example.domain.staff.StaffInteractionEngine.resolveInteraction(
            gameState = current,
            interactionId = interactionId,
            optionId = optionId
        )
        _gameState.value = updatedState
        saveRepository.saveGameState(updatedState)
        return resolvedInteraction
    }

    fun refreshStaffMarket() {
        val current = _gameState.value
        val newPool = com.example.domain.staff.StaffGenerator.generateCandidatePool(25)
        val newState = current.copy(staffCandidates = newPool)
        _gameState.value = newState
        saveRepository.saveGameState(newState)
    }
}

data class MatchdayCommitResult(
    val updatedGameState: GameState,
    val updatedWorldDatabase: com.example.world.model.WorldDatabase,
    val newlyCompletedMissions: List<com.example.domain.scouting.ScoutAssignment> = emptyList(),
    val aiDecisionsThisWeek: List<com.example.domain.ai.AiTransferDecision> = emptyList(),
    val userNotification: String? = null
)

