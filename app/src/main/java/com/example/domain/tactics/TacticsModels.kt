package com.example.domain.tactics

import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.match.PlayerMatchAttributes
import kotlin.math.roundToInt

enum class PlayerRole(
    val roleName: String,
    val category: PositionCategory,
    val description: String,
    val primaryAttributes: List<String>
) {
    // Goalkeepers
    GOALKEEPER("Goalkeeper", PositionCategory.GOALKEEPER, "Focuses on shot stopping, positioning, and safe distribution", listOf("Reflexes", "Positioning", "Handling", "One-on-Ones", "Aerial Ability")),
    SWEEPER_KEEPER("Sweeper Keeper", PositionCategory.GOALKEEPER, "Aggressively sweeps through balls and acts as an auxiliary playmaker", listOf("Reflexes", "One-on-Ones", "Distribution", "Pace", "Decisions")),

    // Defenders
    CENTRE_BACK("Centre-Back", PositionCategory.DEFENDER, "Disciplined defensive anchor focused on winning duels and clearances", listOf("Tackling", "Strength", "Positioning", "Concentration", "Jumping Reach")),
    BALL_PLAYING_DEFENDER("Ball-Playing Defender", PositionCategory.DEFENDER, "Comfortable stepping out of defence to initiate attacks with progressive passes", listOf("Tackling", "Passing", "Composure", "Technique", "Decisions")),
    FULL_BACK("Full-Back", PositionCategory.DEFENDER, "Balances defensive stability with supplementary wide overlapping support", listOf("Pace", "Tackling", "Stamina", "Positioning", "Work Rate")),
    WING_BACK("Wing-Back", PositionCategory.DEFENDER, "High-energy wide runner dominating the flank with crosses and recoveries", listOf("Pace", "Dribbling", "Passing", "Stamina", "Work Rate")),

    // Midfielders
    BALL_WINNING_MIDFIELDER("Ball-Winning Midfielder", PositionCategory.MIDFIELDER, "Relentlessly breaks up opposition play with tackles, interceptions and pressing", listOf("Tackling", "Stamina", "Work Rate", "Strength", "Decisions")),
    PLAYMAKER("Playmaker", PositionCategory.MIDFIELDER, "Tactical mastermind orchestrating tempo with vision, passes and composure", listOf("Passing", "Vision", "First Touch", "Decisions", "Composure")),
    BOX_TO_BOX_MIDFIELDER("Box-to-Box Midfielder", PositionCategory.MIDFIELDER, "Dynamic all-action midfielder supporting both defensive transitions and attacks", listOf("Stamina", "Work Rate", "Passing", "Tackling", "Finishing")),
    WINGER("Winger", PositionCategory.MIDFIELDER, "Hugs the touchline, beats full-backs with pace and delivers quality crosses", listOf("Pace", "Dribbling", "Passing", "First Touch", "Acceleration")),
    INSIDE_FORWARD("Inside Forward", PositionCategory.MIDFIELDER, "Cuts inside from wide areas onto their stronger foot to shoot and create", listOf("Pace", "Dribbling", "Finishing", "First Touch", "Composure")),

    // Forwards
    ADVANCED_FORWARD("Advanced Forward", PositionCategory.FORWARD, "Spearheads attacks by running channels, pressing backlines and finishing clinically", listOf("Finishing", "Pace", "Composure", "First Touch", "Decisions")),
    TARGET_FORWARD("Target Forward", PositionCategory.FORWARD, "Physical focal point winning aerial duels and holding up play for runners", listOf("Strength", "Jumping Reach", "Decisions", "First Touch", "Finishing")),
    POACHER("Poacher", PositionCategory.FORWARD, "Instinctive predator living on the shoulder of the last defender to convert chances", listOf("Finishing", "Composure", "Acceleration", "Decisions", "First Touch"));

    companion object {
        fun fromRoleString(name: String, position: Position): PlayerRole {
            return entries.firstOrNull { it.roleName.equals(name, ignoreCase = true) || it.name.equals(name, ignoreCase = true) }
                ?: defaultForPosition(position)
        }

        fun defaultForPosition(position: Position): PlayerRole {
            return when (position) {
                Position.GK -> GOALKEEPER
                Position.CB -> CENTRE_BACK
                Position.LB, Position.RB -> FULL_BACK
                Position.DM -> BALL_WINNING_MIDFIELDER
                Position.CM -> PLAYMAKER
                Position.AM -> PLAYMAKER
                Position.LW, Position.RW -> WINGER
                Position.ST -> ADVANCED_FORWARD
            }
        }

        fun rolesForPosition(position: Position): List<PlayerRole> {
            return when (position.category) {
                PositionCategory.GOALKEEPER -> listOf(GOALKEEPER, SWEEPER_KEEPER)
                PositionCategory.DEFENDER -> listOf(CENTRE_BACK, BALL_PLAYING_DEFENDER, FULL_BACK, WING_BACK)
                PositionCategory.MIDFIELDER -> listOf(PLAYMAKER, BALL_WINNING_MIDFIELDER, BOX_TO_BOX_MIDFIELDER, WINGER, INSIDE_FORWARD)
                PositionCategory.FORWARD -> listOf(ADVANCED_FORWARD, TARGET_FORWARD, POACHER, INSIDE_FORWARD)
            }
        }
    }
}

