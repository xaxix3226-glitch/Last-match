package com.example.world.repository

import android.content.Context
import android.util.Log
import com.example.data.model.Position
import com.example.world.generator.WorldGenerator
import com.example.world.generator.WorldValidationReport
import com.example.world.generator.WorldValidator
import com.example.world.model.ClubFacilities
import com.example.world.model.ClubFinances
import com.example.world.model.Competition
import com.example.world.model.Country
import com.example.world.model.Manager
import com.example.world.model.Nationality
import com.example.world.model.PromotionRelegationRule
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

class WorldDatabaseRepository(private val context: Context) {

    private val saveFileName = "world_database_v1.json"
    private val tempFileName = "world_database_v1.tmp"

    fun getOrLoadWorld(seed: Long = 2026L): WorldDatabase {
        val file = File(context.filesDir, saveFileName)
        if (file.exists()) {
            try {
                val jsonString = file.readText(StandardCharsets.UTF_8)
                val json = JSONObject(jsonString)
                val loaded = deserializeWorld(json)
                val report = WorldValidator.validateWorld(loaded)
                if (report.isValid) {
                    return loaded
                } else {
                    Log.w("WorldDatabaseRepository", "Loaded world had validation errors (${report.errors.size}). Regenerating clean world.")
                }
            } catch (e: Exception) {
                Log.e("WorldDatabaseRepository", "Failed to deserialize world, generating fresh seeded world", e)
            }
        }

        // Generate clean seeded world
        val generator = WorldGenerator(seed)
        val freshWorld = generator.generateWorld()
        saveWorld(freshWorld)
        return freshWorld
    }

    fun saveWorld(world: WorldDatabase): Boolean {
        return try {
            val json = serializeWorld(world)
            val jsonString = json.toString()

            val tempFile = File(context.filesDir, tempFileName)
            val targetFile = File(context.filesDir, saveFileName)

            FileOutputStream(tempFile).use { out ->
                out.write(jsonString.toByteArray(StandardCharsets.UTF_8))
                out.flush()
            }

            if (tempFile.renameTo(targetFile)) {
                true
            } else {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
                true
            }
        } catch (e: Exception) {
            Log.e("WorldDatabaseRepository", "Failed to write world database file", e)
            false
        }
    }

    fun regenerateWorld(seed: Long): WorldDatabase {
        val file = File(context.filesDir, saveFileName)
        if (file.exists()) {
            file.delete()
        }
        val generator = WorldGenerator(seed)
        val freshWorld = generator.generateWorld()
        saveWorld(freshWorld)
        return freshWorld
    }

    // --- JSON Serialization ---

