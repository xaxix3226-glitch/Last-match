package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.GameState
import com.example.domain.staff.BoardApprovalResult
import com.example.domain.staff.BoardStaffManagementEngine
import com.example.domain.staff.StaffDepartment
import com.example.domain.staff.StaffInteraction
import com.example.domain.staff.StaffMember
import com.example.domain.staff.StaffPosition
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
import kotlin.math.roundToInt

enum class StaffTab(val title: String) {
    DEPARTMENTS("Departments"),
    RECRUITMENT("Recruitment Market"),
    ADVICE_BOARD("Board & Advice")
}

@Composable
fun BackroomStaffScreen(
    userClub: Club,
    gameState: GameState,
    onBack: () -> Unit,
    onRequestHire: (candidate: StaffMember, salary: Int, years: Int, replacementId: String?) -> BoardApprovalResult,
    onRequestDismiss: (staffId: String) -> BoardApprovalResult,
    onRequestRenew: (staffId: String, newSalary: Int, additionalYears: Int) -> BoardApprovalResult,
    onResolveInteraction: (interactionId: String, optionId: String) -> Unit,
    onRefreshMarket: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableStateOf(StaffTab.DEPARTMENTS) }
    var selectedDepartmentFilter by remember { mutableStateOf<StaffDepartment?>(null) }
    var candidateToHire by remember { mutableStateOf<StaffMember?>(null) }
    var staffToRenew by remember { mutableStateOf<StaffMember?>(null) }
    var staffToDismiss by remember { mutableStateOf<StaffMember?>(null) }
    var boardResultDialog by remember { mutableStateOf<BoardApprovalResult?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PitchDarkBg)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("btn_staff_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "BACKROOM STAFF",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${userClub.name} • ${userClub.staff.size} Staff Members • £${String.format("%,d", userClub.staffWageSpend)}/wk",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            if (selectedTab == StaffTab.RECRUITMENT) {
                IconButton(
                    onClick = onRefreshMarket,
                    modifier = Modifier.testTag("btn_refresh_staff_candidates")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Candidates",
                        tint = EmeraldAccent
                    )
                }
            }
        }

        // Sub-tabs
        TabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = PitchDarkSurface,
            contentColor = EmeraldAccent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                    color = EmeraldAccent
                )
            }
        ) {
            StaffTab.entries.forEach { tab ->
                val badgeCount = when (tab) {
                    StaffTab.ADVICE_BOARD -> gameState.staffInteractions.count { !it.isResolved }
                    else -> 0
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tab.title,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                            if (badgeCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(EmeraldAccent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$badgeCount",
                                        color = PitchDarkBg,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("staff_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            StaffTab.DEPARTMENTS -> {
                DepartmentsView(
                    userClub = userClub,
                    onRenew = { staffToRenew = it },
                    onDismiss = { staffToDismiss = it },
                    onRecruitPosition = { position ->
                        selectedDepartmentFilter = position.department
                        selectedTab = StaffTab.RECRUITMENT
                    }
                )
            }
            StaffTab.RECRUITMENT -> {
                RecruitmentMarketView(
                    userClub = userClub,
                    candidates = gameState.staffCandidates,
                    selectedDepartment = selectedDepartmentFilter,
                    onSelectDepartment = { selectedDepartmentFilter = it },
                    onInitiateHire = { candidateToHire = it }
                )
            }
            StaffTab.ADVICE_BOARD -> {
                AdviceAndBoardView(
                    userClub = userClub,
                    gameState = gameState,
                    onResolveInteraction = onResolveInteraction
                )
            }
        }
    }

    // Hire Request Dialog
    candidateToHire?.let { candidate ->
        HireStaffDialog(
            candidate = candidate,
            userClub = userClub,
            currentSeasonYear = gameState.seasonYear,
            onDismiss = { candidateToHire = null },
            onSubmit = { salary, years, replacementId ->
                candidateToHire = null
                val result = onRequestHire(candidate, salary, years, replacementId)
                boardResultDialog = result
            }
        )
    }

    // Dismiss Staff Dialog
    staffToDismiss?.let { staff ->
        val remainingYears = (staff.contractExpiryYear - gameState.seasonYear).coerceAtLeast(1)
        val severanceCost = staff.weeklySalary * 52L * remainingYears
        AlertDialog(
            onDismissRequest = { staffToDismiss = null },
            containerColor = PitchDarkSurface,
            title = {
                Text(
                    text = "Request Board to Dismiss Staff",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Are you sure you want to request the dismissal of ${staff.firstName} ${staff.lastName} (${staff.position.title})?",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Severance Settlement: £${String.format("%,d", severanceCost)} ($remainingYears year(s) remaining)",
                        color = WarningAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "The board will evaluate whether club solvency and department operations allow this termination.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sid = staff.id
                        staffToDismiss = null
                        val res = onRequestDismiss(sid)
                        boardResultDialog = res
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NegativeRed),
                    modifier = Modifier.testTag("btn_confirm_dismissal")
                ) {
                    Text("Submit to Board")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { staffToDismiss = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Renew Contract Dialog
    staffToRenew?.let { staff ->
        RenewContractDialog(
            staff = staff,
            userClub = userClub,
            onDismiss = { staffToRenew = null },
            onSubmit = { newSalary, years ->
                val sid = staff.id
                staffToRenew = null
                val res = onRequestRenew(sid, newSalary, years)
                boardResultDialog = res
            }
        )
    }

    // Board Approval / Rejection Result Dialog
    boardResultDialog?.let { result ->
        AlertDialog(
            onDismissRequest = { boardResultDialog = null },
            containerColor = PitchDarkSurface,
            icon = {
                Icon(
                    imageVector = if (result.isApproved) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (result.isApproved) PositiveGreen else NegativeRed,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (result.isApproved) "Board Request Approved" else "Board Request Rejected",
                    color = if (result.isApproved) PositiveGreen else NegativeRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = result.reason,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PitchDarkSurfaceVariant, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text(
                                text = "BOARD FINANCIAL & OPERATIONAL BREAKDOWN",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result.financialBreakdown,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { boardResultDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent)
                ) {
                    Text("Understood", color = PitchDarkBg, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// -------------------------------------------------------------
// View 1: Departments View
// -------------------------------------------------------------

@Composable
private fun DepartmentsView(
    userClub: Club,
    onRenew: (StaffMember) -> Unit,
    onDismiss: (StaffMember) -> Unit,
    onRecruitPosition: (StaffPosition) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Club Backroom Overview Hero Card
        item(key = "backroom_overview_hero") {
            val totalStaff = userClub.staff.size
            val totalRecommended = StaffPosition.entries.size
            val avgEffectiveness = if (userClub.staff.isNotEmpty()) {
                userClub.staff.map { com.example.domain.staff.StaffEffectivenessCalculator.calculateOverallEffectiveness(it) }.average().toFloat()
            } else 0f
            val avgColor = when {
                avgEffectiveness >= 75f -> PositiveGreen
                avgEffectiveness >= 55f -> WarningAmber
                else -> NegativeRed
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backroom_overview_hero_card"),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CLUB STAFF OPERATIONS",
                                color = EmeraldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${userClub.name} • Backroom Performance & Capacity",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(avgColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, avgColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${avgEffectiveness.roundToInt()}% Avg Eff",
                                color = avgColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(PitchDarkSurfaceVariant, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text(text = "STAFF APPOINTED", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$totalStaff / $totalRecommended",
                                    color = if (totalStaff >= totalRecommended) PositiveGreen else WarningAmber,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(PitchDarkSurfaceVariant, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text(text = "WEEKLY WAGES", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "£${String.format("%,d", userClub.staffWageSpend)}",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        StaffDepartment.entries.forEach { dept ->
            val positionsInDept = StaffPosition.entries.filter { it.department == dept }
            val staffInDept = userClub.staff.filter { it.department == dept }
            val deptPayroll = staffInDept.sumOf { it.weeklySalary }

            val deptReport = com.example.domain.staff.DepartmentQualityEngine.evaluateDepartment(userClub, dept)
            val deptStatusColor = when {
                deptReport.staffCount == 0 -> NegativeRed
                deptReport.isUnderstaffed -> WarningAmber
                deptReport.staffCount > deptReport.recommendedCount -> EmeraldAccent
                else -> PositiveGreen
            }

            item(key = dept.name) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Department Banner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = dept.title.uppercase(),
                                color = EmeraldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = dept.description,
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "£${String.format("%,d", deptPayroll)}/wk",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Department Quality & Capacity Summary
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dept_quality_${dept.name.lowercase()}"),
                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Quality: ${deptReport.effectiveScore.roundToInt()}%",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    deptReport.headOfDepartment?.let { head ->
                                        Text(
                                            text = "• Head: ${head.firstName.take(1)}. ${head.lastName} (${((deptReport.headCoordinationBonus - 1.0f) * 100).roundToInt()}%)",
                                            color = EmeraldAccent,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .background(deptStatusColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                        .border(1.dp, deptStatusColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = deptReport.operationalStatus,
                                        color = deptStatusColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (deptReport.effectiveScore / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = deptStatusColor,
                                trackColor = PitchDarkCardBorder
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${deptReport.staffCount}/${deptReport.recommendedCount} Staff (${deptReport.operationalStatus})",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Workload Capacity: ${(deptReport.workloadCapacityRatio * 100).roundToInt()}%",
                                    color = if (deptReport.workloadCapacityRatio < 0.65f) WarningAmber else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // For each position in this department, render filled staff members or empty slots
                    positionsInDept.forEach { position ->
                        val matchingStaff = staffInDept.filter { it.position == position }
                        if (matchingStaff.isNotEmpty()) {
                            matchingStaff.forEach { member ->
                                StaffMemberCard(
                                    staff = member,
                                    onRenew = { onRenew(member) },
                                    onDismiss = { onDismiss(member) }
                                )
                            }
                        } else {
                            // Vacant slot
                            VacantPositionCard(
                                position = position,
                                onRecruit = { onRecruitPosition(position) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffMemberCard(
    staff: StaffMember,
    onRenew: () -> Unit,
    onDismiss: () -> Unit
) {
    val effectiveness = com.example.domain.staff.StaffEffectivenessCalculator.calculateOverallEffectiveness(staff)
    val effColor = when {
        effectiveness >= 75f -> PositiveGreen
        effectiveness >= 55f -> WarningAmber
        else -> NegativeRed
    }
    val deptColor = when (staff.department) {
        StaffDepartment.MANAGEMENT -> EmeraldAccent
        StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE -> WarningAmber
        StaffDepartment.TACTICAL_AND_TECHNICAL -> Color(0xFFAB47BC)
        StaffDepartment.RECRUITMENT -> Color(0xFFFF7043)
        StaffDepartment.YOUTH_ACADEMY -> Color(0xFF42A5F5)
    }
    val initials = "${staff.firstName.take(1)}${staff.lastName.take(1)}".uppercase()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_card_${staff.id}"),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Avatar, Name, Position, Effectiveness pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(deptColor.copy(alpha = 0.18f), CircleShape)
                            .border(1.dp, deptColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = deptColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = "${staff.firstName} ${staff.lastName}",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${staff.position.title} • Age ${staff.age} • ${staff.nationality}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (com.example.domain.staff.StaffProgressionEngine.canPromote(staff)) {
                        Box(
                            modifier = Modifier
                                .background(EmeraldAccent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .border(1.dp, EmeraldAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "PROMOTABLE",
                                color = EmeraldAccent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Effectiveness Pill with colored ring
                    Box(
                        modifier = Modifier
                            .background(effColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, effColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(effColor, CircleShape)
                            )
                            Text(
                                text = "${effectiveness.roundToInt()}% Eff",
                                color = effColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .background(PitchDarkSurfaceVariant, RoundedCornerShape(8.dp))
                            .border(0.5.dp, PitchDarkCardBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Rep ${staff.reputation}",
                            color = EmeraldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Details Strip: Salary, Contract, Trust
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PitchDarkSurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Salary: £${String.format("%,d", staff.weeklySalary)}/wk",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Contract: Exp ${staff.contractExpiryYear}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Trust:",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "${staff.managerRelationship}%",
                        color = if (staff.managerRelationship >= 60) PositiveGreen else WarningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Position-Specific Attributes Grid (0-20 scale)
            Text(
                text = "JOB ATTRIBUTES (0–20)",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                staff.position.attributeNames.forEach { attrName ->
                    val value = staff.attributes[attrName] ?: 10
                    AttributeBadge(name = attrName, value = value)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("btn_dismiss_${staff.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonRemove,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Dismiss", fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onRenew,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("btn_renew_${staff.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = PitchDarkBg,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Renew", color = PitchDarkBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VacantPositionCard(
    position: StaffPosition,
    onRecruit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vacant_${position.name.lowercase()}"),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(WarningAmber.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "VACANT",
                            color = WarningAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = position.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = position.description,
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }

            Button(
                onClick = onRecruit,
                colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = EmeraldAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Recruit", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AttributeBadge(name: String, value: Int) {
    val tierColor = when {
        value >= 16 -> PositiveGreen
        value >= 12 -> Color(0xFF4DD0E1) // Cyan
        value >= 8 -> WarningAmber
        else -> NegativeRed
    }

    Box(
        modifier = Modifier
            .background(PitchDarkSurfaceVariant, RoundedCornerShape(6.dp))
            .border(0.5.dp, tierColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = name,
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            // Visual Mini Bar Indicator (0-20 scale)
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(PitchDarkCardBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = (value / 20f).coerceIn(0.05f, 1f))
                        .height(4.dp)
                        .background(tierColor)
                )
            }
            Text(
                text = "$value",
                color = tierColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// -------------------------------------------------------------
// View 2: Recruitment Market View
// -------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecruitmentMarketView(
    userClub: Club,
    candidates: List<StaffMember>,
    selectedDepartment: StaffDepartment?,
    onSelectDepartment: (StaffDepartment?) -> Unit,
    onInitiateHire: (StaffMember) -> Unit
) {
    val filteredCandidates = if (selectedDepartment != null) {
        candidates.filter { it.department == selectedDepartment }
    } else {
        candidates
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Filter Chips
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedDepartment == null,
                onClick = { onSelectDepartment(null) },
                label = { Text("All (${candidates.size})", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldAccent,
                    selectedLabelColor = PitchDarkBg
                )
            )
            StaffDepartment.entries.forEach { dept ->
                val count = candidates.count { it.department == dept }
                FilterChip(
                    selected = selectedDepartment == dept,
                    onClick = { onSelectDepartment(dept) },
                    label = { Text("${dept.title} ($count)", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldAccent,
                        selectedLabelColor = PitchDarkBg
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredCandidates.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No candidates found for this department. Try refreshing the candidate pool.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredCandidates, key = { it.id }) { candidate ->
                    CandidateCard(
                        candidate = candidate,
                        onHire = { onInitiateHire(candidate) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateCard(
    candidate: StaffMember,
    onHire: () -> Unit
) {
    val effectiveness = com.example.domain.staff.StaffEffectivenessCalculator.calculateOverallEffectiveness(candidate)
    val effColor = when {
        effectiveness >= 75f -> PositiveGreen
        effectiveness >= 55f -> WarningAmber
        else -> NegativeRed
    }
    val deptColor = when (candidate.department) {
        StaffDepartment.MANAGEMENT -> EmeraldAccent
        StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE -> WarningAmber
        StaffDepartment.TACTICAL_AND_TECHNICAL -> Color(0xFFAB47BC)
        StaffDepartment.RECRUITMENT -> Color(0xFFFF7043)
        StaffDepartment.YOUTH_ACADEMY -> Color(0xFF42A5F5)
    }
    val initials = "${candidate.firstName.take(1)}${candidate.lastName.take(1)}".uppercase()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("candidate_card_${candidate.id}"),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(deptColor.copy(alpha = 0.18f), CircleShape)
                            .border(1.dp, deptColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = deptColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = "${candidate.firstName} ${candidate.lastName}",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${candidate.position.title} • Age ${candidate.age} • ${candidate.nationality}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(effColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, effColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(effColor, CircleShape)
                            )
                            Text(
                                text = "${effectiveness.roundToInt()}% Eff",
                                color = effColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .background(PitchDarkSurfaceVariant, RoundedCornerShape(8.dp))
                            .border(0.5.dp, PitchDarkCardBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Rep ${candidate.reputation}",
                            color = EmeraldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PitchDarkSurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wage Demands:",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Text(
                    text = "£${String.format("%,d", candidate.weeklySalary)}/wk",
                    color = WarningAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Attributes
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                candidate.position.attributeNames.forEach { attrName ->
                    val value = candidate.attributes[attrName] ?: 10
                    AttributeBadge(name = attrName, value = value)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onHire,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_request_hire_${candidate.id}")
            ) {
                Text(
                    text = "Request Board to Hire",
                    color = PitchDarkBg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// -------------------------------------------------------------
// View 3: Advice & Board Room View
// -------------------------------------------------------------

@Composable
private fun AdviceAndBoardView(
    userClub: Club,
    gameState: GameState,
    onResolveInteraction: (interactionId: String, optionId: String) -> Unit
) {
    val pendingInteractions = gameState.staffInteractions.filter { !it.isResolved }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Boardroom Financial & Quota Overview
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BOARDROOM & PAYROLL SOLVENCY",
                            color = EmeraldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Club Balance: £${String.format("%,d", userClub.balance)}",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val totalWageSpend = userClub.weeklyWageSpend
                    val wageBudget = userClub.weeklyWageBudget
                    val headroom = wageBudget - totalWageSpend

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Player Wages", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "£${String.format("%,d", userClub.playerWageSpend)}/wk", color = TextPrimary, fontSize = 12.sp)
                        }
                        Column {
                            Text(text = "Staff Wages", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "£${String.format("%,d", userClub.staffWageSpend)}/wk", color = TextPrimary, fontSize = 12.sp)
                        }
                        Column {
                            Text(text = "Budget Headroom", color = TextSecondary, fontSize = 10.sp)
                            Text(
                                text = "£${String.format("%,d", headroom)}/wk",
                                color = if (headroom >= 0) PositiveGreen else NegativeRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Department Staffing Allowances:",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    StaffDepartment.entries.forEach { dept ->
                        val currentCount = userClub.staff.count { it.department == dept }
                        val maxAllowed = dept.maxQuota
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = dept.title, color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "$currentCount / $maxAllowed",
                                color = if (currentCount >= maxAllowed) WarningAmber else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Section: Staff Advice & Tactical Inquiries
        item {
            Text(
                text = "STAFF ADVICE & BACKROOM INQUIRIES (${pendingInteractions.size} PENDING)",
                color = EmeraldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        if (pendingInteractions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = PositiveGreen,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Pending Backroom Concerns",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your assistant manager, medical staff, sports scientists, and scouts are satisfied with current plans.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        } else {
            items(pendingInteractions, key = { it.id }) { interaction ->
                InteractionCard(
                    interaction = interaction,
                    onSelectOption = { optionId -> onResolveInteraction(interaction.id, optionId) }
                )
            }
        }
    }
}

@Composable
private fun InteractionCard(
    interaction: StaffInteraction,
    onSelectOption: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_interaction_${interaction.id}"),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = interaction.staffPosition.title,
                        color = EmeraldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = interaction.date,
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${interaction.staffName}: ${interaction.subject}",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = interaction.detail,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                interaction.options.forEach { option ->
                    Button(
                        onClick = { onSelectOption(option.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("interaction_opt_${option.id}")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = option.label,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (option.financialCost > 0) {
                                    Text(
                                        text = "-£${String.format("%,d", option.financialCost)}",
                                        color = WarningAmber,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = option.description,
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Dialogs
// -------------------------------------------------------------

@Composable
private fun HireStaffDialog(
    candidate: StaffMember,
    userClub: Club,
    currentSeasonYear: Int,
    onDismiss: () -> Unit,
    onSubmit: (salary: Int, years: Int, replacementId: String?) -> Unit
) {
    var salaryText by remember { mutableStateOf("${candidate.weeklySalary}") }
    var contractYears by remember { mutableIntStateOf(2) }
    var selectedReplacementId by remember { mutableStateOf<String?>(null) }

    val currentInPosition = userClub.staff.filter { it.position == candidate.position }
    val isQuotaFull = currentInPosition.size >= candidate.position.maxQuotaInClub

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PitchDarkSurface,
        title = {
            Text(
                text = "Request Board to Hire Staff",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column {
                Text(
                    text = "Candidate: ${candidate.firstName} ${candidate.lastName}",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Position: ${candidate.position.title} (${candidate.department.title})",
                    color = EmeraldAccent,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = salaryText,
                    onValueChange = { salaryText = it.filter { c -> c.isDigit() } },
                    label = { Text("Offered Weekly Wage (£)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldAccent,
                        unfocusedBorderColor = PitchDarkCardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Contract Duration: $contractYears Year(s) (Expires ${currentSeasonYear + contractYears})",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3, 4).forEach { years ->
                        FilterChip(
                            selected = contractYears == years,
                            onClick = { contractYears = years },
                            label = { Text("${years}y", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = PitchDarkBg
                            )
                        )
                    }
                }

                if (isQuotaFull && currentInPosition.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Department quota full (${currentInPosition.size}/${candidate.position.maxQuotaInClub}). Choose current staff to replace:",
                        color = WarningAmber,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    currentInPosition.forEach { currentStaff ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReplacementId = currentStaff.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedReplacementId == currentStaff.id) "● " else "○ ",
                                color = EmeraldAccent
                            )
                            Text(
                                text = "${currentStaff.firstName} ${currentStaff.lastName} (£${currentStaff.weeklySalary}/wk)",
                                color = TextPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val salary = salaryText.toIntOrNull() ?: candidate.weeklySalary.toInt()
                    onSubmit(salary, contractYears, selectedReplacementId)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                modifier = Modifier.testTag("btn_submit_hire_to_board")
            ) {
                Text("Submit to Board", color = PitchDarkBg, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun RenewContractDialog(
    staff: StaffMember,
    userClub: Club,
    onDismiss: () -> Unit,
    onSubmit: (salary: Int, years: Int) -> Unit
) {
    var salaryText by remember { mutableStateOf("${staff.weeklySalary}") }
    var additionalYears by remember { mutableIntStateOf(2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PitchDarkSurface,
        title = {
            Text(
                text = "Request Contract Renewal",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column {
                Text(
                    text = "${staff.firstName} ${staff.lastName} (${staff.position.title})",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Current Salary: £${String.format("%,d", staff.weeklySalary)}/wk (Exp: ${staff.contractExpiryYear})",
                    color = TextSecondary,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = salaryText,
                    onValueChange = { salaryText = it.filter { c -> c.isDigit() } },
                    label = { Text("Proposed New Weekly Salary (£)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldAccent,
                        unfocusedBorderColor = PitchDarkCardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Additional Years: $additionalYears (New Expiry: ${staff.contractExpiryYear + additionalYears})",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3).forEach { years ->
                        FilterChip(
                            selected = additionalYears == years,
                            onClick = { additionalYears = years },
                            label = { Text("+${years}y", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = PitchDarkBg
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val salary = salaryText.toIntOrNull() ?: staff.weeklySalary.toInt()
                    onSubmit(salary, additionalYears)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                modifier = Modifier.testTag("btn_submit_renewal_to_board")
            ) {
                Text("Submit to Board", color = PitchDarkBg, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
