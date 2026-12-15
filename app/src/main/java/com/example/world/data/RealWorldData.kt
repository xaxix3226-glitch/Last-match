package com.example.world.data

import com.example.world.model.Competition
import com.example.world.model.Country
import com.example.world.model.PromotionRelegationRule

/**
 * Authentic real-world football identity registry.
 * Provides data-driven countries, leagues, cups, and real club blueprints.
 */
object RealWorldData {

    // =========================================================================
    // 1. REAL COUNTRIES
    // =========================================================================
    val ENGLAND = Country("ENG", "England", "ENG", "Europe", 92)
    val SPAIN = Country("ESP", "Spain", "ESP", "Europe", 91)
    val ITALY = Country("ITA", "Italy", "ITA", "Europe", 89)
    val GERMANY = Country("GER", "Germany", "GER", "Europe", 90)
    val FRANCE = Country("FRA", "France", "FRA", "Europe", 91)
    val PORTUGAL = Country("POR", "Portugal", "POR", "Europe", 86)
    val NETHERLANDS = Country("NED", "Netherlands", "NED", "Europe", 87)
    val SCOTLAND = Country("SCO", "Scotland", "SCO", "Europe", 78)
    val BELGIUM = Country("BEL", "Belgium", "BEL", "Europe", 84)
    val TURKIYE = Country("TUR", "Türkiye", "TUR", "Europe", 80)
    val GREECE = Country("GRE", "Greece", "GRE", "Europe", 75)
    val AUSTRIA = Country("AUT", "Austria", "AUT", "Europe", 77)
    val SWITZERLAND = Country("SUI", "Switzerland", "SUI", "Europe", 79)
    val DENMARK = Country("DEN", "Denmark", "DEN", "Europe", 78)
    val SWEDEN = Country("SWE", "Sweden", "SWE", "Europe", 76)
    val NORWAY = Country("NOR", "Norway", "NOR", "Europe", 78)
    val POLAND = Country("POL", "Poland", "POL", "Europe", 76)
    val CZECHIA = Country("CZE", "Czechia", "CZE", "Europe", 75)
    val CROATIA = Country("CRO", "Croatia", "CRO", "Europe", 83)
    val SERBIA = Country("SRB", "Serbia", "SRB", "Europe", 77)

    // South America
    val BRAZIL = Country("BRA", "Brazil", "BRA", "South America", 92)
    val ARGENTINA = Country("ARG", "Argentina", "ARG", "South America", 93)
    val URUGUAY = Country("URU", "Uruguay", "URU", "South America", 82)
    val CHILE = Country("CHI", "Chile", "CHI", "South America", 77)
    val COLOMBIA = Country("COL", "Colombia", "COL", "South America", 81)
    val ECUADOR = Country("ECU", "Ecuador", "ECU", "South America", 76)
    val PARAGUAY = Country("PAR", "Paraguay", "PAR", "South America", 74)
    val PERU = Country("PER", "Peru", "PER", "South America", 73)

    // South Africa
    val SOUTH_AFRICA = Country("RSA", "South Africa", "RSA", "Africa", 75)

    val ALL_COUNTRIES: List<Country> = listOf(
        ENGLAND, SPAIN, ITALY, GERMANY, FRANCE, PORTUGAL, NETHERLANDS, SCOTLAND, BELGIUM,
        TURKIYE, GREECE, AUSTRIA, SWITZERLAND, DENMARK, SWEDEN, NORWAY, POLAND, CZECHIA,
        CROATIA, SERBIA, BRAZIL, ARGENTINA, URUGUAY, CHILE, COLOMBIA, ECUADOR, PARAGUAY,
        PERU, SOUTH_AFRICA
    )

    val COUNTRIES_MAP: Map<String, Country> = ALL_COUNTRIES.associateBy { it.id }

    // =========================================================================
    // 2. REAL COMPETITIONS
    // =========================================================================
    const val COMP_ENG_PL = "comp_eng_tier1"
    const val COMP_ENG_CHAMP = "comp_eng_tier2"
    const val COMP_ENG_L1 = "comp_eng_tier3"
    const val COMP_ENG_L2 = "comp_eng_tier4"

