package com.example.world.model

data class PromotionRelegationRule(
    val autoPromotionSpots: Int = 0,
    val playoffSpots: Int = 0,
    val playoffWinnersPromoted: Int = 0,
    val autoRelegationSpots: Int = 0,
    val promotesToCompetitionId: String? = null,
    val relegatesToCompetitionId: String? = null
)

data class Competition(
    val id: String,
    val name: String,
    val shortName: String,
    val countryId: String,
    val tier: Int, // 1 = top division, 2 = second division, etc.
    val clubCount: Int, // Configurable division size (e.g. 16, 20, 24)
    val reputation: Int, // 1-100
    val rules: PromotionRelegationRule = PromotionRelegationRule()
)
