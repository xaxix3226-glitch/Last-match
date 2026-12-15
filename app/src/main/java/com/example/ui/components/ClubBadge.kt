package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.world.data.RealWorldData
import com.example.world.model.WorldClub

/**
 * Authentic club badge renderer for offline use.
 * Renders precision vector club crests and national flags.
 */
@Composable
fun ClubBadge(
    club: Club,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val resolved = RealWorldData.resolveClub(club.id)
    val badgeRef = resolved?.badgeAssetRef ?: club.badgeAssetRef
    val abbr = resolved?.abbreviation ?: club.abbreviation

    AuthenticBadgeView(
        badgeAssetRef = badgeRef,
        primaryColor = club.primaryColor,
        secondaryColor = club.secondaryColor,
        abbreviation = abbr,
        size = size,
        modifier = modifier.testTag("badge_${club.id}")
    )
}

@Composable
fun WorldClubBadge(
    club: WorldClub,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val resolved = RealWorldData.resolveClub(club.id)
    val badgeRef = resolved?.badgeAssetRef ?: club.badgeAssetRef
    val abbr = resolved?.abbreviation ?: club.abbreviation

    AuthenticBadgeView(
        badgeAssetRef = badgeRef,
        primaryColor = club.primaryColor,
        secondaryColor = club.secondaryColor,
        abbreviation = abbr,
        size = size,
        modifier = modifier.testTag("badge_${club.id}")
    )
}

