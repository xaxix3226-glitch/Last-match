package com.example.domain.staff

import com.example.data.model.Club
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Result data model summarizing department operations, staffing levels, workload capacity,
 * and final effective quality score.
 */
data class DepartmentQualityReport(
    val department: StaffDepartment,
    val staffCount: Int,
    val recommendedCount: Int,
    val headOfDepartment: StaffMember?,
    val rawDepartmentEffectiveness: Float, // Weighted average of employed staff (0–100)
    val headCoordinationBonus: Float,      // 0.85 to 1.15 multiplier from department head
    val workloadCapacityRatio: Float,     // staff capacity / required squad workload (0.3 to 1.3)
    val diminishingReturnsFactor: Float,   // sub-linear return factor (0.7 to 1.0)
    val effectiveScore: Float,             // Final operational score (0–100)
    val isUnderstaffed: Boolean,
    val operationalStatus: String,
    val specificBreakdowns: Map<String, Float> = emptyMap()
)

/**
 * Evaluates department-wide quality across all 5 club departments.
 *
 * Rules:
 * 1. Does not simply sum staff bonuses.
 * 2. Department heads receive coordination weights (up to 35–45% of departmental influence).
 * 3. Workload capacity: understaffed departments suffer operational penalties.
 * 4. Diminishing returns: hiring beyond recommended staffing provides decreasing marginal benefits.
 */
object DepartmentQualityEngine {

    /**
     * Recommended staff headcount per department for an active senior & youth setup.
     */
    fun getRecommendedStaffCount(department: StaffDepartment): Int = when (department) {
        StaffDepartment.MANAGEMENT -> 3             // 1 Asst Mgr + 2 First-Team Coaches
        StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE -> 4 // 1 Head of Med + 1 Physio + 1 Sports Sci + 1 Fitness Coach
        StaffDepartment.TACTICAL_AND_TECHNICAL -> 3 // 1 TD + 1 GK Coach + 1 Set-Piece Coach
        StaffDepartment.RECRUITMENT -> 3            // 1 Chief Scout + 2 Scouts
        StaffDepartment.YOUTH_ACADEMY -> 2          // 1 HOYD + 1 Youth Coach
    }

    /**
     * Identifies the primary department head for leadership and coordination calculations.
     */
    fun findDepartmentHead(club: Club, department: StaffDepartment): StaffMember? {
        val deptStaff = club.staff.filter { it.department == department }
        return when (department) {
            StaffDepartment.MANAGEMENT -> deptStaff.firstOrNull { it.position == StaffPosition.ASSISTANT_MANAGER }
            StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE -> deptStaff.firstOrNull { it.position == StaffPosition.HEAD_OF_MEDICAL }
            StaffDepartment.TACTICAL_AND_TECHNICAL -> deptStaff.firstOrNull { it.position == StaffPosition.TECHNICAL_DIRECTOR }
            StaffDepartment.RECRUITMENT -> deptStaff.firstOrNull { it.position == StaffPosition.CHIEF_SCOUT }
            StaffDepartment.YOUTH_ACADEMY -> deptStaff.firstOrNull { it.position == StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT }
        } ?: deptStaff.maxByOrNull { it.reputation }
    }

