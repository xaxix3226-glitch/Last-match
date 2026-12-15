package com.example.domain.loan

import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.domain.history.PlayerSeasonStats
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.transfer.DealStage
import com.example.domain.transfer.TransferEvaluationEngine
import com.example.domain.transfer.TransferHistoryRecord
import com.example.domain.transfer.TransferType
import com.example.world.model.WorldDatabase
import java.util.UUID

data class LoanOperationResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val updatedGameState: GameState,
    val updatedWorldDatabase: WorldDatabase,
    val agreement: LoanAgreement? = null,
    val notification: String? = null
)

object LoanExecutionEngine {

    /**
     * Validates proposed loan terms against financial constraints, contract rules,
     * roster limitations, and transfer window regulations.
     */
    fun validateLoanAgreement(
        gameState: GameState,
        playerId: String,
        parentClubId: String,
        borrowingClubId: String,
        terms: LoanOfferTerms,
        ignoreWindowForEmergency: Boolean = false
    ): LoanValidationResult {
        if (parentClubId == borrowingClubId) {
            return LoanValidationResult(false, "Cannot loan a player to the same club.")
        }

        val parentClub = gameState.clubs.firstOrNull { it.id == parentClubId }
            ?: return LoanValidationResult(false, "Parent club not found.")
        val borrowingClub = gameState.clubs.firstOrNull { it.id == borrowingClubId }
            ?: return LoanValidationResult(false, "Borrowing club not found.")

        val player = parentClub.squad.firstOrNull { it.id == playerId }
            ?: return LoanValidationResult(false, "Player not found in parent club's active squad.")

        // 1. Prevent multiple simultaneous loans or duplicate players
        if (player.isLoaned || gameState.activeLoans.any { it.playerId == playerId && it.isActive }) {
            return LoanValidationResult(false, "${player.name} is already registered on loan to another club.")
        }

        if (borrowingClub.squad.any { it.id == playerId }) {
            return LoanValidationResult(false, "${player.name} is already registered with ${borrowingClub.name}.")
        }

        // 2. Transfer window checks
        val isWindowOpen = TransferEvaluationEngine.isTransferWindowOpen(gameState.calendarDate)
        if (!isWindowOpen && !ignoreWindowForEmergency) {
            return LoanValidationResult(false, "The transfer window is currently closed. Loans can only be registered during open transfer windows.")
        }

        // 3. Parent contract duration check:
        // Parent contract must extend beyond the loan duration
        val loanEndYear = gameState.seasonYear + when (terms.durationType) {
            LoanDurationType.SHORT_TERM_3_MONTHS, LoanDurationType.SHORT_TERM_6_MONTHS, LoanDurationType.FULL_SEASON -> 1
            LoanDurationType.MULTI_SEASON_2_YEARS -> 2
        }
        if (player.contractExpiryYear < loanEndYear) {
            return LoanValidationResult(
                false,
                "${player.name}'s contract at ${parentClub.name} expires in ${player.contractExpiryYear}. A loan requires a contract extending at least through $loanEndYear."
            )
        }

        // 4. Financial and budget validation
        if (terms.upfrontFee > 0L) {
            if (borrowingClub.balance < terms.upfrontFee) {
                return LoanValidationResult(
                    false,
                    "${borrowingClub.name} has insufficient bank balance (£${"%,d".format(borrowingClub.balance)}) to pay the £${"%,d".format(terms.upfrontFee)} upfront loan fee."
                )
            }
            if (borrowingClub.transferBudget < terms.upfrontFee) {
                return LoanValidationResult(
                    false,
                    "${borrowingClub.name} has insufficient transfer budget (£${"%,d".format(borrowingClub.transferBudget)}) for the £${"%,d".format(terms.upfrontFee)} loan fee."
                )
            }
        }

        // Wage contribution validation
        val wageShare = (player.effectiveWeeklyWage * terms.wageContributionPercent) / 100
        val projectedWageSpend = borrowingClub.weeklyWageSpend + wageShare
        if (projectedWageSpend > borrowingClub.weeklyWageBudget) {
            return LoanValidationResult(
                false,
                "Wage contribution (£${"%,d".format(wageShare)}/wk) exceeds ${borrowingClub.name}'s weekly wage budget! Projected spend: £${"%,d".format(projectedWageSpend)}, Budget: £${"%,d".format(borrowingClub.weeklyWageBudget)}."
            )
        }

        // 5. Squad roster size check (maximum 35 players)
        if (borrowingClub.squad.size >= 35) {
            return LoanValidationResult(false, "${borrowingClub.name}'s squad is at maximum registration capacity (35 players).")
        }

        return LoanValidationResult(true)
    }