    const val COMP_ESP_LALIGA = "comp_esp_laliga"
    const val COMP_ESP_SEGUNDA = "comp_esp_segunda"

    const val COMP_ITA_SERIEA = "comp_ita_seriea"
    const val COMP_ITA_SERIEB = "comp_ita_serieb"

    const val COMP_GER_BUNDESLIGA = "comp_ger_bundesliga"
    const val COMP_GER_2BUNDESLIGA = "comp_ger_2bundesliga"

    const val COMP_FRA_LIGUE1 = "comp_fra_ligue1"
    const val COMP_FRA_LIGUE2 = "comp_fra_ligue2"

    const val COMP_RSA_BETWAY = "comp_rsa_betway"

    // Continental & Cup IDs
    const val COMP_UEFA_UCL = "comp_uefa_ucl"
    const val COMP_UEFA_UEL = "comp_uefa_uel"
    const val COMP_UEFA_UECL = "comp_uefa_uecl"
    const val COMP_CONMEBOL_LIBERTADORES = "comp_conmebol_libertadores"
    const val COMP_CAF_CL = "comp_caf_cl"

    const val COMP_ENG_FA_CUP = "comp_eng_fa_cup"
    const val COMP_ENG_CARABAO = "comp_eng_carabao"
    const val COMP_ESP_COPA = "comp_esp_copa"
    const val COMP_ITA_COPPA = "comp_ita_coppa"
    const val COMP_GER_DFB = "comp_ger_dfb"
    const val COMP_FRA_COUPE = "comp_fra_coupe"
    const val COMP_RSA_NEDBANK = "comp_rsa_nedbank"