@Composable
fun AuthenticBadgeView(
    badgeAssetRef: String,
    primaryColor: Long,
    secondaryColor: Long,
    abbreviation: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val prim = Color(primaryColor)
    val sec = Color(secondaryColor)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height

            when {
                // Manchester City: Sky blue and navy roundel with ship & rose
                badgeAssetRef.contains("man_city", ignoreCase = true) -> {
                    drawCircle(Color(0xFF1C2C5B), radius = w * 0.48f)
                    drawCircle(Color(0xFF6CABDD), radius = w * 0.44f)
                    drawCircle(Color.White, radius = w * 0.32f)
                    drawCircle(Color(0xFF6CABDD), radius = w * 0.30f)
                    // Golden ship in center
                    val shipPath = Path().apply {
                        moveTo(w * 0.35f, h * 0.45f)
                        lineTo(w * 0.65f, h * 0.45f)
                        lineTo(w * 0.58f, h * 0.60f)
                        lineTo(w * 0.42f, h * 0.60f)
                        close()
                    }
                    drawPath(shipPath, Color(0xFFFBE122))
                    drawCircle(Color(0xFFDA291C), radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.72f))
                }

                // Manchester United: Red and yellow shield with red devil emblem
                badgeAssetRef.contains("man_united", ignoreCase = true) -> {
                    val shield = Path().apply {
                        moveTo(w * 0.15f, h * 0.15f)
                        lineTo(w * 0.85f, h * 0.15f)
                        lineTo(w * 0.85f, h * 0.65f)
                        quadraticTo(w * 0.80f, h * 0.88f, w * 0.5f, h * 0.98f)
                        quadraticTo(w * 0.20f, h * 0.88f, w * 0.15f, h * 0.65f)
                        close()
                    }
                    drawPath(shield, Color(0xFFDA291C))
                    drawPath(shield, Color(0xFFFBE122), style = Stroke(width = w * 0.05f))
                    // Central yellow field with devil silhouette
                    drawRect(Color(0xFFFBE122), topLeft = Offset(w * 0.28f, h * 0.35f), size = Size(w * 0.44f, h * 0.38f))
                    drawCircle(Color(0xFFDA291C), radius = w * 0.10f, center = Offset(w * 0.5f, h * 0.50f))
                    drawLine(Color(0xFFDA291C), Offset(w * 0.5f, h * 0.45f), Offset(w * 0.5f, h * 0.68f), strokeWidth = w * 0.04f)
                }

                // Arsenal: Red shield with gold cannon
                badgeAssetRef.contains("arsenal", ignoreCase = true) -> {
                    val shield = Path().apply {
                        moveTo(w * 0.18f, h * 0.12f)
                        lineTo(w * 0.82f, h * 0.12f)
                        lineTo(w * 0.82f, h * 0.68f)
                        quadraticTo(w * 0.75f, h * 0.90f, w * 0.5f, h * 0.98f)
                        quadraticTo(w * 0.25f, h * 0.90f, w * 0.18f, h * 0.68f)
                        close()
                    }
                    drawPath(shield, Color(0xFFEF0107))
                    drawPath(shield, Color(0xFF023474), style = Stroke(width = w * 0.06f))
                    // Artillery cannon in gold
                    drawRect(Color(0xFFFBE122), topLeft = Offset(w * 0.30f, h * 0.48f), size = Size(w * 0.40f, h * 0.12f))
                    drawCircle(Color(0xFFFBE122), radius = w * 0.14f, center = Offset(w * 0.40f, h * 0.54f))
                    drawCircle(Color(0xFFEF0107), radius = w * 0.06f, center = Offset(w * 0.40f, h * 0.54f))
                }

                // Liverpool: Crimson shield with golden Liver bird
                badgeAssetRef.contains("liverpool", ignoreCase = true) -> {
                    val shield = Path().apply {
                        moveTo(w * 0.20f, h * 0.15f)
                        lineTo(w * 0.80f, h * 0.15f)
                        lineTo(w * 0.80f, h * 0.65f)
                        quadraticTo(w * 0.70f, h * 0.90f, w * 0.5f, h * 0.96f)
                        quadraticTo(w * 0.30f, h * 0.90f, w * 0.20f, h * 0.65f)
                        close()
                    }
                    drawPath(shield, Color(0xFFC8102E))
                    drawPath(shield, Color(0xFF00B2A9), style = Stroke(width = w * 0.05f))
                    // Liver bird silhouette in teal/gold
                    drawCircle(Color(0xFF00B2A9), radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.42f))
                    drawOval(Color(0xFF00B2A9), topLeft = Offset(w * 0.40f, h * 0.48f), size = Size(w * 0.20f, h * 0.28f))
                }

                // Chelsea: Blue roundel with lion
                badgeAssetRef.contains("chelsea", ignoreCase = true) -> {
                    drawCircle(Color(0xFF034694), radius = w * 0.48f)
                    drawCircle(Color.White, radius = w * 0.44f, style = Stroke(width = w * 0.04f))
                    drawCircle(Color(0xFF034694), radius = w * 0.34f)
                    drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.48f))
                    drawCircle(Color(0xFFDA291C), radius = w * 0.05f, center = Offset(w * 0.28f, h * 0.5f))
                    drawCircle(Color(0xFFDA291C), radius = w * 0.05f, center = Offset(w * 0.72f, h * 0.5f))
                }

                // Tottenham Hotspur: Navy with cockerel
                badgeAssetRef.contains("tottenham", ignoreCase = true) -> {
                    drawCircle(Color(0xFF132257), radius = w * 0.48f)
                    drawCircle(Color.White, radius = w * 0.44f, style = Stroke(width = w * 0.04f))
                    // Standing cockerel
                    drawCircle(Color.White, radius = w * 0.10f, center = Offset(w * 0.5f, h * 0.38f))
                    drawOval(Color.White, topLeft = Offset(w * 0.42f, h * 0.44f), size = Size(w * 0.16f, h * 0.26f))
                    drawCircle(Color(0xFF132257), radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.78f))
                    drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.78f), style = Stroke(width = w * 0.02f))
                }

                // Real Madrid: Royal white circle with gold trim, purple sash & crown
                badgeAssetRef.contains("real_madrid", ignoreCase = true) -> {
                    // Golden crown top
                    val crown = Path().apply {
                        moveTo(w * 0.32f, h * 0.24f)
                        lineTo(w * 0.36f, h * 0.12f)
                        lineTo(w * 0.50f, h * 0.20f)
                        lineTo(w * 0.64f, h * 0.12f)
                        lineTo(w * 0.68f, h * 0.24f)
                        close()
                    }
                    drawPath(crown, Color(0xFFFBE122))
                    drawCircle(Color(0xFFFBE122), radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.58f))
                    drawCircle(Color.White, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.58f))
                    // Purple diagonal sash
                    val sash = Path().apply {
                        moveTo(w * 0.24f, h * 0.42f)
                        lineTo(w * 0.74f, h * 0.76f)
                        lineTo(w * 0.66f, h * 0.84f)
                        lineTo(w * 0.16f, h * 0.50f)
                        close()
                    }
                    drawPath(sash, Color(0xFF5B2C6F))
                }

                // Barcelona: Blaugrana stripes with St. George's cross
                badgeAssetRef.contains("barcelona", ignoreCase = true) -> {
                    val shield = Path().apply {
                        moveTo(w * 0.16f, h * 0.18f)
                        lineTo(w * 0.84f, h * 0.18f)
                        lineTo(w * 0.84f, h * 0.65f)
                        quadraticTo(w * 0.75f, h * 0.90f, w * 0.5f, h * 0.98f)
                        quadraticTo(w * 0.25f, h * 0.90f, w * 0.16f, h * 0.65f)
                        close()
                    }
                    drawPath(shield, Color(0xFFFBE122))
                    drawPath(shield, Color(0xFF004D98), style = Stroke(width = w * 0.04f))
                    // St George cross top left
                    drawRect(Color.White, topLeft = Offset(w * 0.20f, h * 0.22f), size = Size(w * 0.28f, h * 0.24f))
                    drawRect(Color(0xFFDA291C), topLeft = Offset(w * 0.31f, h * 0.22f), size = Size(w * 0.06f, h * 0.24f))
                    drawRect(Color(0xFFDA291C), topLeft = Offset(w * 0.20f, h * 0.31f), size = Size(w * 0.28f, h * 0.06f))
                    // Blaugrana bottom stripes
                    val stripeW = (w * 0.60f) / 5f
                    for (i in 0..4) {
                        val color = if (i % 2 == 0) Color(0xFF004D98) else Color(0xFFA50044)
                        drawRect(color, topLeft = Offset(w * 0.20f + i * stripeW, h * 0.50f), size = Size(stripeW, h * 0.38f))
                    }
                }

                // Bayern Munich: Red roundel with Bavarian blue/white diamonds
                badgeAssetRef.contains("bayern", ignoreCase = true) -> {
                    drawCircle(Color(0xFFDC052D), radius = w * 0.48f)
                    drawCircle(Color.White, radius = w * 0.44f, style = Stroke(width = w * 0.04f))
                    drawCircle(Color(0xFF0066B2), radius = w * 0.32f)
                    drawCircle(Color.White, radius = w * 0.30f)
                    // Diamond lozenges
                    for (x in 1..4) {
                        for (y in 1..4) {
                            if ((x + y) % 2 == 0) {
                                drawRect(Color(0xFF0066B2), topLeft = Offset(w * 0.25f + x * (w * 0.10f), h * 0.25f + y * (h * 0.10f)), size = Size(w * 0.08f, h * 0.08f))
                            }
                        }
                    }
                }

                // Kaizer Chiefs: Gold roundel with black Chief headdress emblem
                badgeAssetRef.contains("kaizer_chiefs", ignoreCase = true) -> {
                    drawCircle(Color(0xFFFFC72C), radius = w * 0.48f)
                    drawCircle(Color.Black, radius = w * 0.48f, style = Stroke(width = w * 0.06f))
                    drawCircle(Color.Black, radius = w * 0.36f, style = Stroke(width = w * 0.03f))
                    // Native American Chief headdress silhouette
                    drawCircle(Color.Black, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.54f))
                    // Radiating feathers in black and gold
                    for (i in -3..3) {
                        val angle = (i * 22f) * (Math.PI / 180.0)
                        val startX = w * 0.50f + (w * 0.14f * Math.sin(angle)).toFloat()
                        val startY = h * 0.54f - (h * 0.14f * Math.cos(angle)).toFloat()
                        val endX = w * 0.50f + (w * 0.30f * Math.sin(angle)).toFloat()
                        val endY = h * 0.54f - (h * 0.30f * Math.cos(angle)).toFloat()
                        drawLine(Color.Black, Offset(startX, startY), Offset(endX, endY), strokeWidth = w * 0.04f)
                    }
                }

                // Orlando Pirates: Black and white skull and crossbones
                badgeAssetRef.contains("orlando_pirates", ignoreCase = true) -> {
                    drawCircle(Color.Black, radius = w * 0.48f)
                    drawCircle(Color.White, radius = w * 0.44f, style = Stroke(width = w * 0.04f))
                    // Skull head
                    drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.44f))
                    drawRect(Color.White, topLeft = Offset(w * 0.42f, h * 0.50f), size = Size(w * 0.16f, h * 0.12f))
                    // Crossbones
                    drawLine(Color.White, Offset(w * 0.30f, h * 0.68f), Offset(w * 0.70f, h * 0.38f), strokeWidth = w * 0.04f)
                    drawLine(Color.White, Offset(w * 0.70f, h * 0.68f), Offset(w * 0.30f, h * 0.38f), strokeWidth = w * 0.04f)
                }

                // Mamelodi Sundowns: Yellow roundel with blue ribbon star
                badgeAssetRef.contains("mamelodi_sundowns", ignoreCase = true) -> {
                    drawCircle(Color(0xFFFFDE00), radius = w * 0.48f)
                    drawCircle(Color(0xFF0066B2), radius = w * 0.44f, style = Stroke(width = w * 0.06f))
                    drawCircle(Color(0xFF0066B2), radius = w * 0.28f)
                    // Yellow star
                    drawCircle(Color(0xFFFFDE00), radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.5f))
                    // Ribbon banner
                    drawRect(Color(0xFF0066B2), topLeft = Offset(w * 0.18f, h * 0.68f), size = Size(w * 0.64f, h * 0.14f))
                }

                // Paris Saint-Germain: Navy circle with red Eiffel tower
                badgeAssetRef.contains("psg", ignoreCase = true) -> {
                    drawCircle(Color(0xFF004170), radius = w * 0.48f)
                    drawCircle(Color.White, radius = w * 0.44f, style = Stroke(width = w * 0.04f))
                    // Red Eiffel tower
                    val tower = Path().apply {
                        moveTo(w * 0.47f, h * 0.25f)
                        lineTo(w * 0.53f, h * 0.25f)
                        lineTo(w * 0.65f, h * 0.75f)
                        lineTo(w * 0.55f, h * 0.75f)
                        lineTo(w * 0.50f, h * 0.60f)
                        lineTo(w * 0.45f, h * 0.75f)
                        lineTo(w * 0.35f, h * 0.75f)
                        close()
                    }
                    drawPath(tower, Color(0xFFDA291C))
                    drawCircle(Color(0xFFFBE122), radius = w * 0.04f, center = Offset(w * 0.5f, h * 0.82f))
                }

                // Default Authentic Shield with High-Contrast Heraldry & Colors
                else -> {
                    val shield = Path().apply {
                        moveTo(w * 0.14f, h * 0.10f)
                        lineTo(w * 0.86f, h * 0.10f)
                        lineTo(w * 0.86f, h * 0.62f)
                        quadraticTo(w * 0.75f, h * 0.88f, w * 0.5f, h * 0.98f)
                        quadraticTo(w * 0.25f, h * 0.88f, w * 0.14f, h * 0.62f)
                        close()
                    }
                    drawPath(shield, prim)
                    // Inner chevron / diagonal pattern
                    val inner = Path().apply {
                        moveTo(w * 0.18f, h * 0.14f)
                        lineTo(w * 0.50f, h * 0.50f)
                        lineTo(w * 0.82f, h * 0.14f)
                        close()
                    }
                    drawPath(inner, sec)
                    drawPath(shield, Color.White, style = Stroke(width = w * 0.05f))
                }
            }
        }

        // Monogram Overlay for clubs without a busy central logo
        if (!badgeAssetRef.contains("man_city") &&
            !badgeAssetRef.contains("man_united") &&
            !badgeAssetRef.contains("arsenal") &&
            !badgeAssetRef.contains("barcelona") &&
            !badgeAssetRef.contains("kaizer_chiefs")
        ) {
            val textSize = (size.value * 0.28f).sp
            Text(
                text = abbreviation.take(3),
                color = Color.White,
                fontSize = textSize,
                fontWeight = FontWeight.Black
            )
        }
    }
}