    private fun serializeWorld(world: WorldDatabase): JSONObject {
        val root = JSONObject()
        root.put("version", world.version)
        root.put("seed", world.seed)

        // Countries
        val countriesArray = JSONArray()
        world.countries.values.forEach { c ->
            val obj = JSONObject()
            obj.put("id", c.id)
            obj.put("name", c.name)
            obj.put("code", c.code)
            obj.put("continent", c.continent)
            obj.put("reputation", c.reputation)
            countriesArray.put(obj)
        }
        root.put("countries", countriesArray)

        // Nationalities
        val natArray = JSONArray()
        world.nationalities.values.forEach { nat ->
            val obj = JSONObject()
            obj.put("id", nat.id)
            obj.put("demonym", nat.demonym)
            obj.put("countryId", nat.countryId)

            val fNames = JSONArray()
            nat.firstNames.forEach { fNames.put(it) }
            obj.put("firstNames", fNames)

            val sNames = JSONArray()
            nat.surnames.forEach { sNames.put(it) }
            obj.put("surnames", sNames)

            natArray.put(obj)
        }
        root.put("nationalities", natArray)

        // Competitions
        val compArray = JSONArray()
        world.competitions.values.forEach { comp ->
            val obj = JSONObject()
            obj.put("id", comp.id)
            obj.put("name", comp.name)
            obj.put("shortName", comp.shortName)
            obj.put("countryId", comp.countryId)
            obj.put("tier", comp.tier)
            obj.put("clubCount", comp.clubCount)
            obj.put("reputation", comp.reputation)

            val rObj = JSONObject()
            rObj.put("autoPromotionSpots", comp.rules.autoPromotionSpots)
            rObj.put("playoffSpots", comp.rules.playoffSpots)
            rObj.put("playoffWinnersPromoted", comp.rules.playoffWinnersPromoted)
            rObj.put("autoRelegationSpots", comp.rules.autoRelegationSpots)
            if (comp.rules.promotesToCompetitionId != null) rObj.put("promotesToCompetitionId", comp.rules.promotesToCompetitionId)
            if (comp.rules.relegatesToCompetitionId != null) rObj.put("relegatesToCompetitionId", comp.rules.relegatesToCompetitionId)
            obj.put("rules", rObj)

            compArray.put(obj)
        }
        root.put("competitions", compArray)

        // Managers
        val mgrArray = JSONArray()
        world.managers.values.forEach { m ->
            val obj = JSONObject()
            obj.put("id", m.id)
            obj.put("name", m.name)
            obj.put("age", m.age)
            obj.put("nationalityId", m.nationalityId)
            obj.put("clubId", m.clubId)
            obj.put("reputation", m.reputation)
            obj.put("preferredFormation", m.preferredFormation)
            obj.put("preferredMentality", m.preferredMentality)
            mgrArray.put(obj)
        }
        root.put("managers", mgrArray)

        // Clubs
        val clubsArray = JSONArray()
        world.clubs.values.forEach { club ->
            val obj = JSONObject()
            obj.put("id", club.id)
            obj.put("name", club.name)
            obj.put("shortName", club.shortName)
            obj.put("countryId", club.countryId)
            obj.put("competitionId", club.competitionId)
            obj.put("reputation", club.reputation)
            obj.put("primaryColor", club.primaryColor)
            obj.put("secondaryColor", club.secondaryColor)
            if (club.managerId != null) obj.put("managerId", club.managerId)

            val fin = JSONObject()
            fin.put("balance", club.finances.balance)
            fin.put("transferBudget", club.finances.transferBudget)
            fin.put("weeklyWageBudget", club.finances.weeklyWageBudget)
            fin.put("weeklyWageSpend", club.finances.weeklyWageSpend)
            obj.put("finances", fin)

            val fac = JSONObject()
            fac.put("trainingFacilities", club.facilities.trainingFacilities)
            fac.put("youthAcademy", club.facilities.youthAcademy)
            fac.put("stadiumCapacity", club.facilities.stadiumCapacity)
            fac.put("stadiumName", club.facilities.stadiumName)
            obj.put("facilities", fac)

            val pIds = JSONArray()
            club.playerIds.forEach { pIds.put(it) }
            obj.put("playerIds", pIds)

            clubsArray.put(obj)
        }
        root.put("clubs", clubsArray)

        // Players
        val playersArray = JSONArray()
        world.players.values.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("age", p.age)
            obj.put("nationalityId", p.nationalityId)
            obj.put("clubId", p.clubId)
            obj.put("position", p.position.name)
            obj.put("pace", p.pace)
            obj.put("passing", p.passing)
            obj.put("shooting", p.shooting)
            obj.put("defending", p.defending)
            obj.put("stamina", p.stamina)
            obj.put("morale", p.morale)
            obj.put("potential", p.potential)
            obj.put("currentAbility", p.currentAbility)
            obj.put("personality", p.personality.name)
            obj.put("formRating", p.formRating.toDouble())
            playersArray.put(obj)
        }
        root.put("players", playersArray)

