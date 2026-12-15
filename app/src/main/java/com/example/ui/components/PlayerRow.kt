package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositionDEF
import com.example.ui.theme.PositionFWD
import com.example.ui.theme.PositionGK
import com.example.ui.theme.PositionMID
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun PlayerRow(
    player: Player,
    isStarter: Boolean,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val positionColor = when (player.position.category) {
        PositionCategory.GOALKEEPER -> PositionGK
        PositionCategory.DEFENDER -> PositionDEF
        PositionCategory.MIDFIELDER -> PositionMID
        PositionCategory.FORWARD -> PositionFWD
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .testTag("player_row_${player.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isStarter) EmeraldAccent.copy(alpha = 0.4f) else PitchDarkCardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Position Badge
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(positionColor.copy(alpha = 0.2f))
                    .border(1.dp, positionColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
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

            // Player Info
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = player.name,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "(${player.age}y • ${player.nationality})",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    if (player.injury.isInjured) {
                        Spacer(modifier = Modifier.width(6.dp))
                        val isKnock = player.injury.activeInjury?.severity == com.example.domain.medical.InjurySeverity.KNOCK
                        val badgeColor = if (isKnock) WarningAmber else NegativeRed
                        val label = if (isKnock) "KNOCK" else "INJ ${player.injury.daysRemaining}d"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(badgeColor.copy(alpha = 0.2f))
                                .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = label,
                                color = badgeColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Ability, Potential, Form & Contract status
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = player.caFullFormatted,
                        color = EmeraldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• PA ${player.pa}",
                        color = WarningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "• Form: %.1f".format(player.formRating),
                        color = if (player.formRating >= 7.0f) PositiveGreen else TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "• Exp ${player.contractExpiryYear}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Fitness (Stamina) & Morale & Role
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "FIT: ",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    LinearProgressIndicator(
                        progress = { player.stamina / 100f },
                        modifier = Modifier
                            .width(50.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = if (player.stamina > 70) PositiveGreen else WarningAmber,
                        trackColor = PitchDarkSurfaceVariant
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "MOR: ${player.morale}% ${player.moraleTier.displayName}",
                        color = Color(player.moraleTier.statusColorHex),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (player.injury.isInjured) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "🚑 ${player.injury.injuryName ?: "Injured"} (${player.injury.weeksRemaining}w)",
                            color = NegativeRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (player.role.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• ${player.role}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Core Football In-Game Effective Attributes (modified dynamically by morale)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatMiniPill(label = "SPD", value = player.effectivePace)
                    StatMiniPill(label = "PAS", value = player.effectivePassing)
                    StatMiniPill(label = "SHO", value = player.effectiveShooting)
                    StatMiniPill(label = "DEF", value = player.effectiveDefending)
                    StatMiniPill(label = "PHY", value = player.effectiveStamina)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Overall Rating & Status
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${player.ca225}",
                        color = EmeraldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (isStarter) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EmeraldAccent.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "XI",
                            color = EmeraldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatMiniPill(label: String, value: Int) {
    val tierColor = when {
        value >= 80 -> PositiveGreen
        value >= 70 -> EmeraldAccent
        value >= 60 -> WarningAmber
        else -> NegativeRed
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(PitchDarkSurfaceVariant)
            .border(0.5.dp, tierColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$value",
                color = tierColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
