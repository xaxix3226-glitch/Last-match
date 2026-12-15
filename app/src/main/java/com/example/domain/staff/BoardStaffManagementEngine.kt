package com.example.domain.staff

import com.example.data.model.Club

/**
 * Manages backroom staff appointments, dismissals, contract renewals,
 * and Board of Directors evaluation with realistic financial scrutiny.
 */
object BoardStaffManagementEngine {

    /**
     * Evaluates a manager's request to hire a new staff candidate.
     */
    fun evaluateHireRequest(
        club: Club,
        candidate: StaffMember,
        proposedSalary: Long,
        proposedContractYears: Int,
        proposedReplacementId: String? = null
    ): BoardApprovalResult {
        // 1. Department Allocation Check
        val existingCount = club.staff.count { it.position == candidate.position && it.id != proposedReplacementId }
        if (existingCount >= candidate.position.maxAllowedPerClub) {
            return BoardApprovalResult(
                isApproved = false,
                decisionTitle = "Department Quota Full",
                explanation = "The board rejected the appointment: We already employ the maximum permitted allocation of ${candidate.position.title}s (${candidate.position.maxAllowedPerClub}). You must dismiss an incumbent before appointing a replacement.",
                financialImpact = 0L,
                projectedWeeklySpend = club.weeklyWageSpend,
                boardSatisfactionDelta = -1
            )
        }

        // 2. Weekly Wage Budget Solvency Check
        val replacedMemberSalary = proposedReplacementId?.let { repId ->
            club.staff.firstOrNull { it.id == repId }?.weeklySalary ?: 0L
        } ?: 0L
        val currentSpend = club.weeklyWageSpend
        val projectedSpend = (currentSpend - replacedMemberSalary + proposedSalary).coerceAtLeast(0L)
        val wageSurplus = club.weeklyWageBudget - (currentSpend - replacedMemberSalary)

        if ((proposedSalary - replacedMemberSalary) > wageSurplus && projectedSpend > (club.weeklyWageBudget * 1.05)) {
            return BoardApprovalResult(
                isApproved = false,
                decisionTitle = "Excessive Wage Demands",
                explanation = "The board cannot sanction this contract: The requested salary of £${"%,d".format(proposedSalary)}/wk exceeds our available weekly payroll headroom (Current surplus: £${"%,d".format(wageSurplus)}/wk).",
                financialImpact = 0L,
                projectedWeeklySpend = currentSpend,
                boardSatisfactionDelta = -1
            )
        }

        // 3. Club Liquidity & Balance Reserve Check
        val annualCost = proposedSalary * 52L
        if (club.balance < annualCost / 2L) {
            return BoardApprovalResult(
                isApproved = false,
                decisionTitle = "Financial Prudence Required",
                explanation = "The board rejected the contract proposal due to cashflow constraints. We must preserve club liquidity (Current Balance: £${"%,d".format(club.balance)}) before committing to long-term backroom payroll.",
                financialImpact = 0L,
                projectedWeeklySpend = currentSpend,
                boardSatisfactionDelta = 0
            )
        }

        // 4. Candidate Calibre & Reputation Check
        if (candidate.reputation < club.reputation - 30) {
            return BoardApprovalResult(
                isApproved = false,
                decisionTitle = "Insufficient Candidate Calibre",
                explanation = "The board feels ${candidate.name}'s track record (Reputation: ${candidate.reputation}) does not meet the standards required for our ambitions.",
                financialImpact = 0L,
                projectedWeeklySpend = currentSpend,
                boardSatisfactionDelta = 0
            )
        }

        // Board Approval Granted
        val approvalReason = "The board is delighted to approve the appointment of ${candidate.name} as ${candidate.position.title}. The board agrees this appointment will significantly elevate our ${candidate.position.department.displayName}."
        return BoardApprovalResult(
            isApproved = true,
            decisionTitle = "Appointment Sanctioned",
            explanation = approvalReason,
            financialImpact = proposedSalary,
            projectedWeeklySpend = projectedSpend,
            boardSatisfactionDelta = 2
        )
    }

    /**
     * Evaluates a manager's request to dismiss an existing backroom staff member.
     */
    fun evaluateDismissalRequest(
        club: Club,
        staffMember: StaffMember
    ): BoardApprovalResult {
        // Calculate severance payout: at least 12 weeks of salary or half remaining contract
        val severancePay = (staffMember.weeklySalary * 16L).coerceAtLeast(15_000L)

        // Check if club can afford severance
        if (club.balance < severancePay) {
            return BoardApprovalResult(
                isApproved = false,
                decisionTitle = "Severance Cost Unaffordable",
                explanation = "The board cannot sanction the dismissal of ${staffMember.name}. Terminating their contract immediately requires a severance package of £${"%,d".format(severancePay)}, which exceeds our current balance.",
                financialImpact = 0L,
                projectedWeeklySpend = club.weeklyWageSpend,
                boardSatisfactionDelta = -2
            )
        }

        // Essential position check: warn if firing the only assistant manager or head of medical without replacement
        val remainingInDept = club.staff.filter { it.id != staffMember.id && it.position == staffMember.position }
        val warning = if (remainingInDept.isEmpty() && staffMember.position in listOf(StaffPosition.ASSISTANT_MANAGER, StaffPosition.HEAD_OF_MEDICAL)) {
            " Note: The department is now vacant; the board urges an immediate replacement search."
        } else ""

        return BoardApprovalResult(
            isApproved = true,
            decisionTitle = "Dismissal Sanctioned",
            explanation = "The board approved the dismissal of ${staffMember.name}. A severance settlement of £${"%,d".format(severancePay)} has been paid.$warning",
            financialImpact = -severancePay,
            projectedWeeklySpend = (club.weeklyWageSpend - staffMember.weeklySalary).coerceAtLeast(0L),
            boardSatisfactionDelta = 0
        )
    }

