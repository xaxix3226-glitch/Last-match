package com.example.domain.ai

import com.example.data.model.Club
import com.example.data.model.Player
import com.example.data.model.PositionCategory

object AiSquadAssessmentEngine {

    /**
     * Determines the recruitment personality and financial policy for an AI club.
     */
    fun determineClubPersonality(club: Club): AiClubPersonality {
        val rep = club.reputation
        val bal = club.balance
        val objective = club.seasonObjective.lowercase()

        return when {
            rep >= 84 && bal >= 40_000_000L -> {
                AiClubPersonality(
                    recruitmentFocus = RecruitmentFocus.STAR_PURCHASER,
                    youthPreference = 0.35f,
                    financialDiscipline = 0.50f,
                    targetCaMin = 79,
                    targetCaMax = 95,
                    maxBudgetPerPlayerRatio = 0.55
                )
            }
            objective.contains("avoid") || objective.contains("relegation") || objective.contains("survival") || rep <= 70 -> {
                AiClubPersonality(
                    recruitmentFocus = RecruitmentFocus.SURVIVAL_FOCUSED,
                    youthPreference = 0.20f,
                    financialDiscipline = 0.70f,
                    targetCaMin = 72,
                    targetCaMax = 82,
                    maxBudgetPerPlayerRatio = 0.40
                )
            }
            bal < 8_000_000L || club.transferBudget < 4_000_000L -> {
                AiClubPersonality(
                    recruitmentFocus = RecruitmentFocus.BARGAIN_HUNTER,
                    youthPreference = 0.60f,
                    financialDiscipline = 0.85f,
                    targetCaMin = 68,
                    targetCaMax = 78,
                    maxBudgetPerPlayerRatio = 0.35
                )
            }
            club.name.contains("Ajax", ignoreCase = true) || club.name.contains("Benfica", ignoreCase = true) ||
                    club.name.contains("Sporting", ignoreCase = true) || club.name.contains("Dortmund", ignoreCase = true) ||
                    club.shortName in listOf("SOU", "BHA", "BIL") -> {
                AiClubPersonality(
                    recruitmentFocus = RecruitmentFocus.YOUTH_DEVELOPER,
                    youthPreference = 0.85f,
                    financialDiscipline = 0.80f,
                    targetCaMin = 70,
                    targetCaMax = 84,
                    maxBudgetPerPlayerRatio = 0.45
                )
            }
            else -> {
                AiClubPersonality(
                    recruitmentFocus = RecruitmentFocus.BALANCED,
                    youthPreference = 0.50f,
                    financialDiscipline = 0.65f,
                    targetCaMin = 74,
                    targetCaMax = 85,
                    maxBudgetPerPlayerRatio = 0.40
                )
            }
        }
    }

