package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.data.model.MatchResult
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.repository.GameRepository
import com.example.domain.league.LeagueTableCalculator
import com.example.domain.lineup.LineupValidationResult
import com.example.domain.lineup.LineupValidator
import com.example.ui.navigation.NavTab
import com.example.ui.navigation.Screen
import com.example.ui.screens.StartingChallenge
import com.example.domain.market.MarketPlayer
import com.example.domain.market.MarketSortField
import com.example.domain.market.PlayerMarketSearchEngine
import com.example.domain.market.PlayerSearchFilter
import com.example.domain.market.SortDirection
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.repository.WorldDatabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameUiState(
    val gameState: GameState,
    val worldDatabase: WorldDatabase,
    val currentTab: NavTab = NavTab.HOME,
    val activeScreen: Screen = Screen.Main(NavTab.HOME),
    val standings: List<LeagueStanding> = emptyList(),
    val userStanding: LeagueStanding? = null,
    val activeMatchResult: MatchResult? = null,
    val lineupValidation: LineupValidationResult = LineupValidationResult(true, emptyList(), emptyList()),
    val isSimulating: Boolean = false,
    val errorMessage: String? = null,
    val hasSavedCareer: Boolean = false,
    val cachedAllMarketPlayers: List<MarketPlayer> = emptyList(),
    val searchFilter: PlayerSearchFilter = PlayerSearchFilter(),
    val marketSortField: MarketSortField = MarketSortField.VALUE,
    val marketSortDirection: SortDirection = SortDirection.DESCENDING,
    val marketPageIndex: Int = 0,
    val marketPageSize: Int = 25,
    val totalFilteredPlayersCount: Int = 0,
    val pagedMarketPlayers: List<MarketPlayer> = emptyList(),
    val totalPages: Int = 1,
    val liveMatchSession: com.example.domain.match.LiveMatchSession? = null
)