        // Competition Fixtures
        val compFixturesObj = JSONObject()
        for ((compId, fList) in world.competitionFixtures) {
            val fArray = JSONArray()
            for (f in fList) {
                val fObj = JSONObject()
                fObj.put("id", f.id)
                fObj.put("matchday", f.matchday)
                fObj.put("homeClubId", f.homeClubId)
                fObj.put("awayClubId", f.awayClubId)
                if (f.result != null) {
                    val r = f.result
                    val rObj = JSONObject()
                    rObj.put("fixtureId", r.fixtureId)
                    rObj.put("homeClubId", r.homeClubId)
                    rObj.put("awayClubId", r.awayClubId)
                    rObj.put("homeTeamName", r.homeTeamName)
                    rObj.put("awayTeamName", r.awayTeamName)
                    rObj.put("homeScore", r.homeScore)
                    rObj.put("awayScore", r.awayScore)

                    val statsObj = JSONObject()
                    statsObj.put("homePossession", r.stats.homePossession)
                    statsObj.put("awayPossession", r.stats.awayPossession)
                    statsObj.put("homeShots", r.stats.homeShots)
                    statsObj.put("awayShots", r.stats.awayShots)
                    statsObj.put("homeShotsOnTarget", r.stats.homeShotsOnTarget)
                    statsObj.put("awayShotsOnTarget", r.stats.awayShotsOnTarget)
                    statsObj.put("homeCorners", r.stats.homeCorners)
                    statsObj.put("awayCorners", r.stats.awayCorners)
                    statsObj.put("homeFouls", r.stats.homeFouls)
                    statsObj.put("awayFouls", r.stats.awayFouls)
                    statsObj.put("homeYellowCards", r.stats.homeYellowCards)
                    statsObj.put("awayYellowCards", r.stats.awayYellowCards)
                    statsObj.put("homeRedCards", r.stats.homeRedCards)
                    statsObj.put("awayRedCards", r.stats.awayRedCards)
                    statsObj.put("homeSaves", r.stats.homeSaves)
                    statsObj.put("awaySaves", r.stats.awaySaves)
                    rObj.put("stats", statsObj)

                    val eventsArray = JSONArray()
                    for (e in r.events) {
                        val eObj = JSONObject()
                        eObj.put("minute", e.minute)
                        eObj.put("type", e.type.name)
                        eObj.put("description", e.description)
                        eObj.put("clubId", e.clubId)
                        eObj.put("isHomeTeam", e.isHomeTeam)
                        if (e.playerName != null) eObj.put("playerName", e.playerName)
                        if (e.assistPlayerName != null) eObj.put("assistPlayerName", e.assistPlayerName)
                        eObj.put("xG", e.xG.toDouble())
                        eventsArray.put(eObj)
                    }
                    rObj.put("events", eventsArray)
                    fObj.put("result", rObj)
                }
                fArray.put(fObj)
            }
            compFixturesObj.put(compId, fArray)
        }
        root.put("competitionFixtures", compFixturesObj)

