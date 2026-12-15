package com.example.world.model

data class ClubFinances(
    val balance: Long,
    val transferBudget: Long,
    val weeklyWageBudget: Long,
    val weeklyWageSpend: Long
)

data class ClubFacilities(
    val trainingFacilities: Int, // 1-20
    val youthAcademy: Int,       // 1-20
    val stadiumCapacity: Int,
    val stadiumName: String
)

data class WorldClub(
    val id: String,
    val name: String,
    val shortName: String,
    val countryId: String,
    val competitionId: String,
    val reputation: Int, // 1-100
    val primaryColor: Long,
    val secondaryColor: Long,
    val managerId: String?,
    val finances: ClubFinances,
    val facilities: ClubFacilities,
    val playerIds: List<String> = emptyList(),
    val officialName: String = name,
    val abbreviation: String = shortName.take(3).uppercase(),
    val badgeAssetRef: String = "badge_${id.replace("c_", "")}"
)