class GameViewModel(
    private val repository: GameRepository,
    private val worldRepository: WorldDatabaseRepository,
    private val fatigueService: com.example.domain.service.PlayerFatigueService? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.gameState.collect { state ->
                val standings = LeagueTableCalculator.calculateStandings(
                    clubs = state.clubs,
                    fixtures = state.fixtures,
                    userClubId = state.userClubId
                )
                val userStanding = standings.firstOrNull { it.clubId == state.userClubId }
                val validation = LineupValidator.validateLineup(state.userClub)

                _uiState.update { current ->
                    val allPlayers = PlayerMarketSearchEngine.buildMarketPlayerList(current.worldDatabase, state)
                    val filtered = PlayerMarketSearchEngine.searchAndFilter(
                        allPlayers = allPlayers,
                        filter = current.searchFilter,
                        sortField = current.marketSortField,
                        sortDirection = current.marketSortDirection
                    )
                    val paged = PlayerMarketSearchEngine.paginate(filtered, current.marketPageIndex, current.marketPageSize)
                    val pages = PlayerMarketSearchEngine.getTotalPages(filtered.size, current.marketPageSize)

                    current.copy(
                        gameState = state,
                        standings = standings,
                        userStanding = userStanding,
                        lineupValidation = validation,
                        activeMatchResult = state.activeMatchResult ?: current.activeMatchResult,
                        hasSavedCareer = repository.hasSavedGame(),
                        cachedAllMarketPlayers = allPlayers,
                        totalFilteredPlayersCount = filtered.size,
                        pagedMarketPlayers = paged,
                        totalPages = pages
                    )
                }
            }
        }
    }

    private fun createInitialUiState(): GameUiState {
        val state = repository.gameState.value
        val world = worldRepository.getOrLoadWorld()
        val hasSave = repository.hasSavedGame()
        val standings = LeagueTableCalculator.calculateStandings(
            clubs = state.clubs,
            fixtures = state.fixtures,
            userClubId = state.userClubId
        )
        val userStanding = standings.firstOrNull { it.clubId == state.userClubId }
        val validation = LineupValidator.validateLineup(state.userClub)
        val initialScreen = if (hasSave) Screen.Main(NavTab.HOME) else Screen.CareerSetup

        val defaultFilter = PlayerSearchFilter()
        val defaultSort = MarketSortField.VALUE
        val defaultDir = SortDirection.DESCENDING
        val allPlayers = PlayerMarketSearchEngine.buildMarketPlayerList(world, state)
        val filtered = PlayerMarketSearchEngine.searchAndFilter(allPlayers, defaultFilter, defaultSort, defaultDir)
        val paged = PlayerMarketSearchEngine.paginate(filtered, 0, 25)
        val pages = PlayerMarketSearchEngine.getTotalPages(filtered.size, 25)

        return GameUiState(
            gameState = state,
            worldDatabase = world,
            activeScreen = initialScreen,
            standings = standings,
            userStanding = userStanding,
            lineupValidation = validation,
            hasSavedCareer = hasSave,
            cachedAllMarketPlayers = allPlayers,
            searchFilter = defaultFilter,
            marketSortField = defaultSort,
            marketSortDirection = defaultDir,
            marketPageIndex = 0,
            marketPageSize = 25,
            totalFilteredPlayersCount = filtered.size,
            pagedMarketPlayers = paged,
            totalPages = pages
        )
    }

    fun selectTab(tab: NavTab) {
        _uiState.update {
            it.copy(
                currentTab = tab,
                activeScreen = Screen.Main(tab)
            )
        }
    }

    fun openCareerSetup() {
        _uiState.update {
            it.copy(activeScreen = Screen.CareerSetup)
        }
    }

    fun continueExistingCareer() {
        _uiState.update {
            it.copy(
                currentTab = NavTab.HOME,
                activeScreen = Screen.Main(NavTab.HOME)
            )
        }
    }

    fun startCareer(worldClub: WorldClub, challenge: StartingChallenge) {
        val challengeStr = if (challenge == StartingChallenge.ROAD_TO_GLORY) "road_to_glory" else "choose_your_club"
        val newState = repository.initCareerWithWorldClub(
            worldClub = worldClub,
            worldDatabase = _uiState.value.worldDatabase,
            challengeType = challengeStr
        )
        _uiState.update {
            it.copy(
                gameState = newState,
                currentTab = NavTab.HOME,
                activeScreen = Screen.Main(NavTab.HOME),
                hasSavedCareer = true
            )
        }
    }

    fun openSquadManager() {
        _uiState.update {
            it.copy(activeScreen = Screen.SquadManager)
        }
    }

    fun closeSquadManager() {
        _uiState.update {
            it.copy(activeScreen = Screen.Main(NavTab.SQUAD))
        }
    }

    fun changeFormation(formation: Formation) {
        val userClub = _uiState.value.gameState.userClub
        val autoLineup = LineupValidator.createAutoLineup(userClub.squad, formation)
        repository.setActiveCustomFormation(null)
        repository.updateLineup(autoLineup)
        repository.updateTactics(formation, userClub.mentality)
    }

    fun saveCustomFormation(customFormation: com.example.data.model.CustomFormation) {
        repository.saveCustomFormation(customFormation)
    }

    fun deleteCustomFormation(formationId: String) {
        repository.deleteCustomFormation(formationId)
    }

    fun setActiveCustomFormation(formationId: String?) {
        repository.setActiveCustomFormation(formationId)
    }

    fun swapPlayers(playerAId: String, playerBId: String) {
        val userClub = _uiState.value.gameState.userClub
        val starters = userClub.startingLineupIds.toMutableList()
        val subs = userClub.substituteIds.toMutableList()

        val inStartersA = starters.indexOf(playerAId)
        val inStartersB = starters.indexOf(playerBId)
        val inSubsA = subs.indexOf(playerAId)
        val inSubsB = subs.indexOf(playerBId)

        when {
            inStartersA != -1 && inStartersB != -1 -> {
                starters[inStartersA] = playerBId
                starters[inStartersB] = playerAId
                repository.updateLineup(starters)
            }
            inStartersA != -1 && inSubsB != -1 -> {
                starters[inStartersA] = playerBId
                subs[inSubsB] = playerAId
                repository.updateLineup(starters)
                repository.updateSubstitutes(subs)
            }
            inStartersB != -1 && inSubsA != -1 -> {
                starters[inStartersB] = playerAId
                subs[inSubsA] = playerBId
                repository.updateLineup(starters)
                repository.updateSubstitutes(subs)
            }
            inSubsA != -1 && inSubsB != -1 -> {
                subs[inSubsA] = playerBId
                subs[inSubsB] = playerAId
                repository.updateSubstitutes(subs)
            }
            inStartersA != -1 -> {
                starters[inStartersA] = playerBId
                repository.updateLineup(starters)
            }
            inStartersB != -1 -> {
                starters[inStartersB] = playerAId
                repository.updateLineup(starters)
            }
            inSubsA != -1 -> {
                subs[inSubsA] = playerBId
                repository.updateSubstitutes(subs)
            }
            inSubsB != -1 -> {
                subs[inSubsB] = playerAId
                repository.updateSubstitutes(subs)
            }
        }
    }

    fun changeMentality(mentality: Mentality) {
        val userClub = _uiState.value.gameState.userClub
        repository.updateTactics(userClub.formation, mentality)
    }

    fun swapStarter(slotIndex: Int, newPlayerId: String) {
        val userClub = _uiState.value.gameState.userClub
        val currentStarters = userClub.startingLineupIds.toMutableList()

        if (slotIndex in currentStarters.indices) {
            val existingIndex = currentStarters.indexOf(newPlayerId)
            if (existingIndex != -1) {
                val oldPlayerId = currentStarters[slotIndex]
                currentStarters[slotIndex] = newPlayerId
                currentStarters[existingIndex] = oldPlayerId
            } else {
                currentStarters[slotIndex] = newPlayerId
            }
            repository.updateLineup(currentStarters)
        }
    }

    fun autoPickLineup() {
        val userClub = _uiState.value.gameState.userClub
        val autoLineup = LineupValidator.createAutoLineup(userClub.squad, userClub.formation)
        repository.updateLineup(autoLineup)
    }

    fun setCaptain(captainPlayerId: String) {
        repository.updateCaptain(captainPlayerId)
    }

    fun setSubstitutes(substituteIds: List<String>) {
        repository.updateSubstitutes(substituteIds)
    }

    fun setTeamTraining(intensity: String, focus: String) {
        repository.updateTeamTraining(intensity, focus)
    }

    fun setPlayerRoleAndTraining(
        playerId: String,
        role: String,
        trainingFocus: String,
        trainingIntensity: String
    ) {
        repository.updatePlayerRoleAndTraining(playerId, role, trainingFocus, trainingIntensity)
    }

    fun updateTeamTactics(tactics: com.example.domain.tactics.TeamTactics) {
        repository.updateTeamTactics(tactics)
    }

    fun updatePlayerRole(playerId: String, role: String) {
        val player = _uiState.value.gameState.userClub.squad.firstOrNull { it.id == playerId } ?: return
        repository.updatePlayerRoleAndTraining(playerId, role, player.trainingFocus, player.trainingIntensity)
    }

    fun setPlayerTreatment(playerId: String, treatment: com.example.domain.medical.TreatmentType) {
        repository.updatePlayerTreatment(playerId, treatment)
    }

    fun toggleCautiousReturn(playerId: String, enabled: Boolean) {
        repository.togglePlayerCautiousReturn(playerId, enabled)
    }

    fun playNextMatch() {
        val state = _uiState.value.gameState
        val validation = LineupValidator.validateLineup(state.userClub)
        if (!validation.isValid) {
            _uiState.update { it.copy(errorMessage = validation.errors.firstOrNull()) }
            return
        }

        if (state.nextUserFixture == null) {
            _uiState.update { it.copy(errorMessage = "Season is complete! Transition to next season.") }
            return
        }

        _uiState.update { it.copy(isSimulating = true, errorMessage = null) }
        try {
            val session = repository.createLiveMatchSession()
            _uiState.update {
                it.copy(
                    liveMatchSession = session,
                    activeMatchResult = session.toMatchResult(),
                    activeScreen = Screen.Match,
                    isSimulating = false
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isSimulating = false,
                    errorMessage = e.message ?: "Failed to start match"
                )
            }
        }
    }

    fun stepLiveMatch(minutes: Int = 1) {
        val session = _uiState.value.liveMatchSession ?: return
        val target = (session.currentMinute + minutes).coerceAtMost(90)
        session.stepToMinute(target)
        _uiState.update {
            it.copy(activeMatchResult = session.toMatchResult())
        }
    }

    fun simulateLiveMatchToFullTime() {
        val session = _uiState.value.liveMatchSession ?: return
        val finalRes = session.runAll()
        _uiState.update {
            it.copy(activeMatchResult = finalRes)
        }
    }

    fun changeInMatchMentality(mentality: Mentality) {
        val session = _uiState.value.liveMatchSession ?: return
        val isHome = session.homeClub.id == _uiState.value.gameState.userClubId
        session.changeMentality(isHome, mentality)
        _uiState.update {
            it.copy(activeMatchResult = session.toMatchResult())
        }
    }

    fun changeInMatchTactics(tactics: com.example.domain.tactics.TeamTactics) {
        val session = _uiState.value.liveMatchSession ?: return
        val isHome = session.homeClub.id == _uiState.value.gameState.userClubId
        session.changeTactics(isHome, tactics)
        _uiState.update {
            it.copy(activeMatchResult = session.toMatchResult())
        }
    }

    fun makeInMatchSubstitution(playerOutId: String, playerInId: String): Boolean {
        val session = _uiState.value.liveMatchSession ?: return false
        val isHome = session.homeClub.id == _uiState.value.gameState.userClubId
        val success = session.makeSubstitution(isHome, playerOutId, playerInId)
        if (success) {
            _uiState.update {
                it.copy(activeMatchResult = session.toMatchResult())
            }
        }
        return success
    }

    fun commitMatchResultAndContinue() {
        val session = _uiState.value.liveMatchSession
        val activeResult = session?.runAll() ?: _uiState.value.activeMatchResult ?: return
        fatigueService?.let { service ->
            val homeClub = _uiState.value.gameState.clubs.firstOrNull { it.id == activeResult.homeClubId }
            val awayClub = _uiState.value.gameState.clubs.firstOrNull { it.id == activeResult.awayClubId }
            if (homeClub != null && awayClub != null) {
                viewModelScope.launch {
                    service.trackMatchFatigue(activeResult, homeClub, awayClub)
                }
            }
        }
        val commitRes = repository.commitMatchResult(activeResult, _uiState.value.worldDatabase)
        worldRepository.saveWorld(commitRes.updatedWorldDatabase)
        _uiState.update {
            it.copy(
                worldDatabase = commitRes.updatedWorldDatabase,
                liveMatchSession = null,
                activeMatchResult = null,
                activeScreen = Screen.Main(NavTab.HOME),
                currentTab = NavTab.HOME,
                errorMessage = commitRes.userNotification
            )
        }
    }

    fun openTacticalPitch() {
        _uiState.update { it.copy(activeScreen = Screen.TacticalPitch) }
    }

    fun closeTacticalPitch() {
        _uiState.update { it.copy(activeScreen = Screen.Main(NavTab.TACTICS)) }
    }

    fun openYouthAcademy() {
        _uiState.update { it.copy(activeScreen = Screen.YouthAcademy) }
    }

    fun closeYouthAcademy() {
        _uiState.update { it.copy(activeScreen = Screen.Main(NavTab.SQUAD)) }
    }

    fun signYouthProspect(player: Player) {
        repository.addPlayerToUserSquad(player)
        _uiState.update { it.copy(errorMessage = "Signed ${player.name} to the squad!") }
    }

    fun releaseYouthPlayer(playerId: String) {
        repository.removePlayerFromUserSquad(playerId)
        _uiState.update { it.copy(errorMessage = "Player released from club.") }
    }

    fun transitionToNextSeason(seed: Long? = null) {
        try {
            val result = repository.transitionToNextSeason(_uiState.value.worldDatabase, seed)
            worldRepository.saveWorld(result.updatedWorldDatabase)
            _uiState.update {
                it.copy(
                    worldDatabase = result.updatedWorldDatabase,
                    currentTab = NavTab.HOME,
                    activeScreen = Screen.Main(NavTab.HOME)
                )
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = e.message ?: "Failed to transition season") }
        }
    }

    fun regenerateWorld(seed: Long) {
        val newWorld = worldRepository.regenerateWorld(seed)
        _uiState.update { it.copy(worldDatabase = newWorld) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun viewPlayerProfile(player: Player, clubName: String? = null) {
        val resolvedClubName = clubName ?: _uiState.value.gameState.userClub.name
        _uiState.update {
            it.copy(activeScreen = Screen.PlayerProfile(player, resolvedClubName))
        }
    }

    fun closePlayerProfile() {
        _uiState.update {
            it.copy(activeScreen = Screen.Main(it.currentTab))
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { current ->
            val newFilter = current.searchFilter.copy(query = query)
            val filtered = PlayerMarketSearchEngine.searchAndFilter(
                allPlayers = current.cachedAllMarketPlayers,
                filter = newFilter,
                sortField = current.marketSortField,
                sortDirection = current.marketSortDirection
            )
            val paged = PlayerMarketSearchEngine.paginate(filtered, 0, current.marketPageSize)
            val pages = PlayerMarketSearchEngine.getTotalPages(filtered.size, current.marketPageSize)
            current.copy(
                searchFilter = newFilter,
                marketPageIndex = 0,
                totalFilteredPlayersCount = filtered.size,
                pagedMarketPlayers = paged,
                totalPages = pages
            )
        }
    }

    fun updateSearchFilter(filter: PlayerSearchFilter) {
        _uiState.update { current ->
            val filtered = PlayerMarketSearchEngine.searchAndFilter(
                allPlayers = current.cachedAllMarketPlayers,
                filter = filter,
                sortField = current.marketSortField,
                sortDirection = current.marketSortDirection
            )
            val paged = PlayerMarketSearchEngine.paginate(filtered, 0, current.marketPageSize)
            val pages = PlayerMarketSearchEngine.getTotalPages(filtered.size, current.marketPageSize)
            current.copy(
                searchFilter = filter,
                marketPageIndex = 0,
                totalFilteredPlayersCount = filtered.size,
                pagedMarketPlayers = paged,
                totalPages = pages
            )
        }
    }

    fun resetSearchFilter() {
        updateSearchFilter(PlayerSearchFilter())
    }

    fun updateMarketSorting(field: MarketSortField, direction: SortDirection) {
        _uiState.update { current ->
            val filtered = PlayerMarketSearchEngine.searchAndFilter(
                allPlayers = current.cachedAllMarketPlayers,
                filter = current.searchFilter,
                sortField = field,
                sortDirection = direction
            )
            val paged = PlayerMarketSearchEngine.paginate(filtered, 0, current.marketPageSize)
            val pages = PlayerMarketSearchEngine.getTotalPages(filtered.size, current.marketPageSize)
            current.copy(
                marketSortField = field,
                marketSortDirection = direction,
                marketPageIndex = 0,
                totalFilteredPlayersCount = filtered.size,
                pagedMarketPlayers = paged,
                totalPages = pages
            )
        }
    }

    fun setMarketPage(pageIndex: Int) {
        _uiState.update { current ->
            val safePage = pageIndex.coerceIn(0, (current.totalPages - 1).coerceAtLeast(0))
            val filtered = PlayerMarketSearchEngine.searchAndFilter(
                allPlayers = current.cachedAllMarketPlayers,
                filter = current.searchFilter,
                sortField = current.marketSortField,
                sortDirection = current.marketSortDirection
            )
            val paged = PlayerMarketSearchEngine.paginate(filtered, safePage, current.marketPageSize)
            current.copy(
                marketPageIndex = safePage,
                pagedMarketPlayers = paged
            )
        }
    }

    fun toggleShortlist(playerId: String) {
        repository.toggleShortlist(playerId)
        // Refresh with updated game state
        _uiState.update { current ->
            val updatedAll = current.cachedAllMarketPlayers.map { mp ->
                if (mp.id == playerId) mp.copy(isShortlisted = !mp.isShortlisted) else mp
            }
            val filtered = PlayerMarketSearchEngine.searchAndFilter(
                allPlayers = updatedAll,
                filter = current.searchFilter,
                sortField = current.marketSortField,
                sortDirection = current.marketSortDirection
            )
            val paged = PlayerMarketSearchEngine.paginate(filtered, current.marketPageIndex, current.marketPageSize)
            current.copy(
                cachedAllMarketPlayers = updatedAll,
                totalFilteredPlayersCount = filtered.size,
                pagedMarketPlayers = paged
            )
        }
    }

    fun scoutPlayer(player: Player) {
        val userFormation = _uiState.value.gameState.userClub.formation
        val report = repository.scoutPlayer(player, userFormation)
        _uiState.update { current ->
            val updatedAll = current.cachedAllMarketPlayers.map { mp ->
                if (mp.id == player.id) {
                    mp.copy(
                        isScouted = true,
                        scoutReport = report,
                        scoutVisiblePotential = "${report.potentialRangeDisplay} (${"★".repeat(report.starRating.toInt())})",
                        scoutVisibleCa = report.currentAbilityRangeDisplay
                    )
                } else mp
            }
            val filtered = PlayerMarketSearchEngine.searchAndFilter(
                allPlayers = updatedAll,
                filter = current.searchFilter,
                sortField = current.marketSortField,
                sortDirection = current.marketSortDirection
            )
            val paged = PlayerMarketSearchEngine.paginate(filtered, current.marketPageIndex, current.marketPageSize)
            current.copy(
                cachedAllMarketPlayers = updatedAll,
                totalFilteredPlayersCount = filtered.size,
                pagedMarketPlayers = paged
            )
        }
    }

    fun resetCareer() {
        repository.resetNewGame()
        _uiState.update {
            it.copy(
                currentTab = NavTab.HOME,
                activeScreen = Screen.CareerSetup,
                activeMatchResult = null,
                hasSavedCareer = false
            )
        }
    }

    // --- Transfer & Contract Management ---

    fun openTransferCentre() {
        _uiState.update { it.copy(activeScreen = Screen.TransferCentre) }
    }

    fun closeTransferCentre() {
        _uiState.update { it.copy(activeScreen = Screen.Main(it.currentTab)) }
    }

    fun submitClubBid(
        player: Player,
        fromClubId: String,
        fromClubName: String,
        offer: com.example.domain.transfer.ClubOfferTerms,
        type: com.example.domain.transfer.TransferType
    ) {
        try {
            repository.submitClubBid(player, fromClubId, fromClubName, offer, type)
            _uiState.update { it.copy(activeScreen = Screen.TransferCentre) }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = e.message ?: "Failed to submit bid") }
        }
    }

    fun respondToClubCounter(negotiationId: String, accept: Boolean) {
        repository.respondToClubCounter(negotiationId, accept)
    }

    fun submitPersonalTerms(negotiationId: String, terms: com.example.domain.transfer.PersonalTerms) {
        repository.submitPersonalTerms(negotiationId, terms)
    }

    fun respondToPlayerCounter(negotiationId: String, accept: Boolean) {
        repository.respondToPlayerCounter(negotiationId, accept)
    }

    fun offerContractRenewal(player: Player, terms: com.example.domain.transfer.PersonalTerms) {
        try {
            repository.offerContractRenewal(player, terms)
            _uiState.update { it.copy(activeScreen = Screen.TransferCentre) }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = e.message ?: "Failed to offer contract renewal") }
        }
    }

    fun cancelNegotiation(negotiationId: String) {
        repository.cancelNegotiation(negotiationId)
    }

    fun finalizeTransfer(negotiationId: String) {
        val result = repository.finalizeTransfer(negotiationId, _uiState.value.worldDatabase)
        if (result.success) {
            worldRepository.saveWorld(result.updatedWorldDatabase)
            _uiState.update {
                it.copy(
                    worldDatabase = result.updatedWorldDatabase,
                    errorMessage = "Transfer successfully finalized!"
                )
            }
        } else {
            _uiState.update {
                it.copy(errorMessage = result.errorMessage ?: "Transfer execution failed")
            }
        }
    }

    // --- Loan Management Operations ---

    fun executeLoanAgreement(
        playerId: String,
        parentClubId: String,
        borrowingClubId: String,
        terms: com.example.domain.loan.LoanOfferTerms
    ) {
        val result = repository.executeLoanAgreement(
            playerId = playerId,
            parentClubId = parentClubId,
            borrowingClubId = borrowingClubId,
            terms = terms,
            worldDatabase = _uiState.value.worldDatabase
        )
        if (result.success) {
            worldRepository.saveWorld(result.updatedWorldDatabase)
            _uiState.update {
                it.copy(
                    worldDatabase = result.updatedWorldDatabase,
                    errorMessage = result.notification ?: "Loan agreement completed!"
                )
            }
        } else {
            _uiState.update {
                it.copy(errorMessage = result.errorMessage ?: "Loan agreement failed.")
            }
        }
    }

    fun recallPlayerFromLoan(agreementId: String) {
        val result = repository.recallPlayerFromLoan(agreementId, _uiState.value.worldDatabase)
        if (result.success) {
            worldRepository.saveWorld(result.updatedWorldDatabase)
            _uiState.update {
                it.copy(
                    worldDatabase = result.updatedWorldDatabase,
                    errorMessage = result.notification ?: "Player recalled from loan."
                )
            }
        } else {
            _uiState.update {
                it.copy(errorMessage = result.errorMessage ?: "Recall failed.")
            }
        }
    }

    fun extendLoanAgreement(agreementId: String, additionalMonths: Int = 12) {
        val result = repository.extendLoanAgreement(agreementId, _uiState.value.worldDatabase, additionalMonths)
        if (result.success) {
            worldRepository.saveWorld(result.updatedWorldDatabase)
            _uiState.update {
                it.copy(
                    worldDatabase = result.updatedWorldDatabase,
                    errorMessage = result.notification ?: "Loan agreement extended."
                )
            }
        } else {
            _uiState.update {
                it.copy(errorMessage = result.errorMessage ?: "Extension failed.")
            }
        }
    }

    fun executeLoanPurchaseClause(agreementId: String) {
        val result = repository.executeLoanPurchaseClause(agreementId, _uiState.value.worldDatabase)
        if (result.success) {
            worldRepository.saveWorld(result.updatedWorldDatabase)
            _uiState.update {
                it.copy(
                    worldDatabase = result.updatedWorldDatabase,
                    errorMessage = result.notification ?: "Purchase clause executed! Player permanently signed."
                )
            }
        } else {
            _uiState.update {
                it.copy(errorMessage = result.errorMessage ?: "Purchase clause failed.")
            }
        }
    }

    fun dispatchScoutMission(
        regionId: String,
        focusCategory: com.example.data.model.PositionCategory? = null,
        durationWeeks: Int = 4,
        scoutName: String = "Lead Scout"
    ) {
        val result = repository.dispatchScoutMission(regionId, focusCategory, durationWeeks, scoutName)
        result.onSuccess { mission ->
            _uiState.update { it.copy(errorMessage = "Scout deployed to ${mission.regionName} for $durationWeeks weeks!") }
        }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.message ?: "Failed to deploy scout") }
        }
    }

    fun recallScoutMission(missionId: String) {
        repository.recallScoutMission(missionId)
    }

    fun scoutRegionWithCurrency(
        regionId: String,
        tier: com.example.domain.scouting.ScoutingPackageTier,
        focusCategory: com.example.data.model.PositionCategory? = null
    ): com.example.domain.scouting.RegionalScoutInstantRevealResult? {
        val result = repository.scoutRegionWithCurrency(
            regionId = regionId,
            tier = tier,
            focusCategory = focusCategory,
            worldDatabase = _uiState.value.worldDatabase
        )
        return result.fold(
            onSuccess = { revealResult ->
                worldRepository.saveWorld(revealResult.updatedWorldDatabase)
                val allPlayers = PlayerMarketSearchEngine.buildMarketPlayerList(
                    revealResult.updatedWorldDatabase,
                    repository.gameState.value
                )
                val filtered = PlayerMarketSearchEngine.searchAndFilter(
                    allPlayers,
                    _uiState.value.searchFilter,
                    _uiState.value.marketSortField,
                    _uiState.value.marketSortDirection
                )
                val paged = PlayerMarketSearchEngine.paginate(
                    filtered,
                    _uiState.value.marketPageIndex,
                    _uiState.value.marketPageSize
                )
                val pages = PlayerMarketSearchEngine.getTotalPages(filtered.size, _uiState.value.marketPageSize)
                _uiState.update {
                    it.copy(
                        worldDatabase = revealResult.updatedWorldDatabase,
                        cachedAllMarketPlayers = allPlayers,
                        totalFilteredPlayersCount = filtered.size,
                        pagedMarketPlayers = paged,
                        totalPages = pages,
                        errorMessage = revealResult.headlineSummary
                    )
                }
                revealResult
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(errorMessage = err.message ?: "Scouting operation failed")
                }
                null
            }
        )
    }

    fun openNewsFeed() {
        _uiState.update { it.copy(activeScreen = Screen.NewsFeed) }
    }

    fun closeNewsFeed() {
        _uiState.update { it.copy(activeScreen = Screen.Main(it.currentTab)) }
    }

    fun openDressingRoom() {
        _uiState.update { it.copy(activeScreen = Screen.DressingRoom) }
    }

    fun closeDressingRoom() {
        _uiState.update { it.copy(activeScreen = Screen.Main(it.currentTab)) }
    }

    fun respondToPlayerRequest(requestId: String, responseOptionId: String) {
        val outcome = repository.respondToPlayerRequest(requestId, responseOptionId)
        if (outcome != null) {
            _uiState.update { it.copy(errorMessage = outcome) }
        }
    }

    fun initiatePlayerConversation(
        playerId: String,
        topic: com.example.data.model.InteractionTopic,
        option: com.example.data.model.InteractionDialogueOption
    ): com.example.domain.morale.InteractionResult? {
        val result = repository.initiatePlayerConversation(playerId, topic, option)
        if (result != null) {
            val msg = if (result.notificationMessage != null) "${result.outcomeSummary} | ${result.notificationMessage}" else result.outcomeSummary
            _uiState.update { it.copy(errorMessage = msg) }
        }
        return result
    }

    fun dismissPlayerRequest(requestId: String) {
        repository.dismissPlayerRequest(requestId)
    }

    fun holdTeamMeeting(meetingType: String) {
        val msg = repository.holdTeamMeeting(meetingType)
        _uiState.update { it.copy(errorMessage = msg) }
    }

    fun markNewsAsRead(eventId: String) {
        repository.markNewsAsRead(eventId)
    }

    // --- Backroom Staff Navigation & Actions ---

    fun openBackroomStaff() {
        _uiState.update { it.copy(activeScreen = Screen.BackroomStaff) }
    }

    fun closeBackroomStaff() {
        _uiState.update { it.copy(activeScreen = Screen.Main(it.currentTab)) }
    }

    fun requestHireStaff(
        candidate: com.example.domain.staff.StaffMember,
        offeredSalary: Int,
        contractYears: Int,
        proposedReplacementId: String? = null
    ): com.example.domain.staff.BoardApprovalResult {
        val result = repository.requestHireStaff(
            candidate = candidate,
            offeredSalary = offeredSalary,
            contractYears = contractYears,
            proposedReplacementId = proposedReplacementId
        )
        val message = if (result.isApproved) {
            "Board Approved: ${candidate.firstName} ${candidate.lastName} appointed as ${candidate.position.title}!"
        } else {
            "Board Rejected: ${result.reason}"
        }
        _uiState.update { it.copy(errorMessage = message) }
        return result
    }

    fun requestDismissStaff(staffId: String): com.example.domain.staff.BoardApprovalResult {
        val result = repository.requestDismissStaff(staffId)
        val message = if (result.isApproved) {
            "Board Approved dismissal. ${result.reason}"
        } else {
            "Board Rejected dismissal: ${result.reason}"
        }
        _uiState.update { it.copy(errorMessage = message) }
        return result
    }

    fun requestRenewStaff(
        staffId: String,
        newSalary: Int,
        additionalYears: Int
    ): com.example.domain.staff.BoardApprovalResult {
        val result = repository.requestRenewStaff(staffId, newSalary, additionalYears)
        val message = if (result.isApproved) {
            "Board Approved Contract Renewal: ${result.reason}"
        } else {
            "Board Rejected Renewal: ${result.reason}"
        }
        _uiState.update { it.copy(errorMessage = message) }
        return result
    }

    fun resolveStaffInteraction(interactionId: String, optionId: String) {
        val resolved = repository.resolveStaffInteraction(interactionId, optionId)
        if (resolved != null) {
            val selectedOption = resolved.options.firstOrNull { it.id == optionId }
            val feedback = selectedOption?.let { "Decision made: ${it.label}" } ?: "Staff advice resolved"
            _uiState.update { it.copy(errorMessage = feedback) }
        }
    }

    fun refreshStaffMarket() {
        repository.refreshStaffMarket()
        _uiState.update { it.copy(errorMessage = "Backroom staff candidate pool refreshed with new available specialists.") }
    }
}
