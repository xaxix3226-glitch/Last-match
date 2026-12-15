package com.example.domain.staff

import com.example.data.model.Club
import com.example.data.model.GameState
import java.util.Random
import java.util.UUID

/**
 * Result of staff progression processing.
 */
data class StaffProgressionResult(
    val updatedClub: Club,
    val attributeGrowths: List<String> = emptyList(),
    val reputationChanges: List<String> = emptyList(),
    val newInteractions: List<StaffInteraction> = emptyList()
)

/**
 * Handles career development, reputation progression, age-related decline,
 * contract renewal demands, job offers, and internal promotions for backroom staff.
 */
object StaffProgressionEngine {

    /**
     * Advances staff progression at the conclusion of a competitive season or milestone.
     */
    fun processSeasonStaffProgression(
        club: Club,
        seasonYear: Int,
        leagueFinishPosition: Int,
        totalClubsInLeague: Int = 20,
        seed: Long? = null
    ): StaffProgressionResult {
        val rng = if (seed != null) Random(seed + seasonYear) else Random()
        val updatedStaffList = mutableListOf<StaffMember>()
        val attributeGrowths = mutableListOf<String>()
        val reputationChanges = mutableListOf<String>()
        val newInteractions = mutableListOf<StaffInteraction>()

        val isSuccessfulSeason = leagueFinishPosition <= 6
        val isChampion = leagueFinishPosition == 1

        club.staff.forEach { staff ->
            var currentAttrs = staff.attributes.toMutableMap()
            var currentRep = staff.reputation
            var currentCa = staff.currentAbility
            val pa = staff.potentialAbility
            val age = staff.age + 1

            // 1. Attribute Development for Developing Staff (Age < 52, CA < PA)
            if (age < 52 && currentCa < pa && rng.nextFloat() < (if (isSuccessfulSeason) 0.65f else 0.40f)) {
                // Pick 1 or 2 position-specific attributes to increase
                val eligibleAttributes = staff.position.attributeNames.filter { currentAttrs[it] ?: 10 < 20 }
                if (eligibleAttributes.isNotEmpty()) {
                    val attrToGrow = eligibleAttributes[rng.nextInt(eligibleAttributes.size)]
                    val currentVal = currentAttrs[attrToGrow] ?: 10
                    currentAttrs[attrToGrow] = (currentVal + 1).coerceAtMost(20)
                    currentCa = (currentCa + 4).coerceAtMost(pa)
                    attributeGrowths.add("${staff.name} (${staff.position.title}): $attrToGrow improved to ${currentAttrs[attrToGrow]}!")
                }
            }

            // 2. Age-related physical coaching decline for senior veterans (Age >= 62)
            if (age >= 62 && rng.nextFloat() < 0.30f) {
                val physicalAttributes = listOf("Fitness", "Fitness Coaching", "Physical Coaching", "Conditioning")
                physicalAttributes.forEach { physAttr ->
                    if (currentAttrs.containsKey(physAttr)) {
                        val currentVal = currentAttrs[physAttr] ?: 10
                        if (currentVal > 6) {
                            currentAttrs[physAttr] = currentVal - 1
                            attributeGrowths.add("${staff.name} (${staff.position.title}): $physAttr experienced natural veteran decline (-1).")
                        }
                    }
                }
            }

            // 3. Reputation Progression from Club Performance & Milestones
            val repDelta = when {
                isChampion -> rng.nextInt(4) + 3 // +3 to +6
                isSuccessfulSeason -> rng.nextInt(3) + 1 // +1 to +3
                leagueFinishPosition >= totalClubsInLeague - 3 -> -(rng.nextInt(2) + 1) // -1 to -2
                else -> 0
            }
            if (repDelta != 0) {
                currentRep = (currentRep + repDelta).coerceIn(20, 98)
                reputationChanges.add("${staff.name}: Reputation changed to $currentRep (${if (repDelta > 0) "+$repDelta" else "$repDelta"})")
            }

            // 4. Contract Improvement Request if Reputation vastly exceeds wage
            val expectedWeeklySalary = ((currentRep * currentRep * 3.5f).toLong() / 250L) * 250L
            val isUnderpaid = staff.weeklySalary < (expectedWeeklySalary * 0.70f)
            val isContractExpiringSoon = (staff.contractExpiryYear - seasonYear) <= 1

            if ((isUnderpaid || isContractExpiringSoon) && rng.nextFloat() < 0.45f) {
                val proposedRaise = (expectedWeeklySalary * 1.15f).toLong().coerceAtLeast(staff.weeklySalary + 1_000L)
                newInteractions.add(
                    StaffInteraction(
                        id = "stf_contract_${UUID.randomUUID().toString().take(8)}",
                        staffId = staff.id,
                        staffName = staff.name,
                        staffPosition = staff.position,
                        type = StaffInteractionType.CONTRACT_DEMAND,
                        subject = "Contract Renewal Request: ${staff.name}",
                        message = "${staff.name} (${staff.position.title}): \"Following our recent progression, I believe my current terms (£${"%,d".format(staff.weeklySalary)}/wk, expiring ${staff.contractExpiryYear}) no longer reflect my market value (Reputation: $currentRep). I request an extension at £${"%,d".format(proposedRaise)}/wk.\"",
                        matchday = 1,
                        date = "$seasonYear-06-25",
                        options = listOf(
                            StaffInteractionOption(
                                id = "opt_renew_accept_${staff.id}",
                                label = "Offer New Contract (£${"%,d".format(proposedRaise)}/wk)",
                                description = "Agree to the requested terms and extend contract by 2 years.",
                                effectDescription = "Secures staff member until ${staff.contractExpiryYear + 2}; boosts relationship (+10)."
                            ),
                            StaffInteractionOption(
                                id = "opt_renew_decline_${staff.id}",
                                label = "Decline Wage Increase",
                                description = "Refuse contract renegotiation at this time.",
                                effectDescription = "Saves wage expenditure; relationship dips (-15); risks staff seeking moves elsewhere."
                            )
                        )
                    )
                )
            }

            val updatedHistory = staff.employmentHistory.toMutableList()
            if (isChampion) {
                updatedHistory.add(
                    StaffEmploymentRecord(
                        clubName = club.name,
                        positionTitle = staff.position.title,
                        startYear = seasonYear,
                        endYear = seasonYear,
                        achievements = "League Champions $seasonYear"
                    )
                )
            }

            val updatedStaff = staff.copy(
                age = age,
                attributes = currentAttrs,
                reputation = currentRep,
                currentAbility = currentCa,
                employmentHistory = updatedHistory
            )
            updatedStaffList.add(updatedStaff)
        }

        return StaffProgressionResult(
            updatedClub = club.copy(staff = updatedStaffList),
            attributeGrowths = attributeGrowths,
            reputationChanges = reputationChanges,
            newInteractions = newInteractions
        )
    }

