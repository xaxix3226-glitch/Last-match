package com.example.world.data

import com.example.world.model.Competition
import com.example.world.model.Country
import com.example.world.model.PromotionRelegationRule

object EnglandPyramidConfig {

    val ENGLAND_COUNTRY = Country(
        id = "ENG",
        name = "England",
        code = "ENG",
        continent = "Europe",
        reputation = 92
    )

    const val TIER_1_ID = "comp_eng_tier1"
    const val TIER_2_ID = "comp_eng_tier2"
    const val TIER_3_ID = "comp_eng_tier3"

    /**
     * Creates competitions for England with configurable sizes.
     * Default: Tier 1 has 20 clubs, Tier 2 has 24 clubs, Tier 3 has 24 clubs.
     */
    fun createCompetitions(
        tier1ClubCount: Int = 20,
        tier2ClubCount: Int = 24,
        tier3ClubCount: Int = 24
    ): List<Competition> {
        val tier1 = Competition(
            id = TIER_1_ID,
            name = "Premier League",
            shortName = "PL",
            countryId = "ENG",
            tier = 1,
            clubCount = tier1ClubCount,
            reputation = 94,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 0,
                playoffSpots = 0,
                autoRelegationSpots = 3,
                promotesToCompetitionId = null,
                relegatesToCompetitionId = TIER_2_ID
            )
        )

