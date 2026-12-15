package com.example.domain.transfer

import com.example.data.model.Club
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.domain.market.PlayerMarketValueCalculator
import kotlin.math.roundToLong
import kotlin.random.Random

object TransferEvaluationEngine {

    /**
     * Evaluates a transfer bid submitted to the selling club.
     * Considers player value, ability, age, potential, contract length,
     * squad importance, selling club finances, and reputation.
     */
    fun evaluateClubOffer(
        player: Player,
        offer: ClubOfferTerms,
        type: TransferType,
        sellingClub: Club?,
        buyingClub: Club,
        currentSeasonYear: Int = 2026,
        seed: Long? = null
    ): ClubOfferEvaluationResult {
        // Free agents and internal contract renewals skip selling club approval
        if (type == TransferType.FREE_AGENT || type == TransferType.CONTRACT_RENEWAL || sellingClub == null) {
            return ClubOfferEvaluationResult(
                decision = OfferDecision.ACCEPT,
                reason = if (type == TransferType.FREE_AGENT) "Free agent is open to discussing terms directly."
                else "Contract renewal proposal ready for player review."
            )
        }

        // Loan deal evaluation
        if (type == TransferType.LOAN) {
            return evaluateLoanOffer(player, offer, sellingClub, buyingClub)
        }

        // Permanent transfer evaluation
        val rng = if (seed != null) Random(seed) else Random(player.id.hashCode() + offer.upfrontFee)
        val estimatedMarketValue = PlayerMarketValueCalculator.calculateForPlayer(player, currentSeasonYear)

        // 1. Calculate selling club's baseline asking price
        var askingPrice = estimatedMarketValue.toDouble()

        // Squad importance: Is player in starting 11 or top 3 ratings?
        val isStarter = sellingClub.starters.any { it.id == player.id }
        if (isStarter) {
            askingPrice *= 1.25 // 25% premium for key starters
        }
        if (player.overall >= 80) {
            askingPrice *= 1.15 // Star player premium
        }

        // Contract duration remaining
        val yearsRemaining = player.contractExpiryYear - currentSeasonYear
        if (yearsRemaining <= 1) {
            askingPrice *= 0.80 // Expiring soon: club pressured to sell rather than lose on a free
        } else if (yearsRemaining >= 3) {
            askingPrice *= 1.10 // Long contract security
        }

        // Youth & Potential premium
        if (player.age <= 21 && player.pa >= 80) {
            askingPrice *= 1.30 // Coveted young talent
        }

        // Selling club financial strength & reputation
        if (sellingClub.balance > 40_000_000L) {
            askingPrice *= 1.15 // Rich club doesn't need to sell
        } else if (sellingClub.balance < 5_000_000L) {
            askingPrice *= 0.88 // Financially pressured club open to cash influx
        }

        val finalAskingPrice = roundToSensibleFigure(askingPrice.roundToLong())

        // 2. Evaluate the financial quality of the offer
        val effectiveOfferValue = offer.upfrontFee +
                (offer.instalmentsFee * 0.88).roundToLong() +
                (offer.performanceBonus * 0.55).roundToLong() +
                ((offer.sellOnClausePercent * finalAskingPrice) / 200L)

        // 3. Decision threshold logic
        return when {
            effectiveOfferValue >= finalAskingPrice -> {
                ClubOfferEvaluationResult(
                    decision = OfferDecision.ACCEPT,
                    reason = "${sellingClub.name} has accepted the bid of ${PlayerMarketValueCalculator.formatCurrency(offer.upfrontFee)} for ${player.name}."
                )
            }
            effectiveOfferValue >= (finalAskingPrice * 0.50) -> {
                // Counteroffer with higher fee and sensible clauses
                val counterUpfront = roundToSensibleFigure((finalAskingPrice * 0.90).roundToLong())
                val counterInstalments = roundToSensibleFigure((finalAskingPrice * 0.15).roundToLong())
                val counterSellOn = if (offer.sellOnClausePercent < 15) 15 else offer.sellOnClausePercent

                val counterTerms = offer.copy(
                    upfrontFee = counterUpfront,
                    instalmentsFee = counterInstalments,
                    instalmentMonths = 12,
                    sellOnClausePercent = counterSellOn
                )

                ClubOfferEvaluationResult(
                    decision = OfferDecision.COUNTEROFFER,
                    reason = "${sellingClub.name} values ${player.name} at ${PlayerMarketValueCalculator.formatCurrency(finalAskingPrice)} and has submitted a counter-proposal.",
                    counterOffer = counterTerms
                )
            }
            effectiveOfferValue < (finalAskingPrice * 0.45) -> {
                ClubOfferEvaluationResult(
                    decision = OfferDecision.REJECT,
                    reason = "${sellingClub.name} considered the bid insulting and ended negotiations immediately."
                )
            }
            else -> {
                ClubOfferEvaluationResult(
                    decision = OfferDecision.REJECT,
                    reason = "${sellingClub.name} rejected the bid as it falls significantly short of their ${PlayerMarketValueCalculator.formatCurrency(finalAskingPrice)} valuation."
                )
            }
        }
    }

