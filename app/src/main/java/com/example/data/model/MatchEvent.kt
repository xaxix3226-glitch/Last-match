package com.example.data.model

enum class MatchEventType(val badgeLabel: String) {
    KICKOFF("KICKOFF"),
    PASSING_PHASE("PASSING"),
    CHANCE("CHANCE"),
    SHOT("SHOT"),
    SAVE("SAVE"),
    BLOCKED_SHOT("BLOCKED"),
    CORNER("CORNER"),
    FOUL("FOUL"),
    YELLOW_CARD("YELLOW CARD"),
    RED_CARD("RED CARD"),
    INJURY("INJURY"),
    WOODWORK("POST"),
    GOAL("GOAL"),
    SUBSTITUTION("SUB"),
    TACTICAL_CHANGE("TACTICS"),
    HALFTIME("HALF-TIME"),
    FULLTIME("FULL-TIME")
}

data class MatchEvent(
    val minute: Int,
    val type: MatchEventType,
    val description: String,
    val clubId: String,
    val isHomeTeam: Boolean,
    val playerName: String? = null,
    val assistPlayerName: String? = null,
    val xG: Float = 0f
)
