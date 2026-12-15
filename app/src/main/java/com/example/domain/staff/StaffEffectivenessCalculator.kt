package com.example.domain.staff

import kotlin.math.roundToInt

/**
 * Calculates staff effectiveness using a strict, position-specific weighted average formula:
 *
 * Staff Effectiveness = Σ(Attribute × Weight) / Σ(Weights)
 *
 * Attributes range from 0–20.
 *
 * Converted to a percentage (0–100 scale):
 * Effectiveness = Weighted Average × 5
 *
 * Provides configurable impact multipliers so that 20/20 staff are excellent (not magically perfect),
 * and 5/20 staff provide noticeably weaker results.
 */
object StaffEffectivenessCalculator {

    /**
     * Position-specific attribute weights for all 14 backroom positions.
     * Weights reflect the relative importance of each responsibility outlined in the specification.
     */
    val POSITION_WEIGHTS: Map<StaffPosition, Map<String, Int>> = mapOf(
        StaffPosition.ASSISTANT_MANAGER to mapOf(
            "Tactical Knowledge" to 5,
            "Judging Player Ability" to 4,
            "Judging Player Potential" to 4,
            "Man Management" to 5,
            "Motivating" to 4,
            "People Management" to 4,
            "Adaptability" to 3,
            "Discipline" to 3
        ),
        StaffPosition.FIRST_TEAM_COACH to mapOf(
            "Attacking" to 4,
            "Defending" to 4,
            "Tactical" to 4,
            "Technical" to 5,
            "Mental" to 4,
            "Fitness" to 3,
            "Working With Players" to 5,
            "Motivating" to 4
        ),
        StaffPosition.HEAD_OF_MEDICAL to mapOf(
            "Medical Knowledge" to 5,
            "Injury Assessment" to 5,
            "Treatment Planning" to 5,
            "Rehabilitation Knowledge" to 4,
            "Judgement" to 4,
            "Communication" to 3,
            "Attention to Detail" to 3
        ),
        StaffPosition.PHYSIOTHERAPIST to mapOf(
            "Physiotherapy" to 5,
            "Rehabilitation" to 5,
            "Injury Assessment" to 4,
            "Recovery Planning" to 4,
            "Attention to Detail" to 4,
            "Communication" to 3
        ),
        StaffPosition.SPORTS_SCIENTIST to mapOf(
            "Sports Science" to 5,
            "Workload Management" to 5,
            "Fitness Assessment" to 4,
            "Data Analysis" to 4,
            "Injury Prevention" to 5,
            "Recovery Monitoring" to 4
        ),
        StaffPosition.FITNESS_COACH to mapOf(
            "Fitness Coaching" to 5,
            "Strength" to 4,
            "Endurance" to 4,
            "Speed" to 4,
            "Conditioning" to 5,
            "Motivation" to 3,
            "Training Planning" to 3
        ),
        StaffPosition.GOALKEEPING_COACH to mapOf(
            "Goalkeeping" to 5,
            "Shot Stopping" to 5,
            "Handling" to 4,
            "Distribution" to 4,
            "Reflexes" to 5,
            "Communication" to 3,
            "Player Development" to 3
        ),
        StaffPosition.SET_PIECE_COACH to mapOf(
            "Attacking Set Pieces" to 5,
            "Defensive Set Pieces" to 5,
            "Tactical Knowledge" to 4,
            "Opposition Analysis" to 4,
            "Communication" to 3,
            "Coaching" to 3
        ),
        StaffPosition.TECHNICAL_DIRECTOR to mapOf(
            "Judging Player Ability" to 4,
            "Judging Player Potential" to 4,
            "Negotiating" to 5,
            "Squad Planning" to 5,
            "Recruitment Strategy" to 5,
            "Financial Judgement" to 4,
            "Market Knowledge" to 5,
            "Strategic Planning" to 4
        ),
        StaffPosition.CHIEF_SCOUT to mapOf(
            "Judging Player Ability" to 5,
            "Judging Player Potential" to 5,
            "Tactical Knowledge" to 4,
            "Judging Staff Ability" to 3,
            "Judging Staff Potential" to 3,
            "Adaptability" to 4,
            "Recruitment Knowledge" to 4
        ),
        StaffPosition.FIRST_TEAM_SCOUT to mapOf(
            "Judging Player Ability" to 5,
            "Judging Player Potential" to 5,
            "Tactical Knowledge" to 4,
            "Knowledge of Assigned Regions" to 4,
            "Adaptability" to 3,
            "Report Accuracy" to 5
        ),
        StaffPosition.YOUTH_SCOUT to mapOf(
            "Judging Player Ability" to 4,
            "Judging Player Potential" to 5,
            "Youth Recruitment Knowledge" to 5,
            "Regional Knowledge" to 4,
            "Adaptability" to 3,
            "Report Accuracy" to 4
        ),
        StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT to mapOf(
            "Working With Young Players" to 5,
            "Judging Player Potential" to 5,
            "Player Development" to 5,
            "Mental Coaching" to 4,
            "Technical Coaching" to 4,
            "People Management" to 3,
            "Youth Recruitment Knowledge" to 5
        ),
        StaffPosition.YOUTH_COACH to mapOf(
            "Technical Coaching" to 5,
            "Mental Coaching" to 4,
            "Physical Coaching" to 4,
            "Working With Young Players" to 5,
            "Player Development" to 5,
            "Motivation" to 3
        )
    )

