package com.example.domain.scouting

import com.example.BuildConfig
import com.example.data.model.DevelopmentSnapshot
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.random.Random

data class ScoutedGeminiPlayerResult(
    val player: Player,
    val scoutingReport: ScoutingReport,
    val estimatedTransferCost: Long,
    val scoutingSummary: String,
    val isAiGenerated: Boolean
)

/**
 * Service that uses the Gemini API to generate randomized, realistic scouted player profiles,
 * names, personalities, and skill stats calibrated against a specific transfer budget.
 * Incorporates an intelligent offline fallback so scouting continues seamlessly without network.
 */
class GeminiScoutService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {

    suspend fun scoutPlayer(
        budget: Long,
        positionCategory: PositionCategory? = null,
        clubReputation: Int = 75
    ): ScoutedGeminiPlayerResult = withContext(Dispatchers.IO) {
        val apiKey = try {
            val field = BuildConfig::class.java.getField("GEMINI_API_KEY")
            (field.get(null) as? String) ?: ""
        } catch (_: Exception) {
            ""
        }

        if (apiKey.isNotBlank() && !apiKey.contains("MY_GEMINI_API_KEY")) {
            try {
                return@withContext callGeminiApi(apiKey, budget, positionCategory, clubReputation)
            } catch (_: Exception) {
                // Graceful fallback to offline smart scout generator
            }
        }

        return@withContext generateOfflineScoutedPlayer(budget, positionCategory, clubReputation)
    }