        val tier2 = Competition(
            id = TIER_2_ID,
            name = "EFL Championship",
            shortName = "CHA",
            countryId = "ENG",
            tier = 2,
            clubCount = tier2ClubCount,
            reputation = 74,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 4,
                playoffWinnersPromoted = 1,
                autoRelegationSpots = 3,
                promotesToCompetitionId = TIER_1_ID,
                relegatesToCompetitionId = TIER_3_ID
            )
        )

        val tier3 = Competition(
            id = TIER_3_ID,
            name = "EFL League One",
            shortName = "L1",
            countryId = "ENG",
            tier = 3,
            clubCount = tier3ClubCount,
            reputation = 58,
            rules = PromotionRelegationRule(
                autoPromotionSpots = 2,
                playoffSpots = 4,
                playoffWinnersPromoted = 1,
                autoRelegationSpots = 4,
                promotesToCompetitionId = TIER_2_ID,
                relegatesToCompetitionId = null
            )
        )

        return listOf(tier1, tier2, tier3)
    }

    data class ClubBlueprint(
        val id: String,
        val name: String,
        val shortName: String,
        val stadiumName: String,
        val stadiumCapacity: Int,
        val primaryColor: Long,
        val secondaryColor: Long,
        val abbreviation: String = shortName.take(3).uppercase(),
        val badgeAssetRef: String = "badge_${id.replace("c_", "")}"
    )

    // Authentic Premier League clubs (20 clubs)
    val TIER_1_TEMPLATES: List<ClubBlueprint> = listOf(
        ClubBlueprint("c_cfa", "Manchester City", "Man City", "Etihad Stadium", 53400, 0xFF6CABDD, 0xFF1C2C5B, "MCI", "badge_man_city"),
        ClubBlueprint("c_nfu", "Manchester United", "Man United", "Old Trafford", 74310, 0xFFDA291C, 0xFFFBE122, "MUN", "badge_man_united"),
        ClubBlueprint("c_spa", "Arsenal", "Arsenal", "Emirates Stadium", 60704, 0xFFEF0107, 0xFFFFFFFF, "ARS", "badge_arsenal"),
        ClubBlueprint("c_egc", "Liverpool", "Liverpool", "Anfield", 61276, 0xFFC8102E, 0xFF00B2A9, "LIV", "badge_liverpool"),
        ClubBlueprint("c_wbr", "Chelsea", "Chelsea", "Stamford Bridge", 40341, 0xFF034694, 0xFFFFFFFF, "CHE", "badge_chelsea"),
        ClubBlueprint("c_hbf", "Tottenham Hotspur", "Tottenham", "Tottenham Hotspur Stadium", 62850, 0xFF132257, 0xFFFFFFFF, "TOT", "badge_tottenham"),
        ClubBlueprint("c_kft", "Newcastle United", "Newcastle", "St. James' Park", 52305, 0xFF241F20, 0xFFFFFFFF, "NEW", "badge_newcastle"),
        ClubBlueprint("c_isv", "Aston Villa", "Aston Villa", "Villa Park", 42682, 0xFF95BFE5, 0xFF670E36, "AVL", "badge_aston_villa"),
        ClubBlueprint("c_sjw", "West Ham United", "West Ham", "London Stadium", 62500, 0xFF7A263A, 0xFF1BB1E7, "WHU", "badge_west_ham"),
        ClubBlueprint("c_swr", "Everton", "Everton", "Goodison Park", 39572, 0xFF003399, 0xFFFFFFFF, "EVE", "badge_everton"),
        ClubBlueprint("c_hvc", "Brighton & Hove Albion", "Brighton", "Amex Stadium", 31800, 0xFF0057B8, 0xFFFFCD00, "BHA", "badge_brighton"),
        ClubBlueprint("c_btd", "Wolverhampton Wanderers", "Wolves", "Molineux Stadium", 32050, 0xFFFDB913, 0xFF231F20, "WOL", "badge_wolves"),
        ClubBlueprint("c_ohb", "Crystal Palace", "Crystal Palace", "Selhurst Park", 25486, 0xFF1B458F, 0xFFC4122E, "CRY", "badge_crystal_palace"),
        ClubBlueprint("c_rvv", "AFC Bournemouth", "Bournemouth", "Vitality Stadium", 11364, 0xFFDA291C, 0xFF000000, "BOU", "badge_bournemouth"),
        ClubBlueprint("c_bho", "Fulham", "Fulham", "Craven Cottage", 25700, 0xFF000000, 0xFFFFFFFF, "FUL", "badge_fulham"),
        ClubBlueprint("c_mfs", "Brentford", "Brentford", "Gtech Community Stadium", 17250, 0xFFE30613, 0xFFFFFFFF, "BRE", "badge_brentford"),
        ClubBlueprint("c_rvr", "Nottingham Forest", "Nottm Forest", "The City Ground", 30445, 0xFFDD0000, 0xFFFFFFFF, "NFO", "badge_nottingham_forest"),
        ClubBlueprint("c_ctm", "Leicester City", "Leicester", "King Power Stadium", 32262, 0xFF003090, 0xFFFDBE11, "LEI", "badge_leicester"),
        ClubBlueprint("c_shp", "Southampton", "Southampton", "St Mary's Stadium", 32384, 0xFFD71920, 0xFF130F13, "SOU", "badge_southampton"),
        ClubBlueprint("c_fha", "Ipswich Town", "Ipswich", "Portman Road", 29673, 0xFF004494, 0xFFFFFFFF, "IPS", "badge_ipswich")
    )

    // Authentic EFL Championship clubs (24 clubs)
    val TIER_2_TEMPLATES: List<ClubBlueprint> = listOf(
        ClubBlueprint("c_t2_1", "Leeds United", "Leeds", "Elland Road", 37608, 0xFFFFFFFF, 0xFF2563EB, "LEE", "badge_leeds"),
        ClubBlueprint("c_t2_2", "Burnley", "Burnley", "Turf Moor", 21944, 0xFF701A75, 0xFF38BDF8, "BUR", "badge_burnley"),
        ClubBlueprint("c_t2_3", "Sunderland", "Sunderland", "Stadium of Light", 48707, 0xFFDC2626, 0xFFFFFFFF, "SUN", "badge_sunderland"),
        ClubBlueprint("c_t2_4", "Sheffield United", "Sheff Utd", "Bramall Lane", 32050, 0xFFDC2626, 0xFF111827, "SHU", "badge_sheff_utd"),
        ClubBlueprint("c_t2_5", "West Bromwich Albion", "West Brom", "The Hawthorns", 26688, 0xFF1E3A8A, 0xFFFFFFFF, "WBA", "badge_west_brom"),
        ClubBlueprint("c_t2_6", "Middlesbrough", "Middlesbrough", "Riverside Stadium", 34742, 0xFFDC2626, 0xFFFFFFFF, "MID", "badge_middlesbrough"),
        ClubBlueprint("c_t2_7", "Norwich City", "Norwich", "Carrow Road", 27244, 0xFFCA8A04, 0xFF15803D, "NOR", "badge_norwich"),
        ClubBlueprint("c_t2_8", "Watford", "Watford", "Vicarage Road", 22200, 0xFFEAB308, 0xFFDC2626, "WAT", "badge_watford"),
        ClubBlueprint("c_t2_9", "Coventry City", "Coventry", "Coventry Building Society Arena", 32609, 0xFF38BDF8, 0xFFFFFFFF, "COV", "badge_coventry"),
        ClubBlueprint("c_t2_10", "Blackburn Rovers", "Blackburn", "Ewood Park", 31367, 0xFF1D4ED8, 0xFFFFFFFF, "BLB", "badge_blackburn"),
        ClubBlueprint("c_t2_11", "Hull City", "Hull", "MKM Stadium", 25586, 0xFFD97706, 0xFF111827, "HUL", "badge_hull"),
        ClubBlueprint("c_t2_12", "Bristol City", "Bristol City", "Ashton Gate", 27000, 0xFFDC2626, 0xFFFFFFFF, "BRC", "badge_bristol_city"),
        ClubBlueprint("c_t2_13", "Swansea City", "Swansea", "Swansea.com Stadium", 21088, 0xFF000000, 0xFFFFFFFF, "SWA", "badge_swansea"),
        ClubBlueprint("c_t2_14", "Stoke City", "Stoke", "bet365 Stadium", 30089, 0xFFDC2626, 0xFFFFFFFF, "STK", "badge_stoke"),
        ClubBlueprint("c_t2_15", "Cardiff City", "Cardiff", "Cardiff City Stadium", 33280, 0xFF1E40AF, 0xFFFFFFFF, "CAR", "badge_cardiff"),
        ClubBlueprint("c_t2_16", "Derby County", "Derby", "Pride Park", 33597, 0xFF111827, 0xFF9CA3AF, "DER", "badge_derby"),
        ClubBlueprint("c_t2_17", "Preston North End", "Preston", "Deepdale", 23408, 0xFF1E3A8A, 0xFFFFFFFF, "PNE", "badge_preston"),
        ClubBlueprint("c_t2_18", "Queens Park Rangers", "QPR", "Loftus Road", 18439, 0xFF1D4ED8, 0xFFFFFFFF, "QPR", "badge_qpr"),
        ClubBlueprint("c_t2_19", "Luton Town", "Luton", "Kenilworth Road", 12000, 0xFFEA580C, 0xFF1E3A8A, "LUT", "badge_luton"),
        ClubBlueprint("c_t2_20", "Millwall", "Millwall", "The Den", 20146, 0xFF1E3A8A, 0xFFFFFFFF, "MIL", "badge_millwall"),
        ClubBlueprint("c_t2_21", "Portsmouth", "Portsmouth", "Fratton Park", 20895, 0xFF1D4ED8, 0xFFFFFFFF, "POR", "badge_portsmouth"),
        ClubBlueprint("c_t2_22", "Oxford United", "Oxford Utd", "Kassam Stadium", 12500, 0xFFEAB308, 0xFF1E3A8A, "OXF", "badge_oxford"),
        ClubBlueprint("c_t2_23", "Plymouth Argyle", "Plymouth", "Home Park", 17900, 0xFF065F46, 0xFFFFFFFF, "PLY", "badge_plymouth"),
        ClubBlueprint("c_t2_24", "Sheffield Wednesday", "Sheff Wed", "Hillsborough", 39732, 0xFF1D4ED8, 0xFFFFFFFF, "SHW", "badge_sheff_wed")
    )

    // Authentic EFL League One clubs (24 clubs)
    val TIER_3_TEMPLATES: List<ClubBlueprint> = listOf(
        ClubBlueprint("c_t3_1", "Wrexham", "Wrexham", "Racecourse Ground", 12600, 0xFFDC2626, 0xFFFFFFFF, "WRX", "badge_wrexham"),
        ClubBlueprint("c_t3_2", "Birmingham City", "Birmingham", "St Andrew's", 29409, 0xFF2563EB, 0xFFFFFFFF, "BCF", "badge_birmingham"),
        ClubBlueprint("c_t3_3", "Huddersfield Town", "Huddersfield", "John Smith's Stadium", 24121, 0xFF38BDF8, 0xFFFFFFFF, "HUD", "badge_huddersfield"),
        ClubBlueprint("c_t3_4", "Reading", "Reading", "Select Car Leasing Stadium", 24161, 0xFF1E40AF, 0xFFFFFFFF, "REA", "badge_reading"),
        ClubBlueprint("c_t3_5", "Charlton Athletic", "Charlton", "The Valley", 27111, 0xFFDC2626, 0xFFFFFFFF, "CHA", "badge_charlton"),
        ClubBlueprint("c_t3_6", "Wigan Athletic", "Wigan", "Brick Community Stadium", 25138, 0xFF2563EB, 0xFFFFFFFF, "WIG", "badge_wigan"),
        ClubBlueprint("c_t3_7", "Bolton Wanderers", "Bolton", "Toughsheet Community Stadium", 28723, 0xFF1E3A8A, 0xFFDC2626, "BOL", "badge_bolton"),
        ClubBlueprint("c_t3_8", "Barnsley", "Barnsley", "Oakwell", 23287, 0xFFDC2626, 0xFFFFFFFF, "BAR", "badge_barnsley"),
        ClubBlueprint("c_t3_9", "Peterborough United", "Peterborough", "Weston Homes Stadium", 15314, 0xFF2563EB, 0xFFFFFFFF, "PET", "badge_peterborough"),
        ClubBlueprint("c_t3_10", "Blackpool", "Blackpool", "Bloomfield Road", 16616, 0xFFEA580C, 0xFFFFFFFF, "BLP", "badge_blackpool"),
        ClubBlueprint("c_t3_11", "Lincoln City", "Lincoln", "LNER Stadium", 10669, 0xFFDC2626, 0xFFFFFFFF, "LIN", "badge_lincoln"),
        ClubBlueprint("c_t3_12", "Stockport County", "Stockport", "Edgeley Park", 10852, 0xFF2563EB, 0xFFFFFFFF, "STC", "badge_stockport"),
        ClubBlueprint("c_t3_13", "Mansfield Town", "Mansfield", "One Call Stadium", 9186, 0xFFEAB308, 0xFF1E3A8A, "MAN", "badge_mansfield"),
        ClubBlueprint("c_t3_14", "Leyton Orient", "Leyton Orient", "Gaughan Group Stadium", 9271, 0xFFDC2626, 0xFFFFFFFF, "LEY", "badge_orient"),
        ClubBlueprint("c_t3_15", "Exeter City", "Exeter", "St James Park", 8720, 0xFFDC2626, 0xFFFFFFFF, "EXE", "badge_exeter"),
        ClubBlueprint("c_t3_16", "Bristol Rovers", "Bristol Rovers", "Memorial Stadium", 12112, 0xFF2563EB, 0xFFFFFFFF, "BRR", "badge_bristol_rovers"),
        ClubBlueprint("c_t3_17", "Wycombe Wanderers", "Wycombe", "Adams Park", 10137, 0xFF38BDF8, 0xFF1E3A8A, "WYC", "badge_wycombe"),
        ClubBlueprint("c_t3_18", "Stevenage", "Stevenage", "Lamex Stadium", 7800, 0xFFDC2626, 0xFFFFFFFF, "STE", "badge_stevenage"),
        ClubBlueprint("c_t3_19", "Northampton Town", "Northampton", "Sixfields Stadium", 7798, 0xFF831843, 0xFFFFFFFF, "NTP", "badge_northampton"),
        ClubBlueprint("c_t3_20", "Burton Albion", "Burton", "Pirelli Stadium", 6912, 0xFFEAB308, 0xFF000000, "BUR", "badge_burton"),
        ClubBlueprint("c_t3_21", "Cambridge United", "Cambridge", "Cledara Abbey Stadium", 8127, 0xFFD97706, 0xFF000000, "CAM", "badge_cambridge"),
        ClubBlueprint("c_t3_22", "Shrewsbury Town", "Shrewsbury", "Croud Meadow", 9875, 0xFF2563EB, 0xFFEAB308, "SHR", "badge_shrewsbury"),
        ClubBlueprint("c_t3_23", "Crawley Town", "Crawley", "Broadfield Stadium", 6134, 0xFFDC2626, 0xFFFFFFFF, "CRA", "badge_crawley"),
        ClubBlueprint("c_t3_24", "Rotherham United", "Rotherham", "AESSEAL New York Stadium", 12021, 0xFFDC2626, 0xFFFFFFFF, "ROT", "badge_rotherham")
    )
}