    /**
     * Calculates the overall effectiveness score (0.0 to 100.0) for a staff member.
     *
     * Formula:
     * Weighted Average = Σ(Attribute × Weight) / Σ(Weights)
     * Effectiveness = Weighted Average × 5
     */
    fun calculateOverallEffectiveness(staffMember: StaffMember): Float {
        val weights = POSITION_WEIGHTS[staffMember.position]
        if (weights.isNullOrEmpty()) {
            return (staffMember.averageAttributeRating * 5f).coerceIn(0f, 100f)
        }

        var sumProduct = 0f
        var sumWeights = 0f

        for ((attrName, weight) in weights) {
            val attrValue = staffMember.getAttribute(attrName)
            sumProduct += attrValue * weight
            sumWeights += weight
        }

        if (sumWeights == 0f) return 50f
        val weightedAverage = sumProduct / sumWeights
        return (weightedAverage * 5f).coerceIn(0f, 100f)
    }

    /**
     * Alias for calculateOverallEffectiveness.
     */
    fun calculateEffectiveness(staffMember: StaffMember): Float = calculateOverallEffectiveness(staffMember)

    /**
     * Calculates a targeted sub-responsibility effectiveness score (0.0 to 100.0).
     * Used when a specific task requires only a subset of attributes (e.g. Injury Diagnosis vs Rehab).
     */
    fun calculateSubResponsibilityEffectiveness(
        staffMember: StaffMember,
        relevantWeights: Map<String, Int>
    ): Float {
        if (relevantWeights.isEmpty()) return 50f

        var sumProduct = 0f
        var sumWeights = 0f

        for ((attrName, weight) in relevantWeights) {
            val attrValue = staffMember.getAttribute(attrName)
            sumProduct += attrValue * weight
            sumWeights += weight
        }

        if (sumWeights == 0f) return 50f
        val weightedAverage = sumProduct / sumWeights
        return (weightedAverage * 5f).coerceIn(0f, 100f)
    }

    /**
     * Converts a 0–100 effectiveness score into a calibrated gameplay impact multiplier.
     *
     * @param effectiveness 0–100 score (e.g., 25 for poor, 50 for average, 90 for world-class).
     * @param minMultiplier The outcome multiplier for 0 effectiveness (e.g. 0.80).
     * @param maxMultiplier The outcome multiplier for 100 effectiveness (e.g. 1.20).
     * @param baselineEffectiveness The neutral baseline (typically 50.0).
     *
     * Ensures 20/20 staff produce excellent, realistic improvements, not magic perfection,
     * while 5/20 staff yield noticeably weaker results.
     */
    fun calculateImpactMultiplier(
        effectiveness: Float,
        minMultiplier: Float = 0.80f,
        maxMultiplier: Float = 1.20f,
        baselineEffectiveness: Float = 50f
    ): Float {
        val clampedEff = effectiveness.coerceIn(0f, 100f)
        val normalized = clampedEff / 100f
        return minMultiplier + (normalized * (maxMultiplier - minMultiplier))
    }
}
