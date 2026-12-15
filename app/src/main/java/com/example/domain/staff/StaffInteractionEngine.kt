package com.example.domain.staff

import com.example.data.model.Club
import com.example.data.model.GameState
import java.util.Random
import java.util.UUID

/**
 * Generates and processes consequential interactions between Backroom Staff, Manager, and Board.
 */
object StaffInteractionEngine {

    /**
     * Checks and generates consequential staff interactions during calendar advances.
     */
    fun evaluateStaffInteractions(
        club: Club,
        currentMatchday: Int,
        calendarDate: String,
        recentMatchResult: com.example.data.model.MatchResult? = null,
        existingInteractions: List<StaffInteraction> = emptyList(),
        seed: Long? = null
    ): List<StaffInteraction> {
        val dummyState = GameState(
            userClubId = club.id,
            clubs = listOf(club),
            fixtures = emptyList(),
            currentMatchday = currentMatchday,
            calendarDate = calendarDate,
            activeMatchResult = recentMatchResult,
            staffInteractions = existingInteractions
        )
        val generated = evaluateStaffInteractions(dummyState, seed)
        return (generated + existingInteractions.filter { !it.isResolved }).distinctBy { it.id }.take(10)
    }

    fun evaluateStaffInteractions(
        gameState: GameState,
        seed: Long? = null
    ): List<StaffInteraction> {
        val userClub = gameState.userClub
        val rng = if (seed != null) Random(seed + gameState.currentMatchday) else Random()
        val newInteractions = mutableListOf<StaffInteraction>()

        // 1. Head of Medical: Disputes manager if injured/fatigued starter is fielded
        val headOfMed = userClub.staff.firstOrNull { it.position == StaffPosition.HEAD_OF_MEDICAL }
        if (headOfMed != null) {
            val unClearedStarters = userClub.starters.filter { !it.injury.isClearedForMatch() || it.injury.fatigue > 60 }
            if (unClearedStarters.isNotEmpty() && rng.nextFloat() < 0.70f) {
                val targetPlayer = unClearedStarters.first()
                newInteractions.add(
                    StaffInteraction(
                        id = "act_${UUID.randomUUID().toString().take(8)}",
                        staffId = headOfMed.id,
                        staffName = headOfMed.name,
                        staffPosition = headOfMed.position,
                        type = StaffInteractionType.MEDICAL_DISPUTE,
                        subject = "Medical Warning: ${targetPlayer.name} Selection Risk",
                        message = "${headOfMed.name} (Head of Medical): \"I strongly dispute the inclusion of ${targetPlayer.name} in the starting line-up. Our assessments show an acute reinjury vulnerability. Fielding him risks an immediate, long-term breakdown.\"",
                        matchday = gameState.currentMatchday,
                        date = gameState.calendarDate,
                        options = listOf(
                            StaffInteractionOption(
                                id = "opt_rest",
                                label = "Follow Medical Advice",
                                description = "Withdraw player from match squad and prescribe full rest.",
                                effectDescription = "Eliminates reinjury risk; improves staff relationship (+5)."
                            ),
                            StaffInteractionOption(
                                id = "opt_overrule",
                                label = "Overrule Head of Medical",
                                description = "Demand the player start regardless of medical warning.",
                                effectDescription = "Player plays; risk of serious injury relapse increases (+35%); staff trust drops (-10)."
                            )
                        )
                    )
                )
            }
        }

        // 2. Sports Scientist: Workload Warning on squad fatigue
        val sportsSci = userClub.staff.firstOrNull { it.position == StaffPosition.SPORTS_SCIENTIST }
        if (sportsSci != null) {
            val highFatigueCount = userClub.squad.count { it.injury.fatigue > 45 }
            if (highFatigueCount >= 4 && rng.nextFloat() < 0.50f) {
                newInteractions.add(
                    StaffInteraction(
                        id = "act_${UUID.randomUUID().toString().take(8)}",
                        staffId = sportsSci.id,
                        staffName = sportsSci.name,
                        staffPosition = sportsSci.position,
                        type = StaffInteractionType.WORKLOAD_WARNING,
                        subject = "High Workload Warning ($highFatigueCount Players Fatigued)",
                        message = "${sportsSci.name} (Sports Scientist): \"Biometric telemetry indicates that $highFatigueCount first-team players are exhibiting severe physiological fatigue. I recommend reducing team training intensity to prevent non-contact muscle tears.\"",
                        matchday = gameState.currentMatchday,
                        date = gameState.calendarDate,
                        options = listOf(
                            StaffInteractionOption(
                                id = "opt_reduce_intensity",
                                label = "Switch to Light Training",
                                description = "Scale down team training intensity for the upcoming matchday.",
                                effectDescription = "Accelerates fatigue recovery; reduces injury probability."
                            ),
                            StaffInteractionOption(
                                id = "opt_maintain_intensity",
                                label = "Maintain High Intensity",
                                description = "Maintain rigorous tactical drills despite fatigue.",
                                effectDescription = "Maintains sharp tactical conditioning; increases muscle strain risks."
                            )
                        )
                    )
                )
            }
        }

        // 3. Chief Scout: Transfer Recommendation
        val chiefScout = userClub.staff.firstOrNull { it.position == StaffPosition.CHIEF_SCOUT }
        if (chiefScout != null && rng.nextFloat() < 0.35f) {
            newInteractions.add(
                StaffInteraction(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    staffId = chiefScout.id,
                    staffName = chiefScout.name,
                    staffPosition = chiefScout.position,
                    type = StaffInteractionType.SCOUT_RECOMMENDATION,
                    subject = "Scouting Target Recommendation",
                    message = "${chiefScout.name} (Chief Scout): \"Our scouting network has pinpointed an outstanding prospect who fits our recruitment blueprint perfectly. I have prepared a comprehensive evaluation report for your consideration.\"",
                    matchday = gameState.currentMatchday,
                    date = gameState.calendarDate,
                    options = listOf(
                        StaffInteractionOption(
                            id = "opt_scout_target",
                            label = "Request Full Dossier",
                            description = "Dispatch first-team scouts to evaluate the target.",
                            effectDescription = "Adds detailed scouting intelligence to the Transfer Centre."
                        ),
                        StaffInteractionOption(
                            id = "opt_scout_dismiss",
                            label = "Shelve Target for Now",
                            description = "Focus scouting resources on existing priorities.",
                            effectDescription = "No action taken."
                        )
                    )
                )
            )
        }

        // 4. Head of Youth Development: Academy Resources
        val hoyd = userClub.staff.firstOrNull { it.position == StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT }
        if (hoyd != null && gameState.currentMatchday in listOf(5, 15, 25) && rng.nextFloat() < 0.60f) {
            newInteractions.add(
                StaffInteraction(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    staffId = hoyd.id,
                    staffName = hoyd.name,
                    staffPosition = hoyd.position,
                    type = StaffInteractionType.ACADEMY_UPGRADE_REQUEST,
                    subject = "Academy Programme Upgrade Proposal",
                    message = "${hoyd.name} (Head of Youth Development): \"Our young prospects are making stellar strides. A targeted investment of £25,000 into regional talent scouting will enhance the quality of our upcoming youth intake.\"",
                    matchday = gameState.currentMatchday,
                    date = gameState.calendarDate,
                    options = listOf(
                        StaffInteractionOption(
                            id = "opt_approve_academy",
                            label = "Approve £25,000 Academy Grant",
                            description = "Finance specialized academy scouting clinics.",
                            effectDescription = "Deducts £25,000 from club balance; increases youth talent intake PA potential."
                        ),
                        StaffInteractionOption(
                            id = "opt_reject_academy",
                            label = "Decline Funding Request",
                            description = "Advise the academy to operate within current resources.",
                            effectDescription = "Saves budget; relationship with Head of Youth Development dips (-5)."
                        )
                    )
                )
            )
        }

        // 5. Assistant Manager Tactical & Squad Assessment (Guaranteed if no other interaction generated)
        val asstManager = userClub.staff.firstOrNull { it.position == StaffPosition.ASSISTANT_MANAGER }
        if (asstManager != null && (newInteractions.isEmpty() || rng.nextFloat() < 0.30f)) {
            newInteractions.add(
                StaffInteraction(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    staffId = asstManager.id,
                    staffName = asstManager.name,
                    staffPosition = asstManager.position,
                    type = StaffInteractionType.TACTICAL_ADVICE,
                    subject = "Pre-Match Tactical Assessment",
                    message = "${asstManager.name} (Assistant Manager): \"I have reviewed the squad's performance metrics and upcoming opposition. I recommend we maintain tactical cohesion and focus our preparation on transition discipline.\"",
                    matchday = gameState.currentMatchday,
                    date = gameState.calendarDate,
                    options = listOf(
                        StaffInteractionOption(
                            id = "opt_tactical_adopt",
                            label = "Adopt Assistant's Plan",
                            description = "Implement tactical focus on transition discipline.",
                            effectDescription = "Improves tactical familiarity and assistant manager relationship (+5)."
                        ),
                        StaffInteractionOption(
                            id = "opt_tactical_standard",
                            label = "Stick to Standard Approach",
                            description = "Keep existing setup unchanged.",
                            effectDescription = "No changes applied."
                        )
                    )
                )
            )
        }

        return newInteractions
    }

