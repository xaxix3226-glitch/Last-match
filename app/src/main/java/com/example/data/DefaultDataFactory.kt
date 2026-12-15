package com.example.data

import com.example.data.model.Club
import com.example.data.model.DevelopmentSnapshot
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.Mentality
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerAward
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.league.FixtureGenerator
import com.example.domain.lineup.LineupValidator

object DefaultDataFactory {

    const val USER_CLUB_ID = "c_user_crownfield"

    fun createInitialGameState(): GameState {
        val clubs = createAllClubs()
        val fixtures = FixtureGenerator.generateSchedule(clubs)

        val staffCandidates = com.example.domain.staff.StaffGenerator.generateCandidatePool(count = 25)

        return GameState(
            version = 1,
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = USER_CLUB_ID,
            clubs = clubs,
            fixtures = fixtures,
            activeMatchResult = null,
            staffCandidates = staffCandidates
        )
    }

    fun createAllClubs(): List<Club> {
        val userClub = createCrownfieldAthletic()

        val cpuClubTemplates = listOf(
            Triple("c_northfield", "Manchester City", "Man City") to (0xFF6CABDD to 0xFF1C2C5B),
            Triple("c_southport", "Arsenal", "Arsenal") to (0xFFEF0107 to 0xFFFFFFFF),
            Triple("c_eastgate", "Liverpool", "Liverpool") to (0xFFC8102E to 0xFF00B2A9),
            Triple("c_westbridge", "Chelsea", "Chelsea") to (0xFF034694 to 0xFFFFFFFF),
            Triple("c_highbury", "Tottenham Hotspur", "Tottenham") to (0xFF132257 to 0xFFFFFFFF),
            Triple("c_kingsford", "Newcastle United", "Newcastle") to (0xFF241F20 to 0xFFFFFFFF),
            Triple("c_ironstone", "Aston Villa", "Aston Villa") to (0xFF95BFE5 to 0xFF670E36),
            Triple("c_stjude", "West Ham United", "West Ham") to (0xFF7A263A to 0xFF1BB1E7),
            Triple("c_silverwood", "Everton", "Everton") to (0xFF003399 to 0xFFFFFFFF),
            Triple("c_harborview", "Brighton & Hove Albion", "Brighton") to (0xFF0057B8 to 0xFFFFCD00),
            Triple("c_blackthorn", "Wolverhampton Wanderers", "Wolves") to (0xFFFDB913 to 0xFF231F20),
            Triple("c_oakhaven", "Crystal Palace", "Crystal Palace") to (0xFF1B458F to 0xFFC4122E),
            Triple("c_redvale", "AFC Bournemouth", "Bournemouth") to (0xFFDA291C to 0xFF000000),
            Triple("c_beaconhill", "Fulham", "Fulham") to (0xFF000000 to 0xFFFFFFFF),
            Triple("c_millwall", "Brentford", "Brentford") to (0xFFE30613 to 0xFFFFFFFF),
            Triple("c_riverdale", "Nottingham Forest", "Nottm Forest") to (0xFFDD0000 to 0xFFFFFFFF),
            Triple("c_castleton", "Leicester City", "Leicester") to (0xFF003090 to 0xFFFDBE11),
            Triple("c_stonehaven", "Southampton", "Southampton") to (0xFFD71920 to 0xFF130F13),
            Triple("c_fairhaven", "Ipswich Town", "Ipswich") to (0xFF004494 to 0xFFFFFFFF)
        )

        val cpuClubs = cpuClubTemplates.mapIndexed { index, (info, colors) ->
            val (id, name, shortName) = info
            val (primaryColor, secondaryColor) = colors
            createCpuClub(
                clubId = id,
                name = name,
                shortName = shortName,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                tierIndex = index
            )
        }

        return listOf(userClub) + cpuClubs
    }

