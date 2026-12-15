package com.example.data.model

data class LeagueStanding(
    val clubId: String,
    val clubName: String,
    val shortName: String,
    val primaryColor: Long,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0,
    val isUserClub: Boolean = false
) {
    val goalDifference: Int
        get() = goalsFor - goalsAgainst
}
