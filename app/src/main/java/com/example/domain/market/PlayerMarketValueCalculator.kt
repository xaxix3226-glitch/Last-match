package com.example.domain.market

import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.world.model.WorldPlayer
import kotlin.math.roundToLong

object PlayerMarketValueCalculator {

    /**
     * Calculates the estimated transfer market value of a player based on
     * Current Ability (CA), Potential Ability (PA), age, position, and contract duration.
     *
     * Value is separate from eventual negotiated transfer fee.
     */
    fun calculateEstimatedValue(
        ca: Int,
        pa: Int,
        age: Int,
        positionCategory: PositionCategory,
        contractExpiryYear: Int,
        currentSeasonYear: Int = 2026,
        isFreeAgent: Boolean = false
    ): Long {
        if (isFreeAgent) return 0L

        val baseValue = when {
            ca >= 90 -> 90_000_000L + (ca - 90) * 15_000_000L
            ca >= 85 -> 45_000_000L + (ca - 85) * 9_000_000L
            ca >= 80 -> 20_000_000L + (ca - 80) * 5_000_000L
            ca >= 75 -> 8_000_000L + (ca - 75) * 2_400_000L
            ca >= 70 -> 3_000_000L + (ca - 70) * 1_000_000L
            ca >= 65 -> 1_200_000L + (ca - 65) * 360_000L
            ca >= 60 -> 500_000L + (ca - 60) * 140_000L
            ca >= 55 -> 200_000L + (ca - 55) * 60_000L
            else -> (60_000L + (ca - 40).coerceAtLeast(0) * 12_000L).coerceAtLeast(30_000L)
        }

        val headroom = (pa - ca).coerceAtLeast(0)
        val ageMultiplier = when {
            age <= 19 -> 1.25 + (headroom * 0.045)
            age <= 22 -> 1.15 + (headroom * 0.035)
            age in 23..28 -> 1.05 + (headroom * 0.015)
            age in 29..31 -> 0.85
            age in 32..34 -> 0.55
            else -> 0.30
        }

        val positionMultiplier = when (positionCategory) {
            PositionCategory.FORWARD -> 1.10
            PositionCategory.MIDFIELDER -> 1.00
            PositionCategory.DEFENDER -> 0.95
            PositionCategory.GOALKEEPER -> 0.90
        }

        val yearsRemaining = contractExpiryYear - currentSeasonYear
        val contractMultiplier = when {
            yearsRemaining <= 0 -> 0.35 // Expiring this season: contract running down
            yearsRemaining == 1 -> 0.70 // 1 year left
            yearsRemaining == 2 -> 0.95
            else -> 1.05
        }

        val totalValue = (baseValue * ageMultiplier * positionMultiplier * contractMultiplier).roundToLong()
        return roundToSensibleFigure(totalValue)
    }

    fun calculateForPlayer(player: Player, currentSeasonYear: Int = 2026, isFreeAgent: Boolean = false): Long {
        return calculateEstimatedValue(
            ca = player.ca,
            pa = player.pa,
            age = player.age,
            positionCategory = player.position.category,
            contractExpiryYear = player.contractExpiryYear,
            currentSeasonYear = currentSeasonYear,
            isFreeAgent = isFreeAgent
        )
    }

    fun calculateForWorldPlayer(worldPlayer: WorldPlayer, currentSeasonYear: Int = 2026, isFreeAgent: Boolean = false): Long {
        return calculateEstimatedValue(
            ca = worldPlayer.ca,
            pa = worldPlayer.pa,
            age = worldPlayer.age,
            positionCategory = worldPlayer.position.category,
            contractExpiryYear = worldPlayer.contractExpiryYear,
            currentSeasonYear = currentSeasonYear,
            isFreeAgent = isFreeAgent
        )
    }

    fun formatCurrency(value: Long): String {
        return when {
            value <= 0L -> "Free Agent"
            value >= 1_000_000_000L -> "£%.1fB".format(value / 1_000_000_000.0)
            value >= 1_000_000L -> "£%.1fM".format(value / 1_000_000.0)
            value >= 1_000L -> "£%dK".format(value / 1_000L)
            else -> "£%d".format(value)
        }
    }

    fun formatEstimatedRange(value: Long): String {
        if (value <= 0L) return "Free Agent"
        val lower = (value * 0.90).roundToLong()
        val upper = (value * 1.15).roundToLong()
        return "${formatCurrency(lower)} - ${formatCurrency(upper)}"
    }

    private fun roundToSensibleFigure(value: Long): Long {
        return when {
            value >= 10_000_000L -> (value / 500_000L) * 500_000L
            value >= 1_000_000L -> (value / 100_000L) * 100_000L
            value >= 100_000L -> (value / 25_000L) * 25_000L
            else -> (value / 5_000L) * 5_000L
        }.coerceAtLeast(25_000L)
    }
}
