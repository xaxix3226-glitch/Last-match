package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.ui.components.StatMiniPill
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PitchDarkBg
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * SquadManagerScreen displays a categorized, scrollable list of players currently on the team.
 * Players are categorized by their positions: Goalkeepers, Defenders, Midfielders, and Forwards.
 */
@Composable
fun SquadManagerScreen(
    userClub: Club,
    onPlayerClick: (Player) -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val starterIds = remember(userClub.startingLineupIds) { userClub.startingLineupIds.toSet() }
    val subIds = remember(userClub.substituteIds) { userClub.substituteIds.toSet() }
    val captainId = remember(userClub.captainPlayerId, userClub.captain) {
        userClub.captainPlayerId ?: userClub.captain?.id
    }

    val categorizedPlayers = remember(userClub.squad, starterIds) {
        val groups = linkedMapOf<PositionCategory, List<Player>>()
        PositionCategory.entries.forEach { category ->
            val list = userClub.squad
                .filter { it.position.category == category }
                .sortedWith(
                    compareByDescending<Player> { it.id in starterIds }
                        .thenByDescending { it.overall }
                )
            groups[category] = list
        }
        groups
    }

    // Collapsed/expanded state for categories
    val collapsedState = remember { mutableStateMapOf<PositionCategory, Boolean>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PitchDarkBg)
            .padding(horizontal = 16.dp)
            .testTag("squad_manager_screen")
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Top Navigation & Club Overview Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("squad_manager_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${userClub.name} Squad Manager",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Categorized by position • ${userClub.squad.size} Players registered",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Squad Summary KPI Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("squad_manager_summary_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SquadKpiItem(
                    title = "Total Squad",
                    value = "${userClub.squad.size}",
                    sub = "11 Starters"
                )
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .width(1.dp)
                        .background(PitchDarkCardBorder)
                )
                SquadKpiItem(
                    title = "Avg Rating",
                    value = "${userClub.averageRating}",
                    sub = "CA Overall",
                    valueColor = EmeraldAccent
                )
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .width(1.dp)
                        .background(PitchDarkCardBorder)
                )
                val avgAge = remember(userClub.squad) {
                    if (userClub.squad.isNotEmpty()) {
                        "%.1f".format(userClub.squad.map { it.age }.average())
                    } else "0.0"
                }
                SquadKpiItem(
                    title = "Avg Age",
                    value = avgAge,
                    sub = "Years"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable categorized list
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("squad_manager_list"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PositionCategory.entries.forEach { category ->
                val players = categorizedPlayers[category].orEmpty()
                val isCollapsed = collapsedState[category] == true

                item(key = "header_${category.name}") {
                    CategoryHeaderCard(
                        category = category,
                        playerCount = players.size,
                        avgRating = if (players.isNotEmpty()) players.map { it.ca225 }.average().toInt() else 0,
                        isCollapsed = isCollapsed,
                        onToggleCollapse = { collapsedState[category] = !isCollapsed }
                    )
                }

                if (!isCollapsed) {
                    if (players.isEmpty()) {
                        item(key = "empty_${category.name}") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PitchDarkSurfaceVariant.copy(alpha = 0.4f))
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No ${category.name.lowercase()}s currently in the squad",
                                    color = TextMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        items(
                            items = players,
                            key = { it.id }
                        ) { player ->
                            CategorizedPlayerCard(
                                player = player,
                                isStarter = player.id in starterIds,
                                isSub = player.id in subIds,
                                isCaptain = player.id == captainId,
                                onClick = { onPlayerClick(player) }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SquadKpiItem(
    title: String,
    value: String,
    sub: String,
    valueColor: Color = TextPrimary
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = title, fontSize = 11.sp, color = TextSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = valueColor)
        Text(text = sub, fontSize = 10.sp, color = TextMuted)
    }
}

@Composable
private fun CategoryHeaderCard(
    category: PositionCategory,
    playerCount: Int,
    avgRating: Int,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit
) {
    val (label, icon, categoryColor) = when (category) {
        PositionCategory.GOALKEEPER -> Triple("Goalkeepers", Icons.Default.Security, Color(0xFFF59E0B))
        PositionCategory.DEFENDER -> Triple("Defenders", Icons.Default.Shield, Color(0xFF3B82F6))
        PositionCategory.MIDFIELDER -> Triple("Midfielders", Icons.Default.Timeline, Color(0xFF10B981))
        PositionCategory.FORWARD -> Triple("Forwards", Icons.Default.SportsSoccer, Color(0xFFEF4444))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onToggleCollapse() }
            .testTag("category_header_${category.name}"),
        color = PitchDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(categoryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = categoryColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "$playerCount Players • Avg $avgRating CA",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$playerCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    imageVector = if (isCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = if (isCollapsed) "Expand" else "Collapse",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CategorizedPlayerCard(
    player: Player,
    isStarter: Boolean,
    isSub: Boolean = false,
    isCaptain: Boolean = false,
    onClick: () -> Unit
) {
    val positionColor = when (player.position.category) {
        PositionCategory.GOALKEEPER -> Color(0xFFF59E0B)
        PositionCategory.DEFENDER -> Color(0xFF3B82F6)
        PositionCategory.MIDFIELDER -> Color(0xFF10B981)
        PositionCategory.FORWARD -> Color(0xFFEF4444)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("squad_player_card_${player.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isStarter) EmeraldAccent.copy(alpha = 0.5f) else PitchDarkCardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Position Badge
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(positionColor.copy(alpha = 0.2f))
                    .border(1.dp, positionColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = player.position.shortName,
                    color = positionColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Player identity and basic stats
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = player.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    if (isStarter) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(PositiveGreen.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "STARTER",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = PositiveGreen
                            )
                        }
                    } else if (isSub) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(EmeraldAccent.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "SUB",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAccent
                            )
                        }
                    }

                    if (isCaptain) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(WarningAmber.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "CAPTAIN",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarningAmber
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Age ${player.age} • ${player.nationality}",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )

                    Text(
                        text = "• PA: ${player.pa}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = WarningAmber
                    )

                    Text(
                        text = "• Form: %.1f".format(player.formRating),
                        fontSize = 11.sp,
                        color = if (player.formRating >= 7.2f) PositiveGreen else TextSecondary
                    )

                    Text(
                        text = "• Exp ${player.contractExpiryYear}",
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "MOR: ${player.morale}%",
                        color = if (player.morale >= 75) PositiveGreen else WarningAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Role: ${if (player.role.isNotBlank()) player.role else player.position.shortName}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Core football attributes: Speed, Passing, Shooting, Defending, Physical
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatMiniPill(label = "SPD", value = player.pace)
                    StatMiniPill(label = "PAS", value = player.passing)
                    StatMiniPill(label = "SHO", value = player.shooting)
                    StatMiniPill(label = "DEF", value = player.defending)
                    StatMiniPill(label = "PHY", value = player.stamina)
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Stamina bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = "Fitness",
                        tint = TextMuted,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    LinearProgressIndicator(
                        progress = { player.stamina / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = if (player.stamina >= 70) PositiveGreen else WarningAmber,
                        trackColor = PitchDarkSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Overall Ability Badge
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            player.ca225 >= 180 -> PositiveGreen.copy(alpha = 0.2f)
                            player.ca225 >= 155 -> EmeraldAccent.copy(alpha = 0.2f)
                            player.ca225 >= 135 -> WarningAmber.copy(alpha = 0.2f)
                            else -> Color(0xFFEF4444).copy(alpha = 0.2f)
                        }
                    )
                    .border(
                        1.5.dp,
                        when {
                            player.ca225 >= 180 -> PositiveGreen
                            player.ca225 >= 155 -> EmeraldAccent
                            player.ca225 >= 135 -> WarningAmber
                            else -> Color(0xFFEF4444)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${player.ca225}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }
    }
}
