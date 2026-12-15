package com.example.domain.market

import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.scouting.ScoutingReport

enum class MarketSortField(val label: String) {
    VALUE("Estimated Value"),
    CA("Current Ability"),
    POTENTIAL("Scouted Potential"),
    AGE("Age"),
    NAME("Name"),
    CONTRACT_EXPIRY("Contract Expiry")
}

enum class SortDirection(val label: String) {
    DESCENDING("High to Low"),
    ASCENDING("Low to High")
}

enum class ContractStatusFilter(val label: String) {
    ALL("All Contracts"),
    EXPIRING_THIS_SEASON("Expiring Soon (<= 1 yr)"),
    FREE_AGENTS_ONLY("Free Agents Only"),
    UNDER_CONTRACT("Under Contract")
}

data class PlayerSearchFilter(
    val query: String = "",
    val positionCategory: PositionCategory? = null,
    val specificPosition: Position? = null,
    val minAge: Int = 15,
    val maxAge: Int = 45,
    val nationality: String? = null,
    val competitionId: String? = null,
    val clubId: String? = null,
    val minCa: Int = 0,
    val minPa: Int = 0,
    val maxValue: Long = Long.MAX_VALUE,
    val contractFilter: ContractStatusFilter = ContractStatusFilter.ALL,
    val shortlistedOnly: Boolean = false,
    val goalkeepersOnly: Boolean = false,
    val revealedTalentsOnly: Boolean = false,
    val minGkDefending: Int = 0, // Used for specialist GK reflexes/positioning filter
    val minGkStamina: Int = 0    // Used for specialist GK handling/reach filter
) {
    val isDefault: Boolean
        get() = query.isBlank() &&
                positionCategory == null &&
                specificPosition == null &&
                minAge == 15 &&
                maxAge == 45 &&
                nationality == null &&
                competitionId == null &&
                clubId == null &&
                minCa == 0 &&
                minPa == 0 &&
                maxValue == Long.MAX_VALUE &&
                contractFilter == ContractStatusFilter.ALL &&
                !shortlistedOnly &&
                !goalkeepersOnly &&
                !revealedTalentsOnly &&
                minGkDefending == 0 &&
                minGkStamina == 0
}

data class MarketPlayer(
    val id: String,
    val name: String,
    val age: Int,
    val position: Position,
    val nationality: String,
    val clubId: String,
    val clubName: String,
    val divisionName: String,
    val countryName: String,
    val ca: Int,
    val pa: Int,
    val estimatedValue: Long,
    val estimatedValueFormatted: String,
    val contractExpiryYear: Int,
    val isFreeAgent: Boolean,
    val isShortlisted: Boolean,
    val isScouted: Boolean,
    val isRevealedTalent: Boolean = false,
    val scoutReport: ScoutingReport?,
    val scoutVisiblePotential: String,
    val scoutVisibleCa: String,
    val originalPlayer: Player
)
