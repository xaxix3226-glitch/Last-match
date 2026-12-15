package com.example.data.model

import kotlin.math.roundToInt

/**
 * Immutable domain model representing a football player with a stable identity.
 *
 * Tracks:
 * - Current Ability (CA: 1-99) & Potential Ability (PA: 1-99). Potential is a ceiling, not a guarantee.
 * - Development history: historical snapshots of CA changes over time.
 * - Career & Season statistics: appearances, goals, assists, clean sheets (for GKs/defenders), and form.
 * - Physical profile: height, weight, preferred foot.
 * - Personality & Professionalism traits.
 * - Historical individual awards: Ballon d'Or, Golden Boot, Player of the Season, Goalkeeper of the Season.
 */
data class Player(
    val id: String,
    val name: String,
    val age: Int,
    val position: Position,
    val pace: Int,
    val passing: Int,
    val shooting: Int,
    val defending: Int,
    val stamina: Int,
    val morale: Int,
    val nationality: String = "English",
    val currentAbility: Int = 0, // When 0, computed from attributes
    val potentialAbility: Int = 0, // When 0, computed as CA + developmental headroom
    val personality: Personality = Personality.BALANCED_PERSONALITY,
    val physical: PlayerPhysicalProfile = PlayerPhysicalProfile(),
    val injury: PlayerInjury = PlayerInjury(),
    val stats: PlayerCareerStats = PlayerCareerStats(),
    val formRating: Float = 7.0f,
    val developmentHistory: List<DevelopmentSnapshot> = emptyList(),
    val awards: List<PlayerAward> = emptyList(),
    val birthYear: Int = 0,
    val birthMonth: Int = 6,
    val birthDay: Int = 15,
    val isRetired: Boolean = false,
    val contractExpiryYear: Int = 2028,
    val role: String = "Standard",
    val trainingFocus: String = "Balanced",
    val trainingIntensity: String = "Normal",
    val weeklyWage: Long = 0L,
    val loanedFromClubId: String? = null,
    val loanExpiryYear: Int? = null,
    val loanAgreementId: String? = null,
    val originalWeeklyWage: Long = 0L,
    val careerHistory: List<com.example.domain.history.PlayerSeasonStats> = emptyList(),
    val moraleReason: String = ""
) {
    val moraleTier: MoraleTier
        get() = when {
            morale >= 86 -> MoraleTier.SUPERB
            morale >= 71 -> MoraleTier.GOOD
            morale >= 50 -> MoraleTier.OKAY
            morale >= 30 -> MoraleTier.POOR
            else -> MoraleTier.ABYSMAL
        }

    val moraleModifierPercent: Int
        get() = ((moraleTier.multiplier - 1.0f) * 100).roundToInt()

    val effectivePace: Int
        get() = (pace * moraleTier.multiplier).roundToInt().coerceIn(1, 99)

    val effectivePassing: Int
        get() = (passing * moraleTier.multiplier).roundToInt().coerceIn(1, 99)

    val effectiveShooting: Int
        get() = (shooting * moraleTier.multiplier).roundToInt().coerceIn(1, 99)

    val effectiveDefending: Int
        get() = (defending * moraleTier.multiplier).roundToInt().coerceIn(1, 99)

    val effectiveStamina: Int
        get() = (stamina * moraleTier.multiplier).roundToInt().coerceIn(1, 99)

    val effectiveOverall: Int
        get() = (overall * moraleTier.multiplier).roundToInt().coerceIn(1, 99)

    val effectiveCa225: Int
        get() = (ca225 * moraleTier.multiplier).roundToInt().coerceIn(1, 225)

    val hasInjuryKnock: Boolean
        get() = injury.isInjured && injury.activeInjury?.severity == com.example.domain.medical.InjurySeverity.KNOCK

    val isAvailableForSelection: Boolean
        get() = !injury.isInjured || hasInjuryKnock

    val ca225: Int
        get() = (overall * 2.25f).roundToInt().coerceIn(1, 225)

    val pa225: Int
        get() = (pa * 2.25f).roundToInt().coerceIn(1, 225)

    val caFormatted: String
        get() = "CA $ca225"

    val caFullFormatted: String
        get() = "CA $ca225/225"

    val playerSummaryString: String
        get() = "$name | ${position.fullName} | Age $age | $caFullFormatted"

    val effectiveWeeklyWage: Long
        get() = if (weeklyWage > 0L) weeklyWage else (overall * overall * 2.5).toLong().coerceAtLeast(500L)

    val isLoaned: Boolean
        get() = loanedFromClubId != null

    val dateOfBirth: String
        get() = "%04d-%02d-%02d".format(if (birthYear > 0) birthYear else (2026 - age), birthMonth, birthDay)

    /**
     * Calculates the player's chronological age dynamically using their Date of Birth
     * and the in-game calendar date, preventing manual repeated age increments.
     */
    fun calculateAgeAt(calendarYear: Int, calendarMonth: Int = 8, calendarDay: Int = 1): Int {
        val bYear = if (birthYear > 0) birthYear else (2026 - age)
        var calculated = calendarYear - bYear
        if (calendarMonth < birthMonth || (calendarMonth == birthMonth && calendarDay < birthDay)) {
            calculated -= 1
        }
        return calculated.coerceAtLeast(12)
    }

    init {
        require(pace in 1..100) { "Pace must be between 1 and 100" }
        require(passing in 1..100) { "Passing must be between 1 and 100" }
        require(shooting in 1..100) { "Shooting must be between 1 and 100" }
        require(defending in 1..100) { "Defending must be between 1 and 100" }
        require(stamina in 1..100) { "Stamina must be between 1 and 100" }
        require(morale in 1..100) { "Morale must be between 1 and 100" }
    }

    val overall: Int by lazy {
        if (currentAbility > 0) {
            currentAbility
        } else {
            val calculated = when (position.category) {
                PositionCategory.GOALKEEPER -> (defending * 0.65f) + (stamina * 0.25f) + (passing * 0.10f)
                PositionCategory.DEFENDER -> (defending * 0.50f) + (pace * 0.25f) + (passing * 0.15f) + (stamina * 0.10f)
                PositionCategory.MIDFIELDER -> (passing * 0.45f) + (stamina * 0.25f) + (defending * 0.15f) + (shooting * 0.15f)
                PositionCategory.FORWARD -> (shooting * 0.45f) + (pace * 0.30f) + (passing * 0.15f) + (stamina * 0.10f)
            }
            calculated.roundToInt().coerceIn(1, 99)
        }
    }

    val ca: Int get() = overall

    val pa: Int by lazy {
        if (potentialAbility > 0) {
            potentialAbility.coerceAtLeast(overall)
        } else {
            val headroom = when {
                age <= 18 -> 16
                age <= 21 -> 10
                age <= 24 -> 5
                else -> 0
            }
            (overall + headroom).coerceIn(overall, 99)
        }
    }
}

/**
 * 5-tier player morale system impacting technical, mental, and physical attributes.
 */
enum class MoraleTier(
    val displayName: String,
    val multiplier: Float,
    val indicatorEmoji: String,
    val statusColorHex: Long,
    val impactSummary: String
) {
    SUPERB("Superb", 1.06f, "🟢", 0xFF00FF87, "Peak confidence (+6% in-game attributes)"),
    GOOD("Good", 1.03f, "🟢", 0xFF10B981, "Positive mindset (+3% in-game attributes)"),
    OKAY("Okay", 1.00f, "🟡", 0xFFFBBF24, "Stable baseline (Normal attributes)"),
    POOR("Poor", 0.95f, "🟠", 0xFFF97316, "Low confidence (-5% in-game attributes)"),
    ABYSMAL("Abysmal", 0.90f, "🔴", 0xFFEF4444, "Crisis of confidence (-10% in-game attributes)")
}