        // Historical Records
        val histArray = JSONArray()
        for (hr in world.historicalRecords) {
            val hrObj = JSONObject()
            hrObj.put("seasonYear", hr.seasonYear)
            hrObj.put("competitionId", hr.competitionId)
            hrObj.put("competitionName", hr.competitionName)
            hrObj.put("championClubId", hr.championClubId)
            hrObj.put("championClubName", hr.championClubName)
            if (hr.topScorerName != null) hrObj.put("topScorerName", hr.topScorerName)
            hrObj.put("topScorerGoals", hr.topScorerGoals)
            if (hr.playerOfTheSeasonName != null) hrObj.put("playerOfTheSeasonName", hr.playerOfTheSeasonName)
            if (hr.goalkeeperOfTheSeasonName != null) hrObj.put("goalkeeperOfTheSeasonName", hr.goalkeeperOfTheSeasonName)

            val pIds = JSONArray()
            hr.promotedClubIds.forEach { pIds.put(it) }
            hrObj.put("promotedClubIds", pIds)

            val pNames = JSONArray()
            hr.promotedClubNames.forEach { pNames.put(it) }
            hrObj.put("promotedClubNames", pNames)

            val rIds = JSONArray()
            hr.relegatedClubIds.forEach { rIds.put(it) }
            hrObj.put("relegatedClubIds", rIds)

            val rNames = JSONArray()
            hr.relegatedClubNames.forEach { rNames.put(it) }
            hrObj.put("relegatedClubNames", rNames)

            val stdArray = JSONArray()
            for (st in hr.standings) {
                val sObj = JSONObject()
                sObj.put("clubId", st.clubId)
                sObj.put("clubName", st.clubName)
                sObj.put("shortName", st.shortName)
                sObj.put("primaryColor", st.primaryColor)
                sObj.put("played", st.played)
                sObj.put("won", st.won)
                sObj.put("drawn", st.drawn)
                sObj.put("lost", st.lost)
                sObj.put("goalsFor", st.goalsFor)
                sObj.put("goalsAgainst", st.goalsAgainst)
                sObj.put("points", st.points)
                sObj.put("isUserClub", st.isUserClub)
                stdArray.put(sObj)
            }
            hrObj.put("standings", stdArray)
            histArray.put(hrObj)
        }
        root.put("historicalRecords", histArray)

