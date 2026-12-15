package com.example.data.model

enum class Personality(
    val title: String,
    val professionalism: Int,
    val determination: Int,
    val ambition: Int,
    val description: String
) {
    MODEL_PROFESSIONAL("Model Professional", 95, 90, 85, "Exceptional work ethic, discipline, and commitment to peak performance"),
    RESOLUTE("Resolute", 85, 92, 80, "Unyielding mental toughness and steadfast determination"),
    DRIVEN("Driven", 78, 88, 92, "High ambition and relentless drive to reach the top"),
    SPIRITED("Spirited", 76, 82, 75, "Energetic, passionate on the pitch, and responds well to pressure"),
    BALANCED_PERSONALITY("Fairly Professional", 70, 70, 70, "Reliable team player with steady temperament and balanced focus"),
    AMBITIOUS("Ambitious", 65, 75, 95, "Hungry for major trophies, awards, and personal milestones"),
    MERCENARY("Mercenary", 60, 65, 88, "Focuses heavily on financial status and career moves"),
    CASUAL("Casual", 45, 50, 55, "Talented but sometimes lacks training intensity and defensive tracking")
}

data class PlayerPhysicalProfile(
    val heightCm: Int = 182,
    val weightKg: Int = 76,
    val preferredFoot: String = "Right" // "Right", "Left", "Both"
)

data class PlayerInjury(
    val isInjured: Boolean = false,
    val injuryName: String? = null,
    val weeksRemaining: Int = 0,
    val injuryProneness: Int = 5, // 1 (rarely injured) to 20 (frequently injured)
    val activeInjury: com.example.domain.medical.InjuryRecord? = null,
    val medicalHistory: List<com.example.domain.medical.InjuryRecord> = emptyList(),
    val condition: Int = 100, // 0-100 physical readiness
    val matchSharpness: Int = 75, // 0-100 match rhythm
    val fatigue: Int = 20, // 0-100 fatigue accumulation
    val cautiousReturn: Boolean = false
) {
    val daysRemaining: Int
        get() = activeInjury?.currentEstimatedDays ?: (weeksRemaining * 7)

    fun isClearedForMatch(): Boolean {
        if (!isInjured) return true
        val active = activeInjury ?: return (weeksRemaining <= 0)
        return active.phase == com.example.domain.medical.RecoveryPhase.MATCH_FIT ||
                (active.phase == com.example.domain.medical.RecoveryPhase.FULL_TRAINING && cautiousReturn && active.reinjuryRiskPercentage <= 30)
    }

    val estimatedReturnDescription: String
        get() {
            if (!isInjured) return "Fit & Available"
            val active = activeInjury
            return if (active != null) {
                val days = active.currentEstimatedDays
                val uncert = active.uncertaintyDays
                val weeks = (days + 6) / 7
                if (uncert > 0) {
                    "$days d (±$uncert d) [~$weeks wks] • ${active.phase.displayName}"
                } else {
                    "$days d [~$weeks wks] • ${active.phase.displayName}"
                }
            } else {
                "${weeksRemaining} wks remaining"
            }
        }
}

data class PlayerCareerStats(
    val appearances: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val cleanSheets: Int = 0, // Explicitly tracked for Goalkeepers and defensive units
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val averageRating: Float = 7.0f
)

data class DevelopmentSnapshot(
    val matchday: Int,
    val seasonYear: Int,
    val currentAbility: Int,
    val delta: Int,
    val reason: String
)

data class PlayerAward(
    val id: String,
    val title: String, // e.g. "Ballon d'Or", "Golden Boot", "Player of the Season", "Goalkeeper of the Season"
    val year: Int,
    val competitionName: String,
    val description: String
)
