package com.example.domain

import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.Player
import com.example.data.model.PlayerCareerStats
import com.example.data.model.Position
import com.example.domain.history.AwardsEngine
import com.example.domain.league.LeagueTableCalculator
import com.example.world.data.EnglandPyramidConfig
import com.example.world.data.RealWorldData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RealWorldFootballIdentityTest {

    @Test
    fun realClubs_haveValidNamesAbbreviationsAndBadges() {
        val clubs = RealWorldData.ALL_REAL_CLUBS
        assertTrue("Real clubs catalog should have at least 25 clubs", clubs.size >= 25)

        for (club in clubs) {
            assertTrue("Club ID must not be blank", club.id.isNotBlank())
            assertTrue("Official name must not be blank", club.officialName.isNotBlank())
            assertTrue("Abbreviation must be 2-4 uppercase characters: ${club.abbreviation}",
                club.abbreviation.length in 2..4 && club.abbreviation == club.abbreviation.uppercase())
            assertTrue("Country ID must not be blank", club.countryId.isNotBlank())
            assertTrue("Competition ID must not be blank", club.competitionId.isNotBlank())
            assertTrue("Badge asset ref must not be blank", club.badgeAssetRef.isNotBlank())
        }

        // Verify specific key clubs via resolveClub
        val manCity = RealWorldData.resolveClub("c_man_city")
        assertNotNull(manCity)
        assertEquals("Manchester City Football Club", manCity?.officialName)
        assertEquals("MCI", manCity?.abbreviation)

        val manUtd = RealWorldData.resolveClub("c_man_utd")
        assertNotNull(manUtd)
        assertEquals("Manchester United Football Club", manUtd?.officialName)
        assertEquals("MUN", manUtd?.abbreviation)

        val realMadrid = RealWorldData.resolveClub("c_real_madrid")
        assertNotNull(realMadrid)
        assertEquals("Real Madrid Club de Fútbol", realMadrid?.officialName)
        assertEquals("RMA", realMadrid?.abbreviation)

        val kaizerChiefs = RealWorldData.resolveClub("c_kaizer_chiefs")
        assertNotNull(kaizerChiefs)
        assertEquals("Kaizer Chiefs Football Club", kaizerChiefs?.officialName)
        assertEquals("KZC", kaizerChiefs?.abbreviation)
        assertEquals("RSA", kaizerChiefs?.countryId)
    }

    @Test
    fun legacyClubIdResolution_mapsLegacySaveIdsToAuthenticIdentities() {
        // User club legacy id
        val userClub = RealWorldData.resolveClub(DefaultDataFactory.USER_CLUB_ID)
        assertNotNull("c_user_crownfield should resolve", userClub)
        assertEquals("Manchester City", userClub?.commonName)
        assertEquals("MCI", userClub?.abbreviation)

        // Tier 1 legacy ids
        val cfa = RealWorldData.resolveClub("c_cfa")
        assertNotNull(cfa)
        assertEquals("Manchester City", cfa?.commonName)
        assertEquals("MCI", cfa?.abbreviation)

        val nfu = RealWorldData.resolveClub("c_nfu")
        assertNotNull(nfu)
        assertEquals("Manchester United", nfu?.commonName)
        assertEquals("MUN", nfu?.abbreviation)

        val spa = RealWorldData.resolveClub("c_spa")
        assertNotNull(spa)
        assertEquals("Arsenal", spa?.commonName)
        assertEquals("ARS", spa?.abbreviation)
    }

    @Test
    fun competitionRegistry_containsMajorEuropeanAndInternationalLeagues() {
        val competitions = RealWorldData.ALL_COMPETITIONS
        assertTrue(competitions.isNotEmpty())

        val compIds = competitions.map { it.id }.toSet()
        assertTrue("Should contain Premier League", compIds.contains(RealWorldData.COMP_ENG_PL))
        assertTrue("Should contain EFL Championship", compIds.contains(RealWorldData.COMP_ENG_CHAMP))
        assertTrue("Should contain LaLiga", compIds.contains(RealWorldData.COMP_ESP_LALIGA))
        assertTrue("Should contain Serie A", compIds.contains(RealWorldData.COMP_ITA_SERIEA))
        assertTrue("Should contain Bundesliga", compIds.contains(RealWorldData.COMP_GER_BUNDESLIGA))
        assertTrue("Should contain Ligue 1", compIds.contains(RealWorldData.COMP_FRA_LIGUE1))
        assertTrue("Should contain Betway Premiership", compIds.contains(RealWorldData.COMP_RSA_BETWAY))
        assertTrue("Should contain Champions League", compIds.contains(RealWorldData.COMP_UEFA_UCL))
        assertTrue("Should contain Copa Libertadores", compIds.contains(RealWorldData.COMP_CONMEBOL_LIBERTADORES))
        assertTrue("Should contain CAF Champions League", compIds.contains(RealWorldData.COMP_CAF_CL))

        // Check tier and clubs count
        val pl = competitions.firstOrNull { it.id == RealWorldData.COMP_ENG_PL }
        assertNotNull(pl)
        assertEquals("Premier League", pl?.name)
        assertEquals(20, pl?.clubCount)
        assertEquals(1, pl?.tier)
    }

    @Test
    fun englandPyramid_usesAuthenticClubsAndPreservesExistingIds() {
        val tier1 = EnglandPyramidConfig.TIER_1_TEMPLATES
        assertEquals("Tier 1 should have 20 Premier League clubs", 20, tier1.size)

        // Check that legacy IDs exist and map to real names
        val idToName = tier1.associate { it.id to it.name }
        assertTrue(idToName.containsKey("c_cfa"))
        assertEquals("Manchester City", idToName["c_cfa"])
        assertTrue(idToName.containsKey("c_nfu"))
        assertEquals("Manchester United", idToName["c_nfu"])
        assertTrue(idToName.containsKey("c_spa"))
        assertEquals("Arsenal", idToName["c_spa"])

        // All clubs have valid colors, abbreviations, and stadium capacities
        for (club in tier1) {
            assertTrue(club.abbreviation.length in 2..4)
            assertTrue(club.stadiumCapacity > 10000)
            assertTrue(club.badgeAssetRef.isNotBlank())
        }
    }

    @Test
    fun awardsEngine_evaluatesBallonDOrAndKeyAwardsCorrectly() {
        val starForward = Player(
            id = "p_star",
            name = "Erling Haaland",
            age = 24,
            position = Position.ST,
            pace = 95,
            shooting = 98,
            passing = 75,
            defending = 45,
            stamina = 92,
            morale = 95,
            currentAbility = 95,
            potentialAbility = 97,
            formRating = 8.45f,
            stats = PlayerCareerStats(
                appearances = 36,
                goals = 38,
                assists = 8,
                cleanSheets = 0,
                averageRating = 8.45f
            )
        )

        val youngTalent = Player(
            id = "p_young",
            name = "Jude Bellingham",
            age = 21,
            position = Position.CM,
            pace = 82,
            shooting = 86,
            passing = 89,
            defending = 78,
            stamina = 90,
            morale = 95,
            currentAbility = 92,
            potentialAbility = 96,
            formRating = 8.20f,
            stats = PlayerCareerStats(
                appearances = 35,
                goals = 22,
                assists = 14,
                cleanSheets = 0,
                averageRating = 8.20f
            )
        )

        val eliteKeeper = Player(
            id = "p_gk",
            name = "Thibaut Courtois",
            age = 32,
            position = Position.GK,
            pace = 50,
            shooting = 25,
            passing = 65,
            defending = 95,
            stamina = 85,
            morale = 90,
            currentAbility = 91,
            potentialAbility = 93,
            formRating = 7.95f,
            stats = PlayerCareerStats(
                appearances = 36,
                goals = 0,
                assists = 0,
                cleanSheets = 19,
                averageRating = 7.95f
            )
        )

        val cityClub = Club(
            id = "c_mancity",
            name = "Manchester City",
            shortName = "Man City",
            primaryColor = 0xFF6CABDD,
            secondaryColor = 0xFF1C2C5B,
            divisionName = "Premier League",
            reputation = 95,
            squad = listOf(starForward)
        )

        val madridClub = Club(
            id = "c_realmadrid",
            name = "Real Madrid",
            shortName = "Real Madrid",
            primaryColor = 0xFFFFFFFF,
            secondaryColor = 0xFF00529F,
            divisionName = "LALIGA EA SPORTS",
            reputation = 96,
            squad = listOf(youngTalent, eliteKeeper)
        )

        val testClubs = listOf(cityClub, madridClub)

        val standings = listOf(
            LeagueStanding(
                clubId = "c_mancity",
                clubName = "Manchester City",
                shortName = "MCI",
                primaryColor = 0xFF6CABDD,
                played = 38,
                won = 30,
                drawn = 5,
                lost = 3,
                goalsFor = 96,
                goalsAgainst = 34,
                points = 95,
                isUserClub = true
            ),
            LeagueStanding(
                clubId = "c_realmadrid",
                clubName = "Real Madrid",
                shortName = "RMA",
                primaryColor = 0xFFFFFFFF,
                played = 38,
                won = 28,
                drawn = 6,
                lost = 4,
                goalsFor = 88,
                goalsAgainst = 30,
                points = 90,
                isUserClub = false
            )
        )

        val gameState = GameState(
            seasonYear = 2026,
            userClubId = "c_mancity",
            clubs = testClubs,
            fixtures = emptyList()
        )

        val awards = AwardsEngine.calculateSeasonAwards(
            gameState = gameState,
            standings = standings
        )

        assertFalse("Awards list should not be empty", awards.isEmpty())

        val ballonDOr = awards.find { it.awardTitle == "Ballon d'Or" }
        assertNotNull("Ballon d'Or must be awarded", ballonDOr)
        assertEquals("Erling Haaland", ballonDOr?.winner?.playerName)

        val goldenShoe = awards.find { it.awardTitle == "European Golden Shoe" }
        assertNotNull("European Golden Shoe must be awarded", goldenShoe)
        assertEquals("Erling Haaland", goldenShoe?.winner?.playerName)

        val goldenGlove = awards.find { it.awardTitle == "Golden Glove" }
        assertNotNull("Golden Glove must be awarded", goldenGlove)
        assertEquals("Thibaut Courtois", goldenGlove?.winner?.playerName)

        val youngPlayerAward = awards.find { it.awardTitle == "Young Player of the Season" }
        assertNotNull("Young player award must be awarded", youngPlayerAward)
        assertEquals("Jude Bellingham", youngPlayerAward?.winner?.playerName)
    }

    @Test
    fun leagueTableCalculator_computesAccurateStandingsPointsAndGoalDifference() {
        val clubs = listOf(
            Club(id = "c_1", name = "Team Alpha", shortName = "ALP", primaryColor = 0xFF112233, secondaryColor = 0xFF445566),
            Club(id = "c_2", name = "Team Beta", shortName = "BET", primaryColor = 0xFF223344, secondaryColor = 0xFF556677),
            Club(id = "c_3", name = "Team Gamma", shortName = "GAM", primaryColor = 0xFF334455, secondaryColor = 0xFF667788)
        )

        val fixtures = listOf(
            // Alpha 3 - 1 Beta
            Fixture(
                id = "f_1",
                matchday = 1,
                homeClubId = "c_1",
                awayClubId = "c_2",
                result = MatchResult(
                    fixtureId = "f_1",
                    homeClubId = "c_1",
                    awayClubId = "c_2",
                    homeTeamName = "Team Alpha",
                    awayTeamName = "Team Beta",
                    homeScore = 3,
                    awayScore = 1,
                    events = listOf(
                        MatchEvent(minute = 10, type = MatchEventType.GOAL, description = "Goal Alpha", clubId = "c_1", isHomeTeam = true),
                        MatchEvent(minute = 25, type = MatchEventType.GOAL, description = "Goal Alpha", clubId = "c_1", isHomeTeam = true),
                        MatchEvent(minute = 55, type = MatchEventType.GOAL, description = "Goal Beta", clubId = "c_2", isHomeTeam = false),
                        MatchEvent(minute = 80, type = MatchEventType.GOAL, description = "Goal Alpha", clubId = "c_1", isHomeTeam = true)
                    )
                )
            ),
            // Beta 2 - 2 Gamma
            Fixture(
                id = "f_2",
                matchday = 2,
                homeClubId = "c_2",
                awayClubId = "c_3",
                result = MatchResult(
                    fixtureId = "f_2",
                    homeClubId = "c_2",
                    awayClubId = "c_3",
                    homeTeamName = "Team Beta",
                    awayTeamName = "Team Gamma",
                    homeScore = 2,
                    awayScore = 2,
                    events = listOf(
                        MatchEvent(minute = 12, type = MatchEventType.GOAL, description = "Goal Beta", clubId = "c_2", isHomeTeam = true),
                        MatchEvent(minute = 30, type = MatchEventType.GOAL, description = "Goal Gamma", clubId = "c_3", isHomeTeam = false),
                        MatchEvent(minute = 65, type = MatchEventType.GOAL, description = "Goal Beta", clubId = "c_2", isHomeTeam = true),
                        MatchEvent(minute = 88, type = MatchEventType.GOAL, description = "Goal Gamma", clubId = "c_3", isHomeTeam = false)
                    )
                )
            ),
            // Gamma 0 - 2 Alpha
            Fixture(
                id = "f_3",
                matchday = 3,
                homeClubId = "c_3",
                awayClubId = "c_1",
                result = MatchResult(
                    fixtureId = "f_3",
                    homeClubId = "c_3",
                    awayClubId = "c_1",
                    homeTeamName = "Team Gamma",
                    awayTeamName = "Team Alpha",
                    homeScore = 0,
                    awayScore = 2,
                    events = listOf(
                        MatchEvent(minute = 20, type = MatchEventType.GOAL, description = "Goal Alpha", clubId = "c_1", isHomeTeam = false),
                        MatchEvent(minute = 75, type = MatchEventType.GOAL, description = "Goal Alpha", clubId = "c_1", isHomeTeam = false)
                    )
                )
            ),
            // Unplayed fixture: should not affect table
            Fixture(
                id = "f_4",
                matchday = 4,
                homeClubId = "c_1",
                awayClubId = "c_3",
                result = null
            )
        )

        val standings = LeagueTableCalculator.calculateStandings(clubs, fixtures, userClubId = "c_1")
        assertEquals(3, standings.size)

        // Alpha: 2 played, 2 wins, 0 draws, 0 losses, GF: 5, GA: 1, GD: +4, Points: 6
        val alpha = standings[0]
        assertEquals("c_1", alpha.clubId)
        assertEquals(2, alpha.played)
        assertEquals(2, alpha.won)
        assertEquals(0, alpha.drawn)
        assertEquals(0, alpha.lost)
        assertEquals(5, alpha.goalsFor)
        assertEquals(1, alpha.goalsAgainst)
        assertEquals(4, alpha.goalDifference)
        assertEquals(6, alpha.points)

        // Beta: 2 played, 0 wins, 1 draw, 1 loss, GF: 3, GA: 5, GD: -2, Points: 1
        // Gamma: 2 played, 0 wins, 1 draw, 1 loss, GF: 2, GA: 4, GD: -2, Points: 1
        val beta = standings.find { it.clubId == "c_2" }!!
        assertEquals(2, beta.played)
        assertEquals(1, beta.points)
        assertEquals(-2, beta.goalDifference)

        val gamma = standings.find { it.clubId == "c_3" }!!
        assertEquals(2, gamma.played)
        assertEquals(1, gamma.points)
        assertEquals(-2, gamma.goalDifference)
    }
}