/**
 * Renders authentic national flags for international teams.
 */
@Composable
fun CountryFlag(
    countryCode: String,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val h = size * 0.67f
    Box(
        modifier = modifier
            .size(width = size, height = h)
            .clip(RoundedCornerShape(3.dp))
            .border(0.5.dp, Color(0xFF64748B), RoundedCornerShape(3.dp))
    ) {
        Canvas(modifier = Modifier.size(width = size, height = h)) {
            val w = this.size.width
            val height = this.size.height

            when (countryCode.uppercase()) {
                // England: White with Red St. George's cross
                "ENG" -> {
                    drawRect(Color.White)
                    val crossW = w * 0.20f
                    drawRect(Color(0xFFCF081F), topLeft = Offset((w - crossW) / 2f, 0f), size = Size(crossW, height))
                    drawRect(Color(0xFFCF081F), topLeft = Offset(0f, (height - crossW) / 2f), size = Size(w, crossW))
                }

                // Spain: Red / Yellow / Red horizontal stripes
                "ESP" -> {
                    drawRect(Color(0xFFAA151B))
                    drawRect(Color(0xFFF1BF00), topLeft = Offset(0f, height * 0.25f), size = Size(w, height * 0.50f))
                }

                // Germany: Black / Red / Gold
                "GER" -> {
                    val bandH = height / 3f
                    drawRect(Color.Black, topLeft = Offset(0f, 0f), size = Size(w, bandH))
                    drawRect(Color(0xFFDD0000), topLeft = Offset(0f, bandH), size = Size(w, bandH))
                    drawRect(Color(0xFFFFCC00), topLeft = Offset(0f, bandH * 2), size = Size(w, bandH))
                }

                // France: Blue / White / Red
                "FRA" -> {
                    val bandW = w / 3f
                    drawRect(Color(0xFF002395), topLeft = Offset(0f, 0f), size = Size(bandW, height))
                    drawRect(Color.White, topLeft = Offset(bandW, 0f), size = Size(bandW, height))
                    drawRect(Color(0xFFED2939), topLeft = Offset(bandW * 2, 0f), size = Size(bandW, height))
                }

                // Italy: Green / White / Red
                "ITA" -> {
                    val bandW = w / 3f
                    drawRect(Color(0xFF009246), topLeft = Offset(0f, 0f), size = Size(bandW, height))
                    drawRect(Color.White, topLeft = Offset(bandW, 0f), size = Size(bandW, height))
                    drawRect(Color(0xFFCE2B37), topLeft = Offset(bandW * 2, 0f), size = Size(bandW, height))
                }

                // South Africa: Y-pall flag
                "RSA" -> {
                    drawRect(Color(0xFF002395))
                    drawRect(Color(0xFFE03C31), topLeft = Offset(0f, 0f), size = Size(w, height * 0.5f))
                    // Green pall
                    val greenPall = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.40f, height * 0.5f)
                        lineTo(w, height * 0.5f)
                        lineTo(w, height * 0.38f)
                        lineTo(w * 0.38f, height * 0.38f)
                        lineTo(0f, 0f)
                        close()
                    }
                    drawPath(greenPall, Color(0xFF007A3D))
                    // Black triangle
                    val blackTriangle = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.35f, height * 0.5f)
                        lineTo(0f, height)
                        close()
                    }
                    drawPath(blackTriangle, Color.Black)
                }

                // Brazil: Green with yellow diamond & blue circle
                "BRA" -> {
                    drawRect(Color(0xFF009B3A))
                    val diamond = Path().apply {
                        moveTo(w * 0.50f, height * 0.12f)
                        lineTo(w * 0.88f, height * 0.50f)
                        lineTo(w * 0.50f, height * 0.88f)
                        lineTo(w * 0.12f, height * 0.50f)
                        close()
                    }
                    drawPath(diamond, Color(0xFFFEDF00))
                    drawCircle(Color(0xFF002776), radius = height * 0.22f, center = Offset(w * 0.50f, height * 0.50f))
                }

                // Argentina: Sky blue / White / Sky blue
                "ARG" -> {
                    val bandH = height / 3f
                    drawRect(Color(0xFF74ACDF), topLeft = Offset(0f, 0f), size = Size(w, bandH))
                    drawRect(Color.White, topLeft = Offset(0f, bandH), size = Size(w, bandH))
                    drawRect(Color(0xFF74ACDF), topLeft = Offset(0f, bandH * 2), size = Size(w, bandH))
                    drawCircle(Color(0xFFF6B40E), radius = bandH * 0.35f, center = Offset(w * 0.5f, height * 0.5f))
                }

                // Portugal: Green / Red
                "POR" -> {
                    drawRect(Color(0xFFDA291C))
                    drawRect(Color(0xFF006600), topLeft = Offset(0f, 0f), size = Size(w * 0.40f, height))
                    drawCircle(Color(0xFFFFCC00), radius = height * 0.22f, center = Offset(w * 0.40f, height * 0.5f))
                }

                // Netherlands: Red / White / Blue
                "NED" -> {
                    val bandH = height / 3f
                    drawRect(Color(0xFFC8102E), topLeft = Offset(0f, 0f), size = Size(w, bandH))
                    drawRect(Color.White, topLeft = Offset(0f, bandH), size = Size(w, bandH))
                    drawRect(Color(0xFF003DA5), topLeft = Offset(0f, bandH * 2), size = Size(w, bandH))
                }

                else -> {
                    drawRect(Color(0xFF1E293B))
                }
            }
        }
    }
}
