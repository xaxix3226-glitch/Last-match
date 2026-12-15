package com.example.domain.loan

import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.domain.ai.AiActionType
import com.example.domain.ai.AiTransferDecision
import com.example.domain.transfer.TransferEvaluationEngine
import com.example.world.model.WorldDatabase
import java.util.UUID
import kotlin.random.Random

data class AiLoanStepResult(
    val updatedGameState: GameState,
    val updatedWorldDatabase: WorldDatabase,
    val recordedDecisions: List<AiTransferDecision>,
    val notification: String? = null
)

object AiLoanDirectorEngine {

    /**
     * Executes AI loan market decisions:
     * - AI clubs offering youth prospects and surplus players for loan
     * - AI clubs finding loan reinforcements for thin positions
     * - Negotiating terms (wage contributions, fees, purchase clauses)
     * - Evaluating loan-to-buy triggers for top-performing loan players
     */
    fun processMatchdayAiLoans(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        seed: Long? = null
    ): AiLoanStepResult {
        val currentDate = gameState.calendarDate
        val isWindowOpen = TransferEvaluationEngine.isTransferWindowOpen(currentDate)

        var state = gameState
        var worldDb = worldDatabase
        val decisions = mutableListOf<AiTransferDecision>()
        var userNotice: String? = null

        val rng = if (seed != null) Random(seed + gameState.currentMatchday * 31L) else Random(System.currentTimeMillis())

        // 1. Process active loans for potential purchase clauses (can occur during open window or approaching expiry)
        val activeLoansWithBuyOption = state.activeLoans.filter {
            it.isActive && it.hasBuyClause && !it.hasMandatoryBuy
        }
        for (agreement in activeLoansWithBuyOption) {
            val borrowingClub = state.clubs.firstOrNull { it.id == agreement.borrowingClubId } ?: continue
            if (borrowingClub.isUserControlled) continue // Let user make purchase decision for user club

            // AI triggers buy option if player has played regularly and performed well
            val isValuable = agreement.appearancesOnLoan >= 6 && agreement.averageRatingOnLoan >= 7.15f
            val canAfford = borrowingClub.balance >= agreement.purchaseOptionPrice &&
                    borrowingClub.transferBudget >= agreement.purchaseOptionPrice

            if (isValuable && canAfford && rng.nextDouble() < 0.40) {
                val buyRes = LoanExecutionEngine.executePurchaseClause(state, worldDb, agreement.id)
                if (buyRes.success) {
                    state = buyRes.updatedGameState
                    worldDb = buyRes.updatedWorldDatabase
                    decisions.add(
                        AiTransferDecision(
                            id = "dec_buy_${UUID.randomUUID().toString().take(8)}",
                            matchday = state.currentMatchday,
                            date = currentDate,
                            clubId = borrowingClub.id,
                            clubName = borrowingClub.name,
                            actionType = AiActionType.BUY_PLAYER,
                            targetPlayerId = agreement.playerId,
                            targetPlayerName = agreement.playerName,
                            financialTerms = "Activated purchase clause for £${"%,d".format(agreement.purchaseOptionPrice)}",
                            decisionReason = "Excellent loan performances (Rating: ${"%.2f".format(agreement.averageRatingOnLoan)}, ${agreement.appearancesOnLoan} apps)."
                        )
                    )
                    if (agreement.parentClubId == state.userClubId) {
                        userNotice = "${borrowingClub.name} has exercised their option to buy ${agreement.playerName} for £${"%,d".format(agreement.purchaseOptionPrice)}!"
                    }
                }
            }
        }

        // 2. Only process new loan transfers if window is open
        if (!isWindowOpen) {
            return AiLoanStepResult(state, worldDb, decisions, userNotice)
        }

        val aiClubs = state.clubs.filter { !it.isUserControlled }.shuffled(rng)
        if (aiClubs.size < 2) {
            return AiLoanStepResult(state, worldDb, decisions, userNotice)
        }

        // Pick a pair of AI clubs to evaluate loan arrangement
        val lendingClub = aiClubs.firstOrNull { club ->
            club.squad.any { it.age in 17..21 && it.pa >= 78 && it.id !in club.startingLineupIds && !it.isLoaned }
        }

        val borrowingClub = aiClubs.firstOrNull { it.id != lendingClub?.id && it.squad.size < 30 }

        if (lendingClub != null && borrowingClub != null) {
            // Find best candidate for developmental loan
            val candidate = lendingClub.squad.filter {
                it.age in 17..21 && it.pa >= 78 && it.id !in lendingClub.startingLineupIds && !it.isLoaned
            }.maxByOrNull { it.pa }

            if (candidate != null) {
                val wageContribution = if (candidate.effectiveWeeklyWage > 10_000L) 60 else 100
                val terms = LoanOfferTerms(
                    durationType = LoanDurationType.FULL_SEASON,
                    upfrontFee = 0L,
                    wageContributionPercent = wageContribution,
                    canRecallEarly = true,
                    canBeExtended = true,
                    purchaseOptionType = if (rng.nextDouble() < 0.25) PurchaseOptionType.OPTIONAL_PURCHASE else PurchaseOptionType.NONE,
                    purchaseOptionPrice = (candidate.ca * candidate.ca * 1200L).coerceAtLeast(1_000_000L)
                )

                val loanResult = LoanExecutionEngine.executeLoanAgreement(
                    gameState = state,
                    worldDatabase = worldDb,
                    playerId = candidate.id,
                    parentClubId = lendingClub.id,
                    borrowingClubId = borrowingClub.id,
                    terms = terms
                )

                if (loanResult.success && loanResult.agreement != null) {
                    state = loanResult.updatedGameState
                    worldDb = loanResult.updatedWorldDatabase

                    decisions.add(
                        AiTransferDecision(
                            id = "dec_loan_${UUID.randomUUID().toString().take(8)}",
                            matchday = state.currentMatchday,
                            date = currentDate,
                            clubId = borrowingClub.id,
                            clubName = borrowingClub.name,
                            actionType = AiActionType.LOAN_IN,
                            targetPlayerId = candidate.id,
                            targetPlayerName = candidate.name,
                            financialTerms = "Loan from ${lendingClub.name} ($wageContribution% wages)",
                            decisionReason = "Developmental loan to gain first-team minutes and bolster squad depth."
                        )
                    )
                }
            }
        }

        return AiLoanStepResult(state, worldDb, decisions, userNotice)
    }
}
