package com.example.domain.history

data class PlayerSeasonStats(
    val seasonYear: Int,
    val clubId: String,
    val clubName: String,
    val competitionId: String,
    val competitionName: String,
    val appearances: Int = 0,
    val starts: Int = 0,
    val substituteAppearances: Int = 0,
    val minutesPlayed: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val cleanSheets: Int = 0,
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val averageRating: Float = 7.0f
)

data class ClubSeasonHistory(
    val seasonYear: Int,
    val competitionId: String,
    val competitionName: String,
    val divisionName: String,
    val position: Int,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val points: Int,
    val achievement: String? = null
)

data class ClubHonour(
    val id: String,
    val title: String,
    val year: Int,
    val competitionName: String
)

enum class RecordCategory(val label: String) {
    MOST_GOALS_CAREER("Most Goals (All-Time Career)"),
    MOST_GOALS_SEASON("Most Goals in a Single Season"),
    MOST_ASSISTS_CAREER("Most Assists (All-Time Career)"),
    MOST_APPEARANCES_CAREER("Most Appearances (All-Time Career)"),
    MOST_CLEAN_SHEETS_CAREER("Most Clean Sheets (Goalkeepers)"),
    YOUNGEST_SCORER("Youngest Goalscorer"),
    OLDEST_SCORER("Oldest Goalscorer"),
    LARGEST_VICTORY("Largest Margin of Victory"),
    RECORD_TRANSFER_FEE("Record Transfer Fee"),
    LONGEST_UNBEATEN_STREAK("Longest Unbeaten Run")
}

data class AllTimeRecord(
    val id: String,
    val category: RecordCategory,
    val title: String,
    val holderName: String,
    val secondaryInfo: String,
    val valueFormatted: String,
    val seasonYear: Int,
    val dateRecorded: String
)

data class AwardNominee(
    val playerId: String,
    val playerName: String,
    val clubName: String,
    val position: String,
    val headlineStat: String,
    val rating: Float,
    val votesOrPoints: Int
)

data class AwardCeremonyData(
    val awardTitle: String,
    val seasonYear: Int,
    val competitionName: String,
    val description: String,
    val winner: AwardNominee,
    val runnersUp: List<AwardNominee>
)
