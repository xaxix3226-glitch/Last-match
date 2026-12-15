package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * High-fidelity football pitch rendering with support for both:
 * 1. Traditional realistic turf Canvas (mowing bands, penalty areas, center circle, corner arcs, goal frames).
 * 2. Modern Tactical Grid overlay (5 vertical lanes: Left Flank, Left Half-Space, Central Corridor,
 *    Right Half-Space, Right Flank across Attacking, Midfield, Defensive, and Goalkeeper strata).
 */
@Composable
fun PitchTacticalCanvas(
    showTacticalGrid: Boolean = false,
    showTacticalLines: Boolean = true,
    playerCoordinates: List<Pair<Float, Float>> = emptyList(),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Lush Green Pitch Base Gradient
        val pitchGradient = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F3822), // Deep emerald top
                Color(0xFF134E2C), // Rich center grass
                Color(0xFF0B2E1B)  // Dark turf bottom
            )
        )
        drawRect(brush = pitchGradient)

        // 2. Alternating Mowing Bands (Lawn stripes)
        val bands = 8
        val bandHeight = h / bands
        for (i in 0 until bands) {
            if (i % 2 == 0) {
                drawRect(
                    color = Color.White.copy(alpha = 0.035f),
                    topLeft = Offset(0f, i * bandHeight),
                    size = Size(w, bandHeight)
                )
            }
        }

        // 3. Tactical Grid Mode Overlay (if enabled)
        if (showTacticalGrid) {
            val gridStroke = Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )
            val gridColor = Color(0xFF00DC82).copy(alpha = 0.22f)

            // 5 Vertical Channels: Left Flank (0-20%), Left Half-Space (20-40%),
            // Central Corridor (40-60%), Right Half-Space (60-80%), Right Flank (80-100%)
            val colFractions = listOf(0.20f, 0.40f, 0.60f, 0.80f)
            colFractions.forEach { frac ->
                drawLine(
                    color = gridColor,
                    start = Offset(w * frac, 0f),
                    end = Offset(w * frac, h),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            }

            // 4 Horizontal Strata: Attacking Third (0-30%), Midfield (30-65%),
            // Defensive Third (65-88%), Goalkeeper Zone (88-100%)
            val rowFractions = listOf(0.30f, 0.50f, 0.70f, 0.88f)
            rowFractions.forEach { frac ->
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h * frac),
                    end = Offset(w, h * frac),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            }

            // Subtle highlight on Half-Spaces (modern tactical coaching zones)
            drawRect(
                color = Color(0xFF00DC82).copy(alpha = 0.04f),
                topLeft = Offset(w * 0.20f, 0f),
                size = Size(w * 0.20f, h)
            )
            drawRect(
                color = Color(0xFF00DC82).copy(alpha = 0.04f),
                topLeft = Offset(w * 0.60f, 0f),
                size = Size(w * 0.20f, h)
            )
        }

        // 4. Pitch Markings (White lines)
        val lineStroke = Stroke(width = 2.dp.toPx())
        val thinStroke = Stroke(width = 1.5.dp.toPx())
        val pitchLineColor = Color.White.copy(alpha = 0.45f)

        // Outer Boundary
        drawRect(
            color = pitchLineColor,
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
            style = lineStroke
        )

        // Halfway Line
        drawLine(
            color = pitchLineColor,
            start = Offset(0f, h * 0.5f),
            end = Offset(w, h * 0.5f),
            strokeWidth = 2.dp.toPx()
        )

        // Center Circle & Center Spot
        val centerPoint = Offset(w * 0.5f, h * 0.5f)
        drawCircle(
            color = pitchLineColor,
            radius = w * 0.17f,
            center = centerPoint,
            style = lineStroke
        )
        drawCircle(
            color = pitchLineColor,
            radius = 3.5.dp.toPx(),
            center = centerPoint
        )

        // Attacking Penalty Area (Top)
        val penaltyWidth = w * 0.62f
        val penaltyHeight = h * 0.18f
        val penaltyLeft = (w - penaltyWidth) * 0.5f
        drawRect(
            color = pitchLineColor,
            topLeft = Offset(penaltyLeft, 0f),
            size = Size(penaltyWidth, penaltyHeight),
            style = lineStroke
        )

        // Attacking 6-yard Box (Top)
        val sixYardWidth = w * 0.32f
        val sixYardHeight = h * 0.07f
        val sixYardLeft = (w - sixYardWidth) * 0.5f
        drawRect(
            color = pitchLineColor,
            topLeft = Offset(sixYardLeft, 0f),
            size = Size(sixYardWidth, sixYardHeight),
            style = thinStroke
        )

        // Attacking Penalty Spot & Arc (D)
        val topPenaltySpot = Offset(w * 0.5f, h * 0.125f)
        drawCircle(
            color = pitchLineColor,
            radius = 3.dp.toPx(),
            center = topPenaltySpot
        )
        // Top Penalty Arc (D-box arc curving down into the pitch)
        val topArcPath = Path().apply {
            val arcRadius = w * 0.14f
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    center = topPenaltySpot,
                    radius = arcRadius
                ),
                startAngleDegrees = 30f,
                sweepAngleDegrees = 120f,
                forceMoveTo = true
            )
        }
        drawPath(topArcPath, color = pitchLineColor, style = thinStroke)

        // Defending Penalty Area (Bottom)
        val defPenaltyTop = h - penaltyHeight
        drawRect(
            color = pitchLineColor,
            topLeft = Offset(penaltyLeft, defPenaltyTop),
            size = Size(penaltyWidth, penaltyHeight),
            style = lineStroke
        )

        // Defending 6-yard Box (Bottom)
        val defSixYardTop = h - sixYardHeight
        drawRect(
            color = pitchLineColor,
            topLeft = Offset(sixYardLeft, defSixYardTop),
            size = Size(sixYardWidth, sixYardHeight),
            style = thinStroke
        )

        // Defending Penalty Spot & Arc (D)
        val bottomPenaltySpot = Offset(w * 0.5f, h - (h * 0.125f))
        drawCircle(
            color = pitchLineColor,
            radius = 3.dp.toPx(),
            center = bottomPenaltySpot
        )
        // Bottom Penalty Arc (D-box arc curving up into the pitch)
        val bottomArcPath = Path().apply {
            val arcRadius = w * 0.14f
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    center = bottomPenaltySpot,
                    radius = arcRadius
                ),
                startAngleDegrees = 210f,
                sweepAngleDegrees = 120f,
                forceMoveTo = true
            )
        }
        drawPath(bottomArcPath, color = pitchLineColor, style = thinStroke)

        // Corner Arcs (All 4 corners)
        val cornerRadius = 14.dp.toPx()
        // Top-Left
        drawArc(
            color = pitchLineColor,
            startAngle = 0f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(-cornerRadius, -cornerRadius),
            size = Size(cornerRadius * 2, cornerRadius * 2),
            style = thinStroke
        )
        // Top-Right
        drawArc(
            color = pitchLineColor,
            startAngle = 90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w - cornerRadius, -cornerRadius),
            size = Size(cornerRadius * 2, cornerRadius * 2),
            style = thinStroke
        )
        // Bottom-Left
        drawArc(
            color = pitchLineColor,
            startAngle = 270f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(-cornerRadius, h - cornerRadius),
            size = Size(cornerRadius * 2, cornerRadius * 2),
            style = thinStroke
        )
        // Bottom-Right
        drawArc(
            color = pitchLineColor,
            startAngle = 180f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w - cornerRadius, h - cornerRadius),
            size = Size(cornerRadius * 2, cornerRadius * 2),
            style = thinStroke
        )

        // Goal Nets (Subtle mesh outside pitch lines)
        val goalWidth = w * 0.22f
        val goalLeft = (w - goalWidth) * 0.5f
        val goalDepth = 6.dp.toPx()
        // Top Goal Net
        drawRect(
            color = Color.White.copy(alpha = 0.15f),
            topLeft = Offset(goalLeft, 0f),
            size = Size(goalWidth, goalDepth),
            style = thinStroke
        )
        // Bottom Goal Net
        drawRect(
            color = Color.White.copy(alpha = 0.15f),
            topLeft = Offset(goalLeft, h - goalDepth),
            size = Size(goalWidth, goalDepth),
            style = thinStroke
        )

        // 5. Tactical Shape Connection Lines (Team Unit Compactness)
        if (showTacticalLines && playerCoordinates.size == 11) {
            val tacticalStroke = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
            val tacticalLineColor = Color(0xFF6EE7B7).copy(alpha = 0.28f)

            // Group players into strata by Y position (Defenders > 0.65, Midfield 0.35-0.65, Attackers < 0.35)
            val outfield = playerCoordinates.drop(1) // exclude GK
            val defenders = outfield.filter { it.second >= 0.62f }.sortedBy { it.first }
            val midfielders = outfield.filter { it.second in 0.32f..0.62f }.sortedBy { it.first }
            val attackers = outfield.filter { it.second < 0.32f }.sortedBy { it.first }

            // Connect defensive line
            for (j in 0 until defenders.size - 1) {
                drawLine(
                    color = tacticalLineColor,
                    start = Offset(w * defenders[j].first, h * defenders[j].second),
                    end = Offset(w * defenders[j + 1].first, h * defenders[j + 1].second),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
            }

            // Connect midfield line
            for (j in 0 until midfielders.size - 1) {
                drawLine(
                    color = tacticalLineColor,
                    start = Offset(w * midfielders[j].first, h * midfielders[j].second),
                    end = Offset(w * midfielders[j + 1].first, h * midfielders[j + 1].second),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
            }

            // Connect attacking line
            for (j in 0 until attackers.size - 1) {
                drawLine(
                    color = tacticalLineColor,
                    start = Offset(w * attackers[j].first, h * attackers[j].second),
                    end = Offset(w * attackers[j + 1].first, h * attackers[j + 1].second),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
            }
        }
    }
}