    /**
     * Evaluates comprehensive department quality for a specific department.
     */
    fun evaluateDepartment(club: Club, department: StaffDepartment): DepartmentQualityReport {
        val staffList = club.staff.filter { it.department == department }
        val recommended = getRecommendedStaffCount(department)
        val head = findDepartmentHead(club, department)

        if (staffList.isEmpty()) {
            return DepartmentQualityReport(
                department = department,
                staffCount = 0,
                recommendedCount = recommended,
                headOfDepartment = null,
                rawDepartmentEffectiveness = 20f,
                headCoordinationBonus = 0.80f,
                workloadCapacityRatio = 0.20f,
                diminishingReturnsFactor = 1.0f,
                effectiveScore = 15f,
                isUnderstaffed = true,
                operationalStatus = "Vacant Department - Severe operational deficiency"
            )
        }

        // 1. Staff individual effectiveness scores
        val individualScores = staffList.map { member ->
            StaffEffectivenessCalculator.calculateOverallEffectiveness(member)
        }

        // 2. Department Head Coordination Responsibility
        // Department head contributes 40% weight to overall direction; subordinate staff contribute the rest
        val headEffectiveness = head?.let { StaffEffectivenessCalculator.calculateOverallEffectiveness(it) } ?: 35f
        val headCoordinationBonus = if (head != null) {
            val comm = head.getAttribute("Communication")
            val manMgmt = head.getAttribute("Man Management").coerceAtLeast(head.getAttribute("People Management"))
            val leadership = ((comm + manMgmt) / 2f)
            // Coordination multiplier: 0.88 for poor leadership (rating 5) to 1.15 for world-class leadership (rating 20)
            0.88f + ((leadership / 20f) * 0.27f)
        } else {
            0.82f // Lack of designated department head penalises coordination
        }

        val nonHeadStaff = staffList.filter { it.id != head?.id }
        val rawDepartmentEffectiveness = if (nonHeadStaff.isNotEmpty() && head != null) {
            val subordinatesAverage = nonHeadStaff.map { StaffEffectivenessCalculator.calculateOverallEffectiveness(it) }.average().toFloat()
            (headEffectiveness * 0.40f) + (subordinatesAverage * 0.60f)
        } else if (head != null) {
            headEffectiveness
        } else {
            individualScores.average().toFloat()
        }

        // 3. Workload Capacity Ratio
        // E.g., ratio of actual staff to recommended staff
        val squadSize = club.squad.size.coerceAtLeast(18)
        val capacityBase = staffList.size.toFloat() / recommended.toFloat()
        val workloadCapacityRatio = capacityBase.coerceIn(0.25f, 1.35f)

        // 4. Diminishing Returns for Overstaffing
        // Adding staff up to recommended level gives strong returns; beyond recommended, returns taper sub-linearly
        val diminishingReturnsFactor = if (staffList.size <= recommended) {
            1.0f
        } else {
            val excess = staffList.size - recommended
            // Marginal contribution decreases with each additional hire
            1.0f / (1.0f + (excess * 0.15f))
        }

        // 5. Final Effective Operational Score (0 to 100)
        // Combine raw effectiveness, head coordination, and workload capacity penalties
        val capacityMultiplier = when {
            workloadCapacityRatio >= 1.0f -> 1.0f + ((workloadCapacityRatio - 1.0f) * 0.10f * diminishingReturnsFactor)
            workloadCapacityRatio >= 0.70f -> 0.90f
            workloadCapacityRatio >= 0.45f -> 0.75f
            else -> 0.55f // Severely understaffed
        }

        val calculatedScore = rawDepartmentEffectiveness * headCoordinationBonus * capacityMultiplier
        val effectiveScore = calculatedScore.coerceIn(5f, 98f)

        val isUnderstaffed = staffList.size < recommended
        val operationalStatus = when {
            effectiveScore >= 85f -> "World-Class Department Operations"
            effectiveScore >= 70f -> "Strong & Well-Coordinated Operations"
            effectiveScore >= 55f -> "Adequate Standard Operations"
            isUnderstaffed -> "Understaffed - Capacity strain impacting performance"
            else -> "Substandard Effectiveness - Improvement needed"
        }

        return DepartmentQualityReport(
            department = department,
            staffCount = staffList.size,
            recommendedCount = recommended,
            headOfDepartment = head,
            rawDepartmentEffectiveness = rawDepartmentEffectiveness,
            headCoordinationBonus = headCoordinationBonus,
            workloadCapacityRatio = workloadCapacityRatio,
            diminishingReturnsFactor = diminishingReturnsFactor,
            effectiveScore = effectiveScore,
            isUnderstaffed = isUnderstaffed,
            operationalStatus = operationalStatus
        )
    }

    /**
     * Evaluates all 5 departments for a club at once.
     */
    fun evaluateAllDepartments(club: Club): Map<StaffDepartment, DepartmentQualityReport> {
        return StaffDepartment.entries.associateWith { dept ->
            evaluateDepartment(club, dept)
        }
    }
}
