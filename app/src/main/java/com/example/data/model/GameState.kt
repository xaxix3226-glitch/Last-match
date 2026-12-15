package com.example.data.model

import com.example.domain.season.HistoricalSeasonRecord

data class GameState(
    val version: Int = 2,
    val seasonYear: Int = 2026,
    val currentMatchday: Int = 1,
    val userClubId: String,
    val clubs: List<Club>,
    val fixtures: List<Fixture>,
    val activeMatchResult: MatchResult? = null,
    val calendarDate: String = "2026-08-08",
    val processedTransitionSeasons: List<Int> = emptyList(),
    val retiredPlayers: List<Player> = emptyList(),
    val selectedChallenge: String = "choose_your_club",
    val competitionId: String = "comp_eng_tier1",
    val historicalRecords: List<HistoricalSeasonRecord> = emptyList(),
    val shortlistedPlayerIds: List<String> = emptyList(),
    val scoutReports: Map<String, com.example.domain.scouting.ScoutingReport> = emptyMap(),
    val activeNegotiations: List<com.example.domain.transfer.TransferNegotiation> = emptyList(),
    val transferHistory: List<com.example.domain.transfer.TransferHistoryRecord> = emptyList(),
    val scoutMissions: List<com.example.domain.scouting.ScoutAssignment> = emptyList(),
    val revealedTalentPlayerIds: List<String> = emptyList(),
    val aiDecisionLogs: List<com.example.domain.ai.AiTransferDecision> = emptyList(),
    val allTimeRecords: List<com.example.domain.history.AllTimeRecord> = emptyList(),
    val awardCeremonies: List<com.example.domain.history.AwardCeremonyData> = emptyList(),
    val worldEvents: List<WorldEvent> = emptyList(),
    val activePromises: List<PlayerPromise> = emptyList(),
    val pendingPlayerRequests: List<PlayerRequest> = emptyList(),
    val clubFanSentiments: Map<String, FanSentiment> = emptyMap(),
    val clubRivalries: List<ClubRivalry> = emptyList(),
    val processedEventIds: List<String> = emptyList(),
    val activeLoans: List<com.example.domain.loan.LoanAgreement> = emptyList(),
    val staffCandidates: List<com.example.domain.staff.StaffMember> = emptyList(),
    val pendingBoardRequests: List<com.example.domain.staff.BoardStaffRequest> = emptyList(),
    val staffInteractions: List<com.example.domain.staff.StaffInteraction> = emptyList(),
    val playerRelationships: Map<String, PlayerRelationship> = emptyMap(),
    val playerInteractionHistory: List<PlayerInteractionRecord> = emptyList()
) {
    val userClub: Club
        get() = clubs.firstOrNull { it.id == userClubId }
            ?: clubs.firstOrNull { it.isUserControlled }
            ?: clubs.first()

    val nextUserFixture: Fixture?
        get() = fixtures.firstOrNull {
            it.matchday == currentMatchday && (it.homeClubId == userClubId || it.awayClubId == userClubId)
        }

    val maxMatchdays: Int
        get() = fixtures.maxOfOrNull { it.matchday } ?: 38

    val isSeasonComplete: Boolean
        get() = (currentMatchday > maxMatchdays) || (fixtures.isNotEmpty() && fixtures.all { it.isPlayed })
}