    /**
     * Checks if a staff member is eligible for internal promotion into a vacant senior position.
     *
     * Valid pathways:
     * - Youth Coach -> Head of Youth Development or First-Team Coach
     * - First-Team Coach -> Assistant Manager
     * - First-Team Scout -> Chief Scout
     */
    fun canPromote(staffMember: StaffMember, targetPosition: StaffPosition, club: Club): Boolean {
        // Target position must belong to an eligible career promotion pathway
        val isEligiblePathway = when (staffMember.position) {
            StaffPosition.YOUTH_COACH -> targetPosition == StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT || targetPosition == StaffPosition.FIRST_TEAM_COACH
            StaffPosition.FIRST_TEAM_COACH -> targetPosition == StaffPosition.ASSISTANT_MANAGER
            StaffPosition.FIRST_TEAM_SCOUT -> targetPosition == StaffPosition.CHIEF_SCOUT
            else -> false
        }
        if (!isEligiblePathway) return false

        // Check if club already employs max allowed for target position
        val existingCountInTarget = club.staff.count { it.position == targetPosition }
        return existingCountInTarget < targetPosition.maxAllowedPerClub
    }

    /**
     * Executes internal promotion of a staff member to a senior position.
     */
    fun promoteStaffMember(
        club: Club,
        staffId: String,
        targetPosition: StaffPosition
    ): Club {
        val member = club.staff.firstOrNull { it.id == staffId } ?: return club

        // Carry over overlapping attributes and fill missing ones with base proficiency
        val newAttributes = mutableMapOf<String, Int>()
        targetPosition.attributeNames.forEach { attrName ->
            newAttributes[attrName] = member.attributes[attrName] ?: (member.averageAttributeRating.toInt().coerceIn(8, 16))
        }

        // Slight wage and reputation uplift on internal promotion
        val promotedMember = member.copy(
            position = targetPosition,
            attributes = newAttributes,
            reputation = (member.reputation + 4).coerceAtMost(95),
            weeklySalary = (member.weeklySalary * 1.25f).toLong(),
            notes = "Promoted from ${member.position.title}."
        )

        val updatedList = club.staff.map { if (it.id == staffId) promotedMember else it }
        return club.copy(staff = updatedList)
    }

    /**
     * Checks if a staff member is eligible for internal promotion.
     */
    fun canPromote(staffMember: StaffMember, club: Club? = null): Boolean {
        val eligibleTargets = when (staffMember.position) {
            StaffPosition.YOUTH_COACH -> listOf(StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT, StaffPosition.FIRST_TEAM_COACH)
            StaffPosition.FIRST_TEAM_COACH -> listOf(StaffPosition.ASSISTANT_MANAGER)
            StaffPosition.FIRST_TEAM_SCOUT -> listOf(StaffPosition.CHIEF_SCOUT)
            else -> emptyList()
        }
        if (eligibleTargets.isEmpty()) return false
        if (club == null) return staffMember.currentAbility >= 65 || staffMember.averageAttributeRating >= 13f
        return eligibleTargets.any { canPromote(staffMember, it, club) }
    }

    fun getPromotionPosition(staffMember: StaffMember): StaffPosition? = when (staffMember.position) {
        StaffPosition.YOUTH_COACH -> StaffPosition.FIRST_TEAM_COACH
        StaffPosition.FIRST_TEAM_COACH -> StaffPosition.ASSISTANT_MANAGER
        StaffPosition.FIRST_TEAM_SCOUT -> StaffPosition.CHIEF_SCOUT
        else -> null
    }

    fun promoteStaffMember(staffMember: StaffMember): StaffMember {
        val targetPos = getPromotionPosition(staffMember) ?: staffMember.position
        val newAttributes = mutableMapOf<String, Int>()
        targetPos.attributeNames.forEach { attrName ->
            newAttributes[attrName] = staffMember.attributes[attrName] ?: staffMember.averageAttributeRating.toInt().coerceIn(8, 16)
        }
        return staffMember.copy(
            position = targetPos,
            attributes = newAttributes,
            reputation = (staffMember.reputation + 4).coerceAtMost(95),
            weeklySalary = (staffMember.weeklySalary * 1.25f).toLong(),
            notes = "Promoted from ${staffMember.position.title}."
        )
    }
}
