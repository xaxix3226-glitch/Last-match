package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.LeagueStanding
import com.example.domain.league.LeagueTableCalculator
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * A dedicated, dynamic League Table component that presents live league standings
 * computed directly from match fixtures and results.
 *
 * Displays: Position, Club Badge & Name, Played (PLD), Wins (W), Draws (D), Losses (L),
 * Goals For (GF), Goals Against (GA), Goal Difference (GD), Points (PTS), and Form guide.
 */
@Composable
fun LeagueTableComponent(
    standings: List<LeagueStanding>,
    fixtures: List<Fixture> = emptyList(),
    clubs: List<Club> = emptyList(),
    userClubId: String = "",
    onClubClick: ((String) -> Unit)? = null,
    showForm: Boolean = true,
    showZoneLegend: Boolean = true,
    modifier: Modifier = Modifier
) {
    val clubMap = remember(clubs) { clubs.associateBy { it.id } }

    // Derive live form (last 5 completed matches) for each club
    val formMap = remember(fixtures) {
        val completed = fixtures.filter { it.isPlayed && it.result != null }.sortedBy { it.matchday }
        val map = mutableMapOf<String, MutableList<String>>()
        for (f in completed) {
            val res = f.result ?: continue
            val homeList = map.getOrPut(f.homeClubId) { mutableListOf() }
            val awayList = map.getOrPut(f.awayClubId) { mutableListOf() }
            when {
                res.homeScore > res.awayScore -> {
                    homeList.add("W")
                    awayList.add("L")
                }
                res.homeScore < res.awayScore -> {
                    homeList.add("L")
                    awayList.add("W")
                }
                else -> {
                    homeList.add("D")
                    awayList.add("D")
                }
            }
        }
        map.mapValues { (_, results) -> results.takeLast(5) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("component_league_table")
    ) {
        if (showZoneLegend) {
            // Qualification Zone Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZoneLegendItem(color = Color(0xFF38BDF8), label = "Champions League (1-4)")
                ZoneLegendItem(color = Color(0xFFFB923C), label = "Europa League (5)")
                ZoneLegendItem(color = Color(0xFF34D399), label = "Conference League (6)")
                ZoneLegendItem(color = NegativeRed, label = "Relegation (18-20)")
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        val horizontalScrollState = rememberScrollState()

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Table Column Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131D31))
                        .horizontalScroll(horizontalScrollState)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    LeagueTableHeader(showForm = showForm)
                }

                // Table Rows
                standings.forEachIndexed { index, standing ->
                    val pos = index + 1
                    val form = formMap[standing.clubId] ?: emptyList()
                    val clubObj = clubMap[standing.clubId]

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(horizontalScrollState)
                            .clickable { onClubClick?.invoke(standing.clubId) }
                            .testTag("league_table_row_${standing.clubId}")
                    ) {
                        LeagueTableItemRow(
                            position = pos,
                            standing = standing,
                            club = clubObj,
                            form = form,
                            showForm = showForm,
                            isUserClub = standing.isUserClub || standing.clubId == userClubId
                        )
                    }

                    // Row divider
                    if (index < standings.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(Color(0xFF1E293B))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoneLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun LeagueTableHeader(showForm: Boolean) {
    val totalWidth = if (showForm) 670.dp else 550.dp
    Row(
        modifier = Modifier.width(totalWidth),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "#",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "CLUB",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(180.dp)
        )
        Text(
            text = "PLD",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "W",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "D",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "L",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "GF",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "GA",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "GD",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "PTS",
            color = EmeraldAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(46.dp),
            textAlign = TextAlign.Center
        )
        if (showForm) {
            Text(
                text = "FORM",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(120.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LeagueTableItemRow(
    position: Int,
    standing: LeagueStanding,
    club: Club?,
    form: List<String>,
    showForm: Boolean,
    isUserClub: Boolean
) {
    val zoneColor = when {
        position <= 4 -> Color(0xFF38BDF8) // UCL (Blue)
        position == 5 -> Color(0xFFFB923C) // UEL (Orange)
        position == 6 -> Color(0xFF34D399) // UECL (Mint)
        position >= 18 -> NegativeRed // Relegation
        else -> Color.Transparent
    }

    val rowBg = if (isUserClub) EmeraldAccent.copy(alpha = 0.12f) else Color.Transparent
    val totalWidth = if (showForm) 670.dp else 550.dp

    Row(
        modifier = Modifier
            .width(totalWidth)
            .background(rowBg)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Position rank with colored zone stripe
        Row(
            modifier = Modifier.width(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (zoneColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 14.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(zoneColor)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = "$position",
                color = if (isUserClub) EmeraldAccent else TextPrimary,
                fontSize = 12.sp,
                fontWeight = if (isUserClub) FontWeight.Black else FontWeight.Bold
            )
        }

        // Club Crest Badge + Name
        Row(
            modifier = Modifier.width(180.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (club != null) {
                ClubBadge(club = club, size = 24.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(standing.primaryColor)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = standing.shortName.take(3),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = standing.clubName,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = if (isUserClub) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
                if (isUserClub) {
                    Text(
                        text = "YOUR CLUB",
                        color = EmeraldAccent,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Played
        Text(
            text = "${standing.played}",
            color = TextPrimary,
            fontSize = 12.sp,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center
        )

        // Won, Drawn, Lost
        Text(
            text = "${standing.won}",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "${standing.drawn}",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "${standing.lost}",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.Center
        )

        // Goals For & Against
        Text(
            text = "${standing.goalsFor}",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "${standing.goalsAgainst}",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center
        )

        // Goal Difference
        val gd = standing.goalDifference
        val gdFormatted = if (gd > 0) "+$gd" else "$gd"
        val gdColor = when {
            gd > 0 -> PositiveGreen
            gd < 0 -> NegativeRed
            else -> TextSecondary
        }
        Text(
            text = gdFormatted,
            color = gdColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp),
            textAlign = TextAlign.Center
        )

        // Points
        Text(
            text = "${standing.points}",
            color = if (isUserClub) EmeraldAccent else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(46.dp),
            textAlign = TextAlign.Center
        )

        // Recent Form (Last 5 matches with W/D/L badges)
        if (showForm) {
            Row(
                modifier = Modifier.width(120.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (form.isEmpty()) {
                    Text(text = "-", color = TextSecondary, fontSize = 11.sp)
                } else {
                    form.forEach { res ->
                        val (dotColor, dotTextColor) = when (res) {
                            "W" -> PositiveGreen to Color.Black
                            "D" -> WarningAmber to Color.Black
                            else -> NegativeRed to Color.White
                        }
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = res,
                                color = dotTextColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}
