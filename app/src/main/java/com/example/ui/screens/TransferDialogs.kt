package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.window.Dialog
import com.example.data.model.Club
import com.example.data.model.Player
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.PersonalTerms
import com.example.domain.transfer.TransferType
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PitchDarkBg
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun TransferBidDialog(
    player: Player,
    fromClubName: String,
    userClub: Club,
    initialType: TransferType = TransferType.PERMANENT,
    onDismiss: () -> Unit,
    onSubmitBid: (ClubOfferTerms, TransferType) -> Unit
) {
    val estimatedValue = PlayerMarketValueCalculator.calculateForPlayer(player, currentSeasonYear = 2026, isFreeAgent = player.contractExpiryYear <= 2026)
    var transferType by remember { mutableStateOf(initialType) }

    var upfrontFee by remember {
        mutableLongStateOf(
            if (transferType == TransferType.LOAN) 0L else estimatedValue.coerceAtMost(userClub.transferBudget.coerceAtLeast(500_000L))
        )
    }
    var instalmentsFee by remember { mutableLongStateOf(0L) }
    var instalmentMonths by remember { mutableIntStateOf(0) }
    var performanceBonus by remember { mutableLongStateOf(0L) }
    var sellOnClause by remember { mutableIntStateOf(10) }
    var loanWageContribution by remember { mutableIntStateOf(100) }
    var loanDurationMonths by remember { mutableIntStateOf(12) }

    val canAffordUpfront = upfrontFee <= userClub.transferBudget && upfrontFee <= userClub.balance

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = PitchDarkSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (transferType == TransferType.LOAN) "Loan Proposal" else "Transfer Bid",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${player.name} (${player.position.shortName}, ${player.age}) • $fromClubName",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("btn_close_bid_dialog")) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Transfer Type Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(4.dp)
                ) {
                    listOf(
                        TransferType.PERMANENT to "Permanent",
                        TransferType.LOAN to "Loan"
                    ).forEach { (tType, label) ->
                        val isSelected = transferType == tType
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) EmeraldAccent else Color.Transparent)
                                .clickable {
                                    transferType = tType
                                    if (tType == TransferType.LOAN) upfrontFee = 0L
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) PitchDarkBg else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Buyer Budget Context Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Transfer Budget", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(text = PlayerMarketValueCalculator.formatCurrency(userClub.transferBudget), color = PositiveGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Est. Market Value", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(text = PlayerMarketValueCalculator.formatCurrency(estimatedValue), color = EmeraldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (transferType == TransferType.PERMANENT) {
                    // Upfront Transfer Fee
                    Text(
                        text = "UPFRONT TRANSFER FEE: ${PlayerMarketValueCalculator.formatCurrency(upfrontFee)}",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            -1_000_000L to "-£1M",
                            -250_000L to "-£250k",
                            +250_000L to "+£250k",
                            +1_000_000L to "+£1M",
                            +5_000_000L to "+£5M"
                        ).forEach { (delta, label) ->
                            OutlinedButton(
                                onClick = {
                                    upfrontFee = (upfrontFee + delta).coerceIn(0L, userClub.transferBudget)
                                },
                                modifier = Modifier.weight(1f).testTag("btn_fee_$label"),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Structured Instalments
                    Text(
                        text = "STRUCTURED INSTALMENTS: ${PlayerMarketValueCalculator.formatCurrency(instalmentsFee)} over $instalmentMonths mos",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "None", 12 to "12 Months", 24 to "24 Months").forEach { (months, label) ->
                            val isSel = instalmentMonths == months
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant)
                                    .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        instalmentMonths = months
                                        if (months > 0 && instalmentsFee == 0L) instalmentsFee = (upfrontFee * 0.3).toLong()
                                        if (months == 0) instalmentsFee = 0L
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = label, color = if (isSel) EmeraldAccent else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Sell-On Percentage
                    Text(
                        text = "SELL-ON CLAUSE: $sellOnClause%",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 10, 15, 20, 25).forEach { pct ->
                            val isSel = sellOnClause == pct
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant)
                                    .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(8.dp))
                                    .clickable { sellOnClause = pct }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "$pct%", color = if (isSel) EmeraldAccent else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // Loan specific options
                    Text(
                        text = "LOAN WAGE CONTRIBUTION: $loanWageContribution%",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(50, 75, 100).forEach { pct ->
                            val isSel = loanWageContribution == pct
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant)
                                    .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(8.dp))
                                    .clickable { loanWageContribution = pct }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "$pct% wage", color = if (isSel) EmeraldAccent else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "LOAN DURATION: Season-Long (12 months)",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Error validation or warning
                if (!canAffordUpfront && transferType == TransferType.PERMANENT) {
                    Text(
                        text = "⚠️ Upfront fee exceeds available transfer budget!",
                        color = NegativeRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                // Submit Bid Button
                Button(
                    onClick = {
                        val terms = ClubOfferTerms(
                            upfrontFee = upfrontFee,
                            instalmentsFee = instalmentsFee,
                            instalmentMonths = instalmentMonths,
                            performanceBonus = performanceBonus,
                            sellOnClausePercent = sellOnClause,
                            loanDurationMonths = loanDurationMonths,
                            loanWageContributionPercent = loanWageContribution
                        )
                        onSubmitBid(terms, transferType)
                    },
                    enabled = canAffordUpfront || transferType == TransferType.LOAN,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_submit_bid"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        disabledContainerColor = PitchDarkSurfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (transferType == TransferType.LOAN) "Submit Loan Bid" else "Submit Transfer Offer",
                        color = if (canAffordUpfront || transferType == TransferType.LOAN) PitchDarkBg else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PersonalTermsDialog(
    player: Player,
    userClub: Club,
    isRenewal: Boolean = false,
    counterDemands: PersonalTerms? = null,
    onDismiss: () -> Unit,
    onSubmitTerms: (PersonalTerms) -> Unit
) {
    val initialWage = counterDemands?.weeklyWage ?: player.effectiveWeeklyWage.coerceAtLeast(5_000L)
    var weeklyWage by remember { mutableLongStateOf(initialWage) }
    var contractLengthYears by remember { mutableIntStateOf(counterDemands?.contractLengthYears ?: 3) }
    var squadRole by remember { mutableStateOf(counterDemands?.squadRole ?: "First Team Regular") }
    var signingBonus by remember { mutableLongStateOf(counterDemands?.signingBonus ?: (initialWage * 4)) }
    var appearanceBonus by remember { mutableLongStateOf(counterDemands?.appearanceBonus ?: (initialWage / 10)) }

    val remainingWageBudget = userClub.weeklyWageBudget - userClub.weeklyWageSpend
    val canAffordWage = weeklyWage <= (remainingWageBudget + (if (isRenewal) player.effectiveWeeklyWage else 0L))

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = PitchDarkSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isRenewal) "Contract Renewal" else "Personal Contract Terms",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${player.name} (${player.position.shortName}, ${player.age})",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("btn_close_terms_dialog")) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Counter demands notice if player made a counter
                if (counterDemands != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.12f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Player Demands: £${"%,d".format(counterDemands.weeklyWage)}/wk (${counterDemands.contractLengthYears} yrs)",
                                color = WarningAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Requested squad role: ${counterDemands.squadRole}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Wage Budget Info Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Current Wage", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "£${"%,d".format(player.effectiveWeeklyWage)}/wk", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Wage Budget Left", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "£${"%,d".format(remainingWageBudget)}/wk", color = PositiveGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Weekly Wage Section
                Text(
                    text = "WEEKLY WAGE: £${"%,d".format(weeklyWage)}/wk",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        -5_000L to "-£5k",
                        -1_000L to "-£1k",
                        +1_000L to "+£1k",
                        +5_000L to "+£5k",
                        +15_000L to "+£15k"
                    ).forEach { (delta, label) ->
                        OutlinedButton(
                            onClick = {
                                weeklyWage = (weeklyWage + delta).coerceAtLeast(1_000L)
                            },
                            modifier = Modifier.weight(1f).testTag("btn_wage_$label"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Contract Length
                Text(
                    text = "CONTRACT DURATION: $contractLengthYears Years",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..5).forEach { yrs ->
                        val isSel = contractLengthYears == yrs
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant)
                                .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(8.dp))
                                .clickable { contractLengthYears = yrs }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "$yrs yr", color = if (isSel) EmeraldAccent else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Squad Role
                Text(
                    text = "PROMISED SQUAD ROLE",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Key Player", "First Team Regular", "Squad Rotation", "Future Prospect").forEach { role ->
                        val isSel = squadRole == role
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) EmeraldAccent.copy(alpha = 0.15f) else PitchDarkSurfaceVariant)
                                .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(8.dp))
                                .clickable { squadRole = role }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(text = role, color = if (isSel) EmeraldAccent else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Signing Bonus
                Text(
                    text = "SIGNING BONUS: £${"%,d".format(signingBonus)}",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0L to "None",
                        (weeklyWage * 2) to "£${"%,d".format(weeklyWage * 2)}",
                        (weeklyWage * 5) to "£${"%,d".format(weeklyWage * 5)}"
                    ).forEach { (amt, label) ->
                        val isSel = signingBonus == amt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant)
                                .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(8.dp))
                                .clickable { signingBonus = amt }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = label, color = if (isSel) EmeraldAccent else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (!canAffordWage) {
                    Text(
                        text = "⚠️ Wage exceeds available weekly wage budget!",
                        color = NegativeRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Button(
                    onClick = {
                        val terms = PersonalTerms(
                            weeklyWage = weeklyWage,
                            contractLengthYears = contractLengthYears,
                            signingBonus = signingBonus,
                            appearanceBonus = appearanceBonus,
                            squadRole = squadRole
                        )
                        onSubmitTerms(terms)
                    },
                    enabled = canAffordWage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_submit_personal_terms"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        disabledContainerColor = PitchDarkSurfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isRenewal) "Submit Contract Renewal" else "Offer Contract Terms",
                        color = if (canAffordWage) PitchDarkBg else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