    /**
     * Executes a loan agreement atomically:
     * - Validates rules and budgets
     * - Deducts loan fees from borrower and credits parent
     * - Moves player between squads without duplication
     * - Creates persistent LoanAgreement entity
     * - Updates WorldDatabase
     * - Logs TransferHistoryRecord
     */
    fun executeLoanAgreement(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        playerId: String,
        parentClubId: String,
        borrowingClubId: String,
        terms: LoanOfferTerms,
        ignoreWindowForEmergency: Boolean = false
    ): LoanOperationResult {
        val validation = validateLoanAgreement(gameState, playerId, parentClubId, borrowingClubId, terms, ignoreWindowForEmergency)
        if (!validation.isValid) {
            return LoanOperationResult(
                success = false,
                errorMessage = validation.errorMessage,
                updatedGameState = gameState,
                updatedWorldDatabase = worldDatabase
            )
        }

        val parentClub = gameState.clubs.first { it.id == parentClubId }
        val borrowingClub = gameState.clubs.first { it.id == borrowingClubId }
        val player = parentClub.squad.first { it.id == playerId }

        val durationMonths = terms.durationType.months
        val expiryYear = gameState.seasonYear + when (terms.durationType) {
            LoanDurationType.SHORT_TERM_3_MONTHS, LoanDurationType.SHORT_TERM_6_MONTHS, LoanDurationType.FULL_SEASON -> 1
            LoanDurationType.MULTI_SEASON_2_YEARS -> 2
        }

        val endDate = calculateEndDate(gameState.calendarDate, terms.durationType)
        val agreementId = "loan_${UUID.randomUUID().toString().take(8)}"

        val agreement = LoanAgreement(
            id = agreementId,
            playerId = player.id,
            playerName = player.name,
            playerPosition = player.position,
            playerAge = player.age,
            parentClubId = parentClub.id,
            parentClubName = parentClub.name,
            borrowingClubId = borrowingClub.id,
            borrowingClubName = borrowingClub.name,
            startDate = gameState.calendarDate,
            endDate = endDate,
            seasonYear = gameState.seasonYear,
            durationType = terms.durationType,
            durationMonths = durationMonths,
            upfrontFee = terms.upfrontFee,
            wageContributionPercent = terms.wageContributionPercent,
            canRecallEarly = terms.canRecallEarly,
            canBeExtended = terms.canBeExtended,
            purchaseOptionType = terms.purchaseOptionType,
            purchaseOptionPrice = terms.purchaseOptionPrice,
            status = LoanStatus.ACTIVE,
            initialCa = player.ca,
            currentCa = player.ca,
            pa = player.pa,
            developmentNotes = listOf("${gameState.calendarDate}: Loan commenced with ${borrowingClub.name} (${terms.durationType.label})")
        )

        // Adjust player object
        val borrowerWeeklyWage = (player.effectiveWeeklyWage * terms.wageContributionPercent) / 100
        val updatedPlayer = player.copy(
            loanedFromClubId = parentClub.id,
            loanExpiryYear = expiryYear,
            loanAgreementId = agreementId,
            originalWeeklyWage = player.effectiveWeeklyWage,
            weeklyWage = borrowerWeeklyWage
        )

        // Update clubs in GameState
        val updatedClubs = gameState.clubs.map { club ->
            when (club.id) {
                borrowingClub.id -> {
                    club.copy(
                        squad = club.squad.filter { it.id != player.id } + updatedPlayer,
                        balance = club.balance - terms.upfrontFee,
                        transferBudget = (club.transferBudget - terms.upfrontFee).coerceAtLeast(0L)
                    )
                }
                parentClub.id -> {
                    club.copy(
                        squad = club.squad.filter { it.id != player.id },
                        startingLineupIds = club.startingLineupIds.filter { it != player.id },
                        substituteIds = club.substituteIds.filter { it != player.id },
                        captainPlayerId = if (club.captainPlayerId == player.id) null else club.captainPlayerId,
                        balance = club.balance + terms.upfrontFee,
                        transferBudget = club.transferBudget + (terms.upfrontFee * 0.85).toLong()
                    )
                }
                else -> club
            }
        }

        // Update WorldDatabase consistently
        val updatedWorldClubs = worldDatabase.clubs.toMutableMap()
        val updatedWorldPlayers = worldDatabase.players.toMutableMap()

        val parentWc = updatedWorldClubs[parentClub.id]
        if (parentWc != null) {
            updatedWorldClubs[parentClub.id] = parentWc.copy(
                playerIds = parentWc.playerIds.filter { it != player.id },
                finances = parentWc.finances.copy(
                    balance = parentWc.finances.balance + terms.upfrontFee,
                    transferBudget = parentWc.finances.transferBudget + (terms.upfrontFee * 0.85).toLong()
                )
            )
        }

        val borrowerWc = updatedWorldClubs[borrowingClub.id]
        if (borrowerWc != null) {
            val pids = if (borrowerWc.playerIds.contains(player.id)) borrowerWc.playerIds else borrowerWc.playerIds + player.id
            updatedWorldClubs[borrowingClub.id] = borrowerWc.copy(
                playerIds = pids,
                finances = borrowerWc.finances.copy(
                    balance = borrowerWc.finances.balance - terms.upfrontFee,
                    transferBudget = (borrowerWc.finances.transferBudget - terms.upfrontFee).coerceAtLeast(0L)
                )
            )
        }

        val wp = updatedWorldPlayers[player.id]
        if (wp != null) {
            updatedWorldPlayers[player.id] = wp.copy(
                clubId = borrowingClub.id
            )
        }

        val updatedWorldDb = worldDatabase.copy(
            clubs = updatedWorldClubs,
            players = updatedWorldPlayers
        )

        // Transfer history record
        val historyRecord = TransferHistoryRecord(
            id = "tf_loan_${UUID.randomUUID().toString().take(8)}",
            playerId = player.id,
            playerName = player.name,
            fromClubId = parentClub.id,
            fromClubName = parentClub.name,
            toClubId = borrowingClub.id,
            toClubName = borrowingClub.name,
            fee = terms.upfrontFee,
            type = TransferType.LOAN,
            date = gameState.calendarDate,
            seasonYear = gameState.seasonYear,
            details = "Loan move: ${terms.durationType.label}, ${terms.wageContributionPercent}% wages covered" +
                    (if (terms.purchaseOptionType != PurchaseOptionType.NONE) ", ${terms.purchaseOptionType.label}: £${"%,d".format(terms.purchaseOptionPrice)}" else "")
        )

        val updatedGameState = gameState.copy(
            clubs = updatedClubs,
            activeLoans = gameState.activeLoans + agreement,
            transferHistory = listOf(historyRecord) + gameState.transferHistory
        )

        val notice = "${player.name} has completed a loan move to ${borrowingClub.name} (${terms.durationType.label})."
        return LoanOperationResult(
            success = true,
            updatedGameState = updatedGameState,
            updatedWorldDatabase = updatedWorldDb,
            agreement = agreement,
            notification = notice
        )
    }

