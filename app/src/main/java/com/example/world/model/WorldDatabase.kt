package com.example.world.model

import com.example.data.model.Fixture
import com.example.domain.season.HistoricalSeasonRecord

data class WorldDatabase(
    val version: Int = 2,
    val seed: Long = 2026L,
    val countries: Map<String, Country>,
    val nationalities: Map<String, Nationality>,
    val competitions: Map<String, Competition>,
    val clubs: Map<String, WorldClub>,
    val managers: Map<String, Manager>,
    val players: Map<String, WorldPlayer>,
    val competitionFixtures: Map<String, List<Fixture>> = emptyMap(),
    val historicalRecords: List<HistoricalSeasonRecord> = emptyList(),
    val currentMatchdayByComp: Map<String, Int> = emptyMap()
) {
    val totalClubsCount: Int get() = clubs.size
    val totalPlayersCount: Int get() = players.size
    val totalCompetitionsCount: Int get() = competitions.size
    val totalNationalitiesCount: Int get() = nationalities.size

    fun getClubsForCompetition(competitionId: String): List<WorldClub> {
        return clubs.values.filter { it.competitionId == competitionId }.sortedByDescending { it.reputation }
    }

    fun getPlayersForClub(clubId: String): List<WorldPlayer> {
        val club = clubs[clubId] ?: return emptyList()
        return club.playerIds.mapNotNull { players[it] }
    }

    fun getManagerForClub(clubId: String): Manager? {
        val club = clubs[clubId] ?: return null
        return club.managerId?.let { managers[it] }
    }

    fun getFixturesForCompetition(competitionId: String): List<Fixture> {
        return competitionFixtures[competitionId] ?: emptyList()
    }
}
