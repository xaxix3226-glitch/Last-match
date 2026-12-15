package com.example.data.model

data class Club(
    val id: String,
    val name: String,
    val shortName: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val isUserControlled: Boolean = false,
    val squad: List<Player> = emptyList(),
    val formation: Formation = Formation.F_4_4_2,
    val mentality: Mentality = Mentality.BALANCED,
    val startingLineupIds: List<String> = emptyList(),
    val divisionName: String = "Premier Championship",
    val reputation: Int = 75,
    val balance: Long = 25_000_000L,
    val transferBudget: Long = 15_000_000L,
    val weeklyWageBudget: Long = 600_000L,
    val seasonObjective: String = "Fight for the Title",
    val captainPlayerId: String? = null,
    val substituteIds: List<String> = emptyList(),
    val teamTrainingIntensity: String = "Normal",
    val teamTrainingFocus: String = "Balanced",
    val tactics: com.example.domain.tactics.TeamTactics = com.example.domain.tactics.TeamTactics(),
    val honours: List<com.example.domain.history.ClubHonour> = emptyList(),
    val seasonHistory: List<com.example.domain.history.ClubSeasonHistory> = emptyList(),
    val officialName: String = name,
    val abbreviation: String = shortName.take(3).uppercase(),
    val countryId: String = "ENG",
    val countryName: String = "England",
    val competitionId: String = "comp_eng_tier1",
    val badgeAssetRef: String = "badge_${id.replace("c_", "")}",
    val medicalStaff: com.example.domain.medical.MedicalStaff = com.example.domain.medical.MedicalStaff(),
    val staff: List<com.example.domain.staff.StaffMember> = emptyList(),
    val customFormations: List<CustomFormation> = emptyList(),
    val activeCustomFormationId: String? = null
) {
    val activeCustomFormation: CustomFormation?
        get() = customFormations.firstOrNull { it.id == activeCustomFormationId }

    val activeFormationSlots: List<FormationSlot>
        get() = activeCustomFormation?.slots ?: formation.slots

    val activeFormationDisplayName: String
        get() = activeCustomFormation?.name ?: formation.displayName

    val averageCa225: Int
        get() {
            val list = if (starters.size == 11) starters else squad.take(11)
            return if (list.isNotEmpty()) list.map { it.ca225 }.average().toInt() else 165
        }

    val financialProfile: com.example.domain.finance.ClubFinancialProfile
        get() = com.example.domain.finance.ClubFinancialEngine.calculateFinancialProfile(this)

    val formattedTransferBudget: String
        get() = com.example.domain.finance.ClubFinancialEngine.formatCurrency(transferBudget)

    val formattedWeeklyWageBudget: String
        get() = com.example.domain.finance.ClubFinancialEngine.formatCurrency(weeklyWageBudget)

    val formattedAnnualWageBudget: String
        get() = com.example.domain.finance.ClubFinancialEngine.formatCurrency(weeklyWageBudget * 52)

    val formattedValuation: String
        get() = com.example.domain.finance.ClubFinancialEngine.formatCurrency(financialProfile.valuation)

    val formattedBalance: String
        get() = com.example.domain.finance.ClubFinancialEngine.formatCurrency(balance)
    val starters: List<Player>
        get() = startingLineupIds.mapNotNull { id -> squad.find { it.id == id } }

    val substitutes: List<Player>
        get() = substituteIds.mapNotNull { id -> squad.find { it.id == id } }

    val reserves: List<Player>
        get() = squad.filter { it.id !in startingLineupIds && it.id !in substituteIds }

    val captain: Player?
        get() = squad.firstOrNull { it.id == captainPlayerId }
            ?: starters.maxByOrNull { it.overall }
            ?: squad.firstOrNull()

    val youthPlayers: List<Player>
        get() = squad.filter { it.age in 12..18 }

    val seniorPlayers: List<Player>
        get() = squad.filter { it.age > 18 }

    val staffWageSpend: Long
        get() = staff.sumOf { it.weeklySalary.toLong() }

    val playerWageSpend: Long
        get() = squad.sumOf { it.effectiveWeeklyWage }

    val weeklyWageSpend: Long
        get() = playerWageSpend + staffWageSpend

    val assistantManager: com.example.domain.staff.StaffMember?
        get() = staff.firstOrNull { it.position == com.example.domain.staff.StaffPosition.ASSISTANT_MANAGER }

    val headOfMedicalStaff: com.example.domain.staff.StaffMember?
        get() = staff.firstOrNull { it.position == com.example.domain.staff.StaffPosition.HEAD_OF_MEDICAL }

    val sportsScientist: com.example.domain.staff.StaffMember?
        get() = staff.firstOrNull { it.position == com.example.domain.staff.StaffPosition.SPORTS_SCIENTIST }

    val chiefScout: com.example.domain.staff.StaffMember?
        get() = staff.firstOrNull { it.position == com.example.domain.staff.StaffPosition.CHIEF_SCOUT }

    val technicalDirector: com.example.domain.staff.StaffMember?
        get() = staff.firstOrNull { it.position == com.example.domain.staff.StaffPosition.TECHNICAL_DIRECTOR }

    val headOfYouthDevelopment: com.example.domain.staff.StaffMember?
        get() = staff.firstOrNull { it.position == com.example.domain.staff.StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT }

    val averageRating: Int
        get() {
            val list = if (starters.size == 11) starters else squad.take(11)
            return if (list.isNotEmpty()) list.map { it.overall }.average().toInt() else 70
        }
}