    /**
     * Recalls a player from loan back to their parent club early.
     * Enforces contractual permission (`canRecallEarly == true`).
     */
    fun recallPlayerFromLoan(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        agreementId: String,
        ignoreWindowForEmergency: Boolean = false
    ): LoanOperationResult {
        val agreement = gameState.activeLoans.firstOrNull { it.id == agreementId }
            ?: return LoanOperationResult(false, "Loan agreement not found.", gameState, worldDatabase)

        if (!agreement.isActive) {
            return LoanOperationResult(false, "This loan is already closed or completed.", gameState, worldDatabase)
        }

        if (!agreement.canRecallEarly) {
            return LoanOperationResult(
                false,
                "Early recall is prohibited by this agreement (${agreement.parentClubName} agreed to no recall clause).",
                gameState,
                worldDatabase
            )
        }

        val isWindowOpen = TransferEvaluationEngine.isTransferWindowOpen(gameState.calendarDate)
        if (!isWindowOpen && !ignoreWindowForEmergency) {
            return LoanOperationResult(
                false,
                "Players can only be recalled from loan during open transfer windows.",
                gameState,
                worldDatabase
            )
        }

        val parentClub = gameState.clubs.firstOrNull { it.id == agreement.parentClubId }
            ?: return LoanOperationResult(false, "Parent club not found.", gameState, worldDatabase)
        val borrowingClub = gameState.clubs.firstOrNull { it.id == agreement.borrowingClubId }
            ?: return LoanOperationResult(false, "Borrowing club not found.", gameState, worldDatabase)

        val player = borrowingClub.squad.firstOrNull { it.id == agreement.playerId }
            ?: return LoanOperationResult(false, "Player not found in borrower's squad.", gameState, worldDatabase)

        // Restore original wages and remove loan pointers
        val restoredWage = if (player.originalWeeklyWage > 0L) player.originalWeeklyWage else player.effectiveWeeklyWage
        val restoredPlayer = player.copy(
            loanedFromClubId = null,
            loanExpiryYear = null,
            loanAgreementId = null,
            weeklyWage = restoredWage
        )

        val updatedClubs = gameState.clubs.map { club ->
            when (club.id) {
                borrowingClub.id -> {
                    club.copy(
                        squad = club.squad.filter { it.id != player.id },
                        startingLineupIds = club.startingLineupIds.filter { it != player.id },
                        substituteIds = club.substituteIds.filter { it != player.id }
                    )
                }
                parentClub.id -> {
                    club.copy(
                        squad = club.squad.filter { it.id != player.id } + restoredPlayer
                    )
                }
                else -> club
            }
        }

        // Update WorldDatabase
        val updatedWorldClubs = worldDatabase.clubs.toMutableMap()
        val updatedWorldPlayers = worldDatabase.players.toMutableMap()

        val borrowerWc = updatedWorldClubs[borrowingClub.id]
        if (borrowerWc != null) {
            updatedWorldClubs[borrowingClub.id] = borrowerWc.copy(
                playerIds = borrowerWc.playerIds.filter { it != player.id }
            )
        }

        val parentWc = updatedWorldClubs[parentClub.id]
        if (parentWc != null) {
            val pids = if (parentWc.playerIds.contains(player.id)) parentWc.playerIds else parentWc.playerIds + player.id
            updatedWorldClubs[parentClub.id] = parentWc.copy(playerIds = pids)
        }

        val wp = updatedWorldPlayers[player.id]
        if (wp != null) {
            updatedWorldPlayers[player.id] = wp.copy(clubId = parentClub.id)
        }

        val updatedWorldDb = worldDatabase.copy(
            clubs = updatedWorldClubs,
            players = updatedWorldPlayers
        )

        val updatedAgreement = agreement.copy(
            status = LoanStatus.RECALLED,
            currentCa = player.ca,
            developmentNotes = agreement.developmentNotes + "${gameState.calendarDate}: Recalled early by ${parentClub.name}"
        )

        val updatedGameState = gameState.copy(
            clubs = updatedClubs,
            activeLoans = gameState.activeLoans.map { if (it.id == agreement.id) updatedAgreement else it }
        )

        return LoanOperationResult(
            success = true,
            updatedGameState = updatedGameState,
            updatedWorldDatabase = updatedWorldDb,
            agreement = updatedAgreement,
            notification = "${player.name} has been recalled from loan and rejoined ${parentClub.name}'s first-team squad."
        )
    }