    /**
     * Conducts a full squad assessment for an AI club.
     * Evaluates positional depth, youth alternatives, contracts, and surplus candidates.
     */
    fun assessSquad(
        club: Club,
        currentSeasonYear: Int = 2026
    ): SquadAssessmentResult {
        val personality = determineClubPersonality(club)
        val squad = club.squad
        val avgCa = if (squad.isNotEmpty()) squad.map { it.ca }.average().toFloat() else 75.0f

        val gks = squad.filter { it.position.category == PositionCategory.GOALKEEPER }
        val defs = squad.filter { it.position.category == PositionCategory.DEFENDER }
        val mids = squad.filter { it.position.category == PositionCategory.MIDFIELDER }
        val fwds = squad.filter { it.position.category == PositionCategory.FORWARD }

        val positionCounts = mapOf(
            PositionCategory.GOALKEEPER to gks.size,
            PositionCategory.DEFENDER to defs.size,
            PositionCategory.MIDFIELDER to mids.size,
            PositionCategory.FORWARD to fwds.size
        )

        val identifiedNeeds = mutableListOf<SquadNeed>()
        val internalYouthPromotions = mutableListOf<String>()

        // Helper to check for promising youth in the position category
        fun checkInternalYouth(players: List<Player>): Player? {
            return players
                .filter { it.age <= 21 && it.pa >= (avgCa - 2) }
                .maxByOrNull { it.pa }
        }

        // Available budget headroom
        val safeTransferBudget = (club.transferBudget * personality.maxBudgetPerPlayerRatio).toLong().coerceAtLeast(0L)
        val wageHeadroom = (club.weeklyWageBudget - club.weeklyWageSpend).coerceAtLeast(5_000L)

        // 1. Evaluate Goalkeepers (Ideal: 2-3)
        if (gks.size < 2) {
            val youthGk = checkInternalYouth(gks)
            if (youthGk != null && personality.youthPreference > 0.65f) {
                internalYouthPromotions.add(youthGk.id)
            } else {
                identifiedNeeds.add(
                    SquadNeed(
                        category = PositionCategory.GOALKEEPER,
                        urgency = if (gks.isEmpty()) 5 else 4,
                        desiredRole = if (gks.isEmpty()) "Starter" else "Rotation",
                        maxFeeBudget = safeTransferBudget,
                        maxWageBudget = (wageHeadroom * 0.35).toLong(),
                        reason = if (gks.isEmpty()) "No goalkeeper registered in squad" else "Need reliable backup goalkeeper"
                    )
                )
            }
        }

        // 2. Evaluate Defenders (Ideal: 6-9)
        if (defs.size < 6) {
            val youthDef = checkInternalYouth(defs)
            if (youthDef != null && personality.youthPreference > 0.70f) {
                internalYouthPromotions.add(youthDef.id)
            } else {
                identifiedNeeds.add(
                    SquadNeed(
                        category = PositionCategory.DEFENDER,
                        urgency = if (defs.size < 4) 5 else 3,
                        desiredRole = if (defs.size < 5) "Starter" else "Rotation",
                        maxFeeBudget = safeTransferBudget,
                        maxWageBudget = (wageHeadroom * 0.35).toLong(),
                        reason = "Thin defensive depth (${defs.size} defenders)"
                    )
                )
            }
        }

        // 3. Evaluate Midfielders (Ideal: 6-9)
        if (mids.size < 6) {
            val youthMid = checkInternalYouth(mids)
            if (youthMid != null && personality.youthPreference > 0.70f) {
                internalYouthPromotions.add(youthMid.id)
            } else {
                identifiedNeeds.add(
                    SquadNeed(
                        category = PositionCategory.MIDFIELDER,
                        urgency = if (mids.size < 4) 4 else 3,
                        desiredRole = if (mids.size < 5) "Starter" else "Rotation",
                        maxFeeBudget = safeTransferBudget,
                        maxWageBudget = (wageHeadroom * 0.35).toLong(),
                        reason = "Reinforce midfield unit (${mids.size} midfielders)"
                    )
                )
            }
        }

        // 4. Evaluate Forwards (Ideal: 4-6)
        if (fwds.size < 4) {
            val youthFwd = checkInternalYouth(fwds)
            if (youthFwd != null && personality.youthPreference > 0.65f) {
                internalYouthPromotions.add(youthFwd.id)
            } else {
                identifiedNeeds.add(
                    SquadNeed(
                        category = PositionCategory.FORWARD,
                        urgency = if (fwds.size < 2) 5 else 3,
                        desiredRole = if (fwds.size < 3) "Starter" else "Rotation",
                        maxFeeBudget = safeTransferBudget,
                        maxWageBudget = (wageHeadroom * 0.40).toLong(),
                        reason = "Goalscoring reinforcement (${fwds.size} forwards)"
                    )
                )
            }
        }

        // 5. Expiring Contracts needing renewal
        val expiringContracts = squad.filter { player ->
            val yrs = player.contractExpiryYear - currentSeasonYear
            yrs <= 1 && (player.ca >= (avgCa - 4) || player.pa >= 80)
        }.map { it.id }

        // 6. Surplus players (if squad exceeds 27 players or surplus depth with low rating)
        val surplus = mutableListOf<String>()
        if (squad.size > 26) {
            val nonEssential = squad
                .filter { it.ca < (avgCa - 4) && it.pa < (avgCa + 2) && it.age >= 24 }
                .sortedBy { it.ca }
                .take(squad.size - 25)
            surplus.addAll(nonEssential.map { it.id })
        }

        return SquadAssessmentResult(
            clubId = club.id,
            clubName = club.name,
            totalSquadSize = squad.size,
            positionCounts = positionCounts,
            identifiedNeeds = identifiedNeeds.sortedByDescending { it.urgency },
            surplusPlayerIds = surplus,
            expiringContractPlayers = expiringContracts,
            internalYouthPromotedIds = internalYouthPromotions,
            averageCa = avgCa,
            tacticalStyle = personality.recruitmentFocus.label
        )
    }
}
