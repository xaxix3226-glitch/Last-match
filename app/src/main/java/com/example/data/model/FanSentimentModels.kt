package com.example.data.model

data class FanSentiment(
    val clubId: String,
    val approvalRating: Int = 75,        // 0 - 100
    val sentimentLabel: String = "Delighted", // e.g. "Ecstatic", "Delighted", "Content", "Anxious", "Furious"
    val boardConfidence: Int = 80,       // 0 - 100
    val expectationsSummary: String = "Achieve a strong top half finish",
    val keyFanQuotes: List<String> = emptyList(),
    val recentMatchReaction: String? = null
)

data class ClubRivalry(
    val clubId1: String,
    val clubId2: String,
    val rivalryName: String,
    val derbyName: String,
    val intensity: Int = 8 // 1 - 10
) {
    fun involves(cId: String): Boolean = clubId1 == cId || clubId2 == cId
    fun involvesBoth(c1: String, c2: String): Boolean =
        (clubId1 == c1 && clubId2 == c2) || (clubId1 == c2 && clubId2 == c1)
}