    private fun createCrownfieldAthletic(): Club {
        val squad = listOf(
            // Goalkeepers (3) - Track clean sheets
            Player(
                id = "p_cfa_1", name = "Liam Foster", age = 28, position = Position.GK,
                pace = 58, passing = 68, shooting = 20, defending = 84, stamina = 86, morale = 82,
                currentAbility = 83, potentialAbility = 87,
                personality = Personality.RESOLUTE,
                physical = PlayerPhysicalProfile(192, 88, "Right"),
                stats = PlayerCareerStats(appearances = 184, cleanSheets = 72, averageRating = 7.35f),
                developmentHistory = listOf(
                    DevelopmentSnapshot(1, 2024, 79, 2, "Consolidated starting goalkeeper spot"),
                    DevelopmentSnapshot(1, 2025, 82, 3, "Peak reaction reflexes and clean sheet consistency")
                ),
                awards = listOf(
                    PlayerAward("awd_cfa_1", "Goalkeeper of the Season", 2025, "Premier League", "Recorded 16 clean sheets in league play")
                )
            ),
            Player(
                id = "p_cfa_2", name = "Daniel Henderson", age = 22, position = Position.GK,
                pace = 62, passing = 60, shooting = 15, defending = 76, stamina = 84, morale = 78,
                currentAbility = 75, potentialAbility = 84,
                personality = Personality.BALANCED_PERSONALITY,
                physical = PlayerPhysicalProfile(190, 85, "Right"),
                stats = PlayerCareerStats(appearances = 32, cleanSheets = 11, averageRating = 6.95f),
                developmentHistory = listOf(
                    DevelopmentSnapshot(1, 2025, 74, 2, "Youth academy graduate step up")
                )
            ),
            Player(
                id = "p_cfa_3", name = "Alex Thorne", age = 34, position = Position.GK,
                pace = 45, passing = 64, shooting = 18, defending = 74, stamina = 70, morale = 75,
                currentAbility = 72, potentialAbility = 85,
                personality = Personality.MODEL_PROFESSIONAL,
                physical = PlayerPhysicalProfile(188, 86, "Left"),
                stats = PlayerCareerStats(appearances = 310, cleanSheets = 98, averageRating = 7.10f),
                awards = listOf(
                    PlayerAward("awd_cfa_2", "Goalkeeper of the Season", 2021, "EFL Championship", "Crucial saves in promotion campaign")
                )
            ),

            // Defenders (8)
            Player(
                id = "p_cfa_4", name = "Kieran Bradley", age = 26, position = Position.LB,
                pace = 82, passing = 74, shooting = 54, defending = 78, stamina = 85, morale = 80,
                currentAbility = 78, potentialAbility = 83,
                personality = Personality.DRIVEN,
                physical = PlayerPhysicalProfile(178, 73, "Left"),
                stats = PlayerCareerStats(appearances = 120, goals = 4, assists = 18, cleanSheets = 42)
            ),
            Player(
                id = "p_cfa_5", name = "Callum Walsh", age = 21, position = Position.LB,
                pace = 79, passing = 68, shooting = 48, defending = 72, stamina = 82, morale = 76,
                currentAbility = 72, potentialAbility = 82,
                personality = Personality.SPIRITED,
                physical = PlayerPhysicalProfile(180, 74, "Left"),
                stats = PlayerCareerStats(appearances = 28, goals = 1, assists = 3, cleanSheets = 9)
            ),
            Player(
                id = "p_cfa_6", name = "Mateo Sterling", age = 27, position = Position.CB,
                pace = 72, passing = 70, shooting = 42, defending = 85, stamina = 88, morale = 84,
                currentAbility = 84, potentialAbility = 88,
                personality = Personality.RESOLUTE,
                physical = PlayerPhysicalProfile(189, 84, "Right"),
                stats = PlayerCareerStats(appearances = 165, goals = 8, assists = 2, cleanSheets = 68, averageRating = 7.42f),
                awards = listOf(
                    PlayerAward("awd_cfa_3", "Player of the Season", 2024, "Premier League", "Dominant defensive aerial presence")
                ),
                developmentHistory = listOf(
                    DevelopmentSnapshot(1, 2024, 82, 2, "Defensive masterclass leadership"),
                    DevelopmentSnapshot(1, 2025, 84, 2, "Prime defensive positioning maturity")
                )
            ),
            Player("p_cfa_7", "Henrik Lindqvist", 29, Position.CB, pace = 68, passing = 72, shooting = 45, defending = 83, stamina = 84, morale = 80, currentAbility = 81, potentialAbility = 84),
            Player("p_cfa_8", "Tariq Adeleke", 23, Position.CB, pace = 75, passing = 64, shooting = 38, defending = 79, stamina = 86, morale = 78, currentAbility = 78, potentialAbility = 86),
            Player("p_cfa_9", "Simon O'Connor", 32, Position.CB, pace = 59, passing = 66, shooting = 40, defending = 77, stamina = 72, morale = 74, currentAbility = 75, potentialAbility = 82),
            Player("p_cfa_10", "Harvey Jenkins", 25, Position.RB, pace = 84, passing = 75, shooting = 55, defending = 80, stamina = 87, morale = 82, currentAbility = 80, potentialAbility = 85),
            Player("p_cfa_11", "Lucas Pereira", 20, Position.RB, pace = 81, passing = 70, shooting = 50, defending = 73, stamina = 80, morale = 79, currentAbility = 73, potentialAbility = 84),

            // Midfielders (7)
            Player("p_cfa_12", "Elias Ramos", 26, Position.DM, pace = 70, passing = 82, shooting = 62, defending = 83, stamina = 90, morale = 85, currentAbility = 82, potentialAbility = 87),
            Player("p_cfa_13", "Finnian Gallagher", 24, Position.DM, pace = 68, passing = 77, shooting = 58, defending = 76, stamina = 84, morale = 76, currentAbility = 76, potentialAbility = 83),
            Player("p_cfa_14", "Oliver Mercer", 27, Position.CM, pace = 74, passing = 85, shooting = 73, defending = 72, stamina = 88, morale = 84, currentAbility = 83, potentialAbility = 86),
            Player("p_cfa_15", "Noah Lindholm", 23, Position.CM, pace = 72, passing = 80, shooting = 68, defending = 70, stamina = 82, morale = 80, currentAbility = 77, potentialAbility = 85),
            Player("p_cfa_16", "Declan Brooks", 31, Position.CM, pace = 64, passing = 78, shooting = 70, defending = 68, stamina = 75, morale = 74, currentAbility = 74, potentialAbility = 80),
            Player(
                id = "p_cfa_17", name = "Gaston Mercier", age = 25, position = Position.AM,
                pace = 78, passing = 86, shooting = 80, defending = 52, stamina = 81, morale = 86,
                currentAbility = 85, potentialAbility = 90,
                personality = Personality.MODEL_PROFESSIONAL,
                physical = PlayerPhysicalProfile(176, 71, "Both"),
                stats = PlayerCareerStats(appearances = 135, goals = 26, assists = 48, averageRating = 7.55f),
                awards = listOf(
                    PlayerAward("awd_cfa_4", "Young Player of the Year", 2023, "Premier League", "Standout creative playmaker of the campaign")
                ),
                developmentHistory = listOf(
                    DevelopmentSnapshot(1, 2024, 82, 3, "Elite playmaking vision growth"),
                    DevelopmentSnapshot(1, 2025, 85, 3, "Transition into prime match-winner")
                )
            ),
            Player("p_cfa_18", "Jayden Cruz", 19, Position.AM, pace = 80, passing = 76, shooting = 74, defending = 48, stamina = 78, morale = 82, currentAbility = 73, potentialAbility = 89),

            // Attackers (6)
            Player("p_cfa_19", "Dominic Vaughan", 24, Position.LW, pace = 88, passing = 77, shooting = 79, defending = 45, stamina = 83, morale = 83, currentAbility = 82, potentialAbility = 88),
            Player("p_cfa_20", "Julian Kester", 22, Position.LW, pace = 85, passing = 72, shooting = 74, defending = 42, stamina = 79, morale = 77, currentAbility = 75, potentialAbility = 84),
            Player("p_cfa_21", "Zackary Bell", 26, Position.RW, pace = 89, passing = 79, shooting = 81, defending = 46, stamina = 84, morale = 85, currentAbility = 83, potentialAbility = 87),
            Player("p_cfa_22", "Kofi Mensah", 20, Position.RW, pace = 86, passing = 70, shooting = 72, defending = 40, stamina = 77, morale = 78, currentAbility = 73, potentialAbility = 86),
            Player(
                id = "p_cfa_23", name = "Marcus Vance", age = 27, position = Position.ST,
                pace = 84, passing = 72, shooting = 87, defending = 44, stamina = 86, morale = 88,
                currentAbility = 86, potentialAbility = 91,
                personality = Personality.DRIVEN,
                physical = PlayerPhysicalProfile(186, 81, "Right"),
                stats = PlayerCareerStats(appearances = 175, goals = 94, assists = 24, averageRating = 7.68f),
                awards = listOf(
                    PlayerAward("awd_cfa_5", "Golden Boot", 2025, "Premier League", "Top scorer with 27 goals in 38 games"),
                    PlayerAward("awd_cfa_6", "Player of the Season", 2025, "Premier League", "Voted MVP of the competition"),
                    PlayerAward("awd_cfa_7", "Ballon d'Or Nominee", 2025, "World Football", "Ranked in top 15 global footballers")
                ),
                developmentHistory = listOf(
                    DevelopmentSnapshot(1, 2024, 82, 2, "Clinical finishing breakthrough"),
                    DevelopmentSnapshot(1, 2025, 86, 4, "Golden boot winning season")
                )
            ),
            Player("p_cfa_24", "Arthur Bishop", 29, Position.ST, pace = 76, passing = 70, shooting = 82, defending = 40, stamina = 80, morale = 79, currentAbility = 80, potentialAbility = 83),
            Player(
                id = "p_cfa_25", name = "Leo Fontaine", age = 19, position = Position.ST,
                pace = 82, passing = 66, shooting = 77, defending = 38, stamina = 79, morale = 82,
                currentAbility = 74, potentialAbility = 92,
                personality = Personality.AMBITIOUS,
                physical = PlayerPhysicalProfile(183, 75, "Both"),
                stats = PlayerCareerStats(appearances = 18, goals = 7, assists = 3),
                developmentHistory = listOf(
                    DevelopmentSnapshot(1, 2025, 74, 3, "Youth academy breakthrough into first-team")
                )
            )
        )

        val formation = Formation.F_4_4_2
        val startingLineupIds = LineupValidator.createAutoLineup(squad, formation)

        return Club(
            id = USER_CLUB_ID,
            name = "Manchester United",
            shortName = "Man United",
            primaryColor = 0xFFDA291C,
            secondaryColor = 0xFFFBE122,
            isUserControlled = true,
            squad = squad,
            formation = formation,
            mentality = Mentality.BALANCED,
            startingLineupIds = startingLineupIds,
            divisionName = "Premier League",
            officialName = "Manchester United Football Club",
            abbreviation = "MUN",
            badgeAssetRef = "badge_man_united",
            staff = com.example.domain.staff.StaffGenerator.generateClubStaff(USER_CLUB_ID, reputation = 85)
        )
    }

