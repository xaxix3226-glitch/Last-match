package com.example.domain.scouting

import com.example.data.model.PositionCategory

data class ScoutingRegion(
    val id: String,
    val name: String,
    val continent: String,
    val description: String,
    val weeklyCost: Long,
    val associatedNationalities: List<String>,
    val specialBonus: String,
    val instantCost: Long = weeklyCost * 8
)

enum class ScoutingPackageTier(
    val title: String,
    val costMultiplier: Double,
    val description: String,
    val guaranteedCountMin: Int,
    val guaranteedCountMax: Int,
    val wonderkidChance: Double
) {
    TALENT_SWEEP(
        title = "Regional Talent Sweep",
        costMultiplier = 1.0,
        description = "Broad regional sweep revealing 3–5 players with accurate potential ranges and key attributes.",
        guaranteedCountMin = 3,
        guaranteedCountMax = 5,
        wonderkidChance = 0.35
    ),
    WONDERKID_EXPEDITION(
        title = "Wonderkid Expedition",
        costMultiplier = 2.5,
        description = "Targeted youth search guaranteeing high-potential U21 prospects with 82+ PA and in-depth scout analysis.",
        guaranteedCountMin = 4,
        guaranteedCountMax = 6,
        wonderkidChance = 0.75
    ),
    ELITE_MASTERCLASS(
        title = "Elite Masterclass Mission",
        costMultiplier = 5.0,
        description = "Comprehensive high-tier scouting uncovering generational prodigies, lifting Fog-of-War across the region.",
        guaranteedCountMin = 5,
        guaranteedCountMax = 8,
        wonderkidChance = 1.00
    )
}

data class RegionalScoutInstantRevealResult(
    val region: ScoutingRegion,
    val tier: ScoutingPackageTier,
    val currencySpent: Long,
    val discoveredPlayers: List<com.example.data.model.Player>,
    val revealedPlayerIds: List<String>,
    val newScoutReports: Map<String, ScoutingReport>,
    val updatedWorldDatabase: com.example.world.model.WorldDatabase,
    val headlineSummary: String
)

data class ScoutAssignment(
    val id: String,
    val scoutName: String,
    val regionId: String,
    val regionName: String,
    val focusCategory: PositionCategory?,
    val durationWeeks: Int,
    val startMatchday: Int,
    val completedMatchday: Int,
    val startDate: String,
    val isCompleted: Boolean = false,
    val discoveredPlayerIds: List<String> = emptyList(),
    val summaryReport: String = ""
)

object RegionalScoutingData {
    val AVAILABLE_REGIONS = listOf(
        ScoutingRegion(
            id = "reg_uk_ireland",
            name = "UK & Ireland",
            continent = "British Isles",
            description = "Domestic scouting network. High familiarity, low travel costs, instant player availability.",
            weeklyCost = 2_500L,
            associatedNationalities = listOf("English", "Scottish", "Welsh", "Northern Irish", "Irish"),
            specialBonus = "Fast reporting & zero work permit delay"
        ),
        ScoutingRegion(
            id = "reg_west_europe",
            name = "Western Europe",
            continent = "Europe",
            description = "Elite leagues across France, Spain, Germany, Italy, Netherlands, and Portugal. High current ability.",
            weeklyCost = 7_500L,
            associatedNationalities = listOf("French", "Spanish", "German", "Italian", "Dutch", "Portuguese", "Belgian"),
            specialBonus = "Tactically mature players & high technical CA"
        ),
        ScoutingRegion(
            id = "reg_south_america",
            name = "South America",
            continent = "Americas",
            description = "Fabled talent breeding ground across Brazil, Argentina, Colombia, and Uruguay. Exceptional youth potential.",
            weeklyCost = 10_000L,
            associatedNationalities = listOf("Brazilian", "Argentine", "Colombian", "Uruguayan", "Chilean"),
            specialBonus = "Exceptional flair, dribbling & 5-star potential ceiling"
        ),
        ScoutingRegion(
            id = "reg_scandinavia",
            name = "Scandinavia & North",
            continent = "Europe",
            description = "Disciplined, affordable talent across Sweden, Norway, Denmark, and Finland. Great value-for-money.",
            weeklyCost = 4_000L,
            associatedNationalities = listOf("Swedish", "Norwegian", "Danish", "Finnish"),
            specialBonus = "High work rate, physical stamina & sensible wages"
        ),
        ScoutingRegion(
            id = "reg_east_europe",
            name = "Central & Eastern Europe",
            continent = "Europe",
            description = "Rugged, technically proficient stars from Poland, Czechia, Croatia, Serbia, and Austria.",
            weeklyCost = 5_000L,
            associatedNationalities = listOf("Polish", "Czech", "Croatian", "Serbian", "Austrian", "Swiss"),
            specialBonus = "Bargain transfer valuations & high determination"
        ),
        ScoutingRegion(
            id = "reg_africa_north_america",
            name = "Africa & Americas",
            continent = "Global",
            description = "Dynamic prospects from Nigeria, Senegal, Ghana, Ivory Coast, USA, and Mexico with raw speed and strength.",
            weeklyCost = 6_000L,
            associatedNationalities = listOf("Nigerian", "Senegalese", "Ghanaian", "Ivorian", "American", "Mexican"),
            specialBonus = "Explosive physical attributes & rapid athletic pace"
        )
    )

    val allRegions: List<ScoutingRegion> get() = AVAILABLE_REGIONS

    fun getRegionById(id: String): ScoutingRegion {
        val clean = id.removePrefix("reg_")
        return AVAILABLE_REGIONS.firstOrNull { it.id == id || it.id.removePrefix("reg_") == clean } ?: AVAILABLE_REGIONS.first()
    }
}