data class RoleSuitabilityResult(
    val role: PlayerRole,
    val suitabilityPercentage: Int, // 0 - 100
    val ratingStars: Float,          // 1.0 - 5.0
    val suitabilityLabel: String,    // "Natural", "Accomplished", "Competent", "Unconvincing"
    val performanceMultiplier: Double, // 0.92 to 1.08 (performance influence, not replacement of CA)
    val keyAttributesBreakdown: Map<String, Double> // Attribute name -> 0-20 score
)

object RoleSuitabilityCalculator {

    /**
     * Calculates the role-specific suitability using the player's 0-20 attributes and position weights.
     * Evaluates role suitability as a performance influence (multiplier between 0.92 and 1.08),
     * preserving raw player CA on the 0-225 scale.
     */
    fun calculateSuitability(player: Player, role: PlayerRole): RoleSuitabilityResult {
        val attrs = PlayerMatchAttributes.from(player)
        val breakdown = mutableMapOf<String, Double>()

        val rawScore = when (role) {
            PlayerRole.GOALKEEPER -> {
                breakdown["Reflexes"] = attrs.reflexes20
                breakdown["Positioning"] = attrs.positioning20
                breakdown["Handling"] = attrs.handling20
                breakdown["One-on-Ones"] = attrs.oneOnOnes20
                breakdown["Aerial Ability"] = attrs.aerialAbility20
                (0.28 * attrs.reflexes20 + 0.24 * attrs.positioning20 + 0.20 * attrs.handling20 +
                        0.16 * attrs.oneOnOnes20 + 0.12 * attrs.aerialAbility20) / 20.0
            }
            PlayerRole.SWEEPER_KEEPER -> {
                breakdown["Reflexes"] = attrs.reflexes20
                breakdown["One-on-Ones"] = attrs.oneOnOnes20
                breakdown["Distribution"] = attrs.distribution20
                breakdown["Pace"] = attrs.pace20
                breakdown["Decisions"] = attrs.decisions20
                (0.25 * attrs.reflexes20 + 0.25 * attrs.oneOnOnes20 + 0.22 * attrs.distribution20 +
                        0.14 * attrs.pace20 + 0.14 * attrs.decisions20) / 20.0
            }
            PlayerRole.CENTRE_BACK -> {
                breakdown["Tackling"] = attrs.tackling20
                breakdown["Strength"] = attrs.strength20
                breakdown["Positioning"] = attrs.positioning20
                breakdown["Concentration"] = attrs.concentration20
                breakdown["Jumping Reach"] = attrs.jumpingReach20
                (0.28 * attrs.tackling20 + 0.24 * attrs.strength20 + 0.20 * attrs.positioning20 +
                        0.16 * attrs.concentration20 + 0.12 * attrs.jumpingReach20) / 20.0
            }
            PlayerRole.BALL_PLAYING_DEFENDER -> {
                breakdown["Tackling"] = attrs.tackling20
                breakdown["Passing"] = attrs.passing20
                breakdown["Composure"] = attrs.composure20
                breakdown["Technique"] = attrs.technique20
                breakdown["Decisions"] = attrs.decisions20
                (0.26 * attrs.tackling20 + 0.24 * attrs.passing20 + 0.20 * attrs.composure20 +
                        0.15 * attrs.technique20 + 0.15 * attrs.decisions20) / 20.0
            }
            PlayerRole.FULL_BACK -> {
                breakdown["Pace"] = attrs.pace20
                breakdown["Tackling"] = attrs.tackling20
                breakdown["Stamina"] = attrs.stamina20
                breakdown["Positioning"] = attrs.positioning20
                breakdown["Work Rate"] = attrs.workRate20
                (0.25 * attrs.pace20 + 0.22 * attrs.tackling20 + 0.20 * attrs.stamina20 +
                        0.18 * attrs.positioning20 + 0.15 * attrs.workRate20) / 20.0
            }
            PlayerRole.WING_BACK -> {
                breakdown["Pace"] = attrs.pace20
                breakdown["Dribbling"] = attrs.dribbling20
                breakdown["Passing"] = attrs.passing20
                breakdown["Stamina"] = attrs.stamina20
                breakdown["Work Rate"] = attrs.workRate20
                (0.25 * attrs.pace20 + 0.22 * attrs.stamina20 + 0.20 * attrs.dribbling20 +
                        0.18 * attrs.passing20 + 0.15 * attrs.workRate20) / 20.0
            }
            PlayerRole.BALL_WINNING_MIDFIELDER -> {
                breakdown["Tackling"] = attrs.tackling20
                breakdown["Stamina"] = attrs.stamina20
                breakdown["Work Rate"] = attrs.workRate20
                breakdown["Strength"] = attrs.strength20
                breakdown["Decisions"] = attrs.decisions20
                (0.28 * attrs.tackling20 + 0.22 * attrs.stamina20 + 0.20 * attrs.workRate20 +
                        0.15 * attrs.strength20 + 0.15 * attrs.decisions20) / 20.0
            }
            PlayerRole.PLAYMAKER -> {
                breakdown["Passing"] = attrs.passing20
                breakdown["Vision"] = attrs.vision20
                breakdown["First Touch"] = attrs.firstTouch20
                breakdown["Decisions"] = attrs.decisions20
                breakdown["Composure"] = attrs.composure20
                (0.28 * attrs.passing20 + 0.24 * attrs.vision20 + 0.18 * attrs.firstTouch20 +
                        0.16 * attrs.decisions20 + 0.14 * attrs.composure20) / 20.0
            }
            PlayerRole.BOX_TO_BOX_MIDFIELDER -> {
                breakdown["Stamina"] = attrs.stamina20
                breakdown["Work Rate"] = attrs.workRate20
                breakdown["Passing"] = attrs.passing20
                breakdown["Tackling"] = attrs.tackling20
                breakdown["Finishing"] = attrs.finishing20
                (0.25 * attrs.stamina20 + 0.22 * attrs.workRate20 + 0.20 * attrs.passing20 +
                        0.18 * attrs.tackling20 + 0.15 * attrs.finishing20) / 20.0
            }
            PlayerRole.WINGER -> {
                breakdown["Pace"] = attrs.pace20
                breakdown["Dribbling"] = attrs.dribbling20
                breakdown["Passing"] = attrs.passing20
                breakdown["First Touch"] = attrs.firstTouch20
                breakdown["Acceleration"] = attrs.acceleration20
                (0.26 * attrs.pace20 + 0.22 * attrs.dribbling20 + 0.20 * attrs.acceleration20 +
                        0.18 * attrs.passing20 + 0.14 * attrs.firstTouch20) / 20.0
            }
            PlayerRole.INSIDE_FORWARD -> {
                breakdown["Pace"] = attrs.pace20
                breakdown["Dribbling"] = attrs.dribbling20
                breakdown["Finishing"] = attrs.finishing20
                breakdown["First Touch"] = attrs.firstTouch20
                breakdown["Composure"] = attrs.composure20
                (0.25 * attrs.pace20 + 0.22 * attrs.dribbling20 + 0.22 * attrs.finishing20 +
                        0.16 * attrs.firstTouch20 + 0.15 * attrs.composure20) / 20.0
            }
            PlayerRole.ADVANCED_FORWARD -> {
                breakdown["Finishing"] = attrs.finishing20
                breakdown["Pace"] = attrs.pace20
                breakdown["Composure"] = attrs.composure20
                breakdown["First Touch"] = attrs.firstTouch20
                breakdown["Decisions"] = attrs.decisions20
                (0.28 * attrs.finishing20 + 0.22 * attrs.pace20 + 0.18 * attrs.composure20 +
                        0.16 * attrs.firstTouch20 + 0.16 * attrs.decisions20) / 20.0
            }
            PlayerRole.TARGET_FORWARD -> {
                breakdown["Strength"] = attrs.strength20
                breakdown["Jumping Reach"] = attrs.jumpingReach20
                breakdown["Decisions"] = attrs.decisions20
                breakdown["First Touch"] = attrs.firstTouch20
                breakdown["Finishing"] = attrs.finishing20
                (0.28 * attrs.strength20 + 0.24 * attrs.jumpingReach20 + 0.18 * attrs.finishing20 +
                        0.16 * attrs.firstTouch20 + 0.14 * attrs.decisions20) / 20.0
            }
            PlayerRole.POACHER -> {
                breakdown["Finishing"] = attrs.finishing20
                breakdown["Composure"] = attrs.composure20
                breakdown["Acceleration"] = attrs.acceleration20
                breakdown["Decisions"] = attrs.decisions20
                breakdown["First Touch"] = attrs.firstTouch20
                (0.32 * attrs.finishing20 + 0.22 * attrs.composure20 + 0.18 * attrs.acceleration20 +
                        0.16 * attrs.decisions20 + 0.12 * attrs.firstTouch20) / 20.0
            }
        }

        // Positional alignment penalty if playing out of category
        val categoryAlignmentPenalty = if (player.position.category == role.category) 0.0 else -0.15
        val adjustedScore = (rawScore + categoryAlignmentPenalty).coerceIn(0.20, 1.0)

        val percentage = (adjustedScore * 100).roundToInt().coerceIn(1, 100)
        val stars = ((adjustedScore * 5.0f * 2).roundToInt() / 2f).coerceIn(1.0f, 5.0f)

        val label = when {
            percentage >= 78 -> "Natural"
            percentage >= 65 -> "Accomplished"
            percentage >= 50 -> "Competent"
            else -> "Unconvincing"
        }

        // Bounded performance multiplier: strictly between 0.92 and 1.08
        val multiplier = 0.92 + (adjustedScore * 0.16)

        return RoleSuitabilityResult(
            role = role,
            suitabilityPercentage = percentage,
            ratingStars = stars,
            suitabilityLabel = label,
            performanceMultiplier = multiplier,
            keyAttributesBreakdown = breakdown
        )
    }

