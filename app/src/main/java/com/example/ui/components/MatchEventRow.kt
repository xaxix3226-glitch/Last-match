package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun MatchEventRow(
    event: MatchEvent,
    modifier: Modifier = Modifier
) {
    val isGoal = event.type == MatchEventType.GOAL
    val isHalftimeOrFulltime = event.type == MatchEventType.HALFTIME || event.type == MatchEventType.FULLTIME

    val backgroundColor = when {
        isGoal -> EmeraldAccent.copy(alpha = 0.15f)
        isHalftimeOrFulltime -> PitchDarkSurfaceVariant
        else -> PitchDarkSurface
    }

    val borderColor = when {
        isGoal -> EmeraldAccent.copy(alpha = 0.6f)
        else -> PitchDarkCardBorder
    }

    val badgeColor = when (event.type) {
        MatchEventType.GOAL -> PositiveGreen
        MatchEventType.SAVE -> Color(0xFF38BDF8)
        MatchEventType.WOODWORK -> WarningAmber
        MatchEventType.FOUL -> Color(0xFFF97316)
        MatchEventType.YELLOW_CARD -> Color(0xFFFACC15)
        MatchEventType.RED_CARD -> NegativeRed
        MatchEventType.INJURY -> Color(0xFFEF4444)
        MatchEventType.BLOCKED_SHOT -> Color(0xFF94A3B8)
        MatchEventType.SUBSTITUTION -> Color(0xFF2DD4BF)
        MatchEventType.TACTICAL_CHANGE -> Color(0xFFC084FC)
        MatchEventType.HALFTIME, MatchEventType.FULLTIME -> Color(0xFFA78BFA)
        else -> TextSecondary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Minute Marker
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PitchDarkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${event.minute}'",
                    color = if (isGoal) EmeraldAccent else TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = event.type.badgeLabel,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (event.playerName != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = event.playerName,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (event.assistPlayerName != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(Ast: ${event.assistPlayerName})",
                            color = EmeraldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    if (event.xG > 0f) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "xG: %.2f".format(event.xG),
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                Text(
                    text = event.description,
                    color = if (isGoal) TextPrimary else TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (isGoal) FontWeight.Medium else FontWeight.Normal,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
