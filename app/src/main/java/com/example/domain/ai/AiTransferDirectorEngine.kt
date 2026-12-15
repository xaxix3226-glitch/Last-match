package com.example.domain.ai

import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.DealStage
import com.example.domain.transfer.OfferDecision
import com.example.domain.transfer.PersonalTerms
import com.example.domain.transfer.TransferEvaluationEngine
import com.example.domain.transfer.TransferExecutionEngine
import com.example.domain.transfer.TransferNegotiation
import com.example.domain.transfer.TransferType
import com.example.world.model.WorldDatabase
import java.util.UUID
import kotlin.random.Random

data class AiSimulationStepResult(
    val updatedGameState: GameState,
    val updatedWorldDatabase: WorldDatabase,
    val recordedDecisions: List<AiTransferDecision>,
    val userCompetingBidNotification: String? = null
)

object AiTransferDirectorEngine {

    /**
     * Executes AI transfer activities across clubs for the current matchday.
     * Operates within open transfer windows, enforcing budgets, roster limits, and realistic club archetypes.
     */
    fun processMatchdayTransferActivity(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        seed: Long? = null
    ): AiSimulationStepResult {
        val currentDate = gameState.calendarDate
        val isWindowOpen = TransferEvaluationEngine.isTransferWindowOpen(currentDate)

        var currentState = gameState
        var currentWorldDb = worldDatabase
        val decisions = mutableListOf<AiTransferDecision>()
        var competingBidNotice: String? = null

        val rng = if (seed != null) Random(seed + gameState.currentMatchday) else Random(gameState.currentMatchday * 53L + 1013L)

        // Select AI clubs to assess this matchday (rotating batch of 3-5 clubs to keep processing lightweight)
        val aiClubs = currentState.clubs.filter { !it.isUserControlled }
        if (aiClubs.isEmpty()) {
            return AiSimulationStepResult(currentState, currentWorldDb, decisions)
        }

        val clubsWithExpiring = aiClubs.filter { club ->
            club.squad.any { it.contractExpiryYear <= currentState.seasonYear + 1 }
        }
        val remainingClubs = aiClubs.filter { it !in clubsWithExpiring }
        val clubsToProcess = (clubsWithExpiring.take(2) + remainingClubs.shuffled(rng)).take(4)

        for (aiClub in clubsToProcess) {
            val assessment = AiSquadAssessmentEngine.assessSquad(aiClub, currentState.seasonYear)
            val personality = AiSquadAssessmentEngine.determineClubPersonality(aiClub)

            // --- 1. Process Expiring Contracts (Can occur anytime during the year) ---
            if (assessment.expiringContractPlayers.isNotEmpty()) {
                val playerToRenewId = assessment.expiringContractPlayers.first()
                val playerToRenew = aiClub.squad.firstOrNull { it.id == playerToRenewId }

                val expectedWage = if (playerToRenew != null) TransferEvaluationEngine.calculateExpectedWage(playerToRenew) else 0L
                val newWage = if (playerToRenew != null) maxOf((playerToRenew.effectiveWeeklyWage * 1.15).toLong(), expectedWage) else 0L
                val wageIncrease = if (playerToRenew != null) newWage - playerToRenew.effectiveWeeklyWage else 0L

                if (playerToRenew != null && aiClub.weeklyWageSpend + wageIncrease <= aiClub.weeklyWageBudget) {
                    val renewalTerms = PersonalTerms(
                        weeklyWage = newWage,
                        contractLengthYears = rng.nextInt(2, 5),
                        signingBonus = newWage * 2,
                        squadRole = "First Team Regular"
                    )

                    val renewalResult = TransferEvaluationEngine.evaluatePersonalTerms(
                        player = playerToRenew,
                        terms = renewalTerms,
                        toClub = aiClub,
                        isRenewal = true
                    )

                    val agreedTerms = when (renewalResult.decision) {
                        OfferDecision.ACCEPT -> renewalTerms
                        OfferDecision.COUNTEROFFER -> {
                            val counter = renewalResult.counterTerms
                            if (counter != null && aiClub.weeklyWageSpend + (counter.weeklyWage - playerToRenew.effectiveWeeklyWage) <= aiClub.weeklyWageBudget) {
                                counter
                            } else renewalTerms
                        }
                        OfferDecision.REJECT -> null
                    }

                    if (agreedTerms != null) {
                        val renewalNeg = TransferNegotiation(
                            id = "ai_ren_${UUID.randomUUID().toString().take(8)}",
                            playerId = playerToRenew.id,
                            playerName = playerToRenew.name,
                            playerAge = playerToRenew.age,
                            playerPosition = playerToRenew.position,
                            fromClubId = aiClub.id,
                            fromClubName = aiClub.name,
                            toClubId = aiClub.id,
                            toClubName = aiClub.name,
                            type = TransferType.CONTRACT_RENEWAL,
                            stage = DealStage.TERMS_ACCEPTED,
                            clubOffer = ClubOfferTerms(upfrontFee = 0L),
                            personalTerms = agreedTerms,
                            statusMessage = "Contract renewed",
                            dateInitiated = currentDate
                        )

                        val exec = TransferExecutionEngine.finalizeTransfer(currentState, currentWorldDb, renewalNeg)
                        if (exec.success) {
                            currentState = exec.updatedGameState
                            currentWorldDb = exec.updatedWorldDatabase

                            decisions.add(
                                AiTransferDecision(
                                    id = "dec_${UUID.randomUUID().toString().take(8)}",
                                    matchday = currentState.currentMatchday,
                                    date = currentDate,
                                    clubId = aiClub.id,
                                    clubName = aiClub.name,
                                    actionType = AiActionType.RENEW_CONTRACT,
                                    targetPlayerId = playerToRenew.id,
                                    targetPlayerName = playerToRenew.name,
                                    financialTerms = "£${"%,d".format(newWage)}/wk until ${currentState.seasonYear + renewalTerms.contractLengthYears}",
                                    decisionReason = "Renewed core squad member with expiring contract approaching expiry."
                                )
                            )
                        }
                    }
                }
            }

            // --- 2. Check for Competing Bids against User Negotiations ---
            if (isWindowOpen && currentState.activeNegotiations.isNotEmpty()) {
                val userTargetNeg = currentState.activeNegotiations.firstOrNull { neg ->
                    neg.isPendingAction && neg.fromClubId != aiClub.id && neg.toClubId != aiClub.id &&
                            aiClub.balance >= (neg.clubOffer.upfrontFee * 1.1).toLong()
                }

                if (userTargetNeg != null) {
                    val playerTarget = findCandidatePlayer(currentState, currentWorldDb, userTargetNeg.playerId)
                    if (playerTarget != null && assessment.identifiedNeeds.any { it.category == playerTarget.position.category }) {
                        // AI club submits competing bid!
                        val competingFee = (userTargetNeg.clubOffer.upfrontFee * 1.15).toLong()
                        if (competingFee <= aiClub.transferBudget && aiClub.squad.size < 28) {
                            val competingNotice = "⚡ Competing Bid Alert: ${aiClub.name} have entered the race for ${playerTarget.name} with an improved offer of ${PlayerMarketValueCalculator.formatCurrency(competingFee)}!"
                            competingBidNotice = competingNotice

                            // Update user negotiation status with notice of rival bid
                            val updatedUserNegs = currentState.activeNegotiations.map {
                                if (it.id == userTargetNeg.id) {
                                    it.copy(statusMessage = "Rival bid received! ${aiClub.name} submitted an offer of ${PlayerMarketValueCalculator.formatCurrency(competingFee)}.")
                                } else it
                            }
                            currentState = currentState.copy(activeNegotiations = updatedUserNegs)

                            decisions.add(
                                AiTransferDecision(
                                    id = "dec_${UUID.randomUUID().toString().take(8)}",
                                    matchday = currentState.currentMatchday,
                                    date = currentDate,
                                    clubId = aiClub.id,
                                    clubName = aiClub.name,
                                    actionType = AiActionType.COMPETING_BID,
                                    targetPlayerId = playerTarget.id,
                                    targetPlayerName = playerTarget.name,
                                    financialTerms = PlayerMarketValueCalculator.formatCurrency(competingFee),
                                    decisionReason = "Submitted rival bid to hijack target matching positional need (${playerTarget.position.category})."
                                )
                            )
                        }
                    }
                }
            }

            // --- 3. Positional Needs & Transfers during Open Window ---
            if (isWindowOpen && assessment.identifiedNeeds.isNotEmpty() && aiClub.squad.size < 28) {
                val highestNeed = assessment.identifiedNeeds.first()

                // Find candidate targets in world database or other clubs
                val candidate = findTargetForNeed(
                    need = highestNeed,
                    personality = personality,
                    buyingClub = aiClub,
                    gameState = currentState,
                    worldDatabase = currentWorldDb,
                    rng = rng
                )

                if (candidate != null) {
                    val isFreeAgent = candidate.contractExpiryYear <= currentState.seasonYear
                    val canAffordLoan = personality.recruitmentFocus in listOf(RecruitmentFocus.BARGAIN_HUNTER, RecruitmentFocus.SURVIVAL_FOCUSED) && !isFreeAgent

                    val transferType = when {
                        isFreeAgent -> TransferType.FREE_AGENT
                        canAffordLoan && rng.nextBoolean() -> TransferType.LOAN
                        else -> TransferType.PERMANENT
                    }

                    val sellerClub = currentState.clubs.firstOrNull { c -> c.squad.any { it.id == candidate.id } }
                    val estVal = PlayerMarketValueCalculator.calculateForPlayer(candidate, currentState.seasonYear, isFreeAgent)

                    val proposedOffer = if (transferType == TransferType.LOAN) {
                        ClubOfferTerms(upfrontFee = 0L, loanDurationMonths = 12, loanWageContributionPercent = 100)
                    } else if (transferType == TransferType.FREE_AGENT) {
                        ClubOfferTerms(upfrontFee = 0L)
                    } else {
                        ClubOfferTerms(upfrontFee = (estVal * 1.1).toLong().coerceAtMost(aiClub.transferBudget))
                    }

                    // Evaluate Club Offer
                    val clubEvaluation = TransferEvaluationEngine.evaluateClubOffer(
                        player = candidate,
                        offer = proposedOffer,
                        type = transferType,
                        sellingClub = sellerClub,
                        buyingClub = aiClub,
                        currentSeasonYear = currentState.seasonYear,
                        seed = rng.nextLong()
                    )

                    if (clubEvaluation.decision == OfferDecision.ACCEPT) {
                        // Evaluate Personal Terms
                        val wageOffer = (candidate.effectiveWeeklyWage * rng.nextDouble(1.15, 1.35)).toLong()
                        val personalTerms = PersonalTerms(
                            weeklyWage = wageOffer,
                            contractLengthYears = if (transferType == TransferType.LOAN) 1 else rng.nextInt(2, 5),
                            signingBonus = if (transferType == TransferType.FREE_AGENT) wageOffer * 4 else 0L,
                            squadRole = highestNeed.desiredRole
                        )

                        val personalEvaluation = TransferEvaluationEngine.evaluatePersonalTerms(
                            player = candidate,
                            terms = personalTerms,
                            toClub = aiClub,
                            isRenewal = false,
                            fromClubReputation = sellerClub?.reputation ?: 72,
                            seed = rng.nextLong()
                        )

                        if (personalEvaluation.decision == OfferDecision.ACCEPT) {
                            val aiNeg = TransferNegotiation(
                                id = "ai_deal_${UUID.randomUUID().toString().take(8)}",
                                playerId = candidate.id,
                                playerName = candidate.name,
                                playerAge = candidate.age,
                                playerPosition = candidate.position,
                                fromClubId = sellerClub?.id ?: "",
                                fromClubName = sellerClub?.name ?: "Free Agent",
                                toClubId = aiClub.id,
                                toClubName = aiClub.name,
                                type = transferType,
                                stage = DealStage.TERMS_ACCEPTED,
                                clubOffer = proposedOffer,
                                personalTerms = personalTerms,
                                statusMessage = "AI deal completed",
                                dateInitiated = currentDate
                            )

                            val execResult = TransferExecutionEngine.finalizeTransfer(
                                gameState = currentState,
                                worldDatabase = currentWorldDb,
                                negotiation = aiNeg
                            )

                            if (execResult.success) {
                                currentState = execResult.updatedGameState
                                currentWorldDb = execResult.updatedWorldDatabase

                                decisions.add(
                                    AiTransferDecision(
                                        id = "dec_${UUID.randomUUID().toString().take(8)}",
                                        matchday = currentState.currentMatchday,
                                        date = currentDate,
                                        clubId = aiClub.id,
                                        clubName = aiClub.name,
                                        actionType = when (transferType) {
                                            TransferType.FREE_AGENT -> AiActionType.SIGN_FREE_AGENT
                                            TransferType.LOAN -> AiActionType.LOAN_IN
                                            else -> AiActionType.BUY_PLAYER
                                        },
                                        targetPlayerId = candidate.id,
                                        targetPlayerName = candidate.name,
                                        financialTerms = if (transferType == TransferType.PERMANENT) PlayerMarketValueCalculator.formatCurrency(proposedOffer.upfrontFee) else transferType.label,
                                        decisionReason = "Reinforced ${highestNeed.category} to address ${highestNeed.reason}."
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        return AiSimulationStepResult(
            updatedGameState = currentState,
            updatedWorldDatabase = currentWorldDb,
            recordedDecisions = decisions,
            userCompetingBidNotification = competingBidNotice
        )
    }

    private fun findTargetForNeed(
        need: SquadNeed,
        personality: AiClubPersonality,
        buyingClub: Club,
        gameState: GameState,
        worldDatabase: WorldDatabase,
        rng: Random
    ): Player? {
        val userClubId = gameState.userClubId

        // 1. Look for matching free agents first if bargain focus
        if (personality.recruitmentFocus in listOf(RecruitmentFocus.BARGAIN_HUNTER, RecruitmentFocus.SURVIVAL_FOCUSED)) {
            val freeAgentCandidates = worldDatabase.players.values.filter { wp ->
                wp.clubId.isEmpty() && wp.position.category == need.category &&
                        wp.ca in personality.targetCaMin..personality.targetCaMax
            }
            if (freeAgentCandidates.isNotEmpty()) {
                val picked = freeAgentCandidates.shuffled(rng).first()
                val demonym = worldDatabase.nationalities[picked.nationalityId]?.demonym ?: "English"
                return picked.toPlayer(demonym)
            }
        }

        // 2. Look across other clubs in game state (excluding user club starters and buying club)
        val clubCandidates = gameState.clubs
            .filter { it.id != buyingClub.id && it.id != userClubId }
            .flatMap { club ->
                // Look at non-vital players or surplus players
                club.squad.filter { player ->
                    player.position.category == need.category &&
                            player.ca in personality.targetCaMin..personality.targetCaMax &&
                            !club.startingLineupIds.take(7).contains(player.id)
                }
            }

        if (clubCandidates.isNotEmpty()) {
            return clubCandidates.shuffled(rng).first()
        }

        // 3. Fallback to background world database players
        val worldCandidates = worldDatabase.players.values.filter { wp ->
            wp.clubId != buyingClub.id && wp.clubId != userClubId &&
                    wp.position.category == need.category &&
                    wp.ca in personality.targetCaMin..personality.targetCaMax
        }

        if (worldCandidates.isNotEmpty()) {
            val picked = worldCandidates.shuffled(rng).first()
            val demonym = worldDatabase.nationalities[picked.nationalityId]?.demonym ?: "English"
            return picked.toPlayer(demonym)
        }

        return null
    }

    private fun findCandidatePlayer(gameState: GameState, worldDatabase: WorldDatabase, playerId: String): Player? {
        for (club in gameState.clubs) {
            val p = club.squad.find { it.id == playerId }
            if (p != null) return p
        }
        val wp = worldDatabase.players[playerId] ?: return null
        val demonym = worldDatabase.nationalities[wp.nationalityId]?.demonym ?: "English"
        return wp.toPlayer(demonym)
    }
}
