package com.example.data.model

enum class Mentality(
    val displayName: String,
    val attackModifier: Float,
    val defenseModifier: Float,
    val description: String
) {
    VERY_DEFENSIVE(
        displayName = "Very Defensive",
        attackModifier = 0.70f,
        defenseModifier = 1.30f,
        description = "Parks the bus, keeps maximum players behind the ball and relies on isolated counters"
    ),
    DEFENSIVE(
        displayName = "Defensive",
        attackModifier = 0.82f,
        defenseModifier = 1.18f,
        description = "Prioritizes defensive shape and minimizing opponent chances"
    ),
    BALANCED(
        displayName = "Balanced",
        attackModifier = 1.00f,
        defenseModifier = 1.00f,
        description = "Standard tactical posture balancing attack and defense"
    ),
    ATTACKING(
        displayName = "Attacking",
        attackModifier = 1.20f,
        defenseModifier = 0.85f,
        description = "Commits bodies forward to generate more chances at the expense of defensive cover"
    ),
    VERY_ATTACKING(
        displayName = "Very Attacking",
        attackModifier = 1.35f,
        defenseModifier = 0.72f,
        description = "All-out attack throwing bodies forward with high risk of defensive transition exposure"
    );

    companion object {
        fun fromName(name: String): Mentality {
            return entries.find { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) } ?: BALANCED
        }
    }
}