    /**
     * Extends an active loan agreement by mutual agreement.
     */
    fun extendLoanAgreement(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        agreementId: String,
        additionalMonths: Int = 12
    ): LoanOperationResult {
        val agreement = gameState.activeLoans.firstOrNull { it.id == agreementId }
            ?: return LoanOperationResult(false, "Loan agreement not found.", gameState, worldDatabase)

        if (!agreement.isActive) {
            return LoanOperationResult(false, "Only active loans can be extended.", gameState, worldDatabase)
        }

        if (!agreement.canBeExtended) {
            return LoanOperationResult(false, "The loan agreement does not permit extensions.", gameState, worldDatabase)
        }

        val parentClub = gameState.clubs.firstOrNull { it.id == agreement.parentClubId }
        val borrowingClub = gameState.clubs.firstOrNull { it.id == agreement.borrowingClubId }
        val player = borrowingClub?.squad?.firstOrNull { it.id == agreement.playerId }
            ?: return LoanOperationResult(false, "Player not found.", gameState, worldDatabase)

        val newEndDate = calculateEndDateByMonths(agreement.endDate, additionalMonths)
        val newDurationMonths = agreement.durationMonths + additionalMonths
        val newExpiryYear = player.loanExpiryYear?.plus(additionalMonths / 12) ?: (gameState.seasonYear + 1)

        val updatedAgreement = agreement.copy(
            endDate = newEndDate,
            durationMonths = newDurationMonths,
            developmentNotes = agreement.developmentNotes + "${gameState.calendarDate}: Extended by $additionalMonths months (New end date: $newEndDate)"
        )

        val updatedPlayer = player.copy(loanExpiryYear = newExpiryYear)
        val updatedClubs = gameState.clubs.map { club ->
            if (club.id == borrowingClub.id) {
                club.copy(squad = club.squad.map { if (it.id == player.id) updatedPlayer else it })
            } else club
        }

        val updatedGameState = gameState.copy(
            clubs = updatedClubs,
            activeLoans = gameState.activeLoans.map { if (it.id == agreement.id) updatedAgreement else it }
        )

        return LoanOperationResult(
            success = true,
            updatedGameState = updatedGameState,
            updatedWorldDatabase = worldDatabase,
            agreement = updatedAgreement,
            notification = "${player.name}'s loan at ${borrowingClub.name} has been extended until $newEndDate."
        )
    }

