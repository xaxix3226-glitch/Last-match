package com.example.domain.season

import com.example.data.model.LeagueStanding

/**
 * Historical record of a completed season for a competition.
 * Preserves final standings, champion, promoted/relegated clubs, and awards.
 */
data class HistoricalSeasonRecord(
    val seasonYear: Int,
    val competitionId: String,
    val competitionName: String,
    val standings: List<LeagueStanding>,
    val championClubId: String,
    val championClubName: String,
    val promotedClubIds: List<String> = emptyList(),
    val promotedClubNames: List<String> = emptyList(),
    val relegatedClubIds: List<String> = emptyList(),
    val relegatedClubNames: List<String> = emptyList(),
    val topScorerName: String? = null,
    val topScorerGoals: Int = 0,
    val playerOfTheSeasonName: String? = null,
    val goalkeeperOfTheSeasonName: String? = null
)
