package com.example.domain.transfer

import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import java.util.UUID

data class TransferExecutionResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val updatedGameState: GameState,
    val updatedWorldDatabase: WorldDatabase,
    val completedRecord: TransferHistoryRecord? = null
)

object TransferExecutionEngine {

    /**
     * Executes a finalized transfer atomically:
     * - Validates buyer balance & transfer/wage budgets (preventing negative budgets)
     * - Prevents duplicate transfers and multiple-club ownership
     * - Deducts/credits transfer fees and updates club balances
     * - Transfers player between squads, removing from seller starting/sub rosters
     * - Updates shared WorldDatabase records (WorldClub.playerIds, WorldPlayer.clubId, finances)
     * - Logs immutable TransferHistoryRecord
     */
    fun finalizeTransfer(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        negotiation: TransferNegotiation
    ): TransferExecutionResult {
        val player = findPlayer(gameState, worldDatabase, negotiation.playerId, negotiation)
            ?: return TransferExecutionResult(
                success = false,
                errorMessage = "Player ${negotiation.playerName} not found in database.",
                updatedGameState = gameState,
                updatedWorldDatabase = worldDatabase
            )

        val buyingClub = gameState.clubs.firstOrNull { it.id == negotiation.toClubId }
            ?: return TransferExecutionResult(
                success = false,
                errorMessage = "Buying club ${negotiation.toClubName} not found.",
                updatedGameState = gameState,
                updatedWorldDatabase = worldDatabase
            )

        val terms = negotiation.personalTerms ?: PersonalTerms(weeklyWage = player.effectiveWeeklyWage)
        val offer = negotiation.clubOffer

        // 1. Duplicate & Ownership Checks
        if (negotiation.type != TransferType.CONTRACT_RENEWAL && buyingClub.squad.any { it.id == player.id }) {
            return TransferExecutionResult(
                success = false,
                errorMessage = "${player.name} is already registered to ${buyingClub.name}.",
                updatedGameState = gameState,
                updatedWorldDatabase = worldDatabase
            )
        }

        // 2. Financial & Budget Checks (Never allow negative budgets or balance)
        val requiredCash = offer.upfrontFee + terms.signingBonus
        if (buyingClub.isUserControlled) {
            if (buyingClub.balance < requiredCash) {
                return TransferExecutionResult(
                    success = false,
                    errorMessage = "Insufficient club funds and balance! Transfer budget/funds required: ${PlayerMarketValueCalculator.formatCurrency(requiredCash)}, but balance is ${PlayerMarketValueCalculator.formatCurrency(buyingClub.balance)}.",
                    updatedGameState = gameState,
                    updatedWorldDatabase = worldDatabase
                )
            }
            if (buyingClub.transferBudget < offer.upfrontFee) {
                return TransferExecutionResult(
                    success = false,
                    errorMessage = "Insufficient transfer budget! Required: ${PlayerMarketValueCalculator.formatCurrency(offer.upfrontFee)}, Available: ${PlayerMarketValueCalculator.formatCurrency(buyingClub.transferBudget)}.",
                    updatedGameState = gameState,
                    updatedWorldDatabase = worldDatabase
                )
            }
            val existingWage = if (negotiation.type == TransferType.CONTRACT_RENEWAL) player.effectiveWeeklyWage else 0L
            val effectiveWageImpact = if (negotiation.type == TransferType.LOAN) {
                (terms.weeklyWage * offer.loanWageContributionPercent) / 100
            } else {
                terms.weeklyWage
            }
            val newWeeklyWageSpend = buyingClub.weeklyWageSpend - existingWage + effectiveWageImpact
            if (newWeeklyWageSpend > buyingClub.weeklyWageBudget) {
                return TransferExecutionResult(
                    success = false,
                    errorMessage = "Signing exceeds weekly wage budget! Projected spend: £${"%,d".format(newWeeklyWageSpend)}, Budget: £${"%,d".format(buyingClub.weeklyWageBudget)}.",
                    updatedGameState = gameState,
                    updatedWorldDatabase = worldDatabase
                )
            }
        }

        // 3. Construct Updated Player Object
        val updatedContractExpiry = when (negotiation.type) {
            TransferType.CONTRACT_RENEWAL -> gameState.seasonYear + terms.contractLengthYears
            TransferType.PERMANENT, TransferType.FREE_AGENT -> gameState.seasonYear + terms.contractLengthYears
            TransferType.LOAN -> gameState.seasonYear + when (offer.loanDurationMonths) {
                3, 6, 12 -> 1
                24 -> 2
                else -> 1
            }
        }

        val loanAgreement = if (negotiation.type == TransferType.LOAN) {
            com.example.domain.loan.LoanAgreement(
                id = "loan_${UUID.randomUUID().toString().take(8)}",
                playerId = player.id,
                playerName = player.name,
                playerPosition = player.position,
                playerAge = player.age,
                parentClubId = negotiation.fromClubId,
                parentClubName = negotiation.fromClubName,
                borrowingClubId = buyingClub.id,
                borrowingClubName = buyingClub.name,
                startDate = gameState.calendarDate,
                endDate = "${gameState.seasonYear + 1}-05-31",
                seasonYear = gameState.seasonYear,
                durationType = when (offer.loanDurationMonths) {
                    3 -> com.example.domain.loan.LoanDurationType.SHORT_TERM_3_MONTHS
                    6 -> com.example.domain.loan.LoanDurationType.SHORT_TERM_6_MONTHS
                    24 -> com.example.domain.loan.LoanDurationType.MULTI_SEASON_2_YEARS
                    else -> com.example.domain.loan.LoanDurationType.FULL_SEASON
                },
                durationMonths = offer.loanDurationMonths,
                upfrontFee = offer.upfrontFee,
                wageContributionPercent = offer.loanWageContributionPercent,
                canRecallEarly = offer.loanCanRecallEarly,
                canBeExtended = offer.loanCanBeExtended,
                purchaseOptionType = if (offer.loanIsMandatoryPurchase) com.example.domain.loan.PurchaseOptionType.MANDATORY_PURCHASE
                else if (offer.loanOptionalPurchaseFee != null && offer.loanOptionalPurchaseFee > 0L) com.example.domain.loan.PurchaseOptionType.OPTIONAL_PURCHASE
                else com.example.domain.loan.PurchaseOptionType.NONE,
                purchaseOptionPrice = offer.loanOptionalPurchaseFee ?: 0L,
                status = com.example.domain.loan.LoanStatus.ACTIVE,
                initialCa = player.ca,
                currentCa = player.ca,
                pa = player.pa,
                developmentNotes = listOf("${gameState.calendarDate}: Loan commenced with ${buyingClub.name}")
            )
        } else null

        val updatedPlayer = player.copy(
            contractExpiryYear = updatedContractExpiry,
            weeklyWage = if (negotiation.type == TransferType.LOAN) {
                (terms.weeklyWage * offer.loanWageContributionPercent) / 100
            } else {
                terms.weeklyWage
            },
            role = terms.squadRole,
            loanedFromClubId = if (negotiation.type == TransferType.LOAN) negotiation.fromClubId else null,
            loanExpiryYear = if (negotiation.type == TransferType.LOAN) updatedContractExpiry else null,
            loanAgreementId = loanAgreement?.id,
            originalWeeklyWage = player.effectiveWeeklyWage
        )

        // 4. Update Clubs in GameState
        val updatedClubs = gameState.clubs.map { club ->
            when (club.id) {
                buyingClub.id -> {
                    val newSquad = if (negotiation.type == TransferType.CONTRACT_RENEWAL) {
                        club.squad.map { if (it.id == updatedPlayer.id) updatedPlayer else it }
                    } else {
                        club.squad.filter { it.id != updatedPlayer.id } + updatedPlayer
                    }

                    club.copy(
                        squad = newSquad,
                        balance = club.balance - requiredCash,
                        transferBudget = (club.transferBudget - offer.upfrontFee).coerceAtLeast(0L)
                    )
                }
                negotiation.fromClubId -> {
                    // Remove player from selling club's squad and lineups
                    club.copy(
                        squad = club.squad.filter { it.id != player.id },
                        startingLineupIds = club.startingLineupIds.filter { it != player.id },
                        substituteIds = club.substituteIds.filter { it != player.id },
                        captainPlayerId = if (club.captainPlayerId == player.id) null else club.captainPlayerId,
                        balance = club.balance + offer.upfrontFee,
                        transferBudget = club.transferBudget + (offer.upfrontFee * 0.85).toLong()
                    )
                }
                else -> club
            }
        }

        // 5. Update WorldDatabase consistently
        val updatedWorldClubs = worldDatabase.clubs.toMutableMap()
        val updatedWorldPlayers = worldDatabase.players.toMutableMap()

        // Remove from seller in world database
        if (negotiation.fromClubId.isNotEmpty() && negotiation.type != TransferType.CONTRACT_RENEWAL) {
            val sellerWc = updatedWorldClubs[negotiation.fromClubId]
            if (sellerWc != null) {
                val newPids = sellerWc.playerIds.filter { it != player.id }
                val newFinances = sellerWc.finances.copy(
                    balance = sellerWc.finances.balance + offer.upfrontFee,
                    transferBudget = sellerWc.finances.transferBudget + (offer.upfrontFee * 0.85).toLong()
                )
                updatedWorldClubs[sellerWc.id] = sellerWc.copy(playerIds = newPids, finances = newFinances)
            }
        }

        // Add to buyer in world database
        val buyerWc = updatedWorldClubs[buyingClub.id]
        if (buyerWc != null) {
            val newPids = if (buyerWc.playerIds.contains(player.id)) buyerWc.playerIds else buyerWc.playerIds + player.id
            val newFinances = buyerWc.finances.copy(
                balance = buyerWc.finances.balance - requiredCash,
                transferBudget = (buyerWc.finances.transferBudget - offer.upfrontFee).coerceAtLeast(0L)
            )
            updatedWorldClubs[buyerWc.id] = buyerWc.copy(playerIds = newPids, finances = newFinances)
        }

        // Update WorldPlayer entity
        val wp = updatedWorldPlayers[player.id]
        if (wp != null) {
            updatedWorldPlayers[player.id] = wp.copy(
                clubId = buyingClub.id,
                contractExpiryYear = updatedContractExpiry
            )
        }

        val updatedWorldDb = worldDatabase.copy(
            clubs = updatedWorldClubs,
            players = updatedWorldPlayers
        )

        // 6. Record Transfer History
        val historyRecord = TransferHistoryRecord(
            id = "tf_${UUID.randomUUID().toString().take(8)}",
            playerId = player.id,
            playerName = player.name,
            fromClubId = negotiation.fromClubId,
            fromClubName = negotiation.fromClubName,
            toClubId = buyingClub.id,
            toClubName = buyingClub.name,
            fee = if (negotiation.type == TransferType.PERMANENT) offer.upfrontFee else 0L,
            type = negotiation.type,
            date = gameState.calendarDate,
            seasonYear = gameState.seasonYear,
            details = when (negotiation.type) {
                TransferType.PERMANENT -> "Permanent transfer for ${PlayerMarketValueCalculator.formatCurrency(offer.upfrontFee)}"
                TransferType.FREE_AGENT -> "Signed on a free transfer"
                TransferType.LOAN -> "Season-long loan (${offer.loanWageContributionPercent}% wage cover)"
                TransferType.CONTRACT_RENEWAL -> "Signed contract renewal until $updatedContractExpiry (£${"%,d".format(terms.weeklyWage)}/wk)"
            }
        )

        // 7. Update GameState with completed negotiation and history
        val updatedNegotiations = gameState.activeNegotiations.map {
            if (it.id == negotiation.id) {
                it.copy(
                    stage = DealStage.COMPLETED,
                    statusMessage = "Transfer successfully finalized on ${gameState.calendarDate}.",
                    dateResolved = gameState.calendarDate
                )
            } else it
        }

        val transferEvent = com.example.domain.events.WorldEventEngine.generateTransferEvent(
            record = historyRecord,
            date = gameState.calendarDate,
            seasonYear = gameState.seasonYear,
            matchday = gameState.currentMatchday,
            userClubId = gameState.userClubId
        )

        val updatedGameState = gameState.copy(
            clubs = updatedClubs,
            activeNegotiations = updatedNegotiations,
            transferHistory = listOf(historyRecord) + gameState.transferHistory,
            worldEvents = listOf(transferEvent) + gameState.worldEvents,
            activeLoans = if (loanAgreement != null) gameState.activeLoans + loanAgreement else gameState.activeLoans
        )

        return TransferExecutionResult(
            success = true,
            updatedGameState = updatedGameState,
            updatedWorldDatabase = updatedWorldDb,
            completedRecord = historyRecord
        )
    }

    private fun findPlayer(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        playerId: String,
        negotiation: TransferNegotiation? = null
    ): Player? {
        // First check active clubs
        for (club in gameState.clubs) {
            val p = club.squad.find { it.id == playerId }
            if (p != null) return p
        }
        // Fallback to world database
        val wp = worldDatabase.players[playerId]
        if (wp != null) {
            val demonym = worldDatabase.nationalities[wp.nationalityId]?.demonym ?: "English"
            return wp.toPlayer(demonym)
        }
        // Fallback to negotiation metadata (e.g. Free Agents, synthetic signees)
        if (negotiation != null && negotiation.playerId == playerId) {
            return Player(
                id = negotiation.playerId,
                name = negotiation.playerName,
                age = negotiation.playerAge,
                position = negotiation.playerPosition,
                pace = 70, passing = 70, shooting = 70, defending = 70, stamina = 70, morale = 70
            )
        }
        return null
    }
}
