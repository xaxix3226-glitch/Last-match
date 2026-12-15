package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.repository.GameRepository
import com.example.data.repository.LocalSaveRepository
import com.example.ui.components.BottomNavigationBar
import com.example.ui.navigation.NavTab
import com.example.ui.navigation.Screen
import com.example.ui.screens.CareerSetupScreen
import com.example.ui.screens.DressingRoomScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeagueScreen
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.ScoutingMarketScreen
import com.example.ui.screens.SquadManagerScreen
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.TacticsScreen
import com.example.ui.screens.WorldScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PitchDarkBg
import com.example.viewmodel.GameViewModel
import com.example.world.repository.WorldDatabaseRepository

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val saveRepo = LocalSaveRepository(applicationContext)
                val worldRepo = WorldDatabaseRepository(applicationContext)
                val gameRepo = GameRepository(saveRepo)
                val appDb = com.example.data.local.AppDatabase.getInstance(applicationContext)
                val fatigueService = com.example.domain.service.PlayerFatigueService(appDb.playerDao())
                return GameViewModel(gameRepo, worldRepo, fatigueService) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                FootballManagerApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun FootballManagerApp(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissError()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchDarkBg),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Only show persistent bottom navigation bar when on Main screens (tabs)
            if (uiState.activeScreen is Screen.Main) {
                BottomNavigationBar(
                    currentTab = uiState.currentTab,
                    onTabSelected = { tab -> viewModel.selectTab(tab) }
                )
            }
        },
        containerColor = PitchDarkBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val screen = uiState.activeScreen) {
                is Screen.CareerSetup -> {
                    CareerSetupScreen(
                        hasSavedCareer = uiState.hasSavedCareer,
                        currentGameState = uiState.gameState,
                        worldDatabase = uiState.worldDatabase,
                        onContinueCareer = { viewModel.continueExistingCareer() },
                        onStartCareer = { club, challenge -> viewModel.startCareer(club, challenge) }
                    )
                }

                is Screen.SquadManager -> {
                    SquadManagerScreen(
                        userClub = uiState.gameState.userClub,
                        onPlayerClick = { player -> viewModel.viewPlayerProfile(player) },
                        onBack = { viewModel.closeSquadManager() }
                    )
                }

                is Screen.TransferCentre -> {
                    com.example.ui.screens.TransferCentreScreen(
                        gameState = uiState.gameState,
                        onBack = { viewModel.closeTransferCentre() },
                        onRespondToClubCounter = { negId, accept -> viewModel.respondToClubCounter(negId, accept) },
                        onSubmitPersonalTerms = { negId, terms -> viewModel.submitPersonalTerms(negId, terms) },
                        onRespondToPlayerCounter = { negId, accept -> viewModel.respondToPlayerCounter(negId, accept) },
                        onOfferRenewal = { player, terms -> viewModel.offerContractRenewal(player, terms) },
                        onFinalizeTransfer = { negId -> viewModel.finalizeTransfer(negId) },
                        onCancelNegotiation = { negId -> viewModel.cancelNegotiation(negId) },
                        onViewPlayerProfile = { player, clubName -> viewModel.viewPlayerProfile(player, clubName) },
                        onExecuteLoan = { playerId, parentId, borrowerId, terms ->
                            viewModel.executeLoanAgreement(playerId, parentId, borrowerId, terms)
                        },
                        onRecallPlayer = { agreementId -> viewModel.recallPlayerFromLoan(agreementId) },
                        onExtendLoan = { agreementId, months -> viewModel.extendLoanAgreement(agreementId, months) },
                        onExecutePurchaseClause = { agreementId -> viewModel.executeLoanPurchaseClause(agreementId) }
                    )
                }

                is Screen.NewsFeed -> {
                    NewsFeedScreen(
                        gameState = uiState.gameState,
                        onBack = { viewModel.closeNewsFeed() },
                        onMarkAsRead = { viewModel.markNewsAsRead(it) }
                    )
                }

                is Screen.DressingRoom -> {
                    DressingRoomScreen(
                        gameState = uiState.gameState,
                        onBack = { viewModel.closeDressingRoom() },
                        onRespondToRequest = { reqId, optId -> viewModel.respondToPlayerRequest(reqId, optId) },
                        onDismissRequest = { viewModel.dismissPlayerRequest(it) },
                        onHoldMeeting = { viewModel.holdTeamMeeting(it) },
                        onPlayerClick = { viewModel.viewPlayerProfile(it) }
                    )
                }

                is Screen.TacticalPitch -> {
                    com.example.ui.screens.DraggablePitchScreen(
                        userClub = uiState.gameState.userClub,
                        onBack = { viewModel.closeTacticalPitch() },
                        onAssignPlayerToSlot = { slotIdx, newPlayerId -> viewModel.swapStarter(slotIdx, newPlayerId) },
                        onUpdatePlayerRole = { pId, role -> viewModel.updatePlayerRole(pId, role) },
                        onChangeFormation = { formation -> viewModel.changeFormation(formation) },
                        onAutoPickLineup = { viewModel.autoPickLineup() }
                    )
                }

                is Screen.YouthAcademy -> {
                    com.example.ui.screens.YouthAcademyScreen(
                        userClub = uiState.gameState.userClub,
                        gameState = uiState.gameState,
                        worldDatabase = uiState.worldDatabase,
                        onBack = { viewModel.closeYouthAcademy() },
                        onPromoteToSenior = { player -> viewModel.signYouthProspect(player) },
                        onReleasePlayer = { pId -> viewModel.releaseYouthPlayer(pId) },
                        onSignScoutedPlayer = { player -> viewModel.signYouthProspect(player) }
                    )
                }

                is Screen.BackroomStaff -> {
                    com.example.ui.screens.BackroomStaffScreen(
                        userClub = uiState.gameState.userClub,
                        gameState = uiState.gameState,
                        onBack = { viewModel.closeBackroomStaff() },
                        onRequestHire = { candidate, salary, years, repId ->
                            viewModel.requestHireStaff(candidate, salary, years, repId)
                        },
                        onRequestDismiss = { staffId ->
                            viewModel.requestDismissStaff(staffId)
                        },
                        onRequestRenew = { staffId, salary, years ->
                            viewModel.requestRenewStaff(staffId, salary, years)
                        },
                        onResolveInteraction = { interactionId, optionId ->
                            viewModel.resolveStaffInteraction(interactionId, optionId)
                        },
                        onRefreshMarket = {
                            viewModel.refreshStaffMarket()
                        }
                    )
                }

                is Screen.PlayerProfile -> {
                    val isShortlisted = uiState.gameState.shortlistedPlayerIds.contains(screen.player.id)
                    val scoutReport = uiState.gameState.scoutReports[screen.player.id]
                    val isOwnClub = uiState.gameState.userClub.squad.any { it.id == screen.player.id }
                    val rel = uiState.gameState.playerRelationships[screen.player.id]
                    val promises = uiState.gameState.activePromises.filter { it.playerId == screen.player.id }
                    val history = uiState.gameState.playerInteractionHistory.filter { it.playerId == screen.player.id }
                    PlayerProfileScreen(
                        player = screen.player,
                        clubName = screen.clubName,
                        onBack = { viewModel.closePlayerProfile() },
                        isShortlisted = isShortlisted,
                        onToggleShortlist = { viewModel.toggleShortlist(screen.player.id) },
                        scoutReport = scoutReport,
                        onScoutPlayer = { viewModel.scoutPlayer(screen.player) },
                        isOwnClubPlayer = isOwnClub,
                        userClub = uiState.gameState.userClub,
                        onSubmitBid = { offer, type ->
                            val sellerClubId = if (type == com.example.domain.transfer.TransferType.FREE_AGENT) ""
                                else (uiState.gameState.clubs.find { it.name == screen.clubName }?.id
                                ?: uiState.worldDatabase.players[screen.player.id]?.clubId ?: "")
                            viewModel.submitClubBid(
                                player = screen.player,
                                fromClubId = sellerClubId,
                                fromClubName = screen.clubName,
                                offer = offer,
                                type = type
                            )
                        },
                        onOfferRenewal = { terms ->
                            viewModel.offerContractRenewal(screen.player, terms)
                        },
                        playerRelationship = rel,
                        activePromises = promises,
                        interactionHistory = history,
                        currentMatchday = uiState.gameState.currentMatchday,
                        seasonYear = uiState.gameState.seasonYear,
                        onInitiateInteraction = { topic, option ->
                            viewModel.initiatePlayerConversation(screen.player.id, topic, option)
                        }
                    )
                }

                is Screen.Match -> {
                    MatchScreen(
                        matchResult = uiState.activeMatchResult,
                        userClubId = uiState.gameState.userClubId,
                        liveSession = uiState.liveMatchSession,
                        onStepMinute = { viewModel.stepLiveMatch(it) },
                        onSimulateFullTime = { viewModel.simulateLiveMatchToFullTime() },
                        onChangeMentality = { viewModel.changeInMatchMentality(it) },
                        onChangeTactics = { viewModel.changeInMatchTactics(it) },
                        onMakeSubstitution = { outId, inId -> viewModel.makeInMatchSubstitution(outId, inId) },
                        onCommitAndContinue = { viewModel.commitMatchResultAndContinue() }
                    )
                }

                is Screen.Main -> {
                    when (screen.tab) {
                        NavTab.HOME -> {
                            HomeScreen(
                                gameState = uiState.gameState,
                                userStanding = uiState.userStanding,
                                lineupValidation = uiState.lineupValidation,
                                onPlayMatch = { viewModel.playNextMatch() },
                                onTransitionSeason = { viewModel.transitionToNextSeason() },
                                onOpenCareerSetup = { viewModel.openCareerSetup() },
                                onOpenTransferCentre = { viewModel.openTransferCentre() },
                                onOpenTransferMarket = { viewModel.selectTab(NavTab.SCOUTING) },
                                onOpenNewsFeed = { viewModel.openNewsFeed() },
                                onOpenDressingRoom = { viewModel.openDressingRoom() },
                                onOpenBackroomStaff = { viewModel.openBackroomStaff() },
                                onOpenTacticalPitch = { viewModel.openTacticalPitch() }
                            )
                        }

                        NavTab.SQUAD -> {
                            SquadScreen(
                                userClub = uiState.gameState.userClub,
                                onPlayerClick = { player -> viewModel.viewPlayerProfile(player) },
                                onOpenSquadManager = { viewModel.openSquadManager() },
                                onUpdateTeamTraining = { intensity, focus -> viewModel.setTeamTraining(intensity, focus) },
                                onUpdatePlayerTraining = { pId, role, focus, intensity -> viewModel.setPlayerRoleAndTraining(pId, role, focus, intensity) },
                                onOpenYouthAcademy = { viewModel.openYouthAcademy() },
                                onUpdatePlayerTreatment = { pId, treatment -> viewModel.setPlayerTreatment(pId, treatment) },
                                onToggleCautiousReturn = { pId, enabled -> viewModel.toggleCautiousReturn(pId, enabled) },
                                onChangeFormation = { formation -> viewModel.changeFormation(formation) },
                                onAutoPickLineup = { viewModel.autoPickLineup() },
                                onSaveSquad = { viewModel.autoPickLineup() },
                                onNavigateToTactics = { viewModel.selectTab(NavTab.TACTICS) },
                                onSwapPlayers = { pA, pB -> viewModel.swapPlayers(pA, pB) },
                                onSetCaptain = { captainId -> viewModel.setCaptain(captainId) }
                            )
                        }

                        NavTab.TACTICS -> {
                            TacticsScreen(
                                userClub = uiState.gameState.userClub,
                                validationResult = uiState.lineupValidation,
                                onChangeFormation = { formation -> viewModel.changeFormation(formation) },
                                onChangeMentality = { mentality -> viewModel.changeMentality(mentality) },
                                onSwapStarter = { slotIdx, newPlayerId -> viewModel.swapStarter(slotIdx, newPlayerId) },
                                onAutoPickLineup = { viewModel.autoPickLineup() },
                                onSetCaptain = { captainId -> viewModel.setCaptain(captainId) },
                                onUpdateSubstitutes = { subIds -> viewModel.setSubstitutes(subIds) },
                                onUpdateTeamTraining = { intensity, focus -> viewModel.setTeamTraining(intensity, focus) },
                                onUpdateTeamTactics = { tactics -> viewModel.updateTeamTactics(tactics) },
                                onUpdatePlayerRole = { pId, role -> viewModel.updatePlayerRole(pId, role) },
                                onOpenDraggablePitch = { viewModel.openTacticalPitch() },
                                onSaveCustomFormation = { cf -> viewModel.saveCustomFormation(cf) },
                                onDeleteCustomFormation = { id -> viewModel.deleteCustomFormation(id) },
                                onSetActiveCustomFormation = { id -> viewModel.setActiveCustomFormation(id) }
                            )
                        }

                        NavTab.SCOUTING -> {
                            ScoutingMarketScreen(
                                marketPlayers = uiState.pagedMarketPlayers,
                                totalResultsCount = uiState.totalFilteredPlayersCount,
                                currentPage = uiState.marketPageIndex,
                                totalPages = uiState.totalPages,
                                searchFilter = uiState.searchFilter,
                                sortField = uiState.marketSortField,
                                sortDirection = uiState.marketSortDirection,
                                onSearchQueryChange = { q -> viewModel.updateSearchQuery(q) },
                                onFilterChange = { f -> viewModel.updateSearchFilter(f) },
                                onResetFilter = { viewModel.resetSearchFilter() },
                                onSortChange = { field, dir -> viewModel.updateMarketSorting(field, dir) },
                                onPageChange = { p -> viewModel.setMarketPage(p) },
                                onToggleShortlist = { pId -> viewModel.toggleShortlist(pId) },
                                onPlayerClick = { mp -> viewModel.viewPlayerProfile(mp.originalPlayer, mp.clubName) },
                                onOpenTransferCentre = { viewModel.openTransferCentre() },
                                scoutMissions = uiState.gameState.scoutMissions,
                                onDeployScout = { regionId, cat, weeks -> viewModel.dispatchScoutMission(regionId, cat, weeks) },
                                onRecallScout = { mId -> viewModel.recallScoutMission(mId) },
                                onScoutRegionWithCurrency = { regionId, tier, cat ->
                                    viewModel.scoutRegionWithCurrency(regionId, tier, cat)
                                },
                                userBalance = uiState.gameState.userClub.balance,
                                userClub = uiState.gameState.userClub,
                                onSubmitBid = { player, fromClubId, fromClubName, offer, type ->
                                    val sellerClubId = if (type == com.example.domain.transfer.TransferType.FREE_AGENT) "" else fromClubId
                                    viewModel.submitClubBid(
                                        player = player,
                                        fromClubId = sellerClubId,
                                        fromClubName = fromClubName,
                                        offer = offer,
                                        type = type
                                    )
                                }
                            )
                        }

                        NavTab.LEAGUE -> {
                            LeagueScreen(
                                standings = uiState.standings,
                                fixtures = uiState.gameState.fixtures,
                                clubs = uiState.gameState.clubs,
                                currentMatchday = uiState.gameState.currentMatchday,
                                userClubId = uiState.gameState.userClubId,
                                allTimeRecords = uiState.gameState.allTimeRecords,
                                awardCeremonies = uiState.gameState.awardCeremonies,
                                transferHistory = uiState.gameState.transferHistory,
                                retiredPlayers = uiState.gameState.retiredPlayers
                            )
                        }

                        NavTab.WORLD -> {
                            WorldScreen(
                                worldDatabase = uiState.worldDatabase,
                                onRegenerateWorld = { seed -> viewModel.regenerateWorld(seed) },
                                onPlayerClick = { worldPlayer, clubName ->
                                    val natDemonym = uiState.worldDatabase.nationalities[worldPlayer.nationalityId]?.demonym ?: "English"
                                    viewModel.viewPlayerProfile(worldPlayer.toPlayer(natDemonym), clubName)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
