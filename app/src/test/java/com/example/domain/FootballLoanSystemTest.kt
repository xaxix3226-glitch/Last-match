package com.example.domain

import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.domain.loan.AiLoanDirectorEngine
import com.example.domain.loan.LoanAgreement
import com.example.domain.loan.LoanDevelopmentEngine
import com.example.domain.loan.LoanDurationType
import com.example.domain.loan.LoanExecutionEngine
import com.example.domain.loan.LoanOfferTerms
import com.example.domain.loan.LoanStatus
import com.example.domain.loan.PurchaseOptionType
import com.example.domain.tactics.TeamTactics
import com.example.world.model.ClubFacilities
import com.example.world.model.ClubFinances
import com.example.world.model.Nationality
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FootballLoanSystemTest {

    private fun createTestPlayer(
        id: String,
        name: String,
        age: Int = 19,
        ca: Int = 72,
        pa: Int = 85,
        wage: Long = 10_000L,
        contractExpiry: Int = 2029
    ): Player {
        return Player(
            id = id,
            name = name,
            age = age,
            position = Position.ST,
            pace = 78,
            passing = 72,
            shooting = 74,
            defending = 45,
            stamina = 80,
            morale = 80,
            currentAbility = ca,
            potentialAbility = pa,
            contractExpiryYear = contractExpiry,
            weeklyWage = wage
        )
    }

    private fun createTestClub(
        id: String,
        name: String,
        squad: List<Player>,
        isUser: Boolean = false,
        balance: Long = 20_000_000L,
        transferBudget: Long = 10_000_000L,
        weeklyWageBudget: Long = 300_000L
    ): Club {
        val starters = squad.take(11).map { it.id }
        val subs = squad.drop(11).take(7).map { it.id }
        return Club(
            id = id,
            name = name,
            shortName = name.take(3).uppercase(),
            primaryColor = 0xFF123456L,
            secondaryColor = 0xFF654321L,
            isUserControlled = isUser,
            squad = squad,
            startingLineupIds = starters,
            substituteIds = subs,
            formation = Formation.F_4_4_2,
            mentality = Mentality.BALANCED,
            balance = balance,
            transferBudget = transferBudget,
            weeklyWageBudget = weeklyWageBudget,
            tactics = TeamTactics()
        )
    }

    private fun createTestWorldDatabase(clubs: List<Club>): WorldDatabase {
        val wClubs = clubs.associate { club ->
            club.id to WorldClub(
                id = club.id,
                name = club.name,
                shortName = club.shortName,
                countryId = "nat_eng",
                competitionId = "comp_eng_tier1",
                reputation = 75,
                primaryColor = club.primaryColor,
                secondaryColor = club.secondaryColor,
                managerId = null,
                finances = ClubFinances(club.balance, club.transferBudget, club.weeklyWageBudget, club.weeklyWageSpend),
                facilities = ClubFacilities(15, 15, 40000, "${club.name} Stadium"),
                playerIds = club.squad.map { it.id }
            )
        }
        val wPlayers = clubs.flatMap { it.squad }.associate { p ->
            p.id to WorldPlayer(
                id = p.id,
                name = p.name,
                age = p.age,
                nationalityId = "nat_eng",
                clubId = clubs.firstOrNull { c -> c.squad.any { it.id == p.id } }?.id ?: "",
                position = p.position,
                pace = p.pace,
                passing = p.passing,
                shooting = p.shooting,
                defending = p.defending,
                stamina = p.stamina,
                morale = p.morale,
                potential = p.pa,
                currentAbility = p.ca,
                personality = p.personality,
                birthYear = 2026 - p.age,
                contractExpiryYear = p.contractExpiryYear
            )
        }
        val nats = mapOf("nat_eng" to Nationality("nat_eng", "English", "nat_eng", listOf("Harry"), listOf("Smith")))
        return WorldDatabase(
            countries = emptyMap(),
            nationalities = nats,
            competitions = emptyMap(),
            clubs = wClubs,
            managers = emptyMap(),
            players = wPlayers
        )
    }

    @Test
    fun testValidLoanAgreementExecutionAndFinancialLedger() {
        val player = createTestPlayer("p_loan_target", "Young Prodigy", age = 19, ca = 74, pa = 88, wage = 10_000L, contractExpiry = 2029)
        val parentSquad = listOf(player) + (1..15).map { createTestPlayer("parent_sq_$it", "Parent Player $it") }
        val borrowerSquad = (1..15).map { createTestPlayer("borrow_sq_$it", "Borrower Player $it") }

        val parentClub = createTestClub("club_arsenal", "Arsenal", parentSquad, balance = 50_000_000L, transferBudget = 30_000_000L)
        val borrowingClub = createTestClub("club_everton", "Everton", borrowerSquad, isUser = true, balance = 15_000_000L, transferBudget = 8_000_000L)

        val gameState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = borrowingClub.id,
            clubs = listOf(parentClub, borrowingClub),
            fixtures = emptyList(),
            calendarDate = "2026-08-15" // In summer transfer window
        )
        val worldDb = createTestWorldDatabase(listOf(parentClub, borrowingClub))

        val terms = LoanOfferTerms(
            durationType = LoanDurationType.FULL_SEASON,
            upfrontFee = 500_000L,
            wageContributionPercent = 75,
            canRecallEarly = true,
            canBeExtended = true,
            purchaseOptionType = PurchaseOptionType.OPTIONAL_PURCHASE,
            purchaseOptionPrice = 12_000_000L
        )

        val result = LoanExecutionEngine.executeLoanAgreement(
            gameState = gameState,
            worldDatabase = worldDb,
            playerId = player.id,
            parentClubId = parentClub.id,
            borrowingClubId = borrowingClub.id,
            terms = terms
        )

        assertTrue(result.success)
        assertNotNull(result.agreement)
        val ag = result.agreement!!

        // 1. Agreement parameters verified
        assertEquals(player.id, ag.playerId)
        assertEquals(parentClub.id, ag.parentClubId)
        assertEquals(borrowingClub.id, ag.borrowingClubId)
        assertEquals(500_000L, ag.upfrontFee)
        assertEquals(75, ag.wageContributionPercent)
        assertEquals(25, ag.parentClubWagePercent)
        assertEquals(LoanStatus.ACTIVE, ag.status)
        assertEquals(PurchaseOptionType.OPTIONAL_PURCHASE, ag.purchaseOptionType)
        assertEquals(12_000_000L, ag.purchaseOptionPrice)

        // 2. Financial ledger and budget checks:
        val updatedBorrower = result.updatedGameState.clubs.first { it.id == borrowingClub.id }
        val updatedParent = result.updatedGameState.clubs.first { it.id == parentClub.id }

        assertEquals(15_000_000L - 500_000L, updatedBorrower.balance)
        assertEquals(8_000_000L - 500_000L, updatedBorrower.transferBudget)
        assertEquals(50_000_000L + 500_000L, updatedParent.balance)

        // 3. No duplicate player, correct squad migration:
        assertFalse(updatedParent.squad.any { it.id == player.id })
        assertFalse(updatedParent.startingLineupIds.contains(player.id))
        assertTrue(updatedBorrower.squad.any { it.id == player.id })

        val playerInBorrower = updatedBorrower.squad.first { it.id == player.id }
        assertEquals(parentClub.id, playerInBorrower.loanedFromClubId)
        assertEquals(ag.id, playerInBorrower.loanAgreementId)
        assertEquals(7_500L, playerInBorrower.weeklyWage) // 75% of 10,000
        assertEquals(10_000L, playerInBorrower.originalWeeklyWage)
    }

    @Test
    fun testRejectionOfInvalidLoanAgreements() {
        val player = createTestPlayer("p_inv", "Test Player", age = 20, wage = 50_000L, contractExpiry = 2027)
        val parentSquad = listOf(player) + (1..15).map { createTestPlayer("par_$it", "Parent $it") }
        val borrowerSquad = (1..15).map { createTestPlayer("bor_$it", "Borrower $it") }

        val parentClub = createTestClub("club_a", "Club A", parentSquad)
        val poorClub = createTestClub("club_poor", "Poor Club", borrowerSquad, balance = 50_000L, transferBudget = 50_000L, weeklyWageBudget = 10_000L)

        val gameState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = "club_a",
            clubs = listOf(parentClub, poorClub),
            fixtures = emptyList(),
            calendarDate = "2026-08-15"
        )

        // 1. Same club loan
        val resSameClub = LoanExecutionEngine.validateLoanAgreement(
            gameState, player.id, parentClub.id, parentClub.id, LoanOfferTerms()
        )
        assertFalse(resSameClub.isValid)
        assertTrue(resSameClub.errorMessage!!.contains("Cannot loan a player to the same club"))

        // 2. Insufficient funds for upfront fee
        val termsExpensiveFee = LoanOfferTerms(upfrontFee = 500_000L)
        val resExpensive = LoanExecutionEngine.validateLoanAgreement(
            gameState, player.id, parentClub.id, poorClub.id, termsExpensiveFee
        )
        assertFalse(resExpensive.isValid)
        assertTrue(resExpensive.errorMessage!!.contains("insufficient"))

        // 3. Wage contribution exceeds wage budget
        val termsHighWage = LoanOfferTerms(upfrontFee = 0L, wageContributionPercent = 100)
        val resWage = LoanExecutionEngine.validateLoanAgreement(
            gameState, player.id, parentClub.id, poorClub.id, termsHighWage
        )
        assertFalse(resWage.isValid)
        assertTrue(resWage.errorMessage!!.contains("wage budget"))

        // 4. Closed transfer window
        val closedWindowState = gameState.copy(calendarDate = "2026-11-15") // November is closed
        val resClosed = LoanExecutionEngine.validateLoanAgreement(
            closedWindowState, player.id, parentClub.id, poorClub.id, LoanOfferTerms(), ignoreWindowForEmergency = false
        )
        assertFalse(resClosed.isValid)
        assertTrue(resClosed.errorMessage!!.contains("closed"))
    }

    @Test
    fun testRecallContractualPermissionsAndWindowRules() {
        val player = createTestPlayer("p_recall_target", "Recall Star", wage = 12_000L, contractExpiry = 2029)
        val parentSquad = listOf(player) + (1..15).map { createTestPlayer("p1_$it", "P1 $it") }
        val borrowerSquad = (1..15).map { createTestPlayer("b1_$it", "B1 $it") }

        val parentClub = createTestClub("club_parent", "Parent FC", parentSquad, isUser = true)
        val borrowingClub = createTestClub("club_borrow", "Borrower United", borrowerSquad)

        val gameState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = parentClub.id,
            clubs = listOf(parentClub, borrowingClub),
            fixtures = emptyList(),
            calendarDate = "2026-08-10"
        )
        val worldDb = createTestWorldDatabase(listOf(parentClub, borrowingClub))

        // Create agreement with canRecallEarly = false
        val noRecallTerms = LoanOfferTerms(canRecallEarly = false)
        val noRecallExec = LoanExecutionEngine.executeLoanAgreement(
            gameState, worldDb, player.id, parentClub.id, borrowingClub.id, noRecallTerms
        )
        assertTrue(noRecallExec.success)
        val noRecallAgreementId = noRecallExec.agreement!!.id

        // Attempt early recall -> Should be blocked contractually
        val recallBlocked = LoanExecutionEngine.recallPlayerFromLoan(
            noRecallExec.updatedGameState, noRecallExec.updatedWorldDatabase, noRecallAgreementId
        )
        assertFalse(recallBlocked.success)
        assertTrue(recallBlocked.errorMessage!!.contains("prohibited"))

        // Create agreement with canRecallEarly = true
        val recallAllowedTerms = LoanOfferTerms(canRecallEarly = true)
        val recallAllowedExec = LoanExecutionEngine.executeLoanAgreement(
            gameState, worldDb, player.id, parentClub.id, borrowingClub.id, recallAllowedTerms
        )
        val allowedAgreementId = recallAllowedExec.agreement!!.id

        // Recall during open window
        val recallSuccess = LoanExecutionEngine.recallPlayerFromLoan(
            recallAllowedExec.updatedGameState, recallAllowedExec.updatedWorldDatabase, allowedAgreementId
        )
        assertTrue(recallSuccess.success)
        assertEquals(LoanStatus.RECALLED, recallSuccess.agreement!!.status)

        // Verify player is back in parent squad with original wage restored
        val restoredParent = recallSuccess.updatedGameState.clubs.first { it.id == parentClub.id }
        val restoredBorrower = recallSuccess.updatedGameState.clubs.first { it.id == borrowingClub.id }

        assertTrue(restoredParent.squad.any { it.id == player.id })
        assertFalse(restoredBorrower.squad.any { it.id == player.id })

        val returnedPlayer = restoredParent.squad.first { it.id == player.id }
        assertNull(returnedPlayer.loanedFromClubId)
        assertNull(returnedPlayer.loanAgreementId)
        assertEquals(12_000L, returnedPlayer.weeklyWage)
    }

    @Test
    fun testLoanExtensionAndOptionToBuyExecution() {
        val player = createTestPlayer("p_buy_target", "Future Star", wage = 8_000L, contractExpiry = 2029)
        val parentClub = createTestClub("club_p", "Parent Club", listOf(player) + (1..15).map { createTestPlayer("p_$it", "P $it") })
        val borrowingClub = createTestClub("club_b", "Borrowing Club", (1..15).map { createTestPlayer("b_$it", "B $it") },
            balance = 30_000_000L, transferBudget = 25_000_000L)

        val gameState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = borrowingClub.id,
            clubs = listOf(parentClub, borrowingClub),
            fixtures = emptyList(),
            calendarDate = "2026-08-10"
        )
        val worldDb = createTestWorldDatabase(listOf(parentClub, borrowingClub))

        val terms = LoanOfferTerms(
            durationType = LoanDurationType.FULL_SEASON,
            upfrontFee = 0L,
            wageContributionPercent = 100,
            canRecallEarly = false,
            canBeExtended = true,
            purchaseOptionType = PurchaseOptionType.OPTIONAL_PURCHASE,
            purchaseOptionPrice = 8_000_000L
        )

        val loanExec = LoanExecutionEngine.executeLoanAgreement(
            gameState, worldDb, player.id, parentClub.id, borrowingClub.id, terms
        )
        assertTrue(loanExec.success)
        val agreement = loanExec.agreement!!

        // Test Loan Extension
        val extendRes = LoanExecutionEngine.extendLoanAgreement(
            loanExec.updatedGameState, loanExec.updatedWorldDatabase, agreement.id, additionalMonths = 12
        )
        assertTrue(extendRes.success)
        assertEquals(24, extendRes.agreement!!.durationMonths)

        // Test Purchase Clause Execution
        val buyRes = LoanExecutionEngine.executePurchaseClause(
            extendRes.updatedGameState, extendRes.updatedWorldDatabase, agreement.id
        )
        assertTrue(buyRes.success)
        assertEquals(LoanStatus.COMPLETED_PURCHASED, buyRes.agreement!!.status)

        val finalBorrower = buyRes.updatedGameState.clubs.first { it.id == borrowingClub.id }
        val finalParent = buyRes.updatedGameState.clubs.first { it.id == parentClub.id }

        // Borrower paid 8M, parent received 8M
        assertEquals(30_000_000L - 8_000_000L, finalBorrower.balance)
        assertEquals(parentClub.balance + 8_000_000L, finalParent.balance)

        val permanentPlayer = finalBorrower.squad.first { it.id == player.id }
        assertNull(permanentPlayer.loanedFromClubId)
        assertNull(permanentPlayer.loanAgreementId)
        assertTrue(permanentPlayer.contractExpiryYear >= 2029)
    }

    @Test
    fun testAutomaticReturnOnExpiryAndCareerHistoryPreservation() {
        val player = createTestPlayer("p_expire_target", "Expiring Loaner", wage = 10_000L, contractExpiry = 2029)
        val parentClub = createTestClub("c_par", "Parent FC", listOf(player) + (1..15).map { createTestPlayer("cp_$it", "CP $it") })
        val borrowingClub = createTestClub("c_bor", "Borrower FC", (1..15).map { createTestPlayer("cb_$it", "CB $it") })

        val gameState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = parentClub.id,
            clubs = listOf(parentClub, borrowingClub),
            fixtures = emptyList(),
            calendarDate = "2026-08-10"
        )
        val worldDb = createTestWorldDatabase(listOf(parentClub, borrowingClub))

        val loanExec = LoanExecutionEngine.executeLoanAgreement(
            gameState, worldDb, player.id, parentClub.id, borrowingClub.id, LoanOfferTerms()
        )
        val agreement = loanExec.agreement!!

        // Advance calendar past end date
        val expiredDate = "2027-06-05"
        val expiryRes = LoanExecutionEngine.processExpiredLoans(
            loanExec.updatedGameState, loanExec.updatedWorldDatabase, currentCalendarDate = expiredDate
        )

        assertTrue(expiryRes.success)
        val postExpiryBorrower = expiryRes.updatedGameState.clubs.first { it.id == borrowingClub.id }
        val postExpiryParent = expiryRes.updatedGameState.clubs.first { it.id == parentClub.id }

        // Player must be returned to parent club
        assertFalse(postExpiryBorrower.squad.any { it.id == player.id })
        assertTrue(postExpiryParent.squad.any { it.id == player.id })

        val returnedPlayer = postExpiryParent.squad.first { it.id == player.id }
        assertNull(returnedPlayer.loanedFromClubId)
        // Career history must record the spell with borrowing club
        assertTrue(returnedPlayer.careerHistory.any { it.clubName == borrowingClub.name })
    }

    @Test
    fun testLoanDevelopmentAndPotentialCeilingConstraint() {
        val player = createTestPlayer("p_dev_target", "Developing Starlet", age = 18, ca = 70, pa = 75, wage = 5_000L)
        val borrowingClub = createTestClub("c_dev_bor", "Development FC", listOf(player) + (1..15).map { createTestPlayer("d_$it", "D $it") })
        val parentClub = createTestClub("c_dev_par", "Big Parent FC", (1..15).map { createTestPlayer("bp_$it", "BP $it") })

        val agreement = LoanAgreement(
            id = "loan_test_dev",
            playerId = player.id,
            playerName = player.name,
            playerPosition = player.position,
            playerAge = player.age,
            parentClubId = parentClub.id,
            parentClubName = parentClub.name,
            borrowingClubId = borrowingClub.id,
            borrowingClubName = borrowingClub.name,
            startDate = "2026-08-10",
            endDate = "2027-05-31",
            seasonYear = 2026,
            initialCa = 70,
            currentCa = 70,
            pa = 75
        )

        val playerWithLoan = player.copy(loanedFromClubId = parentClub.id, loanAgreementId = agreement.id)
        val updatedBorrowingClub = borrowingClub.copy(squad = listOf(playerWithLoan) + borrowingClub.squad.drop(1))

        var state = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = parentClub.id,
            clubs = listOf(parentClub, updatedBorrowingClub),
            fixtures = emptyList(),
            activeLoans = listOf(agreement)
        )
        val worldDb = createTestWorldDatabase(listOf(parentClub, updatedBorrowingClub))

        // Run multiple loan development cycles
        for (m in 1..25) {
            state = state.copy(currentMatchday = m)
            val devResult = LoanDevelopmentEngine.processLoanDevelopment(state, worldDb, seed = m.toLong())
            state = devResult.updatedGameState
        }

        val developedBorrower = state.clubs.first { it.id == borrowingClub.id }
        val devPlayer = developedBorrower.squad.first { it.id == player.id }
        val updatedAgreement = state.activeLoans.first { it.id == agreement.id }

        // CA must improve but NEVER exceed PA ceiling (75)
        assertTrue("CA should increase with match participation", devPlayer.ca >= 70)
        assertTrue("CA must never exceed PA ceiling (${player.pa}), but was ${devPlayer.ca}", devPlayer.ca <= player.pa)
        assertTrue(updatedAgreement.appearancesOnLoan > 0)
        assertTrue(updatedAgreement.minutesOnLoan > 0)
    }

    @Test
    fun testAiLoanDirectorNoDuplicateOrConflictingLoans() {
        val p1 = createTestPlayer("ai_p1", "AI Prospect 1", age = 19, ca = 68, pa = 82)
        val p2 = createTestPlayer("ai_p2", "AI Prospect 2", age = 20, ca = 70, pa = 80)

        val aiLender = createTestClub("ai_lender", "Lender FC", listOf(p1, p2) + (1..16).map { createTestPlayer("l_$it", "L $it") })
        val aiBorrower = createTestClub("ai_borrower", "Borrower FC", (1..15).map { createTestPlayer("b_$it", "B $it") })

        var state = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = "user_club",
            clubs = listOf(aiLender, aiBorrower),
            fixtures = emptyList(),
            calendarDate = "2026-08-15"
        )
        val worldDb = createTestWorldDatabase(listOf(aiLender, aiBorrower))

        // Process AI loan market across multiple matchdays
        for (m in 1..10) {
            state = state.copy(currentMatchday = m)
            val aiStep = AiLoanDirectorEngine.processMatchdayAiLoans(state, worldDb, seed = m.toLong())
            state = aiStep.updatedGameState
        }

        // Verify all player IDs in active loans are strictly unique
        val loanedPlayerIds = state.activeLoans.filter { it.isActive }.map { it.playerId }
        assertEquals("No player can have multiple active loan agreements", loanedPlayerIds.size, loanedPlayerIds.toSet().size)

        // Verify total squad sizes and no duplicate player instances
        val allSquadPlayerIds = state.clubs.flatMap { it.squad.map { p -> p.id } }
        assertEquals("No player should be duplicated in squads across clubs", allSquadPlayerIds.size, allSquadPlayerIds.toSet().size)
    }
}
