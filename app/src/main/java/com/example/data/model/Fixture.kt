package com.example.data.model

data class Fixture(
    val id: String,
    val matchday: Int,
    val homeClubId: String,
    val awayClubId: String,
    val result: MatchResult? = null
) {
    val isPlayed: Boolean
        get() = result != null
}