    /**
     * Maps player's CA/PA to the 0-225 scale.
     */
    fun toScale225(ability99: Int): Int {
        return (ability99 * 2.25f).roundToInt().coerceIn(1, 225)
    }
}

data class TeamTactics(
    // In Possession
    val passingStyle: String = "Mixed",           // "Short", "Mixed", "Direct", "Long Ball"
    val tempo: String = "Standard",               // "Lower", "Standard", "Higher"
    val width: String = "Standard",               // "Narrow", "Standard", "Wide"
    val buildUpApproach: String = "Balanced",     // "Play Out From Back", "Balanced", "Direct To Target"
    val chanceCreation: String = "Work into Box", // "Work into Box", "Shoot on Sight", "Cross Early"
    val progressionThroughMidfield: String = "Focus Down Flanks", // "Work Through Middle", "Focus Down Flanks", "Overlap Wings"
    val crossingApproach: String = "Whipped Crosses", // "Whipped Crosses", "Floated Crosses", "Low Crosses"
    val attackingTransitions: String = "Direct Counter", // "Direct Counter", "Controlled Progression"

    // Out of Possession
    val pressingIntensity: String = "Standard",   // "Low Block", "Mid Block", "High Press", "Gegenpress"
    val defensiveLine: String = "Standard",       // "Deep", "Standard", "High Line"
    val defensiveWidth: String = "Standard",       // "Narrow", "Standard", "Wide"
    val tacklingIntensity: String = "Normal",     // "Cautious", "Normal", "Aggressive"
    val pressingTriggers: String = "Trigger on Poor Touch", // "Trigger on Poor Touch", "Trigger on Wide Passes", "Always Press"
    val defensiveBlock: String = "Mid Block",     // "Low Block", "Mid Block", "High Block"
    val markingInstructions: String = "Zonal",    // "Zonal", "Man Marking", "Tight on Playmaker"
    val offsideTrap: Boolean = true,

    // Transitions
    val counterAttack: Boolean = true,
    val counterPressing: Boolean = true,
    val possessionLossReaction: String = "Counter-Press", // "Counter-Press", "Regroup"
    val goalkeeperDistribution: String = "Roll Out", // "Roll Out", "Short Kick", "Long Kick"

    // Set Pieces
    val cornerTakerId: String? = null,
    val freeKickTakerId: String? = null,
    val penaltyTakerId: String? = null,
    val attackingSetPieceRoutine: String = "Near Post Attack", // "Near Post Attack", "Far Post Header", "Crowd Box"
    val defensiveSetPieceRoutine: String = "Zonal Marking"     // "Zonal Marking", "Man-to-Man", "Mixed Routine"
)
