package com.example.world.model

import com.example.data.model.DevelopmentSnapshot
import com.example.data.model.Personality
import com.example.data.model.PlayerAward
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import kotlin.math.roundToInt

enum class AgeGroup(val label: String) {
    YOUTH("Youth (12-17)"),
    SENIOR("Senior (18-31)"),
    VETERAN("Veteran (32-40)")
}

data class WorldPlayer(
    val id: String,
    val name: String,
    val age: Int,
    val nationalityId: String,
    val clubId: String,
    val position: Position,
    val pace: Int,
    val passing: Int,
    val shooting: Int,
    val defending: Int,
    val stamina: Int,
    val morale: Int,
    val potential: Int, // 1-99 Potential Ability (PA)
    val currentAbility: Int = 0, // CA (if 0, derived from attributes)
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
    val weeklyWage: Long = 0L,
    val loanedFromClubId: String? = null,
    val loanExpiryYear: Int? = null
) {
    val effectiveWeeklyWage: Long
        get() = if (weeklyWage > 0L) weeklyWage else (overall * overall * 2.5).toLong().coerceAtLeast(500L)

    val dateOfBirth: String
        get() = "%04d-%02d-%02d".format(if (birthYear > 0) birthYear else (2026 - age), birthMonth, birthDay)

    fun calculateAgeAt(calendarYear: Int, calendarMonth: Int = 8, calendarDay: Int = 1): Int {
        val bYear = if (birthYear > 0) birthYear else (2026 - age)
        var calculated = calendarYear - bYear
        if (calendarMonth < birthMonth || (calendarMonth == birthMonth && calendarDay < birthDay)) {
            calculated -= 1
        }
        return calculated.coerceAtLeast(12)
    }

    init {
        require(age in 12..50) { "Player age must be between 12 and 50. Received: $age" }
        require(pace in 1..100) { "Pace must be between 1 and 100" }
        require(passing in 1..100) { "Passing must be between 1 and 100" }
        require(shooting in 1..100) { "Shooting must be between 1 and 100" }
        require(defending in 1..100) { "Defending must be between 1 and 100" }
        require(stamina in 1..100) { "Stamina must be between 1 and 100" }
        require(morale in 1..100) { "Morale must be between 1 and 100" }
        require(potential in 1..99) { "Potential must be between 1 and 99" }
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
    val pa: Int get() = potential.coerceAtLeast(overall)

        val ageGroup: AgeGroup
        get() = when {
            age <= 17 -> AgeGroup.YOUTH
            age <= 31 -> AgeGroup.SENIOR
            else -> AgeGroup.VETERAN
        }

    fun toPlayer(nationalityName: String = "English"): com.example.data.model.Player {
        return com.example.data.model.Player(
            id = id,
            name = name,
            age = age,
            position = position,
            pace = pace,
            passing = passing,
            shooting = shooting,
            defending = defending,
            stamina = stamina,
            morale = morale,
            nationality = nationalityName,
            currentAbility = currentAbility,
            potentialAbility = potential,
            personality = personality,
            physical = physical,
            injury = injury,
            stats = stats,
            formRating = formRating,
            developmentHistory = developmentHistory,
            awards = awards,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay,
            isRetired = isRetired,
            contractExpiryYear = contractExpiryYear,
            weeklyWage = weeklyWage,
            loanedFromClubId = loanedFromClubId,
            loanExpiryYear = loanExpiryYear
        )
    }
}
