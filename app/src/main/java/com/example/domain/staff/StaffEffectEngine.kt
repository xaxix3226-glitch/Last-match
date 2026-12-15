package com.example.domain.staff

import com.example.data.model.Club
import com.example.data.model.Player
import com.example.domain.medical.MedicalStaff
import kotlin.math.roundToInt

/**
 * Detailed report breaking down coaching effectiveness across tactical disciplines.
 */
data class CoachingEffectivenessReport(
    val overallCoachingQuality: Int,       // 1–20 scale for general development engine compatibility
    val attackingTrainingScore: Float,    // 0–100 scale
    val defensiveTrainingScore: Float,    // 0–100 scale
    val technicalTrainingScore: Float,    // 0–100 scale
    val physicalTrainingScore: Float,     // 0–100 scale
    val tacticalFamiliarityScore: Float,  // 0–100 scale
    val workloadCapacityRatio: Float,     // staffing ratio vs squad size
    val departmentQualityScore: Float     // 0–100 combined department score
)

/**
 * Detailed report breaking down medical & sports science outcomes.
 */
data class MedicalEffectivenessReport(
    val effectiveMedicalStaff: MedicalStaff,
    val diagnosisAccuracyScore: Float,      // 0–100: Head of Medical diagnostic accuracy
    val diagnosisUncertaintyDays: Int,      // Days of estimation error margin (1 to 10 days)
    val rehabilitationQualityScore: Float,  // 0–100: Physiotherapy execution quality
    val relapseRiskModifier: Float,         // 0.80 to 1.25 multiplier on reinjury relapse
    val workloadProtectionScore: Float,     // 0–100: Sports Scientist workload management
    val nonContactInjuryRiskReduction: Float, // 0.80 to 1.25 multiplier on non-contact injury rate
    val staminaRecoveryBonus: Int           // Additional daily stamina recovery points (0 to 3)
)

/**
 * Detailed report breaking down scouting accuracy and recruitment intelligence.
 */
data class ScoutingEffectivenessReport(
    val overallAccuracyFactor: Float,       // 0.40 to 1.00
    val caEstimationErrorMargin: Int,       // ±1 for elite scouts to ±6 for poor scouts
    val paEstimationErrorMargin: Int,       // ±2 for elite scouts to ±8 for poor scouts
    val tacticalSuitabilityConfidence: Float, // 0.50 to 1.00
    val regionalCoverageRating: Float       // 0–100
)

/**
 * Maps specialized 0–20 backroom staff attributes directly into active gameplay systems
 * (Match Engine, Medical Recovery, Player Development, Transfers, Scouting, Youth Academy)
 * using the weighted average formula: Staff Effectiveness = Σ(Attribute × Weight) / Σ(Weights).
 */
object StaffEffectEngine {

    // =========================================================================
    // 1. COACHING & PLAYER DEVELOPMENT
    // =========================================================================