    private fun createCpuClub(
        clubId: String,
        name: String,
        shortName: String,
        primaryColor: Long,
        secondaryColor: Long,
        tierIndex: Int
    ): Club {
        val baseTierOffset = when (tierIndex % 4) {
            0 -> 6
            1 -> 2
            2 -> -2
            else -> -5
        }

        val firstNames = listOf(
            "James", "David", "Lucas", "Emil", "Hugo", "Oscar", "Gabriel", "Matteo",
            "Soren", "Milo", "Ruben", "Jonas", "Casper", "Felix", "Benoit", "Adrian",
            "Rafael", "Tobias", "Luka", "Ethan", "Nathan", "Sami"
        )
        val lastNames = listOf(
            "Novak", "Schmidt", "Rossi", "Moreau", "Vidal", "Hansen", "Nielsen", "Silva",
            "Petrov", "Larsen", "Jensen", "Dubois", "Santos", "Costa", "Kowalski", "Berg",
            "Alvarez", "Romero", "Muller", "Wagner", "Fischer", "Weber"
        )

        val positions = listOf(
            Position.GK, Position.GK,
            Position.LB, Position.LB,
            Position.CB, Position.CB, Position.CB, Position.CB,
            Position.RB, Position.RB,
            Position.DM, Position.DM,
            Position.CM, Position.CM, Position.CM,
            Position.AM, Position.AM,
            Position.LW, Position.LW,
            Position.RW, Position.RW,
            Position.ST, Position.ST
        )

        val squad = positions.mapIndexed { idx, pos ->
            val pId = "p_${clubId}_$idx"
            val fName = firstNames[(tierIndex * 3 + idx) % firstNames.size]
            val lName = lastNames[(tierIndex * 5 + idx) % lastNames.size]
            val age = 19 + ((idx * 3 + tierIndex) % 15)

            val baseStat = 72 + baseTierOffset + ((idx * 7) % 9) - 4
            val pace = (baseStat + if (pos.category == PositionCategory.FORWARD) 6 else 0).coerceIn(45, 96)
            val pass = (baseStat + if (pos.category == PositionCategory.MIDFIELDER) 6 else 0).coerceIn(45, 96)
            val shoot = (baseStat + if (pos == Position.ST) 8 else if (pos.category == PositionCategory.FORWARD) 5 else -10).coerceIn(35, 96)
            val def = (baseStat + if (pos.category == PositionCategory.DEFENDER || pos == Position.GK) 8 else -12).coerceIn(35, 96)
            val stamina = (75 + ((idx * 5) % 20)).coerceIn(60, 98)
            val morale = (75 + ((idx * 3) % 20)).coerceIn(60, 95)
            val ca = baseStat.coerceIn(50, 92)
            val pa = (ca + if (age <= 22) 10 else 3).coerceIn(ca, 95)

            val personality = Personality.entries[(idx + tierIndex) % Personality.entries.size]
            val height = when (pos.category) {
                PositionCategory.GOALKEEPER -> 188 + (idx % 8)
                PositionCategory.DEFENDER -> 182 + (idx % 10)
                PositionCategory.MIDFIELDER -> 175 + (idx % 10)
                PositionCategory.FORWARD -> 178 + (idx % 10)
            }

            Player(
                id = pId,
                name = "$fName $lName",
                age = age,
                position = pos,
                pace = pace,
                passing = pass,
                shooting = shoot,
                defending = def,
                stamina = stamina,
                morale = morale,
                currentAbility = ca,
                potentialAbility = pa,
                personality = personality,
                physical = PlayerPhysicalProfile(height, 70 + (idx % 15), if (idx % 4 == 0) "Left" else "Right"),
                stats = PlayerCareerStats(
                    appearances = 20 + (idx * 5),
                    goals = if (pos.category == PositionCategory.FORWARD) 5 + idx else 0,
                    cleanSheets = if (pos == Position.GK) 8 + (idx % 5) else 0
                )
            )
        }

        val formation = when (tierIndex % 3) {
            0 -> Formation.F_4_3_3
            1 -> Formation.F_4_4_2
            else -> Formation.F_3_5_2
        }

        val starters = LineupValidator.createAutoLineup(squad, formation)

        return Club(
            id = clubId,
            name = name,
            shortName = shortName,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            isUserControlled = false,
            squad = squad,
            formation = formation,
            mentality = Mentality.BALANCED,
            startingLineupIds = starters,
            staff = com.example.domain.staff.StaffGenerator.generateClubStaff(
                clubId,
                reputation = (65 + baseTierOffset * 2).coerceIn(40, 95)
            )
        )
    }
}