        return root
    }

    private fun deserializeWorld(json: JSONObject): WorldDatabase {
        val version = json.optInt("version", 1)
        val seed = json.optLong("seed", 2026L)

        val countries = mutableMapOf<String, Country>()
        val countriesArray = json.optJSONArray("countries") ?: JSONArray()
        for (i in 0 until countriesArray.length()) {
            val obj = countriesArray.getJSONObject(i)
            val c = Country(
                id = obj.getString("id"),
                name = obj.getString("name"),
                code = obj.getString("code"),
                continent = obj.getString("continent"),
                reputation = obj.getInt("reputation")
            )
            countries[c.id] = c
        }

        val nationalities = mutableMapOf<String, Nationality>()
        val natArray = json.optJSONArray("nationalities") ?: JSONArray()
        for (i in 0 until natArray.length()) {
            val obj = natArray.getJSONObject(i)
            val fNames = mutableListOf<String>()
            val fArr = obj.optJSONArray("firstNames") ?: JSONArray()
            for (j in 0 until fArr.length()) fNames.add(fArr.getString(j))

            val sNames = mutableListOf<String>()
            val sArr = obj.optJSONArray("surnames") ?: JSONArray()
            for (j in 0 until sArr.length()) sNames.add(sArr.getString(j))

            val nat = Nationality(
                id = obj.getString("id"),
                demonym = obj.getString("demonym"),
                countryId = obj.getString("countryId"),
                firstNames = fNames,
                surnames = sNames
            )
            nationalities[nat.id] = nat
        }

        val competitions = mutableMapOf<String, Competition>()
        val compArray = json.optJSONArray("competitions") ?: JSONArray()
        for (i in 0 until compArray.length()) {
            val obj = compArray.getJSONObject(i)
            val rObj = obj.optJSONObject("rules") ?: JSONObject()
            val rules = PromotionRelegationRule(
                autoPromotionSpots = rObj.optInt("autoPromotionSpots", 0),
                playoffSpots = rObj.optInt("playoffSpots", 0),
                playoffWinnersPromoted = rObj.optInt("playoffWinnersPromoted", 0),
                autoRelegationSpots = rObj.optInt("autoRelegationSpots", 0),
                promotesToCompetitionId = if (rObj.has("promotesToCompetitionId")) rObj.getString("promotesToCompetitionId") else null,
                relegatesToCompetitionId = if (rObj.has("relegatesToCompetitionId")) rObj.getString("relegatesToCompetitionId") else null
            )
            val comp = Competition(
                id = obj.getString("id"),
                name = obj.getString("name"),
                shortName = obj.getString("shortName"),
                countryId = obj.getString("countryId"),
                tier = obj.getInt("tier"),
                clubCount = obj.getInt("clubCount"),
                reputation = obj.getInt("reputation"),
                rules = rules
            )
            competitions[comp.id] = comp
        }

        val managers = mutableMapOf<String, Manager>()
        val mgrArray = json.optJSONArray("managers") ?: JSONArray()
        for (i in 0 until mgrArray.length()) {
            val obj = mgrArray.getJSONObject(i)
            val m = Manager(
                id = obj.getString("id"),
                name = obj.getString("name"),
                age = obj.getInt("age"),
                nationalityId = obj.getString("nationalityId"),
                clubId = obj.getString("clubId"),
                reputation = obj.getInt("reputation"),
                preferredFormation = obj.optString("preferredFormation", "4-4-2"),
                preferredMentality = obj.optString("preferredMentality", "Balanced")
            )
            managers[m.id] = m
        }

        val clubs = mutableMapOf<String, WorldClub>()
        val clubsArray = json.optJSONArray("clubs") ?: JSONArray()
        for (i in 0 until clubsArray.length()) {
            val obj = clubsArray.getJSONObject(i)
            val finObj = obj.getJSONObject("finances")
            val finances = ClubFinances(
                balance = finObj.getLong("balance"),
                transferBudget = finObj.getLong("transferBudget"),
                weeklyWageBudget = finObj.getLong("weeklyWageBudget"),
                weeklyWageSpend = finObj.getLong("weeklyWageSpend")
            )

            val facObj = obj.getJSONObject("facilities")
            val facilities = ClubFacilities(
                trainingFacilities = facObj.getInt("trainingFacilities"),
                youthAcademy = facObj.getInt("youthAcademy"),
                stadiumCapacity = facObj.getInt("stadiumCapacity"),
                stadiumName = facObj.getString("stadiumName")
            )

            val pIds = mutableListOf<String>()
            val pArr = obj.optJSONArray("playerIds") ?: JSONArray()
            for (j in 0 until pArr.length()) pIds.add(pArr.getString(j))

            val club = WorldClub(
                id = obj.getString("id"),
                name = obj.getString("name"),
                shortName = obj.getString("shortName"),
                countryId = obj.getString("countryId"),
                competitionId = obj.getString("competitionId"),
                reputation = obj.getInt("reputation"),
                primaryColor = obj.getLong("primaryColor"),
                secondaryColor = obj.getLong("secondaryColor"),
                managerId = if (obj.has("managerId") && !obj.isNull("managerId")) obj.getString("managerId") else null,
                finances = finances,
                facilities = facilities,
                playerIds = pIds
            )
            clubs[club.id] = club
        }

        val players = mutableMapOf<String, WorldPlayer>()
        val playersArray = json.optJSONArray("players") ?: JSONArray()
        for (i in 0 until playersArray.length()) {
            val obj = playersArray.getJSONObject(i)
            val posStr = obj.optString("position", "CM")
            val pos = try { Position.valueOf(posStr) } catch (_: Exception) { Position.CM }

            val currentAbility = obj.optInt("currentAbility", 0)
            val personalityStr = obj.optString("personality", "BALANCED_PERSONALITY")
            val personality = try { com.example.data.model.Personality.valueOf(personalityStr) } catch (_: Exception) { com.example.data.model.Personality.BALANCED_PERSONALITY }
            val formRating = obj.optDouble("formRating", 7.0).toFloat()

            val p = WorldPlayer(
                id = obj.getString("id"),
                name = obj.getString("name"),
                age = obj.getInt("age"),
                nationalityId = obj.getString("nationalityId"),
                clubId = obj.getString("clubId"),
                position = pos,
                pace = obj.getInt("pace"),
                passing = obj.getInt("passing"),
                shooting = obj.getInt("shooting"),
                defending = obj.getInt("defending"),
                stamina = obj.getInt("stamina"),
                morale = obj.getInt("morale"),
                potential = obj.getInt("potential"),
                currentAbility = currentAbility,
                personality = personality,
                formRating = formRating
            )
            players[p.id] = p
        }

        // Competition Fixtures
        val compFixtures = mutableMapOf<String, List<com.example.data.model.Fixture>>()
        val compFixObj = json.optJSONObject("competitionFixtures")
        if (compFixObj != null) {
            val keys = compFixObj.keys()
            while (keys.hasNext()) {
                val compId = keys.next()
                val fArray = compFixObj.getJSONArray(compId)
                val fList = mutableListOf<com.example.data.model.Fixture>()
                for (i in 0 until fArray.length()) {
                    val fObj = fArray.getJSONObject(i)
                    val fId = fObj.getString("id")
                    val md = fObj.getInt("matchday")
                    val homeId = fObj.getString("homeClubId")
                    val awayId = fObj.getString("awayClubId")

                    var mResult: com.example.data.model.MatchResult? = null
                    if (fObj.has("result") && !fObj.isNull("result")) {
                        val rObj = fObj.getJSONObject("result")
                        val stats = if (rObj.has("stats")) {
                            val s = rObj.getJSONObject("stats")
                            com.example.data.model.MatchStats(
                                homePossession = s.optInt("homePossession", 50),
                                awayPossession = s.optInt("awayPossession", 50),
                                homeShots = s.optInt("homeShots", 0),
                                awayShots = s.optInt("awayShots", 0),
                                homeShotsOnTarget = s.optInt("homeShotsOnTarget", 0),
                                awayShotsOnTarget = s.optInt("awayShotsOnTarget", 0),
                                homeCorners = s.optInt("homeCorners", 0),
                                awayCorners = s.optInt("awayCorners", 0),
                                homeFouls = s.optInt("homeFouls", 0),
                                awayFouls = s.optInt("awayFouls", 0),
                                homeYellowCards = s.optInt("homeYellowCards", 0),
                                awayYellowCards = s.optInt("awayYellowCards", 0),
                                homeRedCards = s.optInt("homeRedCards", 0),
                                awayRedCards = s.optInt("awayRedCards", 0),
                                homeSaves = s.optInt("homeSaves", 0),
                                awaySaves = s.optInt("awaySaves", 0)
                            )
                        } else com.example.data.model.MatchStats()

                        val events = mutableListOf<com.example.data.model.MatchEvent>()
                        val evArray = rObj.optJSONArray("events") ?: org.json.JSONArray()
                        for (eIdx in 0 until evArray.length()) {
                            val eObj = evArray.getJSONObject(eIdx)
                            val typeStr = eObj.getString("type")
                            val type = try { com.example.data.model.MatchEventType.valueOf(typeStr) } catch (_: Exception) { com.example.data.model.MatchEventType.PASSING_PHASE }
                            events.add(
                                com.example.data.model.MatchEvent(
                                    minute = eObj.getInt("minute"),
                                    type = type,
                                    description = eObj.getString("description"),
                                    clubId = eObj.getString("clubId"),
                                    isHomeTeam = eObj.getBoolean("isHomeTeam"),
                                    playerName = if (eObj.has("playerName") && !eObj.isNull("playerName")) eObj.getString("playerName") else null,
                                    assistPlayerName = if (eObj.has("assistPlayerName") && !eObj.isNull("assistPlayerName")) eObj.getString("assistPlayerName") else null,
                                    xG = eObj.optDouble("xG", 0.0).toFloat()
                                )
                            )
                        }

                        mResult = com.example.data.model.MatchResult(
                            fixtureId = rObj.getString("fixtureId"),
                            homeClubId = rObj.getString("homeClubId"),
                            awayClubId = rObj.getString("awayClubId"),
                            homeTeamName = rObj.getString("homeTeamName"),
                            awayTeamName = rObj.getString("awayTeamName"),
                            homeScore = rObj.getInt("homeScore"),
                            awayScore = rObj.getInt("awayScore"),
                            events = events,
                            stats = stats
                        )
                    }

                    fList.add(
                        com.example.data.model.Fixture(
                            id = fId,
                            matchday = md,
                            homeClubId = homeId,
                            awayClubId = awayId,
                            result = mResult
                        )
                    )
                }
                compFixtures[compId] = fList
            }
        }

        // Historical Records
        val historicalRecords = mutableListOf<com.example.domain.season.HistoricalSeasonRecord>()
        val hrArray = json.optJSONArray("historicalRecords") ?: org.json.JSONArray()
        for (i in 0 until hrArray.length()) {
            val hrObj = hrArray.getJSONObject(i)
            val pIds = mutableListOf<String>()
            val pArr = hrObj.optJSONArray("promotedClubIds") ?: org.json.JSONArray()
            for (j in 0 until pArr.length()) pIds.add(pArr.getString(j))

            val pNames = mutableListOf<String>()
            val pnArr = hrObj.optJSONArray("promotedClubNames") ?: org.json.JSONArray()
            for (j in 0 until pnArr.length()) pNames.add(pnArr.getString(j))

            val rIds = mutableListOf<String>()
            val rArr = hrObj.optJSONArray("relegatedClubIds") ?: org.json.JSONArray()
            for (j in 0 until rArr.length()) rIds.add(rArr.getString(j))

            val rNames = mutableListOf<String>()
            val rnArr = hrObj.optJSONArray("relegatedClubNames") ?: org.json.JSONArray()
            for (j in 0 until rnArr.length()) rNames.add(rnArr.getString(j))

            val stdList = mutableListOf<com.example.data.model.LeagueStanding>()
            val sArr = hrObj.optJSONArray("standings") ?: org.json.JSONArray()
            for (j in 0 until sArr.length()) {
                val s = sArr.getJSONObject(j)
                stdList.add(
                    com.example.data.model.LeagueStanding(
                        clubId = s.getString("clubId"),
                        clubName = s.getString("clubName"),
                        shortName = s.getString("shortName"),
                        primaryColor = s.getLong("primaryColor"),
                        played = s.getInt("played"),
                        won = s.getInt("won"),
                        drawn = s.getInt("drawn"),
                        lost = s.getInt("lost"),
                        goalsFor = s.getInt("goalsFor"),
                        goalsAgainst = s.getInt("goalsAgainst"),
                        points = s.getInt("points"),
                        isUserClub = s.optBoolean("isUserClub", false)
                    )
                )
            }

            historicalRecords.add(
                com.example.domain.season.HistoricalSeasonRecord(
                    seasonYear = hrObj.getInt("seasonYear"),
                    competitionId = hrObj.getString("competitionId"),
                    competitionName = hrObj.getString("competitionName"),
                    standings = stdList,
                    championClubId = hrObj.getString("championClubId"),
                    championClubName = hrObj.getString("championClubName"),
                    promotedClubIds = pIds,
                    promotedClubNames = pNames,
                    relegatedClubIds = rIds,
                    relegatedClubNames = rNames,
                    topScorerName = if (hrObj.has("topScorerName") && !hrObj.isNull("topScorerName")) hrObj.getString("topScorerName") else null,
                    topScorerGoals = hrObj.optInt("topScorerGoals", 0),
                    playerOfTheSeasonName = if (hrObj.has("playerOfTheSeasonName") && !hrObj.isNull("playerOfTheSeasonName")) hrObj.getString("playerOfTheSeasonName") else null,
                    goalkeeperOfTheSeasonName = if (hrObj.has("goalkeeperOfTheSeasonName") && !hrObj.isNull("goalkeeperOfTheSeasonName")) hrObj.getString("goalkeeperOfTheSeasonName") else null
                )
            )
        }

        return WorldDatabase(
            version = version,
            seed = seed,
            countries = countries,
            nationalities = nationalities,
            competitions = competitions,
            clubs = clubs,
            managers = managers,
            players = players,
            competitionFixtures = compFixtures,
            historicalRecords = historicalRecords
        )
    }
}