    private fun evaluateLoanOffer(
        player: Player,
        offer: ClubOfferTerms,
        sellingClub: Club,
        buyingClub: Club
    ): ClubOfferEvaluationResult {
        // Starters rarely loaned out unless buying club covers 100% wages
        val isStarter = sellingClub.starters.any { it.id == player.id }
        if (isStarter && player.overall >= 78) {
            return ClubOfferEvaluationResult(
                decision = OfferDecision.REJECT,
                reason = "${sellingClub.name} considers ${player.name} indispensable to their first-team squad and will not sanction a loan move."
            )
        }

        if (offer.loanWageContributionPercent < 50) {
            return ClubOfferEvaluationResult(
                decision = OfferDecision.COUNTEROFFER,
                reason = "${sellingClub.name} will only consider a loan move if at least 80% of wages are paid.",
                counterOffer = offer.copy(loanWageContributionPercent = 80)
            )
        }

        return ClubOfferEvaluationResult(
            decision = OfferDecision.ACCEPT,
            reason = "${sellingClub.name} has agreed to the loan terms for ${player.name}."
        )
    }

    /**
     * Evaluates personal contract terms with the player.
     * Considers current wages, ambition, reputation, personality, age, playing time, and club reputation.
     */
    fun evaluatePersonalTerms(
        player: Player,
        terms: PersonalTerms,
        toClub: Club,
        isRenewal: Boolean = false,
        fromClubReputation: Int = 75,
        seed: Long? = null
    ): PersonalTermsEvaluationResult {
        val baseExpectedWage = calculateExpectedWage(player)

        // Ambition & Reputation check
        var expectedWage = baseExpectedWage.toDouble()

        if (!isRenewal) {
            val repDrop = fromClubReputation - toClub.reputation
            if (repDrop > 15) {
                if (player.personality == Personality.AMBITIOUS && player.overall >= 78) {
                    return PersonalTermsEvaluationResult(
                        decision = OfferDecision.REJECT,
                        reason = "${player.name} feels a move to ${toClub.name} would be a step down in competition and harms their career ambitions."
                    )
                }
                expectedWage *= 1.30 // Demands premium wage to drop down divisions
            }
        }

        // Personality modifiers
        when (player.personality) {
            Personality.MERCENARY -> expectedWage *= 1.25
            Personality.AMBITIOUS -> expectedWage *= 1.12
            Personality.MODEL_PROFESSIONAL -> expectedWage *= 0.96
            else -> {}
        }

        // Squad role expectations
        if (player.overall >= 78 && (terms.squadRole == "Future Prospect" || terms.squadRole == "Squad Rotation")) {
            return PersonalTermsEvaluationResult(
                decision = OfferDecision.REJECT,
                reason = "${player.name} demands to be registered as a Key Player or First Team Regular, refusing a backup squad role."
            )
        }

        val targetWage = roundToSensibleWage(expectedWage.roundToLong())

        return when {
            terms.weeklyWage >= targetWage -> {
                PersonalTermsEvaluationResult(
                    decision = OfferDecision.ACCEPT,
                    reason = "${player.name} is delighted with the proposed contract terms and has agreed personal terms with ${toClub.name}."
                )
            }
            terms.weeklyWage >= (targetWage * 0.78) -> {
                val counterWage = roundToSensibleWage((targetWage * 1.02).roundToLong())
                val counterSigningBonus = (counterWage * 4).coerceAtLeast(10_000L)

                PersonalTermsEvaluationResult(
                    decision = OfferDecision.COUNTEROFFER,
                    reason = "${player.name}'s agent requested an improved weekly wage of £${"%,d".format(counterWage)}/wk with a signing bonus.",
                    counterTerms = terms.copy(
                        weeklyWage = counterWage,
                        signingBonus = counterSigningBonus
                    )
                )
            }
            else -> {
                PersonalTermsEvaluationResult(
                    decision = OfferDecision.REJECT,
                    reason = "${player.name} rejected the contract offer as the proposed wage (£${"%,d".format(terms.weeklyWage)}/wk) falls far below their expectations (£${"%,d".format(targetWage)}/wk)."
                )
            }
        }
    }

