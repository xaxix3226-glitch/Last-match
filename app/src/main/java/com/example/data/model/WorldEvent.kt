package com.example.data.model

enum class WorldEventType(val displayName: String) {
    MATCH_RESULT("Match Result"),
    UPSET("Major Upset"),
    WIN_STREAK("Winning Streak"),
    LOSING_STREAK("Slump in Form"),
    TITLE_RACE("Title Race"),
    RELEGATION_BATTLE("Relegation Dogfight"),
    TRANSFER("Transfer News"),
    CONTRACT_RENEWAL("Contract Extension"),
    PLAYER_DEPARTURE("Squad Departure"),
    INJURY("Injury Update"),
    SUSPENSION("Disciplinary Action"),
    RETIREMENT("Legend Retires"),
    YOUTH_BREAKTHROUGH("Academy Breakthrough"),
    AWARD("Annual Honours"),
    FINANCIAL_UPDATE("Club Finances"),
    MILESTONE("Milestone Reached"),
    DERBY_MATCH("Rivalry Clash"),
    PLAYER_CONCERN("Dressing Room")
}

enum class NewsCategory(val displayName: String) {
    ALL("All News"),
    MY_CLUB("My Club"),
    MY_LEAGUE("My League"),
    TRANSFERS("Transfers"),
    INJURIES("Injuries & Suspensions"),
    RESULTS("Results & Form"),
    WORLD("World Football")
}

data class WorldEvent(
    val id: String,
    val date: String,
    val seasonYear: Int,
    val matchday: Int,
    val type: WorldEventType,
    val category: NewsCategory,
    val headline: String,
    val body: String,
    val primaryClubId: String? = null,
    val secondaryClubId: String? = null,
    val playerId: String? = null,
    val importance: Int = 1, // 1: Standard, 2: High, 3: Breaking / Urgent
    val isRead: Boolean = false
)