    /**
     * Evaluates coaching department effectiveness across attacking, defending, technical,
     * physical, and tactical disciplines.
     */
    fun evaluateCoachingEffectiveness(club: Club): CoachingEffectivenessReport {
        val deptReport = DepartmentQualityEngine.evaluateDepartment(club, StaffDepartment.MANAGEMENT)
        val coaches = club.staff.filter { it.position == StaffPosition.FIRST_TEAM_COACH }
        val asstMgr = club.staff.firstOrNull { it.position == StaffPosition.ASSISTANT_MANAGER }
        val fitnessCoaches = club.staff.filter { it.position == StaffPosition.FITNESS_COACH }

        // Attacking coaching (Attacking, Technical, Working With Players)
        val attWeights = mapOf("Attacking" to 5, "Technical" to 4, "Working With Players" to 4)
        val attackingScore = if (coaches.isNotEmpty()) {
            coaches.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, attWeights) }.average().toFloat()
        } else 35f

        // Defensive coaching (Defending, Tactical, Discipline)
        val defWeights = mapOf("Defending" to 5, "Tactical" to 4, "Working With Players" to 3)
        val defensiveScore = if (coaches.isNotEmpty()) {
            coaches.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, defWeights) }.average().toFloat()
        } else 35f

        // Technical coaching (Technical, Mental, Working With Players)
        val techWeights = mapOf("Technical" to 5, "Mental" to 4, "Working With Players" to 4)
        val technicalScore = if (coaches.isNotEmpty()) {
            coaches.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, techWeights) }.average().toFloat()
        } else 35f

        // Physical coaching from Fitness Coaches & First-Team Coaches
        val physWeights = mapOf("Fitness Coaching" to 5, "Conditioning" to 5, "Endurance" to 4, "Strength" to 4)
        val physicalScore = if (fitnessCoaches.isNotEmpty()) {
            fitnessCoaches.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, physWeights) }.average().toFloat()
        } else if (coaches.isNotEmpty()) {
            coaches.map { it.getAttribute("Fitness") * 5f }.average().toFloat()
        } else 30f

        // Tactical familiarity & match preparation (Assistant Manager + Coaches)
        val asstTactical = asstMgr?.let {
            val weights = mapOf("Tactical Knowledge" to 5, "Adaptability" to 4, "Discipline" to 3)
            StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, weights)
        } ?: 35f
        val coachesTactical = if (coaches.isNotEmpty()) {
            coaches.map { it.getAttribute("Tactical") * 5f }.average().toFloat()
        } else 35f
        val tacticalScore = (asstTactical * 0.55f) + (coachesTactical * 0.45f)

        // Workload capacity adjustments
        val capacityMod = deptReport.workloadCapacityRatio.coerceIn(0.50f, 1.15f)
        val effectiveAtt = (attackingScore * capacityMod).coerceIn(10f, 98f)
        val effectiveDef = (defensiveScore * capacityMod).coerceIn(10f, 98f)
        val effectiveTech = (technicalScore * capacityMod).coerceIn(10f, 98f)
        val effectivePhys = (physicalScore * capacityMod).coerceIn(10f, 98f)
        val effectiveTactical = (tacticalScore * capacityMod).coerceIn(10f, 98f)

        val overallQuality = ((effectiveAtt + effectiveDef + effectiveTech + effectivePhys + effectiveTactical) / 5f / 5f).roundToInt().coerceIn(1, 20)

        return CoachingEffectivenessReport(
            overallCoachingQuality = overallQuality,
            attackingTrainingScore = effectiveAtt,
            defensiveTrainingScore = effectiveDef,
            technicalTrainingScore = effectiveTech,
            physicalTrainingScore = effectivePhys,
            tacticalFamiliarityScore = effectiveTactical,
            workloadCapacityRatio = deptReport.workloadCapacityRatio,
            departmentQualityScore = deptReport.effectiveScore
        )
    }

    fun calculateCoachingQuality(club: Club): Int = evaluateCoachingEffectiveness(club).overallCoachingQuality
    fun calculateFirstTeamCoachingRating(club: Club): Int = calculateCoachingQuality(club)

    // =========================================================================
    // 2. MEDICAL, RECOVERY & INJURY PREVENTION
    // =========================================================================

    /**
     * Evaluates comprehensive medical & sports science outcomes.
     */
    fun evaluateMedicalEffectiveness(club: Club): MedicalEffectivenessReport {
        val headOfMed = club.staff.firstOrNull { it.position == StaffPosition.HEAD_OF_MEDICAL }
        val physios = club.staff.filter { it.position == StaffPosition.PHYSIOTHERAPIST }
        val sportsSci = club.staff.firstOrNull { it.position == StaffPosition.SPORTS_SCIENTIST }
        val fitnessCoaches = club.staff.filter { it.position == StaffPosition.FITNESS_COACH }

        // 1. Diagnosis Accuracy (Head of Medical: Medical Knowledge, Injury Assessment, Judgement)
        val diagWeights = mapOf("Medical Knowledge" to 5, "Injury Assessment" to 5, "Judgement" to 4, "Attention to Detail" to 3)
        val diagnosisAccuracyScore = headOfMed?.let {
            StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, diagWeights)
        } ?: 40f

        // Diagnosis uncertainty in days: elite (90+) has ±1 day error; poor (<35) has ±7 days error
        val diagnosisUncertaintyDays = when {
            diagnosisAccuracyScore >= 85f -> 1
            diagnosisAccuracyScore >= 70f -> 2
            diagnosisAccuracyScore >= 55f -> 3
            diagnosisAccuracyScore >= 40f -> 5
            else -> 7
        }

        // 2. Rehabilitation Quality (Physiotherapists: Physiotherapy, Rehabilitation, Recovery Planning)
        val rehabWeights = mapOf("Physiotherapy" to 5, "Rehabilitation" to 5, "Recovery Planning" to 4, "Attention to Detail" to 4)
        val rehabilitationQualityScore = if (physios.isNotEmpty()) {
            val avgPhysio = physios.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, rehabWeights) }.average().toFloat()
            // Head of Medical treatment planning coordination bonus
            val headTreatmentScore = headOfMed?.let { it.getAttribute("Treatment Planning") * 5f } ?: 50f
            (avgPhysio * 0.70f) + (headTreatmentScore * 0.30f)
        } else headOfMed?.let { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, diagWeights) } ?: 35f

        // Relapse risk multiplier: 0.80x (low relapse) to 1.25x (high relapse for poor physio)
        val relapseRiskModifier = (1.25f - ((rehabilitationQualityScore / 100f) * 0.45f)).coerceIn(0.80f, 1.25f)

        // 3. Workload Management & Injury Prevention (Sports Scientist: Workload Management, Injury Prevention, Data Analysis)
        val workloadWeights = mapOf("Workload Management" to 5, "Injury Prevention" to 5, "Sports Science" to 4, "Data Analysis" to 4)
        val workloadProtectionScore = sportsSci?.let {
            StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, workloadWeights)
        } ?: 35f

        // Non-contact injury risk reduction multiplier: 0.80x for elite sports science to 1.20x for poor/vacant
        val nonContactInjuryRiskReduction = (1.20f - ((workloadProtectionScore / 100f) * 0.40f)).coerceIn(0.80f, 1.20f)

        // 4. Stamina & Conditioning Bonus (Fitness Coaches)
        val fitWeights = mapOf("Conditioning" to 5, "Fitness Coaching" to 5, "Endurance" to 4)
        val fitnessScore = if (fitnessCoaches.isNotEmpty()) {
            fitnessCoaches.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, fitWeights) }.average().toFloat()
        } else 35f
        val staminaRecoveryBonus = when {
            fitnessScore >= 80f -> 3
            fitnessScore >= 60f -> 2
            fitnessScore >= 40f -> 1
            else -> 0
        }

        // Convert to legacy MedicalStaff data class for seamless engine compatibility
        val physioRating = (rehabilitationQualityScore / 5f).roundToInt().coerceIn(1, 20)
        val sportsSciRating = (workloadProtectionScore / 5f).roundToInt().coerceIn(1, 20)
        val rehabFacility = (fitnessScore / 5f).roundToInt().coerceIn(1, 20)

        val effectiveMedicalStaff = MedicalStaff(
            headPhysioRating = physioRating,
            sportsScientistRating = sportsSciRating,
            rehabFacilityLevel = rehabFacility
        )

        return MedicalEffectivenessReport(
            effectiveMedicalStaff = effectiveMedicalStaff,
            diagnosisAccuracyScore = diagnosisAccuracyScore,
            diagnosisUncertaintyDays = diagnosisUncertaintyDays,
            rehabilitationQualityScore = rehabilitationQualityScore,
            relapseRiskModifier = relapseRiskModifier,
            workloadProtectionScore = workloadProtectionScore,
            nonContactInjuryRiskReduction = nonContactInjuryRiskReduction,
            staminaRecoveryBonus = staminaRecoveryBonus
        )
    }

    fun resolveEffectiveMedicalStaff(club: Club): MedicalStaff = evaluateMedicalEffectiveness(club).effectiveMedicalStaff
    fun getEffectiveMedicalStaff(club: Club): MedicalStaff = resolveEffectiveMedicalStaff(club)

    // =========================================================================
    // 3. RECRUITMENT & SCOUTING ACCURACY
    // =========================================================================

    /**
     * Evaluates scouting network accuracy and estimation uncertainty margins.
     */
    fun evaluateScoutingEffectiveness(club: Club): ScoutingEffectivenessReport {
        val chief = club.staff.firstOrNull { it.position == StaffPosition.CHIEF_SCOUT }
        val firstTeamScouts = club.staff.filter { it.position == StaffPosition.FIRST_TEAM_SCOUT }

        val chiefWeights = mapOf("Judging Player Ability" to 5, "Judging Player Potential" to 5, "Tactical Knowledge" to 4)
        val chiefScore = chief?.let { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, chiefWeights) } ?: 50f

        val scoutWeights = mapOf("Judging Player Ability" to 5, "Report Accuracy" to 5, "Knowledge of Assigned Regions" to 4)
        val scoutsScore = if (firstTeamScouts.isNotEmpty()) {
            firstTeamScouts.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, scoutWeights) }.average().toFloat()
        } else 45f

        val combinedScore = (chiefScore * 0.45f) + (scoutsScore * 0.55f)

        // Error margin in Current Ability estimation (±1 to ±6)
        val caMargin = when {
            combinedScore >= 85f -> 1
            combinedScore >= 70f -> 2
            combinedScore >= 55f -> 3
            combinedScore >= 40f -> 4
            else -> 6
        }

        // Error margin in Potential Ability estimation (±2 to ±8)
        val paMargin = when {
            combinedScore >= 85f -> 2
            combinedScore >= 70f -> 3
            combinedScore >= 55f -> 5
            combinedScore >= 40f -> 6
            else -> 8
        }

        val accuracyFactor = (combinedScore / 100f).coerceIn(0.40f, 1.0f)
        val confidence = (0.50f + (combinedScore / 200f)).coerceIn(0.50f, 1.0f)

        return ScoutingEffectivenessReport(
            overallAccuracyFactor = accuracyFactor,
            caEstimationErrorMargin = caMargin,
            paEstimationErrorMargin = paMargin,
            tacticalSuitabilityConfidence = confidence,
            regionalCoverageRating = combinedScore
        )
    }

    fun calculateScoutingAccuracyFactor(club: Club): Float = evaluateScoutingEffectiveness(club).overallAccuracyFactor

    // =========================================================================
    // 4. TECHNICAL DIRECTOR & TRANSFER NEGOTIATIONS
    // =========================================================================

    /**
     * Calculates transfer fee discount and wage negotiation savings from Technical Director.
     */
    fun calculateTransferNegotiationDiscount(club: Club): Float {
        val td = club.staff.firstOrNull { it.position == StaffPosition.TECHNICAL_DIRECTOR } ?: return 0.0f
        val negWeights = mapOf("Negotiating" to 5, "Market Knowledge" to 5, "Financial Judgement" to 4)
        val effectiveness = StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(td, negWeights)

        // Baseline at 50% effectiveness = 0% discount. 100% effectiveness = 12% discount. 20% = -3% penalty.
        return ((effectiveness - 50f) * 0.0024f).coerceIn(-0.04f, 0.12f)
    }

    fun calculateTechnicalDirectorDiscounts(club: Club): Pair<Float, Float> {
        val feeDiscount = calculateTransferNegotiationDiscount(club).coerceAtLeast(0f)
        val wageDiscount = (feeDiscount * 0.75f).coerceAtLeast(0f)
        return Pair(feeDiscount, wageDiscount)
    }

    // =========================================================================
    // 5. YOUTH ACADEMY & TALENT INTAKE
    // =========================================================================

    /**
     * Evaluates youth academy coaching, development planning, and intake quality.
     */
    fun calculateYouthDevelopmentPercentage(club: Club): Float {
        val hoyd = club.staff.firstOrNull { it.position == StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT }
        val youthCoaches = club.staff.filter { it.position == StaffPosition.YOUTH_COACH }
        val youthScouts = club.staff.filter { it.position == StaffPosition.YOUTH_SCOUT }

        val hoydWeights = mapOf(
            "Working With Young Players" to 5,
            "Judging Player Potential" to 5,
            "Player Development" to 5,
            "Youth Recruitment Knowledge" to 4
        )
        val hoydScore = hoyd?.let {
            StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, hoydWeights)
        } ?: 50f

        val coachWeights = mapOf(
            "Technical Coaching" to 5,
            "Working With Young Players" to 5,
            "Player Development" to 4
        )
        val coachesScore = if (youthCoaches.isNotEmpty()) {
            youthCoaches.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, coachWeights) }.average().toFloat()
        } else 45f

        val scoutWeights = mapOf("Youth Recruitment Knowledge" to 5, "Judging Player Potential" to 5)
        val scoutsScore = if (youthScouts.isNotEmpty()) {
            youthScouts.map { StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(it, scoutWeights) }.average().toFloat()
        } else 50f

        return (hoydScore * 0.45f) + (coachesScore * 0.35f) + (scoutsScore * 0.20f)
    }

    /**
     * Evaluates youth academy coaching, development planning, and intake quality.
     */
    fun calculateYouthDevelopmentScore(club: Club): Int {
        return (calculateYouthDevelopmentPercentage(club) / 5f).roundToInt().coerceIn(1, 20)
    }

    fun calculateYouthAcademyIntakeQuality(club: Club): Int = calculateYouthDevelopmentScore(club)

    // =========================================================================
    // 6. SPECIALIST COACHING: GOALKEEPER & SET-PIECES
    // =========================================================================

    /**
     * Goalkeeper Coach match impact (Shot stopping, Reflexes, Handling, Distribution).
     */
    fun calculateGoalkeeperCoachBonus(club: Club): Double {
        val gkCoach = club.staff.firstOrNull { it.position == StaffPosition.GOALKEEPING_COACH } ?: return 0.0
        val weights = mapOf("Goalkeeping" to 5, "Shot Stopping" to 5, "Reflexes" to 5, "Handling" to 4)
        val effectiveness = StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(gkCoach, weights)

        // Rating 50 = 0.00 xG delta; Rating 100 = +0.035 xG save bonus; Rating 20 = -0.030 penalty
        return ((effectiveness - 50.0) * 0.0007).coerceIn(-0.035, 0.035)
    }

    /**
     * Set-Piece Coach match multipliers (Attacking & Defensive set-pieces).
     */
    fun calculateSetPieceMultipliers(club: Club): Pair<Double, Double> {
        val coach = club.staff.firstOrNull { it.position == StaffPosition.SET_PIECE_COACH } ?: return Pair(1.0, 1.0)
        val attWeights = mapOf("Attacking Set Pieces" to 5, "Tactical Knowledge" to 4, "Communication" to 3)
        val defWeights = mapOf("Defensive Set Pieces" to 5, "Opposition Analysis" to 4, "Communication" to 3)

        val attEff = StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(coach, attWeights)
        val defEff = StaffEffectivenessCalculator.calculateSubResponsibilityEffectiveness(coach, defWeights)

        // 1.0 baseline at 50% effectiveness; 0.85 to 1.18 multiplier
        val attMod = (1.0 + ((attEff - 50.0) * 0.0036)).coerceIn(0.85, 1.18)
        val defMod = (1.0 + ((defEff - 50.0) * 0.0036)).coerceIn(0.85, 1.18)
        return Pair(attMod, defMod)
    }

    // =========================================================================
    // 7. ASSISTANT MANAGER: TACTICAL ADVICE & SQUAD MORALE
    // =========================================================================

    /**
     * Generates a tactical advice recommendation from Assistant Manager prior to a match.
     */
    fun generateAssistantManagerTacticalAdvice(
        assistant: StaffMember,
        opponentClub: Club,
        opponentFormation: String
    ): String {
        val tactical = assistant.getAttribute("Tactical Knowledge")
        val motivating = assistant.getAttribute("Motivating")
        val adaptability = assistant.getAttribute("Adaptability")

        return when {
            tactical >= 16 && adaptability >= 14 -> {
                "${assistant.name} (Assistant Manager): \"${opponentClub.shortName} deploy a $opponentFormation shape with heavy emphasis on half-space overloads. I strongly advise maintaining a compact mid-block, compressing central passing lanes, and triggering immediate counter-pressing when they commit their full-backs.\""
            }
            tactical >= 12 -> {
                "${assistant.name} (Assistant Manager): \"${opponentClub.name} are lining up in a $opponentFormation. Maintain our tactical shape, control tempo through possession recycling, and exploit set-piece vulnerability in their defensive box.\""
            }
            motivating >= 14 -> {
                "${assistant.name} (Assistant Manager): \"Squad morale is high. If we match their physical work rate and play with positive attacking intent, we have every opportunity to dictate this contest.\""
            }
            else -> {
                "${assistant.name} (Assistant Manager): \"The squad is prepared. Let's stick to our core tactical principles and compete from the opening whistle.\""
            }
        }
    }

    fun generateAssistantManagerTacticalAdvice(club: Club, opponentClub: Club? = null): String {
        val assistant = club.assistantManager ?: return "No Assistant Manager employed."
        val opp = opponentClub ?: club
        return generateAssistantManagerTacticalAdvice(assistant, opp, "4-3-3")
    }

    /**
     * Calculates morale recovery and conflict resolution multiplier from Assistant Manager's Man Management.
     */
    fun calculateMoraleRecoveryMultiplier(club: Club): Float {
        val asst = club.assistantManager ?: return 1.0f
        val manMgmt = asst.getAttribute("Man Management")
        val motivating = asst.getAttribute("Motivating")
        val avg = (manMgmt + motivating) / 2f
        // Baseline 1.0 at 10. Multiplier 0.80 (poor man management) to 1.25 (master motivator).
        return (0.80f + ((avg / 20f) * 0.45f)).coerceIn(0.80f, 1.25f)
    }
}