    /**
     * Triggers an option-to-buy or executes a mandatory purchase clause.
     */
    fun executePurchaseClause(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        agreementId: String
    ): LoanOperationResult {
        val agreement = gameState.activeLoans.firstOrNull { it.id == agreementId }
            ?: return LoanOperationResult(false, "Loan agreement not found.", gameState, worldDatabase)

        if (!agreement.isActive) {
            return LoanOperationResult(false, "Loan agreement is not active.", gameState, worldDatabase)
        }

        if (agreement.purchaseOptionType == PurchaseOptionType.NONE || agreement.purchaseOptionPrice <= 0L) {
            return LoanOperationResult(false, "This loan agreement does not contain a purchase clause.", gameState, worldDatabase)
        }

        val borrowingClub = gameState.clubs.firstOrNull { it.id == agreement.borrowingClubId }
            ?: return LoanOperationResult(false, "Borrowing club not found.", gameState, worldDatabase)
        val parentClub = gameState.clubs.firstOrNull { it.id == agreement.parentClubId }
            ?: return LoanOperationResult(false, "Parent club not found.", gameState, worldDatabase)

        val player = borrowingClub.squad.firstOrNull { it.id == agreement.playerId }
            ?: return LoanOperationResult(false, "Player not found in borrowing squad.", gameState, worldDatabase)

        val purchasePrice = agreement.purchaseOptionPrice

        // Budget check
        if (borrowingClub.balance < purchasePrice) {
            return LoanOperationResult(
                false,
                "Insufficient club funds (£${"%,d".format(borrowingClub.balance)}) for purchase price of £${"%,d".format(purchasePrice)}.",
                gameState,
                worldDatabase
            )
        }
        if (borrowingClub.transferBudget < purchasePrice) {
            return LoanOperationResult(
                false,
                "Insufficient transfer budget (£${"%,d".format(borrowingClub.transferBudget)}) for purchase price of £${"%,d".format(purchasePrice)}.",
                gameState,
                worldDatabase
            )
        }

        // Convert player to permanent signing
        val permanentExpiryYear = gameState.seasonYear + 3
        val permanentWage = if (player.originalWeeklyWage > 0L) player.originalWeeklyWage else player.effectiveWeeklyWage

        val permanentPlayer = player.copy(
            contractExpiryYear = permanentExpiryYear,
            weeklyWage = permanentWage,
            loanedFromClubId = null,
            loanExpiryYear = null,
            loanAgreementId = null,
            originalWeeklyWage = 0L
        )

        val updatedClubs = gameState.clubs.map { club ->
            when (club.id) {
                borrowingClub.id -> {
                    club.copy(
                        squad = club.squad.map { if (it.id == player.id) permanentPlayer else it },
                        balance = club.balance - purchasePrice,
                        transferBudget = (club.transferBudget - purchasePrice).coerceAtLeast(0L)
                    )
                }
                parentClub.id -> {
                    club.copy(
                        balance = club.balance + purchasePrice,
                        transferBudget = club.transferBudget + (purchasePrice * 0.85).toLong()
                    )
                }
                else -> club
            }
        }

        // Update WorldDatabase finances and contracts
        val updatedWorldClubs = worldDatabase.clubs.toMutableMap()
        val updatedWorldPlayers = worldDatabase.players.toMutableMap()

        val borrowerWc = updatedWorldClubs[borrowingClub.id]
        if (borrowerWc != null) {
            updatedWorldClubs[borrowingClub.id] = borrowerWc.copy(
                finances = borrowerWc.finances.copy(
                    balance = borrowerWc.finances.balance - purchasePrice,
                    transferBudget = (borrowerWc.finances.transferBudget - purchasePrice).coerceAtLeast(0L)
                )
            )
        }

        val parentWc = updatedWorldClubs[parentClub.id]
        if (parentWc != null) {
            updatedWorldClubs[parentClub.id] = parentWc.copy(
                finances = parentWc.finances.copy(
                    balance = parentWc.finances.balance + purchasePrice,
                    transferBudget = parentWc.finances.transferBudget + (purchasePrice * 0.85).toLong()
                )
            )
        }

        val wp = updatedWorldPlayers[player.id]
        if (wp != null) {
            updatedWorldPlayers[player.id] = wp.copy(
                clubId = borrowingClub.id,
                contractExpiryYear = permanentExpiryYear
            )
        }

        val updatedWorldDb = worldDatabase.copy(
            clubs = updatedWorldClubs,
            players = updatedWorldPlayers
        )

        val updatedAgreement = agreement.copy(
            status = LoanStatus.COMPLETED_PURCHASED,
            currentCa = player.ca,
            developmentNotes = agreement.developmentNotes + "${gameState.calendarDate}: Purchase clause activated! Permanently signed for £${"%,d".format(purchasePrice)}"
        )

        val historyRecord = TransferHistoryRecord(
            id = "tf_buy_${UUID.randomUUID().toString().take(8)}",
            playerId = player.id,
            playerName = player.name,
            fromClubId = parentClub.id,
            fromClubName = parentClub.name,
            toClubId = borrowingClub.id,
            toClubName = borrowingClub.name,
            fee = purchasePrice,
            type = TransferType.PERMANENT,
            date = gameState.calendarDate,
            seasonYear = gameState.seasonYear,
            details = "Loan-to-Buy clause activated: Permanently signed for £${"%,d".format(purchasePrice)}."
        )

        val updatedGameState = gameState.copy(
            clubs = updatedClubs,
            activeLoans = gameState.activeLoans.map { if (it.id == agreement.id) updatedAgreement else it },
            transferHistory = listOf(historyRecord) + gameState.transferHistory
        )

        return LoanOperationResult(
            success = true,
            updatedGameState = updatedGameState,
            updatedWorldDatabase = updatedWorldDb,
            agreement = updatedAgreement,
            notification = "${borrowingClub.name} has triggered the purchase clause for ${player.name} (£${"%,d".format(purchasePrice)}). Player signed permanently!"
        )
    }

