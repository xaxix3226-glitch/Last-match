package com.example.domain.finance

import com.example.data.model.Club
import kotlin.math.roundToLong

/**
 * Detailed breakdown of a football club's annual revenue streams,
 * operating expenses, valuation, and financial strength.
 */
data class ClubFinancialProfile(
    val clubId: String,
    val clubName: String,
    // Enterprise / Market Valuation
    val valuation: Long,
    // Available Liquid Cash in Bank
    val availableCash: Long,
    // Budgets
    val transferBudget: Long,
    val annualWageBudget: Long,
    val weeklyWageBudget: Long,
    val currentWeeklyWageSpend: Long,
    // Annual Revenue Streams
    val broadcastingRevenue: Long,
    val sponsorshipRevenue: Long,
    val merchandiseRevenue: Long,
    val matchdayRevenue: Long,
    val commercialPartnershipRevenue: Long,
    val competitionPrizeMoney: Long,
    val totalAnnualRevenue: Long,
    // Annual Operating Expenses
    val annualWageSpend: Long,
    val facilityMaintenanceExpense: Long,
    val youthAcademyExpense: Long,
    val scoutingExpense: Long,
    val totalAnnualExpenses: Long,
    // Bottom line
    val netOperatingProfit: Long,
    // Debt & Liabilities
    val totalDebt: Long,
    // Commercial Metrics
    val supporterBaseMillions: Double,
    val stadiumCapacity: Int,
    val averageAttendance: Int,
    val commercialTier: String
)

object ClubFinancialEngine {

    /**
     * Formats large currency amounts cleanly into readable football finance strings:
     * e.g. 812_500_000L -> "£812.5M"
     *      1_250_000_000L -> "£1.25B"
     *      350_000L -> "£350K"
     */
    fun formatCurrency(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        val abs = kotlin.math.abs(amount)
        return when {
            abs >= 1_000_000_000L -> "$sign£%.2fB".format(abs / 1_000_000_000.0)
            abs >= 1_000_000L -> "$sign£%.1fM".format(abs / 1_000_000.0)
            abs >= 1_000L -> "$sign£%,dK".format(abs / 1_000L)
            else -> "$sign£%,d".format(abs)
        }
    }

