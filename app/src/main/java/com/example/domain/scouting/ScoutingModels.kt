package com.example.domain.scouting

enum class ScoutingGrade(val label: String, val description: String) {
    A_PLUS("A+", "World-Class Talent / Top Tier Target"),
    A("A", "Exceptional Fit / Priority First Team Signing"),
    B("B", "Solid First Team / Key Squad Player"),
    C("C", "Squad Depth / Backup Option"),
    D("D", "Not Recommended for Target Level")
}

enum class ScoutingRecommendation(val label: String) {
    SIGN_IMMEDIATELY("Sign Immediately"),
    HIGH_PRIORITY("High Priority Target"),
    PROSPECT("Promising Youth Prospect"),
    ROTATION_OPTION("Squad Rotation Option"),
    DO_NOT_SIGN("Do Not Sign")
}

data class ScoutingReport(
    val playerId: String,
    val scoutedDate: String,
    val estimatedCaMin: Int,
    val estimatedCaMax: Int,
    val estimatedPaMin: Int,
    val estimatedPaMax: Int,
    val grade: ScoutingGrade,
    val recommendation: ScoutingRecommendation,
    val formationSuitabilityScore: Int, // 0 to 100
    val formationSuitabilityDescription: String,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val estimatedValue: Long,
    val estimatedValueFormatted: String,
    val scoutComment: String
) {
    val potentialRangeDisplay: String
        get() = "$estimatedPaMin - $estimatedPaMax"

    val currentAbilityRangeDisplay: String
        get() = "$estimatedCaMin - $estimatedCaMax"

    val starRating: Float
        get() = (estimatedPaMax / 20.0f).coerceIn(1.0f, 5.0f)
}