    /**
     * Checks and processes expired loans (e.g. at season transition or when calendar date passes endDate).
     * Handles mandatory purchases and returns non-purchased players to parent club safely without data loss.
     */
    fun processExpiredLoans(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        currentCalendarDate: String = gameState.calendarDate
    ): LoanOperationResult {
        var state = gameState
        var worldDb = worldDatabase
        val notifications = mutableListOf<String>()

        val activeLoansToProcess = state.activeLoans.filter { it.isActive }

        for (agreement in activeLoansToProcess) {
            val isExpired = isDatePastOrEqual(currentCalendarDate, agreement.endDate)
            if (!isExpired) continue

            // 1. Mandatory Purchase Clause Check
            if (agreement.hasMandatoryBuy) {
                val buyRes = executePurchaseClause(state, worldDb, agreement.id)
                if (buyRes.success) {
                    state = buyRes.updatedGameState
                    worldDb = buyRes.updatedWorldDatabase
                    notifications.add(buyRes.notification ?: "Mandatory purchase executed for ${agreement.playerName}")
                    continue
                }
            }

            // 2. Standard loan expiry: Return player to parent club
            val borrowingClub = state.clubs.firstOrNull { it.id == agreement.borrowingClubId }
            val parentClub = state.clubs.firstOrNull { it.id == agreement.parentClubId }
            val player = borrowingClub?.squad?.firstOrNull { it.id == agreement.playerId }

            if (borrowingClub != null && parentClub != null && player != null) {
                // Archive season appearances for borrowing club
                val loanSeasonEntry = PlayerSeasonStats(
                    seasonYear = agreement.seasonYear,
                    clubId = borrowingClub.id,
                    clubName = borrowingClub.name,
                    competitionId = state.competitionId,
                    competitionName = borrowingClub.divisionName,
                    appearances = agreement.appearancesOnLoan,
                    starts = agreement.startsOnLoan,
                    substituteAppearances = agreement.appearancesOnLoan - agreement.startsOnLoan,
                    minutesPlayed = agreement.minutesOnLoan,
                    goals = agreement.goalsOnLoan,
                    assists = agreement.assistsOnLoan,
                    cleanSheets = agreement.cleanSheetsOnLoan,
                    yellowCards = 0,
                    redCards = 0,
                    averageRating = agreement.averageRatingOnLoan
                )

                val restoredWage = if (player.originalWeeklyWage > 0L) player.originalWeeklyWage else player.effectiveWeeklyWage
                val restoredPlayer = player.copy(
                    loanedFromClubId = null,
                    loanExpiryYear = null,
                    loanAgreementId = null,
                    weeklyWage = restoredWage,
                    careerHistory = player.careerHistory + loanSeasonEntry
                )

                val updatedClubs = state.clubs.map { club ->
                    when (club.id) {
                        borrowingClub.id -> {
                            club.copy(
                                squad = club.squad.filter { it.id != player.id },
                                startingLineupIds = club.startingLineupIds.filter { it != player.id },
                                substituteIds = club.substituteIds.filter { it != player.id }
                            )
                        }
                        parentClub.id -> {
                            club.copy(
                                squad = club.squad.filter { it.id != player.id } + restoredPlayer
                            )
                        }
                        else -> club
                    }
                }

                // Update WorldDatabase
                val updatedWorldClubs = worldDb.clubs.toMutableMap()
                val updatedWorldPlayers = worldDb.players.toMutableMap()

                val bWc = updatedWorldClubs[borrowingClub.id]
                if (bWc != null) {
                    updatedWorldClubs[borrowingClub.id] = bWc.copy(
                        playerIds = bWc.playerIds.filter { it != player.id }
                    )
                }

                val pWc = updatedWorldClubs[parentClub.id]
                if (pWc != null) {
                    val pids = if (pWc.playerIds.contains(player.id)) pWc.playerIds else pWc.playerIds + player.id
                    updatedWorldClubs[parentClub.id] = pWc.copy(playerIds = pids)
                }

                val wp = updatedWorldPlayers[player.id]
                if (wp != null) {
                    updatedWorldPlayers[player.id] = wp.copy(clubId = parentClub.id)
                }

                worldDb = worldDb.copy(
                    clubs = updatedWorldClubs,
                    players = updatedWorldPlayers
                )

                val updatedAgreement = agreement.copy(
                    status = LoanStatus.COMPLETED_RETURNED,
                    currentCa = player.ca,
                    developmentNotes = agreement.developmentNotes + "$currentCalendarDate: Loan completed. Returned to ${parentClub.name}"
                )

                state = state.copy(
                    clubs = updatedClubs,
                    activeLoans = state.activeLoans.map { if (it.id == agreement.id) updatedAgreement else it }
                )

                notifications.add("${player.name}'s loan at ${borrowingClub.name} has concluded. The player has returned to ${parentClub.name}.")
            }
        }

        return LoanOperationResult(
            success = true,
            updatedGameState = state,
            updatedWorldDatabase = worldDb,
            notification = notifications.firstOrNull()
        )
    }