    private fun callGeminiApi(
        apiKey: String,
        budget: Long,
        positionCategory: PositionCategory?,
        clubReputation: Int
    ): ScoutedGeminiPlayerResult {
        val posHint = positionCategory?.name ?: "ANY"
        val prompt = """
            You are a chief football scout. Generate 1 scouted player profile available within a budget of £$budget for a club with reputation $clubReputation.
            Position preference: $posHint.
            Respond strictly in valid JSON without markdown:
            {
              "name": "Full Player Name",
              "age": 19,
              "nationality": "Spanish",
              "position": "ST",
              "pace": 15,
              "passing": 14,
              "shooting": 16,
              "defending": 8,
              "stamina": 14,
              "personality": "Determined",
              "heightCm": 182,
              "weightKg": 76,
              "preferredFoot": "Right",
              "scoutComment": "Clinical finisher with exceptional pace and composure under pressure."
            }
        """.trimIndent()

        val jsonBody = JSONObject().apply {
            val contents = org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    })
                })
            }
            put("contents", contents)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            throw IllegalStateException("Gemini API call failed with status: ${response.code}")
        }

        val responseStr = response.body?.string() ?: throw IllegalStateException("Empty response from Gemini API")
        val responseObj = JSONObject(responseStr)
        val candidate = responseObj.getJSONArray("candidates").getJSONObject(0)
        val text = candidate.getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")

        // Parse extracted JSON from response text
        val cleanedJson = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val playerJson = JSONObject(cleanedJson)

        val name = playerJson.optString("name", "Gabriel Silva")
        val age = playerJson.optInt("age", 20).coerceIn(16, 26)
        val nationality = playerJson.optString("nationality", "Brazilian")
        val posStr = playerJson.optString("position", "ST")
        val position = Position.entries.firstOrNull { it.name.equals(posStr, ignoreCase = true) } ?: Position.ST

        // Attributes on 0-20 scale from Gemini, convert to 1-99 internal
        val pace20 = playerJson.optInt("pace", 14).coerceIn(1, 20)
        val pass20 = playerJson.optInt("passing", 14).coerceIn(1, 20)
        val shoot20 = playerJson.optInt("shooting", 14).coerceIn(1, 20)
        val def20 = playerJson.optInt("defending", 14).coerceIn(1, 20)
        val stam20 = playerJson.optInt("stamina", 14).coerceIn(1, 20)

        val pace99 = (pace20 * 4.95f).roundToInt().coerceIn(20, 99)
        val pass99 = (pass20 * 4.95f).roundToInt().coerceIn(20, 99)
        val shoot99 = (shoot20 * 4.95f).roundToInt().coerceIn(20, 99)
        val def99 = (def20 * 4.95f).roundToInt().coerceIn(20, 99)
        val stam99 = (stam20 * 4.95f).roundToInt().coerceIn(20, 99)

        val scoutComment = playerJson.optString("scoutComment", "Highly rated prospect scouted by AI.")

        return buildScoutedResult(
            name = name,
            age = age,
            nationality = nationality,
            position = position,
            pace = pace99,
            passing = pass99,
            shooting = shoot99,
            defending = def99,
            stamina = stam99,
            personalityName = playerJson.optString("personality", "Ambitious"),
            heightCm = playerJson.optInt("heightCm", 182),
            weightKg = playerJson.optInt("weightKg", 76),
            preferredFoot = playerJson.optString("preferredFoot", "Right"),
            scoutComment = scoutComment,
            budget = budget,
            isAi = true
        )
    }

    fun generateOfflineScoutedPlayer(
        budget: Long,
        positionCategory: PositionCategory? = null,
        clubReputation: Int = 75
    ): ScoutedGeminiPlayerResult {
        val rng = Random(System.currentTimeMillis())

        val firstNames = listOf("Luca", "Mateo", "Joao", "Enzo", "Kylian", "Nico", "Arda", "Florian", "Lamine", "Warren", "Xavi", "Kobbie", "Evan")
        val lastNames = listOf("Fernandez", "Silva", "Guler", "Wirtz", "Williams", "Yamal", "Zaire", "Simons", "Ferguson", "Doue", "Yildiz", "Pafundi")

        val name = "${firstNames.random(rng)} ${lastNames.random(rng)}"
        val age = rng.nextInt(17, 24)
        val nationalities = listOf("Spanish", "French", "Brazilian", "Portuguese", "German", "Argentinian", "Dutch", "English", "Italian")
        val nationality = nationalities.random(rng)

        val position = if (positionCategory != null) {
            Position.entries.filter { it.category == positionCategory }.random(rng)
        } else {
            Position.entries.random(rng)
        }

        // Calibrate ability relative to budget
        // Budget £500k -> CA225 ~ 110-135; Budget £5M -> CA225 ~ 140-165; Budget £25M+ -> CA225 ~ 170-195
        val baseCa225 = when {
            budget >= 20_000_000L -> rng.nextInt(165, 195)
            budget >= 5_000_000L -> rng.nextInt(140, 170)
            budget >= 1_500_000L -> rng.nextInt(125, 150)
            else -> rng.nextInt(100, 130)
        }

        val baseCa99 = (baseCa225 / 2.25f).roundToInt().coerceIn(35, 92)

        val pace = (baseCa99 + rng.nextInt(-6, 8)).coerceIn(30, 99)
        val pass = (baseCa99 + rng.nextInt(-6, 8)).coerceIn(30, 99)
        val shoot = (baseCa99 + rng.nextInt(-6, 8)).coerceIn(30, 99)
        val def = (baseCa99 + rng.nextInt(-6, 8)).coerceIn(30, 99)
        val stam = (baseCa99 + rng.nextInt(-4, 10)).coerceIn(40, 99)

        val scoutComment = "Identified via recruitment network within £${budget / 1_000_000.0}M allocation. Demonstrates high technical baseline and tactical adaptability."

        return buildScoutedResult(
            name = name,
            age = age,
            nationality = nationality,
            position = position,
            pace = pace,
            passing = pass,
            shooting = shoot,
            defending = def,
            stamina = stam,
            personalityName = "Ambitious",
            heightCm = rng.nextInt(172, 192),
            weightKg = rng.nextInt(66, 84),
            preferredFoot = if (rng.nextDouble() < 0.7) "Right" else "Left",
            scoutComment = scoutComment,
            budget = budget,
            isAi = false
        )
    }

    private fun buildScoutedResult(
        name: String,
        age: Int,
        nationality: String,
        position: Position,
        pace: Int,
        passing: Int,
        shooting: Int,
        defending: Int,
        stamina: Int,
        personalityName: String,
        heightCm: Int,
        weightKg: Int,
        preferredFoot: String,
        scoutComment: String,
        budget: Long,
        isAi: Boolean
    ): ScoutedGeminiPlayerResult {
        val uniqueId = "scout_ai_${UUID.randomUUID().toString().take(8)}"
        val ca99 = ((pace + passing + shooting + defending + stamina) / 5).coerceIn(30, 95)
        val headroom = ((24 - age).coerceAtLeast(0) * 3).coerceIn(5, 25)
        val pa99 = (ca99 + headroom).coerceIn(ca99, 99)

        val player = Player(
            id = uniqueId,
            name = name,
            age = age,
            position = position,
            pace = pace,
            passing = passing,
            shooting = shooting,
            defending = defending,
            stamina = stamina,
            morale = 80,
            nationality = nationality,
            currentAbility = ca99,
            potentialAbility = pa99,
            personality = Personality.entries.find { it.name.equals(personalityName, ignoreCase = true) } ?: Personality.AMBITIOUS,
            physical = PlayerPhysicalProfile(heightCm = heightCm, weightKg = weightKg, preferredFoot = preferredFoot),
            injury = PlayerInjury(),
            stats = PlayerCareerStats(),
            formRating = 7.1f,
            developmentHistory = emptyList(),
            contractExpiryYear = 2029
        )

        val ca225 = player.ca225
        val pa225 = player.pa225

        // Estimated potential range (exact PA hidden from user per Requirement 4)
        val estMin = (pa225 - 14).coerceIn(ca225, 220)
        val estMax = (pa225 + 14).coerceIn(estMin + 8, 225)

        val report = ScoutingReport(
            playerId = player.id,
            scoutedDate = "2026-08-15",
            estimatedCaMin = (ca225 - 8).coerceAtLeast(20),
            estimatedCaMax = (ca225 + 8).coerceIn(ca225, 225),
            estimatedPaMin = estMin,
            estimatedPaMax = estMax,
            grade = if (pa225 >= 180) ScoutingGrade.A_PLUS else if (pa225 >= 160) ScoutingGrade.A else ScoutingGrade.B,
            recommendation = if (pa225 >= 170) ScoutingRecommendation.SIGN_IMMEDIATELY else ScoutingRecommendation.HIGH_PRIORITY,
            formationSuitabilityScore = 88,
            formationSuitabilityDescription = "Fits modern tactical roles effectively",
            strengths = listOf("Agility", "Composure", "Pace"),
            weaknesses = listOf("Aerial Reach", "Defensive Positioning"),
            estimatedValue = (budget * 0.85).toLong().coerceAtLeast(250_000L),
            estimatedValueFormatted = "£${((budget * 0.85) / 1_000_000.0).let { "%.2f".format(it) }}M",
            scoutComment = scoutComment
        )

        return ScoutedGeminiPlayerResult(
            player = player,
            scoutingReport = report,
            estimatedTransferCost = (budget * 0.90).toLong(),
            scoutingSummary = "$name ($nationality, $age) • Est. Potential: $estMin–$estMax (CA: $ca225/225)",
            isAiGenerated = isAi
        )
    }
}