    /**
     * Calculates the complete financial profile for a club, reflecting its
     * reputation, tier, stadium, star players, and commercial scale.
     */
    fun calculateFinancialProfile(club: Club): ClubFinancialProfile {
        val rep = club.reputation.coerceIn(30, 99)
        val repFactor = (rep - 30) / 69.0 // 0.0 to 1.0

        // Stadium capacity and attendance scale with reputation
        val stadiumCapacity = when {
            rep >= 90 -> 74_000 + ((rep - 90) * 1200)
            rep >= 82 -> 55_000 + ((rep - 82) * 2000)
            rep >= 74 -> 38_000 + ((rep - 74) * 1800)
            rep >= 60 -> 22_000 + ((rep - 60) * 1000)
            else -> 8_000 + ((rep - 30) * 450)
        }

        val attendanceRate = (0.85 + (repFactor * 0.14)).coerceIn(0.70, 0.99)
        val averageAttendance = (stadiumCapacity * attendanceRate).toInt()

        // Supporter base in millions (Manchester United / Real Madrid scale: 70M - 120M worldwide)
        val supporterBaseMillions = when {
            rep >= 90 -> 45.0 + (repFactor * 75.0)
            rep >= 80 -> 15.0 + (repFactor * 30.0)
            rep >= 65 -> 3.0 + (repFactor * 12.0)
            else -> 0.2 + (repFactor * 2.8)
        }

        // 1. Broadcasting Rights: Tier 1 Premier League/Champions League vs lower divisions
        val broadcastingRevenue = when {
            rep >= 88 -> 220_000_000L + ((rep - 88) * 12_000_000L)
            rep >= 80 -> 160_000_000L + ((rep - 80) * 7_500_000L)
            rep >= 70 -> 110_000_000L + ((rep - 70) * 5_000_000L)
            rep >= 55 -> 40_000_000L + ((rep - 55) * 4_000_000L)
            else -> 8_000_000L + ((rep - 30) * 1_200_000L)
        }

        // 2. Sponsorship Agreements (Shirt sponsor, stadium naming, kit supplier)
        val sponsorshipRevenue = when {
            rep >= 90 -> 180_000_000L + ((rep - 90) * 15_000_000L)
            rep >= 80 -> 90_000_000L + ((rep - 80) * 11_000_000L)
            rep >= 70 -> 40_000_000L + ((rep - 70) * 5_000_000L)
            rep >= 55 -> 12_000_000L + ((rep - 55) * 1_800_000L)
            else -> 1_500_000L + ((rep - 30) * 400_000L)
        }

        // 3. Merchandise & Kit Sales (driven by global fanbase and star player CA)
        val avgSquadCa225 = club.averageCa225
        val starPowerBonus = ((avgSquadCa225 - 140).coerceAtLeast(0) * 1.5).coerceIn(0.0, 80.0)
        val merchandiseRevenue = when {
            rep >= 88 -> (110_000_000L + (starPowerBonus * 1_200_000L).toLong())
            rep >= 78 -> (45_000_000L + (starPowerBonus * 600_000L).toLong())
            rep >= 65 -> (15_000_000L + (starPowerBonus * 250_000L).toLong())
            else -> (2_000_000L + (starPowerBonus * 80_000L).toLong())
        }

        // 4. Matchday Tickets & Hospitality (average ticket price: £40 - £90 for top tier, 25 home games)
        val ticketPrice = when {
            rep >= 85 -> 78.0
            rep >= 75 -> 55.0
            rep >= 60 -> 36.0
            else -> 22.0
        }
        val matchdayRevenue = (averageAttendance * ticketPrice * 25).roundToLong()

        // 5. Commercial Partnerships
        val commercialPartnershipRevenue = (sponsorshipRevenue * 0.35).roundToLong()

        // 6. Competition Prize Money
        val competitionPrizeMoney = when {
            rep >= 90 -> 65_000_000L
            rep >= 80 -> 35_000_000L
            rep >= 70 -> 18_000_000L
            rep >= 55 -> 6_000_000L
            else -> 1_200_000L
        }

        val totalAnnualRevenue = broadcastingRevenue + sponsorshipRevenue + merchandiseRevenue +
                matchdayRevenue + commercialPartnershipRevenue + competitionPrizeMoney

        // Operating Expenses
        val currentWeeklyWage = club.weeklyWageSpend.coerceAtLeast(100_000L)
        val annualWageSpend = currentWeeklyWage * 52
        val facilityMaintenanceExpense = (stadiumCapacity * 420L).coerceAtLeast(2_000_000L)
        val youthAcademyExpense = (repFactor * 14_000_000L).toLong().coerceAtLeast(1_500_000L)
        val scoutingExpense = (repFactor * 8_000_000L).toLong().coerceAtLeast(800_000L)

        val totalAnnualExpenses = annualWageSpend + facilityMaintenanceExpense +
                youthAcademyExpense + scoutingExpense

        val netOperatingProfit = totalAnnualRevenue - totalAnnualExpenses

        // Debt scaled realistically
        val totalDebt = when {
            rep >= 88 -> 320_000_000L
            rep >= 80 -> 140_000_000L
            rep >= 70 -> 65_000_000L
            else -> 15_000_000L
        }

        // Enterprise Valuation Model:
        // Annual Revenue * Multiple (4.0x - 6.5x based on profit and prestige) + Assets - Debt
        val revenueMultiple = 4.2 + (repFactor * 2.1) + (if (netOperatingProfit > 0) 0.5 else -0.3)
        val stadiumAssetValue = (stadiumCapacity * 6_500L)
        val brandValuation = (totalAnnualRevenue * revenueMultiple).roundToLong()
        val calculatedValuation = (brandValuation + stadiumAssetValue + club.balance - totalDebt)
            .coerceAtLeast(15_000_000L)

        // Budgets: User club retains existing transfer & wage budget if set,
        // or scales appropriately
        val transferBudget = if (club.transferBudget > 0L) club.transferBudget else (totalAnnualRevenue * 0.28).toLong()
        val weeklyWageBudget = if (club.weeklyWageBudget > 0L) club.weeklyWageBudget else (totalAnnualRevenue * 0.52 / 52.0).toLong()
        val annualWageBudget = weeklyWageBudget * 52

        val commercialTier = when {
            rep >= 88 -> "Global Elite Commercial Tier"
            rep >= 80 -> "Continental Major Commercial Tier"
            rep >= 70 -> "National Division 1 Commercial Tier"
            rep >= 55 -> "Professional Regional Tier"
            else -> "Grassroots / Semi-Pro Tier"
        }

        return ClubFinancialProfile(
            clubId = club.id,
            clubName = club.name,
            valuation = calculatedValuation,
            availableCash = club.balance,
            transferBudget = transferBudget,
            annualWageBudget = annualWageBudget,
            weeklyWageBudget = weeklyWageBudget,
            currentWeeklyWageSpend = currentWeeklyWage,
            broadcastingRevenue = broadcastingRevenue,
            sponsorshipRevenue = sponsorshipRevenue,
            merchandiseRevenue = merchandiseRevenue,
            matchdayRevenue = matchdayRevenue,
            commercialPartnershipRevenue = commercialPartnershipRevenue,
            competitionPrizeMoney = competitionPrizeMoney,
            totalAnnualRevenue = totalAnnualRevenue,
            annualWageSpend = annualWageSpend,
            facilityMaintenanceExpense = facilityMaintenanceExpense,
            youthAcademyExpense = youthAcademyExpense,
            scoutingExpense = scoutingExpense,
            totalAnnualExpenses = totalAnnualExpenses,
            netOperatingProfit = netOperatingProfit,
            totalDebt = totalDebt,
            supporterBaseMillions = supporterBaseMillions,
            stadiumCapacity = stadiumCapacity,
            averageAttendance = averageAttendance,
            commercialTier = commercialTier
        )
    }
}
