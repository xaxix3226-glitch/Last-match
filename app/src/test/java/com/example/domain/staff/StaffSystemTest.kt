package com.example.domain.staff

import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StaffSystemTest {

    @Test
    fun testAllFourteenPositionsHaveCorrectAttributesAndValidScales() {
        val allPositions = StaffPosition.entries
        assertEquals("There must be exactly 14 backroom staff positions", 14, allPositions.size)

        val positionsByDept = allPositions.groupBy { it.department }
        assertEquals(5, positionsByDept.size)

        // Management (2)
        val mgmt = positionsByDept[StaffDepartment.MANAGEMENT]!!
        assertEquals(2, mgmt.size)
        assertTrue(mgmt.contains(StaffPosition.ASSISTANT_MANAGER))
        assertTrue(mgmt.contains(StaffPosition.FIRST_TEAM_COACH))

        // Medical & Sports Science (4)
        val med = positionsByDept[StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE]!!
        assertEquals(4, med.size)
        assertTrue(med.contains(StaffPosition.HEAD_OF_MEDICAL))
        assertTrue(med.contains(StaffPosition.PHYSIOTHERAPIST))
        assertTrue(med.contains(StaffPosition.SPORTS_SCIENTIST))
        assertTrue(med.contains(StaffPosition.FITNESS_COACH))

        // Tactical & Technical (3)
        val tac = positionsByDept[StaffDepartment.TACTICAL_AND_TECHNICAL]!!
        assertEquals(3, tac.size)
        assertTrue(tac.contains(StaffPosition.GOALKEEPING_COACH))
        assertTrue(tac.contains(StaffPosition.SET_PIECE_COACH))
        assertTrue(tac.contains(StaffPosition.TECHNICAL_DIRECTOR))

        // Recruitment (3)
        val rec = positionsByDept[StaffDepartment.RECRUITMENT]!!
        assertEquals(3, rec.size)
        assertTrue(rec.contains(StaffPosition.CHIEF_SCOUT))
        assertTrue(rec.contains(StaffPosition.FIRST_TEAM_SCOUT))
        assertTrue(rec.contains(StaffPosition.YOUTH_SCOUT))

        // Youth (2)
        val youth = positionsByDept[StaffDepartment.YOUTH_ACADEMY]!!
        assertEquals(2, youth.size)
        assertTrue(youth.contains(StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT))
        assertTrue(youth.contains(StaffPosition.YOUTH_COACH))

        // Verify each position has expected position-specific attribute count
        assertEquals(8, StaffPosition.ASSISTANT_MANAGER.attributeNames.size)
        assertEquals(8, StaffPosition.FIRST_TEAM_COACH.attributeNames.size)
        assertEquals(7, StaffPosition.HEAD_OF_MEDICAL.attributeNames.size)
        assertEquals(6, StaffPosition.PHYSIOTHERAPIST.attributeNames.size)
        assertEquals(6, StaffPosition.SPORTS_SCIENTIST.attributeNames.size)
        assertEquals(7, StaffPosition.FITNESS_COACH.attributeNames.size)
        assertEquals(7, StaffPosition.GOALKEEPING_COACH.attributeNames.size)
        assertEquals(6, StaffPosition.SET_PIECE_COACH.attributeNames.size)
        assertEquals(8, StaffPosition.TECHNICAL_DIRECTOR.attributeNames.size)
        assertEquals(7, StaffPosition.CHIEF_SCOUT.attributeNames.size)
        assertEquals(6, StaffPosition.FIRST_TEAM_SCOUT.attributeNames.size)
        assertEquals(6, StaffPosition.YOUTH_SCOUT.attributeNames.size)
        assertEquals(7, StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT.attributeNames.size)
        assertEquals(6, StaffPosition.YOUTH_COACH.attributeNames.size)

        // Verify generated staff attributes adhere to strict 0-20 scale
        allPositions.forEach { pos ->
            val staff = StaffGenerator.generateStaffMember(
                position = pos,
                clubId = "c_test",
                targetReputation = 75,
                seed = 1000L + pos.ordinal
            )
            assertEquals(pos, staff.position)
            assertEquals(pos.department, staff.department)
            assertTrue("Reputation must be 1-100", staff.reputation in 1..100)
            assertTrue("Salary must be positive", staff.weeklySalary > 0)

            staff.attributes.forEach { (attrName, value) ->
                assertTrue(
                    "Attribute $attrName for ${pos.name} must be within 0-20, got $value",
                    value in 0..20
                )
            }
        }
    }

    @Test
    fun testBoardEvaluationApproveAndRejectCriteria() {
        val clubStaff = StaffGenerator.generateClubStaff("c_test", reputation = 75, seed = 42L)
        val testClub = Club(
            id = "c_test",
            name = "Test United",
            shortName = "Test",
            primaryColor = 0xFF000000,
            secondaryColor = 0xFFFFFFFF,
            balance = 10_000_000L,
            weeklyWageBudget = 600_000L,
            staff = clubStaff
        )

        // 1. Quota Rejection Test:
        // Try hiring an Assistant Manager when the club already has one, without replacement
        val candidateAsst = StaffGenerator.generateStaffMember(
            position = StaffPosition.ASSISTANT_MANAGER,
            targetReputation = 80,
            seed = 99L
        )
        val quotaRejectResult = BoardStaffManagementEngine.evaluateHireRequest(
            club = testClub,
            candidate = candidateAsst,
            proposedSalary = candidateAsst.weeklySalary,
            proposedContractYears = 2,
            proposedReplacementId = null
        )
        assertFalse("Hiring above quota without replacement must be rejected", quotaRejectResult.isApproved)
        assertTrue(quotaRejectResult.reason.contains("quota", ignoreCase = true))

        // 2. Replacement Approval Test:
        // Replacing current Assistant Manager should pass the quota check
        val currentAsstId = testClub.assistantManager!!.id
        val replacementResult = BoardStaffManagementEngine.evaluateHireRequest(
            club = testClub,
            candidate = candidateAsst,
            proposedSalary = candidateAsst.weeklySalary,
            proposedContractYears = 2,
            proposedReplacementId = currentAsstId
        )
        assertTrue("Replacing staff member must be approved if within finances", replacementResult.isApproved)

        // 3. Wage Exceeded Rejection Test:
        // Try hiring with exorbitant wage exceeding weekly wage headroom
        val highWageCandidate = candidateAsst.copy(weeklySalary = 700_000L)
        val wageRejectResult = BoardStaffManagementEngine.evaluateHireRequest(
            club = testClub,
            candidate = highWageCandidate,
            proposedSalary = 700_000L,
            proposedContractYears = 2,
            proposedReplacementId = currentAsstId
        )
        assertFalse("Exceeding wage headroom must be rejected", wageRejectResult.isApproved)
        assertTrue(wageRejectResult.reason.contains("budget", ignoreCase = true) || wageRejectResult.reason.contains("wage", ignoreCase = true))

        // 4. Dismissal and Severance Evaluation Test:
        val dismissResult = BoardStaffManagementEngine.evaluateDismissalRequest(
            club = testClub,
            staffId = currentAsstId,
            currentSeasonYear = 2026
        )
        assertTrue("Dismissal within club solvency must be approved", dismissResult.isApproved)
        assertTrue(dismissResult.financialBreakdown.contains("Severance", ignoreCase = true))

        // Execute dismissal and verify severance deducted and staff removed
        val (updatedClub, dismissedStaff) = BoardStaffManagementEngine.executeDismissal(
            club = testClub,
            staffId = currentAsstId,
            currentSeasonYear = 2026
        )
        assertNotNull(dismissedStaff)
        assertTrue(updatedClub.balance < testClub.balance)
        assertFalse(updatedClub.staff.any { it.id == currentAsstId })

        // 5. Contract Renewal Evaluation:
        val renewResult = BoardStaffManagementEngine.evaluateRenewalRequest(
            club = testClub,
            staffId = currentAsstId,
            newSalary = 8_000,
            additionalYears = 2
        )
        assertTrue("Renewal within wage headroom must be approved", renewResult.isApproved)
    }

    @Test
    fun testGameplayEffectsOfStaffAttributes() {
        val staffList = StaffGenerator.generateClubStaff("c_test", reputation = 85, seed = 555L)
        val club = Club(
            id = "c_test",
            name = "Test FC",
            shortName = "Test",
            primaryColor = 0xFF000000,
            secondaryColor = 0xFFFFFFFF,
            staff = staffList
        )

        // 1. First team coaching rating
        val coachingRating = StaffEffectEngine.calculateFirstTeamCoachingRating(club)
        assertTrue("Coaching rating must be between 1 and 20", coachingRating in 1..20)

        // 2. Effective medical staff mapping
        val medStaff = StaffEffectEngine.getEffectiveMedicalStaff(club)
        assertTrue("Head physio rating must be 1-20", medStaff.headPhysioRating in 1..20)
        assertTrue("Sports scientist rating must be 1-20", medStaff.sportsScientistRating in 1..20)

        // 3. Goalkeeping coach bonus
        val gkBonus = StaffEffectEngine.calculateGoalkeeperCoachBonus(club)
        assertTrue("GK coach bonus must be within realistic bounds", gkBonus in -0.05..0.05)

        // 4. Set-piece coach multipliers
        val (spAtt, spDef) = StaffEffectEngine.calculateSetPieceMultipliers(club)
        assertTrue("Set-piece attack multiplier must be valid", spAtt in 0.80..1.40)
        assertTrue("Set-piece defence multiplier must be valid", spDef in 0.80..1.40)

        // 5. Technical director discounts
        val (feeDiscount, wageDiscount) = StaffEffectEngine.calculateTechnicalDirectorDiscounts(club)
        assertTrue("Transfer fee discount must be valid percentage", feeDiscount in 0.0f..0.20f)
        assertTrue("Wage discount must be valid percentage", wageDiscount in 0.0f..0.20f)

        // 6. Youth Academy Quality Boost
        val academyBoost = StaffEffectEngine.calculateYouthAcademyIntakeQuality(club)
        assertTrue("Academy intake boost must be non-negative", academyBoost >= 0)

        // 7. Tactical advice from Assistant Manager
        val advice = StaffEffectEngine.generateAssistantManagerTacticalAdvice(club, null)
        assertNotNull(advice)
        assertTrue(advice.isNotEmpty())
    }

    @Test
    fun testStaffPayrollDeductionAndClubFinances() {
        val staffList = StaffGenerator.generateClubStaff("c_test", reputation = 75, seed = 77L)
        val club = Club(
            id = "c_test",
            name = "Test Club",
            shortName = "Test",
            primaryColor = 0xFF000000,
            secondaryColor = 0xFFFFFFFF,
            staff = staffList
        )

        val totalStaffWages = staffList.sumOf { it.weeklySalary.toLong() }
        assertEquals(totalStaffWages, club.staffWageSpend)
        assertEquals(club.playerWageSpend + totalStaffWages, club.weeklyWageSpend)
    }

    @Test
    fun testStaffInteractionsAndResolution() {
        val staffList = StaffGenerator.generateClubStaff("c_test", reputation = 80, seed = 88L)
        val club = Club(
            id = "c_test",
            name = "Test Club",
            shortName = "Test",
            primaryColor = 0xFF000000,
            secondaryColor = 0xFFFFFFFF,
            staff = staffList,
            balance = 15_000_000L
        )

        val interactions = StaffInteractionEngine.evaluateStaffInteractions(
            club = club,
            currentMatchday = 2,
            calendarDate = "2026-08-15",
            recentMatchResult = null,
            existingInteractions = emptyList(),
            seed = 123L
        )

        assertTrue("Must generate staff advice/interactions", interactions.isNotEmpty())
        val firstInteraction = interactions.first()
        assertTrue("Interaction must have at least 2 options", firstInteraction.options.size >= 2)

        val gameState = GameState(
            userClubId = club.id,
            clubs = listOf(club),
            fixtures = emptyList(),
            staffInteractions = interactions
        )

        val chosenOption = firstInteraction.options.first()
        val (updatedState, resolved) = StaffInteractionEngine.resolveInteraction(
            gameState = gameState,
            interactionId = firstInteraction.id,
            optionId = chosenOption.id
        )

        assertNotNull(resolved)
        assertTrue(resolved!!.isResolved)
        assertEquals(chosenOption.id, resolved.selectedOptionId)
        val targetInteractionInState = updatedState.staffInteractions.first { it.id == firstInteraction.id }
        assertTrue(targetInteractionInState.isResolved)
    }

    @Test
    fun testAiClubsStaffGenerationAndParity() {
        val initialGameState = DefaultDataFactory.createInitialGameState()

        // Every club (user and CPU) must have staff initialized
        initialGameState.clubs.forEach { club ->
            assertTrue("Club ${club.name} must have backroom staff", club.staff.isNotEmpty())
            assertTrue("Club ${club.name} staff wage spend must be positive", club.staffWageSpend > 0)
            assertNotNull("Club ${club.name} must have an Assistant Manager", club.assistantManager)
            assertNotNull("Club ${club.name} must have a Head of Medical", club.headOfMedicalStaff)
        }

        // Candidate pool must be available
        assertTrue("Initial staff candidate pool must be populated", initialGameState.staffCandidates.isNotEmpty())
    }
}
