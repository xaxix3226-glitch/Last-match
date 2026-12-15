package com.example.data.model

data class MatchStats(
    val homePossession: Int = 50,
    val awayPossession: Int = 50,
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val homeShotsOnTarget: Int = 0,
    val awayShotsOnTarget: Int = 0,
    val homeCorners: Int = 0,
    val awayCorners: Int = 0,
    val homeFouls: Int = 0,
    val awayFouls: Int = 0,
    val homeYellowCards: Int = 0,
    val awayYellowCards: Int = 0,
    val homeRedCards: Int = 0,
    val awayRedCards: Int = 0,
    val homeSaves: Int = 0,
    val awaySaves: Int = 0,
    val homeBlockedShots: Int = 0,
    val awayBlockedShots: Int = 0
)

data class MatchResult(
    val fixtureId: String,
    val homeClubId: String,
    val awayClubId: String,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeScore: Int,
    val awayScore: Int,
    val events: List<MatchEvent>,
    val stats: MatchStats = MatchStats(),
    val matchInjuries: List<com.example.domain.medical.MatchInjuryRecord> = emptyList()
) {
    init {
        val homeGoalsCount = events.count { it.type == MatchEventType.GOAL && it.isHomeTeam }
        val awayGoalsCount = events.count { it.type == MatchEventType.GOAL && !it.isHomeTeam }
        require(homeGoalsCount == homeScore) {
            "Home score ($homeScore) must match home GOAL events ($homeGoalsCount)"
        }
        require(awayGoalsCount == awayScore) {
            "Away score ($awayScore) must match away GOAL events ($awayGoalsCount)"
        }
    }
}
