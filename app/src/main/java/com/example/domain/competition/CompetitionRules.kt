package com.example.domain.competition

import com.example.world.model.PromotionRelegationRule

enum class TieBreaker {
    GOAL_DIFFERENCE,
    GOALS_FOR,
    HEAD_TO_HEAD,
    ALPHABETICAL
}

/**
 * Encapsulates the rules, point systems, and promotion/relegation logic of a competition.
 */
data class CompetitionRules(
    val competitionId: String,
    val name: String,
    val shortName: String,
    val tier: Int,
    val clubCount: Int,
    val pointsForWin: Int = 3,
    val pointsForDraw: Int = 1,
    val pointsForLoss: Int = 0,
    val tieBreakers: List<TieBreaker> = listOf(
        TieBreaker.GOAL_DIFFERENCE,
        TieBreaker.GOALS_FOR,
        TieBreaker.ALPHABETICAL
    ),
    val promotionRule: PromotionRelegationRule = PromotionRelegationRule(),
    val continentalQualificationSpots: Map<String, Int> = emptyMap()
) {
    val totalRounds: Int get() = (clubCount - 1) * 2
    val matchesPerRound: Int get() = clubCount / 2
    val totalFixtures: Int get() = clubCount * (clubCount - 1)
}