    val ALL_COMPETITIONS: List<Competition> = listOf(
        // England
        Competition(
            id = COMP_ENG_PL,
            name = "Premier League",
            shortName = "PL",
            countryId = "ENG",
            tier = 1,
            clubCount = 20,
            reputation = 94,
            rules = PromotionRelegationRule(
                autoRelegationSpots = 3,
                relegatesToCompetitionId = COMP_ENG_CHAMP
            )
        ),
        Competition(
            id = COMP_ENG_CHAMP,
            name = "EFL Championship",
            shortName = "CHA",
            countryId = "ENG",
            tier = 2,
            clubCount = 24,
            reputation = 74,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 4,
                playoffWinnersPromoted = 1,
                autoRelegationSpots = 3,
                promotesToCompetitionId = COMP_ENG_PL,
                relegatesToCompetitionId = COMP_ENG_L1
            )
        ),
        Competition(
            id = COMP_ENG_L1,
            name = "EFL League One",
            shortName = "L1",
            countryId = "ENG",
            tier = 3,
            clubCount = 24,
            reputation = 58,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 4,
                playoffWinnersPromoted = 1,
                autoRelegationSpots = 4,
                promotesToCompetitionId = COMP_ENG_CHAMP,
                relegatesToCompetitionId = COMP_ENG_L2
            )
        ),
        Competition(
            id = COMP_ENG_L2,
            name = "EFL League Two",
            shortName = "L2",
            countryId = "ENG",
            tier = 4,
            clubCount = 24,
            reputation = 48,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 3,
                playoffSpots = 4,
                playoffWinnersPromoted = 1,
                autoRelegationSpots = 2,
                promotesToCompetitionId = COMP_ENG_L1
            )
        ),

        // Spain
        Competition(
            id = COMP_ESP_LALIGA,
            name = "LALIGA EA SPORTS",
            shortName = "LALIGA",
            countryId = "ESP",
            tier = 1,
            clubCount = 20,
            reputation = 92,
            rules = PromotionRelegationRule(
                autoRelegationSpots = 3,
                relegatesToCompetitionId = COMP_ESP_SEGUNDA
            )
        ),
        Competition(
            id = COMP_ESP_SEGUNDA,
            name = "LALIGA HYPERMOTION",
            shortName = "HYPER",
            countryId = "ESP",
            tier = 2,
            clubCount = 22,
            reputation = 70,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 4,
                playoffWinnersPromoted = 1,
                autoRelegationSpots = 4,
                promotesToCompetitionId = COMP_ESP_LALIGA
            )
        ),

        // Italy
        Competition(
            id = COMP_ITA_SERIEA,
            name = "Serie A",
            shortName = "SEA",
            countryId = "ITA",
            tier = 1,
            clubCount = 20,
            reputation = 90,
            rules = PromotionRelegationRule(
                autoRelegationSpots = 3,
                relegatesToCompetitionId = COMP_ITA_SERIEB
            )
        ),
        Competition(
            id = COMP_ITA_SERIEB,
            name = "Serie B",
            shortName = "SEB",
            countryId = "ITA",
            tier = 2,
            clubCount = 20,
            reputation = 68,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 6,
                playoffWinnersPromoted = 1,
                autoRelegationSpots = 3,
                promotesToCompetitionId = COMP_ITA_SERIEA
            )
        ),

        // Germany
        Competition(
            id = COMP_GER_BUNDESLIGA,
            name = "Bundesliga",
            shortName = "BUN",
            countryId = "GER",
            tier = 1,
            clubCount = 18,
            reputation = 91,
            rules = PromotionRelegationRule(
                autoRelegationSpots = 2,
                playoffSpots = 1,
                relegatesToCompetitionId = COMP_GER_2BUNDESLIGA
            )
        ),
        Competition(
            id = COMP_GER_2BUNDESLIGA,
            name = "2. Bundesliga",
            shortName = "2BUN",
            countryId = "GER",
            tier = 2,
            clubCount = 18,
            reputation = 69,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 1,
                promotesToCompetitionId = COMP_GER_BUNDESLIGA
            )
        ),

        // France
        Competition(
            id = COMP_FRA_LIGUE1,
            name = "Ligue 1",
            shortName = "L1M",
            countryId = "FRA",
            tier = 1,
            clubCount = 18,
            reputation = 88,
            rules = PromotionRelegationRule(
                autoRelegationSpots = 2,
                playoffSpots = 1,
                relegatesToCompetitionId = COMP_FRA_LIGUE2
            )
        ),
        Competition(
            id = COMP_FRA_LIGUE2,
            name = "Ligue 2",
            shortName = "L2M",
            countryId = "FRA",
            tier = 2,
            clubCount = 18,
            reputation = 66,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 1,
                promotesToCompetitionId = COMP_FRA_LIGUE1
            )
        ),

        // South Africa
        Competition(
            id = COMP_RSA_BETWAY,
            name = "Betway Premiership",
            shortName = "BWP",
            countryId = "RSA",
            tier = 1,
            clubCount = 16,
            reputation = 72,
            rules = PromotionRelegationRule(
                autoRelegationSpots = 1,
                playoffSpots = 1
            )
        ),

        // Continental Competitions
        Competition(
            id = COMP_UEFA_UCL,
            name = "UEFA Champions League",
            shortName = "UCL",
            countryId = "ENG",
            tier = 0,
            clubCount = 36,
            reputation = 98
        ),
        Competition(
            id = COMP_UEFA_UEL,
            name = "UEFA Europa League",
            shortName = "UEL",
            countryId = "ENG",
            tier = 0,
            clubCount = 36,
            reputation = 88
        ),
        Competition(
            id = COMP_UEFA_UECL,
            name = "UEFA Conference League",
            shortName = "UECL",
            countryId = "ENG",
            tier = 0,
            clubCount = 36,
            reputation = 80
        ),
        Competition(
            id = COMP_CONMEBOL_LIBERTADORES,
            name = "Copa Libertadores",
            shortName = "LIB",
            countryId = "BRA",
            tier = 0,
            clubCount = 32,
            reputation = 92
        ),
        Competition(
            id = COMP_CAF_CL,
            name = "CAF Champions League",
            shortName = "CAF-CL",
            countryId = "RSA",
            tier = 0,
            clubCount = 16,
            reputation = 82
        )
    )

    val COMPETITIONS_MAP: Map<String, Competition> = ALL_COMPETITIONS.associateBy { it.id }

    // =========================================================================
    // 3. REAL CLUB IDENTITY MODEL
    // =========================================================================
    data class RealClubIdentity(
        val id: String,
        val officialName: String,
        val commonName: String,
        val shortName: String,
        val abbreviation: String,
        val countryId: String,
        val competitionId: String,
        val stadiumName: String,
        val stadiumCapacity: Int,
        val primaryColor: Long,
        val secondaryColor: Long,
        val reputation: Int,
        val badgeAssetRef: String,
        val legacyAliases: List<String> = emptyList()
    )

    // Authentic Premier League Clubs
    val PREMIER_LEAGUE_CLUBS: List<RealClubIdentity> = listOf(
        RealClubIdentity(
            id = "c_man_city",
            officialName = "Manchester City Football Club",
            commonName = "Manchester City",
            shortName = "Man City",
            abbreviation = "MCI",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Etihad Stadium",
            stadiumCapacity = 53400,
            primaryColor = 0xFF6CABDD,
            secondaryColor = 0xFF1C2C5B,
            reputation = 94,
            badgeAssetRef = "badge_man_city",
            legacyAliases = listOf("c_cfa", "c_user_crownfield")
        ),
        RealClubIdentity(
            id = "c_arsenal",
            officialName = "Arsenal Football Club",
            commonName = "Arsenal",
            shortName = "Arsenal",
            abbreviation = "ARS",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Emirates Stadium",
            stadiumCapacity = 60704,
            primaryColor = 0xFFEF0107,
            secondaryColor = 0xFFFFFFFF,
            reputation = 91,
            badgeAssetRef = "badge_arsenal",
            legacyAliases = listOf("c_spa", "c_southport")
        ),
        RealClubIdentity(
            id = "c_liverpool",
            officialName = "Liverpool Football Club",
            commonName = "Liverpool",
            shortName = "Liverpool",
            abbreviation = "LIV",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Anfield",
            stadiumCapacity = 61276,
            primaryColor = 0xFFC8102E,
            secondaryColor = 0xFF00B2A9,
            reputation = 93,
            badgeAssetRef = "badge_liverpool",
            legacyAliases = listOf("c_egc", "c_eastgate")
        ),
        RealClubIdentity(
            id = "c_man_utd",
            officialName = "Manchester United Football Club",
            commonName = "Manchester United",
            shortName = "Man United",
            abbreviation = "MUN",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Old Trafford",
            stadiumCapacity = 74310,
            primaryColor = 0xFFDA291C,
            secondaryColor = 0xFFFBE122,
            reputation = 90,
            badgeAssetRef = "badge_man_united",
            legacyAliases = listOf("c_nfu", "c_northfield")
        ),
        RealClubIdentity(
            id = "c_chelsea",
            officialName = "Chelsea Football Club",
            commonName = "Chelsea",
            shortName = "Chelsea",
            abbreviation = "CHE",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Stamford Bridge",
            stadiumCapacity = 40341,
            primaryColor = 0xFF034694,
            secondaryColor = 0xFFFFFFFF,
            reputation = 88,
            badgeAssetRef = "badge_chelsea",
            legacyAliases = listOf("c_wbr", "c_westbridge")
        ),
        RealClubIdentity(
            id = "c_tottenham",
            officialName = "Tottenham Hotspur Football Club",
            commonName = "Tottenham Hotspur",
            shortName = "Tottenham",
            abbreviation = "TOT",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Tottenham Hotspur Stadium",
            stadiumCapacity = 62850,
            primaryColor = 0xFF132257,
            secondaryColor = 0xFFFFFFFF,
            reputation = 86,
            badgeAssetRef = "badge_tottenham",
            legacyAliases = listOf("c_hbf", "c_highbury")
        ),
        RealClubIdentity(
            id = "c_newcastle",
            officialName = "Newcastle United Football Club",
            commonName = "Newcastle United",
            shortName = "Newcastle",
            abbreviation = "NEW",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "St. James' Park",
            stadiumCapacity = 52305,
            primaryColor = 0xFF241F20,
            secondaryColor = 0xFFFFFFFF,
            reputation = 85,
            badgeAssetRef = "badge_newcastle",
            legacyAliases = listOf("c_kft", "c_kingsford")
        ),
        RealClubIdentity(
            id = "c_aston_villa",
            officialName = "Aston Villa Football Club",
            commonName = "Aston Villa",
            shortName = "Aston Villa",
            abbreviation = "AVL",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Villa Park",
            stadiumCapacity = 42682,
            primaryColor = 0xFF95BFE5,
            secondaryColor = 0xFF670E36,
            reputation = 84,
            badgeAssetRef = "badge_aston_villa",
            legacyAliases = listOf("c_isv", "c_ironstone")
        ),
        RealClubIdentity(
            id = "c_west_ham",
            officialName = "West Ham United Football Club",
            commonName = "West Ham United",
            shortName = "West Ham",
            abbreviation = "WHU",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "London Stadium",
            stadiumCapacity = 62500,
            primaryColor = 0xFF7A263A,
            secondaryColor = 0xFF1BB1E7,
            reputation = 81,
            badgeAssetRef = "badge_west_ham",
            legacyAliases = listOf("c_sjw", "c_stjude")
        ),
        RealClubIdentity(
            id = "c_everton",
            officialName = "Everton Football Club",
            commonName = "Everton",
            shortName = "Everton",
            abbreviation = "EVE",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Goodison Park",
            stadiumCapacity = 39572,
            primaryColor = 0xFF003399,
            secondaryColor = 0xFFFFFFFF,
            reputation = 79,
            badgeAssetRef = "badge_everton",
            legacyAliases = listOf("c_swr", "c_silverwood")
        ),
        RealClubIdentity(
            id = "c_brighton",
            officialName = "Brighton & Hove Albion Football Club",
            commonName = "Brighton & Hove Albion",
            shortName = "Brighton",
            abbreviation = "BHA",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Amex Stadium",
            stadiumCapacity = 31800,
            primaryColor = 0xFF0057B8,
            secondaryColor = 0xFFFFCD00,
            reputation = 81,
            badgeAssetRef = "badge_brighton",
            legacyAliases = listOf("c_hvc", "c_harborview")
        ),
        RealClubIdentity(
            id = "c_wolves",
            officialName = "Wolverhampton Wanderers Football Club",
            commonName = "Wolverhampton Wanderers",
            shortName = "Wolves",
            abbreviation = "WOL",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Molineux Stadium",
            stadiumCapacity = 32050,
            primaryColor = 0xFFFDB913,
            secondaryColor = 0xFF231F20,
            reputation = 78,
            badgeAssetRef = "badge_wolves",
            legacyAliases = listOf("c_btd", "c_blackthorn")
        ),
        RealClubIdentity(
            id = "c_crystal_palace",
            officialName = "Crystal Palace Football Club",
            commonName = "Crystal Palace",
            shortName = "Crystal Palace",
            abbreviation = "CRY",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Selhurst Park",
            stadiumCapacity = 25486,
            primaryColor = 0xFF1B458F,
            secondaryColor = 0xFFC4122E,
            reputation = 77,
            badgeAssetRef = "badge_crystal_palace",
            legacyAliases = listOf("c_ohb", "c_oakhaven")
        ),
        RealClubIdentity(
            id = "c_bournemouth",
            officialName = "AFC Bournemouth",
            commonName = "AFC Bournemouth",
            shortName = "Bournemouth",
            abbreviation = "BOU",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Vitality Stadium",
            stadiumCapacity = 11364,
            primaryColor = 0xFFDA291C,
            secondaryColor = 0xFF000000,
            reputation = 76,
            badgeAssetRef = "badge_bournemouth",
            legacyAliases = listOf("c_rvv", "c_redvale")
        ),
        RealClubIdentity(
            id = "c_fulham",
            officialName = "Fulham Football Club",
            commonName = "Fulham",
            shortName = "Fulham",
            abbreviation = "FUL",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Craven Cottage",
            stadiumCapacity = 25700,
            primaryColor = 0xFF000000,
            secondaryColor = 0xFFFFFFFF,
            reputation = 77,
            badgeAssetRef = "badge_fulham",
            legacyAliases = listOf("c_bho", "c_beaconhill")
        ),
        RealClubIdentity(
            id = "c_brentford",
            officialName = "Brentford Football Club",
            commonName = "Brentford",
            shortName = "Brentford",
            abbreviation = "BRE",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Gtech Community Stadium",
            stadiumCapacity = 17250,
            primaryColor = 0xFFE30613,
            secondaryColor = 0xFFFFFFFF,
            reputation = 77,
            badgeAssetRef = "badge_brentford",
            legacyAliases = listOf("c_mfs", "c_millwall")
        ),
        RealClubIdentity(
            id = "c_nottingham_forest",
            officialName = "Nottingham Forest Football Club",
            commonName = "Nottingham Forest",
            shortName = "Nottm Forest",
            abbreviation = "NFO",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "The City Ground",
            stadiumCapacity = 30445,
            primaryColor = 0xFFDD0000,
            secondaryColor = 0xFFFFFFFF,
            reputation = 76,
            badgeAssetRef = "badge_nottingham_forest",
            legacyAliases = listOf("c_rvr", "c_riverdale")
        ),
        RealClubIdentity(
            id = "c_leicester",
            officialName = "Leicester City Football Club",
            commonName = "Leicester City",
            shortName = "Leicester",
            abbreviation = "LEI",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "King Power Stadium",
            stadiumCapacity = 32262,
            primaryColor = 0xFF003090,
            secondaryColor = 0xFFFDBE11,
            reputation = 77,
            badgeAssetRef = "badge_leicester",
            legacyAliases = listOf("c_ctm", "c_castleton")
        ),
        RealClubIdentity(
            id = "c_southampton",
            officialName = "Southampton Football Club",
            commonName = "Southampton",
            shortName = "Southampton",
            abbreviation = "SOU",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "St Mary's Stadium",
            stadiumCapacity = 32384,
            primaryColor = 0xFFD71920,
            secondaryColor = 0xFF130F13,
            reputation = 74,
            badgeAssetRef = "badge_southampton",
            legacyAliases = listOf("c_shp", "c_stonehaven")
        ),
        RealClubIdentity(
            id = "c_ipswich",
            officialName = "Ipswich Town Football Club",
            commonName = "Ipswich Town",
            shortName = "Ipswich",
            abbreviation = "IPS",
            countryId = "ENG",
            competitionId = COMP_ENG_PL,
            stadiumName = "Portman Road",
            stadiumCapacity = 29673,
            primaryColor = 0xFF004494,
            secondaryColor = 0xFFFFFFFF,
            reputation = 72,
            badgeAssetRef = "badge_ipswich",
            legacyAliases = listOf("c_fha", "c_fairhaven")
        )
    )

    // Global Icons & Real International Clubs
    val INTERNATIONAL_REAL_CLUBS: List<RealClubIdentity> = listOf(
        // Spain
        RealClubIdentity(
            id = "c_real_madrid",
            officialName = "Real Madrid Club de Fútbol",
            commonName = "Real Madrid",
            shortName = "Real Madrid",
            abbreviation = "RMA",
            countryId = "ESP",
            competitionId = COMP_ESP_LALIGA,
            stadiumName = "Santiago Bernabéu",
            stadiumCapacity = 84744,
            primaryColor = 0xFFFEFEFE,
            secondaryColor = 0xFF00529F,
            reputation = 96,
            badgeAssetRef = "badge_real_madrid"
        ),
        RealClubIdentity(
            id = "c_barcelona",
            officialName = "Futbol Club Barcelona",
            commonName = "FC Barcelona",
            shortName = "Barcelona",
            abbreviation = "BAR",
            countryId = "ESP",
            competitionId = COMP_ESP_LALIGA,
            stadiumName = "Spotify Camp Nou",
            stadiumCapacity = 99354,
            primaryColor = 0xFF004D98,
            secondaryColor = 0xFFA50044,
            reputation = 94,
            badgeAssetRef = "badge_barcelona"
        ),
        RealClubIdentity(
            id = "c_atletico_madrid",
            officialName = "Club Atlético de Madrid",
            commonName = "Atlético de Madrid",
            shortName = "Atlético",
            abbreviation = "ATM",
            countryId = "ESP",
            competitionId = COMP_ESP_LALIGA,
            stadiumName = "Cívitas Metropolitano",
            stadiumCapacity = 70460,
            primaryColor = 0xFFCB3524,
            secondaryColor = 0xFF1E3A8A,
            reputation = 89,
            badgeAssetRef = "badge_atletico"
        ),

        // Germany
        RealClubIdentity(
            id = "c_bayern_munich",
            officialName = "Fußball-Club Bayern München e. V.",
            commonName = "Bayern Munich",
            shortName = "Bayern",
            abbreviation = "BAY",
            countryId = "GER",
            competitionId = COMP_GER_BUNDESLIGA,
            stadiumName = "Allianz Arena",
            stadiumCapacity = 75000,
            primaryColor = 0xFFDC052D,
            secondaryColor = 0xFF0066B2,
            reputation = 95,
            badgeAssetRef = "badge_bayern_munich"
        ),
        RealClubIdentity(
            id = "c_borussia_dortmund",
            officialName = "Ballspielverein Borussia 09 e. V. Dortmund",
            commonName = "Borussia Dortmund",
            shortName = "Dortmund",
            abbreviation = "BVB",
            countryId = "GER",
            competitionId = COMP_GER_BUNDESLIGA,
            stadiumName = "Signal Iduna Park",
            stadiumCapacity = 81365,
            primaryColor = 0xFFFDE100,
            secondaryColor = 0xFF000000,
            reputation = 88,
            badgeAssetRef = "badge_dortmund"
        ),
        RealClubIdentity(
            id = "c_bayer_leverkusen",
            officialName = "Bayer 04 Leverkusen Fußball GmbH",
            commonName = "Bayer Leverkusen",
            shortName = "Leverkusen",
            abbreviation = "B04",
            countryId = "GER",
            competitionId = COMP_GER_BUNDESLIGA,
            stadiumName = "BayArena",
            stadiumCapacity = 30210,
            primaryColor = 0xFFE32221,
            secondaryColor = 0xFF000000,
            reputation = 90,
            badgeAssetRef = "badge_leverkusen"
        ),

        // Italy
        RealClubIdentity(
            id = "c_inter_milan",
            officialName = "Football Club Internazionale Milano",
            commonName = "Inter Milan",
            shortName = "Inter",
            abbreviation = "INT",
            countryId = "ITA",
            competitionId = COMP_ITA_SERIEA,
            stadiumName = "San Siro",
            stadiumCapacity = 75923,
            primaryColor = 0xFF005CA9,
            secondaryColor = 0xFF000000,
            reputation = 91,
            badgeAssetRef = "badge_inter"
        ),
        RealClubIdentity(
            id = "c_ac_milan",
            officialName = "Associazione Calcio Milan",
            commonName = "AC Milan",
            shortName = "AC Milan",
            abbreviation = "MIL",
            countryId = "ITA",
            competitionId = COMP_ITA_SERIEA,
            stadiumName = "San Siro",
            stadiumCapacity = 75923,
            primaryColor = 0xFFFB090B,
            secondaryColor = 0xFF000000,
            reputation = 89,
            badgeAssetRef = "badge_milan"
        ),
        RealClubIdentity(
            id = "c_juventus",
            officialName = "Juventus Football Club",
            commonName = "Juventus",
            shortName = "Juventus",
            abbreviation = "JUV",
            countryId = "ITA",
            competitionId = COMP_ITA_SERIEA,
            stadiumName = "Allianz Stadium",
            stadiumCapacity = 41507,
            primaryColor = 0xFF000000,
            secondaryColor = 0xFFFFFFFF,
            reputation = 89,
            badgeAssetRef = "badge_juventus"
        ),

        // France
        RealClubIdentity(
            id = "c_psg",
            officialName = "Paris Saint-Germain Football Club",
            commonName = "Paris Saint-Germain",
            shortName = "PSG",
            abbreviation = "PSG",
            countryId = "FRA",
            competitionId = COMP_FRA_LIGUE1,
            stadiumName = "Parc des Princes",
            stadiumCapacity = 47929,
            primaryColor = 0xFF004170,
            secondaryColor = 0xFFDA291C,
            reputation = 92,
            badgeAssetRef = "badge_psg"
        ),

        // South Africa (Betway Premiership)
        RealClubIdentity(
            id = "c_kaizer_chiefs",
            officialName = "Kaizer Chiefs Football Club",
            commonName = "Kaizer Chiefs",
            shortName = "Kaizer Chiefs",
            abbreviation = "KZC",
            countryId = "RSA",
            competitionId = COMP_RSA_BETWAY,
            stadiumName = "FNB Stadium",
            stadiumCapacity = 94792,
            primaryColor = 0xFFFFC72C,
            secondaryColor = 0xFF000000,
            reputation = 78,
            badgeAssetRef = "badge_kaizer_chiefs"
        ),
        RealClubIdentity(
            id = "c_orlando_pirates",
            officialName = "Orlando Pirates Football Club",
            commonName = "Orlando Pirates",
            shortName = "Orlando Pirates",
            abbreviation = "ORL",
            countryId = "RSA",
            competitionId = COMP_RSA_BETWAY,
            stadiumName = "Orlando Stadium",
            stadiumCapacity = 37139,
            primaryColor = 0xFF000000,
            secondaryColor = 0xFFFFFFFF,
            reputation = 77,
            badgeAssetRef = "badge_orlando_pirates"
        ),
        RealClubIdentity(
            id = "c_mamelodi_sundowns",
            officialName = "Mamelodi Sundowns Football Club",
            commonName = "Mamelodi Sundowns",
            shortName = "Sundowns",
            abbreviation = "MSD",
            countryId = "RSA",
            competitionId = COMP_RSA_BETWAY,
            stadiumName = "Loftus Versfeld Stadium",
            stadiumCapacity = 51762,
            primaryColor = 0xFFFFDE00,
            secondaryColor = 0xFF0066B2,
            reputation = 80,
            badgeAssetRef = "badge_mamelodi_sundowns"
        ),

        // South America
        RealClubIdentity(
            id = "c_flamengo",
            officialName = "Clube de Regatas do Flamengo",
            commonName = "Flamengo",
            shortName = "Flamengo",
            abbreviation = "FLA",
            countryId = "BRA",
            competitionId = COMP_CONMEBOL_LIBERTADORES,
            stadiumName = "Maracanã",
            stadiumCapacity = 78838,
            primaryColor = 0xFFC20000,
            secondaryColor = 0xFF000000,
            reputation = 85,
            badgeAssetRef = "badge_flamengo"
        ),
        RealClubIdentity(
            id = "c_palmeiras",
            officialName = "Sociedade Esportiva Palmeiras",
            commonName = "Palmeiras",
            shortName = "Palmeiras",
            abbreviation = "PAL",
            countryId = "BRA",
            competitionId = COMP_CONMEBOL_LIBERTADORES,
            stadiumName = "Allianz Parque",
            stadiumCapacity = 43713,
            primaryColor = 0xFF006437,
            secondaryColor = 0xFFFFFFFF,
            reputation = 84,
            badgeAssetRef = "badge_palmeiras"
        ),
        RealClubIdentity(
            id = "c_boca_juniors",
            officialName = "Club Atlético Boca Juniors",
            commonName = "Boca Juniors",
            shortName = "Boca",
            abbreviation = "BOC",
            countryId = "ARG",
            competitionId = COMP_CONMEBOL_LIBERTADORES,
            stadiumName = "La Bombonera",
            stadiumCapacity = 54000,
            primaryColor = 0xFF0038A8,
            secondaryColor = 0xFFFFD100,
            reputation = 85,
            badgeAssetRef = "badge_boca"
        ),
        RealClubIdentity(
            id = "c_river_plate",
            officialName = "Club Atlético River Plate",
            commonName = "River Plate",
            shortName = "River",
            abbreviation = "RIV",
            countryId = "ARG",
            competitionId = COMP_CONMEBOL_LIBERTADORES,
            stadiumName = "Estadio Mâs Monumental",
            stadiumCapacity = 84567,
            primaryColor = 0xFFEE1C25,
            secondaryColor = 0xFFFFFFFF,
            reputation = 85,
            badgeAssetRef = "badge_river"
        )
    )

    val ALL_REAL_CLUBS: List<RealClubIdentity> = PREMIER_LEAGUE_CLUBS + INTERNATIONAL_REAL_CLUBS

    /**
     * Maps any club ID or legacy alias to authentic RealClubIdentity.
     */
    val CLUB_RESOLVER_MAP: Map<String, RealClubIdentity> = buildMap {
        ALL_REAL_CLUBS.forEach { club ->
            put(club.id, club)
            club.legacyAliases.forEach { alias ->
                put(alias, club)
            }
        }
    }

    fun resolveClub(id: String): RealClubIdentity? = CLUB_RESOLVER_MAP[id]
}