    fun calculateEndDate(startDate: String, durationType: LoanDurationType): String {
        return try {
            val parts = startDate.split("-")
            val year = parts[0].toInt()
            val month = parts[1].toInt()

            when (durationType) {
                LoanDurationType.SHORT_TERM_3_MONTHS -> calculateEndDateByMonths(startDate, 3)
                LoanDurationType.SHORT_TERM_6_MONTHS -> calculateEndDateByMonths(startDate, 6)
                LoanDurationType.FULL_SEASON -> {
                    val seasonEndYear = if (month >= 6) year + 1 else year
                    "%04d-05-31".format(seasonEndYear)
                }
                LoanDurationType.MULTI_SEASON_2_YEARS -> {
                    val seasonEndYear = if (month >= 6) year + 2 else year + 1
                    "%04d-05-31".format(seasonEndYear)
                }
            }
        } catch (_: Exception) {
            "2027-05-31"
        }
    }

    fun calculateEndDateByMonths(startDate: String, durationMonths: Int): String {
        return try {
            val parts = startDate.split("-")
            var year = parts[0].toInt()
            var month = parts[1].toInt()
            val day = parts[2].toInt().coerceIn(1, 28)

            month += durationMonths
            while (month > 12) {
                year += 1
                month -= 12
            }
            "%04d-%02d-%02d".format(year, month, day)
        } catch (_: Exception) {
            "2027-05-31"
        }
    }

    private fun isDatePastOrEqual(dateA: String, dateB: String): Boolean {
        return dateA >= dateB
    }
}
