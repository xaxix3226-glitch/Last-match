package com.example.domain.medical

/**
 * 5 Severity Categories for realistic football injuries:
 * - Knock: 0–3 days (minor contusion, dead leg, slight overstretch)
 * - Minor: 4–14 days (mild strain/sprain, short layoff)
 * - Moderate: 15–42 days (grade 2 muscle tear, partial ligament sprain)
 * - Serious: 43–120 days (severe ligament damage, stress fracture, tendon injury)
 * - Season-Ending: 121–270 days (cruciate ligament rupture, complex fracture)
 */
enum class InjurySeverity(
    val displayName: String,
    val minDays: Int,
    val maxDays: Int,
    val baselineRatePer90: Float,
    val isSerious: Boolean
) {
    KNOCK("Knock", 0, 3, 0.020f, false),
    MINOR("Minor", 4, 14, 0.012f, false),
    MODERATE("Moderate", 15, 42, 0.005f, false),
    SERIOUS("Serious", 43, 120, 0.0018f, true),
    SEASON_ENDING("Season-Ending", 121, 270, 0.0005f, true)
}

/**
 * Common anatomical body areas affected in football injuries.
 */
enum class BodyArea(val displayName: String) {
    HEAD("Head / Concussion"),
    SHOULDER("Shoulder"),
    GROIN("Groin"),
    HAMSTRING("Hamstring"),
    THIGH("Thigh / Quadriceps"),
    KNEE("Knee / Ligaments"),
    ANKLE("Ankle"),
    FOOT("Foot / Metatarsal"),
    CALF("Calf / Achilles"),
    BACK("Back / Spine")
}

/**
 * Medical treatment options available to managing clubs.
 */
enum class TreatmentType(
    val displayName: String,
    val recoveryMultiplier: Float,
    val reinjuryRiskDelta: Float,
    val financialCost: Long,
    val description: String
) {
    CONSERVATIVE_REST(
        "Conservative Rest",
        1.0f,
        0.0f,
        0L,
        "Standard rest and icing under basic physical supervision."
    ),
    INTENSIVE_REHAB(
        "Intensive Rehabilitation",
        1.20f,
        -0.05f,
        15_000L,
        "Dedicated daily physiotherapy sessions with tailored muscle rebuilding."
    ),
    SPECIALIST_CONSULTATION(
        "Specialist Consultation",
        1.15f,
        -0.10f,
        35_000L,
        "Top orthopedic consultant analysis, narrowing recovery uncertainty."
    ),
    SURGICAL_INTERVENTION(
        "Surgical Intervention",
        0.95f,
        -0.25f,
        75_000L,
        "Definitive surgical repair to eliminate chronic instability."
    )
}

/**
 * Return-to-training phases reflecting realistic rehabilitation stages.
 */
enum class RecoveryPhase(
    val displayName: String,
    val canTrain: Boolean,
    val canPlay: Boolean
) {
    BED_REST("Bed Rest & Immobilization", false, false),
    LIGHT_REHAB("Light Gym & Pool Rehab", false, false),
    INDIVIDUAL_TRAINING("Individual Ball Work", true, false),
    NON_CONTACT_TRAINING("Non-Contact Squad Drills", true, false),
    FULL_TRAINING("Full Squad Training", true, false),
    MATCH_FIT("Match Fit & Fully Cleared", true, true)
}

/**
 * Detailed persistent record of a single injury episode.
 */
data class InjuryRecord(
    val id: String,
    val injuryName: String,
    val severity: InjurySeverity,
    val bodyArea: BodyArea,
    val occurrenceDate: String,
    val initialEstimatedDays: Int,
    val currentEstimatedDays: Int,
    val uncertaintyDays: Int = 2,
    val daysElapsed: Int = 0,
    val progress: Float = 0.0f, // 0.0 to 1.0
    val phase: RecoveryPhase = RecoveryPhase.BED_REST,
    val treatment: TreatmentType = TreatmentType.CONSERVATIVE_REST,
    val reinjuryRiskPercentage: Int = 20, // 0 to 100
    val cautiousReturn: Boolean = false,
    val lingeringAttributePenalty: String? = null,
    val isResolved: Boolean = false,
    val notes: String = ""
)

/**
 * Medical staff composition and infrastructure rating (1-20 scale).
 */
data class MedicalStaff(
    val headPhysioRating: Int = 14,
    val sportsScientistRating: Int = 14,
    val rehabFacilityLevel: Int = 14
)

/**
 * Data container for match-engine generated injuries.
 */
data class MatchInjuryRecord(
    val playerId: String,
    val playerName: String,
    val clubId: String,
    val injury: InjuryRecord
)