    /**
     * Determines expected weekly wage from player overall ability (CA), age, and reputation.
     */
    fun calculateExpectedWage(player: Player): Long {
        if (player.weeklyWage > 0L) return player.weeklyWage

        val ca = player.ca
        val base = when {
            ca >= 90 -> 220_000L + (ca - 90) * 35_000L
            ca >= 85 -> 120_000L + (ca - 85) * 20_000L
            ca >= 80 -> 60_000L + (ca - 80) * 12_000L
            ca >= 75 -> 25_000L + (ca - 75) * 7_000L
            ca >= 70 -> 10_000L + (ca - 70) * 3_000L
            ca >= 65 -> 4_000L + (ca - 65) * 1_200L
            ca >= 60 -> 1_800L + (ca - 60) * 440L
            ca >= 55 -> 800L + (ca - 55) * 200L
            else -> (350L + (ca - 40).coerceAtLeast(0) * 30L)
        }

        return roundToSensibleWage(base)
    }

    /**
     * Verifies if a transfer window is currently open based on the in-game calendar date.
     * Summer: June 9 to September 1
     * Winter: January 1 to January 31
     * Free agents can sign at any time.
     */
    fun isTransferWindowOpen(calendarDate: String, isFreeAgent: Boolean = false): Boolean {
        if (isFreeAgent) return true

        // calendarDate format: "YYYY-MM-DD"
        val parts = calendarDate.split("-")
        if (parts.size < 3) return true
        val month = parts[1].toIntOrNull() ?: 8
        val day = parts[2].toIntOrNull() ?: 8

        // Summer window: June 9 (month 6, day 9) to Sept 1 (month 9, day 1)
        val isSummerWindow = (month == 6 && day >= 9) || (month == 7) || (month == 8) || (month == 9 && day <= 1)
        // Winter window: January 1 to January 31 (month 1)
        val isWinterWindow = (month == 1)

        return isSummerWindow || isWinterWindow
    }

    private fun roundToSensibleFigure(value: Long): Long {
        return when {
            value >= 10_000_000L -> (value / 500_000L) * 500_000L
            value >= 1_000_000L -> (value / 100_000L) * 100_000L
            value >= 100_000L -> (value / 25_000L) * 25_000L
            else -> (value / 5_000L) * 5_000L
        }.coerceAtLeast(10_000L)
    }

    private fun roundToSensibleWage(value: Long): Long {
        return when {
            value >= 50_000L -> (value / 5_000L) * 5_000L
            value >= 10_000L -> (value / 1_000L) * 1_000L
            value >= 1_000L -> (value / 250L) * 250L
            else -> (value / 50L) * 50L
        }.coerceAtLeast(250L)
    }
}
