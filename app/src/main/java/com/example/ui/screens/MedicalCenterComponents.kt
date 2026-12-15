package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.Player
import com.example.domain.medical.InjuryRiskEngine
import com.example.domain.medical.InjurySeverity
import com.example.domain.medical.RecoveryPhase
import com.example.domain.medical.TreatmentType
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
fun MedicalCenterContent(
    userClub: Club,
    onPlayerClick: (Player) -> Unit,
    onUpdatePlayerTreatment: ((playerId: String, treatment: TreatmentType) -> Unit)? = null,
    onToggleCautiousReturn: ((playerId: String, enabled: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val injuredPlayers = remember(userClub.squad) {
        userClub.squad.filter { it.injury.isInjured }
    }

    val fatiguedPlayers = remember(userClub.squad) {
        userClub.squad.filter { !it.injury.isInjured && (it.stamina < 70 || it.injury.fatigue > 35) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("medical_center_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Medical Staff & Infrastructure Overview
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("medical_department_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalHospital,
                            contentDescription = "Medical Department",
                            tint = PositiveGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CLUB MEDICAL & SPORTS SCIENCE DEPARTMENT",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DepartmentRatingItem(
                            title = "HEAD PHYSIO",
                            rating = userClub.medicalStaff.headPhysioRating,
                            label = "Rehab Acceleration"
                        )
                        DepartmentRatingItem(
                            title = "SPORTS SCIENCE",
                            rating = userClub.medicalStaff.sportsScientistRating,
                            label = "Reinjury Prevention"
                        )
                        DepartmentRatingItem(
                            title = "REHAB FACILITIES",
                            rating = userClub.medicalStaff.rehabFacilityLevel,
                            label = "Recovery Quality"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val activeCount = injuredPlayers.size
                    val statusText = if (activeCount == 0) {
                        "Excellent squad health: 0 players currently undergoing treatment."
                    } else {
                        "$activeCount player(s) currently under rehabilitation in the treatment room."
                    }

                    Text(
                        text = statusText,
                        color = if (activeCount == 0) PositiveGreen else WarningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2. Active Injuries Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVE INJURIES & REHABILITATION (${injuredPlayers.size})",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        if (injuredPlayers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Fit",
                            tint = PositiveGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Treatment Room Empty",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "All squad members are 100% fit and cleared for competitive selection.",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        } else {
            items(injuredPlayers, key = { it.id }) { player ->
                ActiveInjuryCard(
                    player = player,
                    onPlayerClick = onPlayerClick,
                    onUpdateTreatment = { t -> onUpdatePlayerTreatment?.invoke(player.id, t) },
                    onToggleCautious = { c -> onToggleCautiousReturn?.invoke(player.id, c) }
                )
            }
        }

        // 3. High Risk & Fatigue Monitoring Section
        if (fatiguedPlayers.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "HIGH WORKLOAD & FATIGUE RISK MONITORING (${fatiguedPlayers.size})",
                    color = WarningAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            items(fatiguedPlayers, key = { "fatigue_${it.id}" }) { player ->
                FatigueMonitoringCard(
                    player = player,
                    onPlayerClick = onPlayerClick
                )
            }
        }
    }
}

@Composable
fun DepartmentRatingItem(
    title: String,
    rating: Int,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = title, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(EmeraldAccent.copy(alpha = 0.15f))
                .border(1.dp, EmeraldAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "$rating/20",
                color = EmeraldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, color = TextSecondary, fontSize = 9.sp)
    }
}

@Composable
fun ActiveInjuryCard(
    player: Player,
    onPlayerClick: (Player) -> Unit,
    onUpdateTreatment: (TreatmentType) -> Unit,
    onToggleCautious: (Boolean) -> Unit
) {
    val active = player.injury.activeInjury
    val severity = active?.severity ?: InjurySeverity.MINOR
    val severityColor = when (severity) {
        InjurySeverity.KNOCK -> WarningAmber
        InjurySeverity.MINOR -> Color(0xFFFDD835) // Yellow
        InjurySeverity.MODERATE -> Color(0xFFFB8C00) // Orange
        InjurySeverity.SERIOUS -> NegativeRed
        InjurySeverity.SEASON_ENDING -> Color(0xFFBA68C8) // Purple
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("injury_card_${player.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, severityColor.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Player Name + Severity Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clickable { onPlayerClick(player) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${player.name} (${player.position.shortName})",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• ${player.caFullFormatted}",
                        color = EmeraldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(severityColor.copy(alpha = 0.2f))
                        .border(1.dp, severityColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = severity.displayName.uppercase(),
                        color = severityColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Injury Name & Affected Area
            val injName = active?.injuryName ?: player.injury.injuryName ?: "Muscle Strain"
            val bodyArea = active?.bodyArea?.displayName ?: "Lower Body"
            Text(
                text = "$injName • Affected: $bodyArea",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Recovery Phase & Estimated Days
            val daysRem = player.injury.daysRemaining
            val uncertainty = active?.uncertaintyDays ?: 0
            val estText = if (uncertainty > 0) "$daysRem days (±$uncertainty d)" else "$daysRem days"
            val phaseName = active?.phase?.displayName ?: "Rehabilitation"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Phase: $phaseName",
                    color = EmeraldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Est. Return: $estText",
                    color = severityColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Progress Indicator
            val progressVal = active?.progress ?: 0.3f
            LinearProgressIndicator(
                progress = { progressVal },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = PositiveGreen,
                trackColor = PitchDarkSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Treatment selector row
            Text(
                text = "TREATMENT PLAN",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))

            val currentTreatment = active?.treatment ?: TreatmentType.CONSERVATIVE_REST
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TreatmentType.entries.forEach { t ->
                    val isSel = t == currentTreatment
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) EmeraldAccent.copy(alpha = 0.25f) else PitchDarkSurfaceVariant)
                            .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                            .clickable { onUpdateTreatment(t) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = t.displayName.take(12),
                            color = if (isSel) EmeraldAccent else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Cautious return toggle (enabled when in full training or knock)
            val canCautiousReturn = active?.phase in listOf(RecoveryPhase.FULL_TRAINING, RecoveryPhase.MATCH_FIT) || severity == InjurySeverity.KNOCK
            if (canCautiousReturn) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Cautious Return to Play",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Reinjury Risk: ${active?.reinjuryRiskPercentage ?: 25}%",
                            color = WarningAmber,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = player.injury.cautiousReturn,
                        onCheckedChange = { onToggleCautious(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldAccent,
                            checkedTrackColor = EmeraldAccent.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun FatigueMonitoringCard(
    player: Player,
    onPlayerClick: (Player) -> Unit
) {
    val multiplier = InjuryRiskEngine.calculateRiskMultiplier(player, matchMinutes = 90)
    val riskLabel = when {
        multiplier >= 1.6f -> "High Risk (${String.format("%.1fx", multiplier)})"
        multiplier >= 1.2f -> "Elevated Risk (${String.format("%.1fx", multiplier)})"
        else -> "Moderate (${String.format("%.1fx", multiplier)})"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlayerClick(player) },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${player.name} (${player.position.shortName})",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Condition: ${player.injury.condition}% • Fatigue: ${player.injury.fatigue}% • Stamina: ${player.stamina}%",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(WarningAmber.copy(alpha = 0.15f))
                    .border(1.dp, WarningAmber.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = riskLabel,
                    color = WarningAmber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
