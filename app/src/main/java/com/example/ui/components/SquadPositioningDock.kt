package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FormationSlot
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositionDEF
import com.example.ui.theme.PositionFWD
import com.example.ui.theme.PositionGK
import com.example.ui.theme.PositionMID
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

enum class SquadFilterType(val label: String) {
    ALL("All Squad"),
    STARTERS("Starters (11)"),
    BENCH("Substitutes"),
    RESERVES("Reserves"),
    GK("GK"),
    DEF("DEF"),
    MID("MID"),
    FWD("FWD")
}

/**
 * Interactive Squad Positioning Dock enabling managers to visually select, swap,
 * and position squad members into tactical formation slots on the pitch.
 */
@Composable
fun SquadPositioningDock(
    squad: List<Player>,
    startingLineupIds: List<String>,
    substituteIds: List<String>,
    selectedSlot: FormationSlot?,
    currentlyAssignedPlayer: Player?,
    onAssignPlayer: (Player) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(SquadFilterType.ALL) }

    val filteredPlayers = remember(squad, activeFilter, startingLineupIds, substituteIds, selectedSlot) {
        val list = when (activeFilter) {
            SquadFilterType.ALL -> squad
            SquadFilterType.STARTERS -> squad.filter { it.id in startingLineupIds }
            SquadFilterType.BENCH -> squad.filter { it.id in substituteIds }
            SquadFilterType.RESERVES -> squad.filter { it.id !in startingLineupIds && it.id !in substituteIds }
            SquadFilterType.GK -> squad.filter { it.position.category == PositionCategory.GOALKEEPER }
            SquadFilterType.DEF -> squad.filter { it.position.category == PositionCategory.DEFENDER }
            SquadFilterType.MID -> squad.filter { it.position.category == PositionCategory.MIDFIELDER }
            SquadFilterType.FWD -> squad.filter { it.position.category == PositionCategory.FORWARD }
        }

        // Prioritize players suitable for currently selected slot
        if (selectedSlot != null) {
            list.sortedWith(
                compareByDescending<Player> { it.position == selectedSlot.preferredPosition }
                    .thenByDescending { it.position in selectedSlot.acceptablePositions }
                    .thenByDescending { it.overall }
            )
        } else {
            list.sortedByDescending { it.overall }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("squad_positioning_dock"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Active Slot Context & Action Hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Squad Dock",
                        tint = EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (selectedSlot != null) "POSITION PLAYER IN ${selectedSlot.label}" else "SQUAD ROSTER & BENCH",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (selectedSlot != null) "Tap any player card below to assign to Slot #${selectedSlot.slotIndex + 1}" else "Tap a player on the pitch above to select slot",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                if (selectedSlot != null && currentlyAssignedPlayer != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EmeraldAccent.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Active: ${currentlyAssignedPlayer.name.take(12)}",
                            color = EmeraldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Chips Carousel
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(SquadFilterType.entries.toTypedArray()) { filter ->
                    val isSelected = filter == activeFilter
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeFilter = filter },
                        label = {
                            Text(
                                text = filter.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldAccent,
                            selectedLabelColor = Color(0xFF042416),
                            containerColor = PitchDarkSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (isSelected) EmeraldAccent else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("squad_dock_filter_${filter.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Player Cards Horizontal Carousel
            if (filteredPlayers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No players match the selected filter.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(filteredPlayers, key = { it.id }) { player ->
                        val isStarter = player.id in startingLineupIds
                        val isSub = player.id in substituteIds
                        val isCurrentlyAssignedHere = currentlyAssignedPlayer?.id == player.id
                        val isNaturalPosition = selectedSlot != null && player.position == selectedSlot.preferredPosition
                        val isPlayable = selectedSlot != null && player.position in selectedSlot.acceptablePositions

                        val categoryColor = when (player.position.category) {
                            PositionCategory.GOALKEEPER -> PositionGK
                            PositionCategory.DEFENDER -> PositionDEF
                            PositionCategory.MIDFIELDER -> PositionMID
                            PositionCategory.FORWARD -> PositionFWD
                        }

                        Card(
                            modifier = Modifier
                                .width(148.dp)
                                .clickable { onAssignPlayer(player) }
                                .testTag("dock_player_card_${player.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrentlyAssignedHere) EmeraldAccent.copy(alpha = 0.15f) else PitchDarkSurfaceVariant
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isCurrentlyAssignedHere) 1.5.dp else if (isNaturalPosition) 1.dp else 1.dp,
                                color = if (isCurrentlyAssignedHere) EmeraldAccent else if (isNaturalPosition) PositiveGreen.copy(alpha = 0.6f) else PitchDarkCardBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                // Top row: Position badge + Overall
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(categoryColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = player.position.name,
                                            color = categoryColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Status Badge (Starter / Sub / Res)
                                    val statusText = when {
                                        isStarter -> "XI"
                                        isSub -> "SUB"
                                        else -> "RES"
                                    }
                                    val statusColor = when {
                                        isStarter -> EmeraldAccent
                                        isSub -> WarningAmber
                                        else -> TextSecondary
                                    }

                                    Text(
                                        text = statusText,
                                        color = statusColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Player Name
                                Text(
                                    text = player.name,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Rating & Age
                                Row(
                                    modifier = Modifier.padding(top = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = player.caFullFormatted,
                                        color = if (player.ca225 >= 180) PositiveGreen else TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "• Age ${player.age}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Stamina bar indicator
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Stamina",
                                            color = TextSecondary,
                                            fontSize = 9.sp
                                        )
                                        Text(
                                            text = "${player.stamina}%",
                                            color = if (player.stamina > 70) PositiveGreen else WarningAmber,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (player.stamina / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = if (player.stamina > 70) PositiveGreen else if (player.stamina > 45) WarningAmber else NegativeRed,
                                        trackColor = PitchDarkSurface
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Action Indicator / Suitability Callout
                                if (isCurrentlyAssignedHere) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = EmeraldAccent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Positioned",
                                            color = EmeraldAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (selectedSlot != null) {
                                    val (suitLabel, suitColor) = when {
                                        isNaturalPosition -> "Natural Position" to PositiveGreen
                                        isPlayable -> "Playable Role" to WarningAmber
                                        else -> "Out of Position" to NegativeRed
                                    }
                                    Text(
                                        text = suitLabel,
                                        color = suitColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