    /**
     * Executes the manager's decision on a staff interaction and applies real gameplay effects.
     */
    fun resolveInteraction(
        gameState: GameState,
        interactionId: String,
        optionId: String
    ): Pair<GameState, StaffInteraction?> {
        val interaction = gameState.staffInteractions.firstOrNull { it.id == interactionId } ?: return Pair(gameState, null)
        val userClub = gameState.userClub

        val updatedClub = when (optionId) {
            "opt_reduce_intensity" -> {
                userClub.copy(teamTrainingIntensity = "Light")
            }
            "opt_approve_academy" -> {
                val newBal = (userClub.balance - 25_000L).coerceAtLeast(0L)
                userClub.copy(balance = newBal)
            }
            "opt_rest" -> {
                // Boost staff relationship
                val staffList = userClub.staff.map { s ->
                    if (s.id == interaction.staffId) s.copy(relationshipWithManager = (s.relationshipWithManager + 5).coerceAtMost(100)) else s
                }
                userClub.copy(staff = staffList)
            }
            "opt_overrule" -> {
                // Decrement staff relationship
                val staffList = userClub.staff.map { s ->
                    if (s.id == interaction.staffId) s.copy(relationshipWithManager = (s.relationshipWithManager - 10).coerceAtLeast(10)) else s
                }
                userClub.copy(staff = staffList)
            }
            else -> userClub
        }

        val resolved = interaction.copy(selectedOptionId = optionId, isResolved = true)
        val updatedInteractions = gameState.staffInteractions.map { inter ->
            if (inter.id == interactionId) resolved else inter
        }

        val updatedClubs = gameState.clubs.map { if (it.id == updatedClub.id) updatedClub else it }
        val updatedState = gameState.copy(
            clubs = updatedClubs,
            staffInteractions = updatedInteractions
        )
        return Pair(updatedState, resolved)
    }
}