    /**
     * Evaluates contract renewal terms for an existing staff member.
     */
    fun evaluateRenewalRequest(
        club: Club,
        staffMember: StaffMember,
        proposedSalary: Long,
        proposedYears: Int
    ): BoardApprovalResult {
        val salaryDelta = proposedSalary - staffMember.weeklySalary
        val projectedSpend = club.weeklyWageSpend + salaryDelta

        if (salaryDelta > 0 && projectedSpend > club.weeklyWageBudget) {
            return BoardApprovalResult(
                isApproved = false,
                decisionTitle = "Wage Cap Exceeded",
                explanation = "The board rejected the contract extension: The requested wage rise of £${"%,d".format(proposedSalary)}/wk pushes total club wages past our board-mandated ceiling.",
                financialImpact = 0L,
                projectedWeeklySpend = club.weeklyWageSpend,
                boardSatisfactionDelta = -1
            )
        }

        return BoardApprovalResult(
            isApproved = true,
            decisionTitle = "Renewal Approved",
            explanation = "The board approved a $proposedYears-year contract extension for ${staffMember.name} on £${"%,d".format(proposedSalary)}/wk.",
            financialImpact = salaryDelta,
            projectedWeeklySpend = projectedSpend,
            boardSatisfactionDelta = 1
        )
    }

    /**
     * Executes the appointment of a staff member to the club.
     */
    fun hireStaffMember(
        club: Club,
        candidate: StaffMember,
        salary: Long,
        contractYears: Int,
        currentYear: Int = 2026
    ): Club {
        val appointed = candidate.copy(
            weeklySalary = salary,
            contractExpiryYear = currentYear + contractYears,
            relationshipWithManager = 80
        )
        val updatedStaff = club.staff + appointed
        return club.copy(staff = updatedStaff)
    }

    /**
     * Executes the dismissal of a staff member from the club.
     */
    fun dismissStaffMember(
        club: Club,
        staffId: String
    ): Club {
        val target = club.staff.firstOrNull { it.id == staffId } ?: return club
        val severancePay = (target.weeklySalary * 16L).coerceAtLeast(15_000L)
        val updatedStaff = club.staff.filter { it.id != staffId }
        val newBalance = (club.balance - severancePay).coerceAtLeast(0L)
        return club.copy(staff = updatedStaff, balance = newBalance)
    }

    /**
     * Executes the contract renewal of a staff member.
     */
    fun renewStaffContract(
        club: Club,
        staffId: String,
        newSalary: Long,
        additionalYears: Int,
        currentYear: Int = 2026
    ): Club {
        val updatedStaff = club.staff.map { stf ->
            if (stf.id == staffId) {
                stf.copy(
                    weeklySalary = newSalary,
                    contractExpiryYear = (stf.contractExpiryYear.coerceAtLeast(currentYear) + additionalYears)
                )
            } else stf
        }
        return club.copy(staff = updatedStaff)
    }

    fun evaluateHireRequest(
        club: Club,
        candidate: StaffMember,
        requestedSalary: Int,
        contractYears: Int,
        proposedReplacementId: String? = null
    ): BoardApprovalResult = evaluateHireRequest(club, candidate, requestedSalary.toLong(), contractYears, proposedReplacementId)

    fun executeHire(
        club: Club,
        candidate: StaffMember,
        agreedSalary: Int,
        contractYears: Int,
        currentSeasonYear: Int = 2026,
        replacementId: String? = null
    ): Club {
        val clubAfterReplacement = if (replacementId != null) {
            dismissStaffMember(club, replacementId)
        } else {
            club
        }
        return hireStaffMember(clubAfterReplacement, candidate, agreedSalary.toLong(), contractYears, currentSeasonYear)
    }

    fun evaluateDismissalRequest(
        club: Club,
        staffId: String,
        currentSeasonYear: Int = 2026
    ): BoardApprovalResult {
        val member = club.staff.firstOrNull { it.id == staffId }
            ?: return BoardApprovalResult(false, "Staff Not Found", "Staff member not found in club roster.")
        return evaluateDismissalRequest(club, member)
    }

    fun executeDismissal(
        club: Club,
        staffId: String,
        currentSeasonYear: Int = 2026
    ): Pair<Club, StaffMember?> {
        val target = club.staff.firstOrNull { it.id == staffId }
        val updatedClub = dismissStaffMember(club, staffId)
        return Pair(updatedClub, target)
    }

    fun evaluateRenewalRequest(
        club: Club,
        staffId: String,
        newSalary: Int,
        additionalYears: Int
    ): BoardApprovalResult {
        val member = club.staff.firstOrNull { it.id == staffId }
            ?: return BoardApprovalResult(false, "Staff Not Found", "Staff member not found in club roster.")
        return evaluateRenewalRequest(club, member, newSalary.toLong(), additionalYears)
    }

    fun executeRenewal(
        club: Club,
        staffId: String,
        newSalary: Int,
        additionalYears: Int,
        currentSeasonYear: Int = 2026
    ): Club {
        return renewStaffContract(club, staffId, newSalary.toLong(), additionalYears, currentSeasonYear)
    }
}
