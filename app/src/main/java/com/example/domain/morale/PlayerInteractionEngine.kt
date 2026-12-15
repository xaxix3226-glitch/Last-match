package com.example.domain.morale

import com.example.data.model.Club
import com.example.data.model.DialogueTone
import com.example.data.model.DressingRoomAtmosphere
import com.example.data.model.InteractionCategory
import com.example.data.model.InteractionDialogueOption
import com.example.data.model.InteractionTopic
import com.example.data.model.ManagerResponseOption
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerHappiness
import com.example.data.model.PlayerInteractionRecord
import com.example.data.model.PlayerPromise
import com.example.data.model.PlayerRelationship
import com.example.data.model.PlayerRequest
import com.example.data.model.PositionCategory
import com.example.data.model.PromiseStatus
import com.example.data.model.PromiseType
import kotlin.math.roundToInt
import kotlin.random.Random

data class InteractionResult(
    val updatedRelationship: PlayerRelationship,
    val newPromise: PlayerPromise?,
    val playerResponseText: String,
    val outcomeSummary: String,
    val dressingRoomImpact: Int,
    val notificationMessage: String?
)

data class PromiseEvaluationResult(
    val updatedPromises: List<PlayerPromise>,
    val updatedRelationships: Map<String, PlayerRelationship>,
    val notifications: List<String>
)

/**
 * Core engine governing bilateral dynamic communication, promises,
 * psychological standing, and personality-driven reactions between the manager
 * and individual footballers.
 */
object PlayerInteractionEngine {

    /**
     * Resolves or initializes a player's relationship profile with the manager.
     */
    fun getOrCreateRelationship(player: Player, existing: PlayerRelationship? = null): PlayerRelationship {
        if (existing != null) return existing
        val baseTrust = when (player.personality) {
            Personality.MODEL_PROFESSIONAL -> 80
            Personality.RESOLUTE -> 78
            Personality.BALANCED_PERSONALITY -> 75
            Personality.DRIVEN -> 74
            Personality.SPIRITED -> 72
            Personality.AMBITIOUS -> 68
            Personality.MERCENARY -> 65
            Personality.CASUAL -> 60
        }
        return PlayerRelationship(
            playerId = player.id,
            trustScore = baseTrust,
            relationshipLevel = baseTrust,
            morale = player.morale,
            confidence = 75,
            loyalty = 70 + (player.personality.professionalism / 10),
            contractSatisfaction = 75,
            transferRequestActive = false,
            brokenPromisesCount = 0,
            fulfilledPromisesCount = 0,
            lastInteractionMatchday = 0,
            sentimentSummary = "Open-minded and receptive to manager's vision"
        )
    }

    /**
     * Generates all contextual conversation topics available to the manager for a given player.
     */
    fun getAvailableTopics(
        player: Player,
        club: Club,
        relationship: PlayerRelationship,
        currentMatchday: Int,
        seasonYear: Int,
        activePromises: List<PlayerPromise> = emptyList()
    ): List<InteractionTopic> {
        val topics = mutableListOf<InteractionTopic>()
        val isStarter = player.id in club.startingLineupIds
        val isCaptain = player.id == club.captainPlayerId
        val playerPromises = activePromises.filter { it.playerId == player.id && it.status == PromiseStatus.ACTIVE }

        // -------------------------------------------------------------
        // 1. PLAYING TIME & SQUAD ROLES
        // -------------------------------------------------------------
        if (player.role.contains("Key", ignoreCase = true) || player.role.contains("Regular", ignoreCase = true)) {
            if (!isStarter) {
                topics.add(
                    InteractionTopic(
                        id = "topic_pt_benched",
                        category = InteractionCategory.PLAYING_TIME,
                        title = "Explain Bench Role & Tactical Rotation",
                        managerPrompt = "You have not been starting regularly recently. I wanted to speak with you directly about your squad role.",
                        options = listOf(
                            InteractionDialogueOption(
                                id = "opt_pt_promise_starts",
                                text = "Promise a starting berth in at least 2 of the next 3 fixtures",
                                tone = DialogueTone.PROMISSORY,
                                baseResponse = "That's exactly what I needed to hear, boss. I'll make sure I deliver on the pitch.",
                                trustDelta = 6,
                                moraleDelta = 12,
                                relationshipDelta = 8,
                                confidenceDelta = 10,
                                newPromise = PlayerPromise(
                                    id = "prom_pt_${player.id}_$currentMatchday",
                                    playerId = player.id,
                                    playerName = player.name,
                                    type = PromiseType.MORE_PLAYING_TIME,
                                    description = "Start in at least 2 of the next 3 matches",
                                    createdMatchday = currentMatchday,
                                    deadlineMatchday = currentMatchday + 3,
                                    targetCount = 2,
                                    currentCount = 0
                                )
                            ),
                            InteractionDialogueOption(
                                id = "opt_pt_explain_tactics",
                                text = "Explain that squad rotation and opponent matchups dictate the lineup",
                                tone = DialogueTone.FIRM,
                                baseResponse = "I understand the need for tactical rotation, though I still want to be out there competing.",
                                trustDelta = 3,
                                moraleDelta = 2,
                                relationshipDelta = 4,
                                confidenceDelta = 2
                            ),
                            InteractionDialogueOption(
                                id = "opt_pt_demand_patience",
                                text = "Firmly state that everyone must fight for their place and show patience",
                                tone = DialogueTone.DEMANDING,
                                baseResponse = "Understood boss. No player is bigger than the team. I'll fight in training.",
                                trustDelta = -2,
                                moraleDelta = -6,
                                relationshipDelta = -4,
                                confidenceDelta = -2
                            ),
                            InteractionDialogueOption(
                                id = "opt_pt_dismiss",
                                text = "Tell him to stop complaining and focus strictly on training",
                                tone = DialogueTone.DISMISSIVE,
                                baseResponse = "I came to you respectfully, boss. If you won't listen, I have to consider my options.",
                                trustDelta = -14,
                                moraleDelta = -16,
                                relationshipDelta = -15,
                                confidenceDelta = -8,
                                triggersTransferRequest = player.personality == Personality.AMBITIOUS || player.personality == Personality.CASUAL
                            )
                        )
                    )
                )
            } else {
                topics.add(
                    InteractionTopic(
                        id = "topic_pt_starter_praise",
                        category = InteractionCategory.PLAYING_TIME,
                        title = "Affirm First-Team Starter Status",
                        managerPrompt = "You have established yourself as a foundational pillar in our starting lineup. Keep up the high standards.",
                        options = listOf(
                            InteractionDialogueOption(
                                id = "opt_starter_encourage",
                                text = "Praise his tactical leadership and consistency as an undisputed starter",
                                tone = DialogueTone.ENCOURAGING,
                                baseResponse = "Thank you boss. Hearing that reinforces my confidence. I'll give everything for the badge.",
                                trustDelta = 8,
                                moraleDelta = 10,
                                relationshipDelta = 10,
                                confidenceDelta = 8
                            ),
                            InteractionDialogueOption(
                                id = "opt_starter_demand_more",
                                text = "Remind him that starters must push themselves further and set standards",
                                tone = DialogueTone.FIRM,
                                baseResponse = "I thrive on pressure boss. You can count on me to lead by example.",
                                trustDelta = 5,
                                moraleDelta = 4,
                                relationshipDelta = 5,
                                confidenceDelta = 6
                            )
                        )
                    )
                )
            }
        } else if (player.age <= 21) {
            topics.add(
                InteractionTopic(
                    id = "topic_pt_youth_pathway",
                    category = InteractionCategory.PLAYING_TIME,
                    title = "Discuss First-Team Pathway for Young Talent",
                    managerPrompt = "You have tremendous potential. Let's discuss your pathway into senior football.",
                    options = listOf(
                        InteractionDialogueOption(
                            id = "opt_youth_promise_apps",
                            text = "Promise senior minutes or substitute appearances over the coming month",
                            tone = DialogueTone.PROMISSORY,
                            baseResponse = "That's a huge boost, boss! I won't let you down when my opportunity arrives.",
                            trustDelta = 8,
                            moraleDelta = 14,
                            relationshipDelta = 10,
                            confidenceDelta = 12,
                            newPromise = PlayerPromise(
                                id = "prom_youth_${player.id}_$currentMatchday",
                                playerId = player.id,
                                playerName = player.name,
                                type = PromiseType.DEVELOPMENT_SUPPORT,
                                description = "Integrate into first-team matchday squads over next 4 weeks",
                                createdMatchday = currentMatchday,
                                deadlineMatchday = currentMatchday + 4,
                                targetCount = 1,
                                currentCount = 0
                            )
                        ),
                        InteractionDialogueOption(
                            id = "opt_youth_encourage_learning",
                            text = "Advise him to observe our experienced leaders and absorb tactical nuances",
                            tone = DialogueTone.ENCOURAGING,
                            baseResponse = "I'm learning a lot every day from the senior pros. I'll keep working hard.",
                            trustDelta = 6,
                            moraleDelta = 6,
                            relationshipDelta = 6,
                            confidenceDelta = 6
                        )
                    )
                )
            )
        }

        // -------------------------------------------------------------
        // 2. PRAISE & CRITICISM
        // -------------------------------------------------------------
        if (player.formRating >= 7.3f || player.stats.goals >= 3 || player.stats.cleanSheets >= 2) {
            topics.add(
                InteractionTopic(
                    id = "topic_praise_form",
                    category = InteractionCategory.PRAISE_CRITICISM,
                    title = "Praise Exceptional Recent Form",
                    managerPrompt = "Your performances in recent matches have been outstanding. I wanted to commend your contribution.",
                    options = listOf(
                        InteractionDialogueOption(
                            id = "opt_praise_enthusiastic",
                            text = "Express high admiration for his clinical impact and match-winning displays",
                            tone = DialogueTone.ENCOURAGING,
                            baseResponse = "Thank you boss! The whole team is pulling in the same direction, and I'm loving my football.",
                            trustDelta = 8,
                            moraleDelta = 12,
                            relationshipDelta = 10,
                            confidenceDelta = 12
                        ),
                        InteractionDialogueOption(
                            id = "opt_praise_calm",
                            text = "Praise his professionalism while urging him not to let standards slip",
                            tone = DialogueTone.FIRM,
                            baseResponse = "I appreciate that boss. Staying consistent is what separates good players from great ones.",
                            trustDelta = 6,
                            moraleDelta = 8,
                            relationshipDelta = 8,
                            confidenceDelta = 8
                        )
                    )
                )
            )
        }

        if (player.formRating < 6.4f && player.stats.appearances >= 3) {
            topics.add(
                InteractionTopic(
                    id = "topic_criticism_form",
                    category = InteractionCategory.PRAISE_CRITICISM,
                    title = "Address Dip in Match Ratings",
                    managerPrompt = "Your recent match ratings have dipped below our expected squad standards. What's been going on?",
                    options = listOf(
                        InteractionDialogueOption(
                            id = "opt_form_sympathetic",
                            text = "Offer sympathetic support and reassure him that form is temporary",
                            tone = DialogueTone.SYMPATHETIC,
                            baseResponse = "Thanks for understanding, boss. I know I haven't been at my best, but your support means a lot.",
                            trustDelta = 6,
                            moraleDelta = 6,
                            relationshipDelta = 8,
                            confidenceDelta = 8
                        ),
                        InteractionDialogueOption(
                            id = "opt_form_demand_reaction",
                            text = "Demand an immediate reaction and higher intensity in the next match",
                            tone = DialogueTone.DEMANDING,
                            baseResponse = "You're right to call me out. I'll put my head down and turn this around.",
                            trustDelta = 2,
                            moraleDelta = -2,
                            relationshipDelta = 2,
                            confidenceDelta = 4
                        ),
                        InteractionDialogueOption(
                            id = "opt_form_harsh",
                            text = "Tell him that continued poor form will see him dropped to the reserves",
                            tone = DialogueTone.DISMISSIVE,
                            baseResponse = "Threatening me won't help my confidence, boss. But message received.",
                            trustDelta = -10,
                            moraleDelta = -14,
                            relationshipDelta = -12,
                            confidenceDelta = -10
                        )
                    )
                )
            )
        }

        // -------------------------------------------------------------
        // 3. INJURY & REHABILITATION
        // -------------------------------------------------------------
        if (player.injury.isInjured) {
            topics.add(
                InteractionTopic(
                    id = "topic_injury_checkin",
                    category = InteractionCategory.INJURY_REHAB,
                    title = "Check on Rehabilitation & Recovery Progress",
                    managerPrompt = "How are you coping with your injury rehabilitation? The medical department has you on an intensive plan.",
                    options = listOf(
                        InteractionDialogueOption(
                            id = "opt_inj_reassure",
                            text = "Reassure him that his squad place is safe and not to rush his recovery",
                            tone = DialogueTone.SYMPATHETIC,
                            baseResponse = "That takes a huge weight off my mind, boss. I'll focus on getting 100% fit without cutting corners.",
                            trustDelta = 10,
                            moraleDelta = 14,
                            relationshipDelta = 12,
                            confidenceDelta = 10
                        ),
                        InteractionDialogueOption(
                            id = "opt_inj_push_timeline",
                            text = "Ask if he can accelerate his return timeline for crucial upcoming matches",
                            tone = DialogueTone.DEMANDING,
                            baseResponse = "I want to be out there too, but rushing could cause a relapse. I have to trust the physios.",
                            trustDelta = -4,
                            moraleDelta = -4,
                            relationshipDelta = -2,
                            confidenceDelta = -2
                        )
                    )
                )
            )
        }

        // -------------------------------------------------------------
        // 4. CONTRACTS & TRANSFERS
        // -------------------------------------------------------------
        val yrsLeft = (player.contractExpiryYear - seasonYear).coerceAtLeast(0)
        if (yrsLeft <= 1 || relationship.transferRequestActive) {
            if (relationship.transferRequestActive) {
                topics.add(
                    InteractionTopic(
                        id = "topic_transfer_withdraw",
                        category = InteractionCategory.CONTRACT_TRANSFERS,
                        title = "Persuade Player to Withdraw Transfer Request",
                        managerPrompt = "You handed in an official transfer request. I want to discuss your grievances and keep you at this club.",
                        options = listOf(
                            InteractionDialogueOption(
                                id = "opt_transfer_promise_ambition",
                                text = "Promise the club will compete for silverware and strengthen the squad",
                                tone = DialogueTone.PROMISSORY,
                                baseResponse = "If the club genuinely matches my ambitions, I am willing to retract my request and focus on playing.",
                                trustDelta = 10,
                                moraleDelta = 12,
                                relationshipDelta = 10,
                                confidenceDelta = 8,
                                resolvesTransferRequest = true,
                                newPromise = PlayerPromise(
                                    id = "prom_title_${player.id}_$currentMatchday",
                                    playerId = player.id,
                                    playerName = player.name,
                                    type = PromiseType.FIGHT_FOR_TITLE,
                                    description = "Challenge for major honors and top table finishes this season",
                                    createdMatchday = currentMatchday,
                                    deadlineMatchday = currentMatchday + 8,
                                    targetCount = 1,
                                    currentCount = 0
                                )
                            ),
                            InteractionDialogueOption(
                                id = "opt_transfer_agree_fair_bid",
                                text = "Promise to grant his transfer if a suitable market evaluation bid arrives",
                                tone = DialogueTone.FIRM,
                                baseResponse = "Fair enough boss. If an acceptable bid comes in, I expect you to honor your word.",
                                trustDelta = 6,
                                moraleDelta = 4,
                                relationshipDelta = 6,
                                confidenceDelta = 4,
                                newPromise = PlayerPromise(
                                    id = "prom_bid_${player.id}_$currentMatchday",
                                    playerId = player.id,
                                    playerName = player.name,
                                    type = PromiseType.ACCEPT_TRANSFER_OFFER,
                                    description = "Accept acceptable transfer bid in transfer window",
                                    createdMatchday = currentMatchday,
                                    deadlineMatchday = currentMatchday + 10,
                                    targetCount = 1,
                                    currentCount = 0
                                )
                            ),
                            InteractionDialogueOption(
                                id = "opt_transfer_refuse_flatly",
                                text = "Refuse flatly: You are contracted to this club and will not be sold",
                                tone = DialogueTone.DEMANDING,
                                baseResponse = "You are holding me against my will. Don't expect my full commitment in matches.",
                                trustDelta = -18,
                                moraleDelta = -22,
                                relationshipDelta = -20,
                                confidenceDelta = -10,
                                dressingRoomImpactDelta = -8
                            )
                        )
                    )
                )
            } else {
                topics.add(
                    InteractionTopic(
                        id = "topic_contract_renewal",
                        category = InteractionCategory.CONTRACT_TRANSFERS,
                        title = "Discuss Impending Contract Expiry & Renewal",
                        managerPrompt = "Your current contract expires soon. We want to secure your future here.",
                        options = listOf(
                            InteractionDialogueOption(
                                id = "opt_contract_promise_deal",
                                text = "Promise a lucrative new contract extension with improved terms",
                                tone = DialogueTone.PROMISSORY,
                                baseResponse = "That's fantastic news boss. My agent and I are ready to review the contract offer.",
                                trustDelta = 8,
                                moraleDelta = 14,
                                relationshipDelta = 10,
                                confidenceDelta = 10,
                                newPromise = PlayerPromise(
                                    id = "prom_contract_${player.id}_$currentMatchday",
                                    playerId = player.id,
                                    playerName = player.name,
                                    type = PromiseType.NEW_CONTRACT,
                                    description = "Offer and agree contract renewal within next 4 weeks",
                                    createdMatchday = currentMatchday,
                                    deadlineMatchday = currentMatchday + 4,
                                    targetCount = 1,
                                    currentCount = 0
                                )
                            ),
                            InteractionDialogueOption(
                                id = "opt_contract_wait_and_see",
                                text = "Explain that new contract talks will be held once on-pitch objectives are met",
                                tone = DialogueTone.FIRM,
                                baseResponse = "I'll let my football do the talking, but I need security before the season ends.",
                                trustDelta = 2,
                                moraleDelta = 0,
                                relationshipDelta = 2,
                                confidenceDelta = 2
                            )
                        )
                    )
                )
            }
        }

        // -------------------------------------------------------------
        // 5. CAPTAINCY & LEADERSHIP
        // -------------------------------------------------------------
        if (isCaptain) {
            topics.add(
                InteractionTopic(
                    id = "topic_captain_chat",
                    category = InteractionCategory.CAPTAINCY_LEADERSHIP,
                    title = "Captain's Consultation: Squad Morale & Unity",
                    managerPrompt = "As our captain, I value your perspective. How is the dressing room feeling right now?",
                    options = listOf(
                        InteractionDialogueOption(
                            id = "opt_capt_rally_troops",
                            text = "Ask him to gather the squad and reinforce tactical discipline",
                            tone = DialogueTone.ENCOURAGING,
                            baseResponse = "Consider it done boss. I'll make sure the lads stay focused and united behind you.",
                            trustDelta = 10,
                            moraleDelta = 10,
                            relationshipDelta = 12,
                            confidenceDelta = 10,
                            dressingRoomImpactDelta = 8
                        ),
                        InteractionDialogueOption(
                            id = "opt_capt_listen_concerns",
                            text = "Listen attentively to any squad feedback or tactical concerns he raises",
                            tone = DialogueTone.SYMPATHETIC,
                            baseResponse = "It means a lot that you listen to the squad. The boys respect your openness.",
                            trustDelta = 12,
                            moraleDelta = 8,
                            relationshipDelta = 14,
                            confidenceDelta = 8,
                            dressingRoomImpactDelta = 10
                        )
                    )
                )
            )
        } else if (player.age >= 27 && player.overall >= 74) {
            topics.add(
                InteractionTopic(
                    id = "topic_vice_captain",
                    category = InteractionCategory.CAPTAINCY_LEADERSHIP,
                    title = "Discuss Senior Leadership Responsibilities",
                    managerPrompt = "You have the experience and standing to be an influential leader in this squad.",
                    options = listOf(
                        InteractionDialogueOption(
                            id = "opt_lead_promise_captaincy",
                            text = "Promise a vice-captaincy or future leadership role in the squad hierarchy",
                            tone = DialogueTone.PROMISSORY,
                            baseResponse = "I would be honored to take on that responsibility boss. I'll guide the younger lads.",
                            trustDelta = 8,
                            moraleDelta = 12,
                            relationshipDelta = 10,
                            confidenceDelta = 10,
                            newPromise = PlayerPromise(
                                id = "prom_capt_${player.id}_$currentMatchday",
                                playerId = player.id,
                                playerName = player.name,
                                type = PromiseType.FUTURE_CAPTAINCY,
                                description = "Award leadership/captaincy responsibilities in squad",
                                createdMatchday = currentMatchday,
                                deadlineMatchday = currentMatchday + 6,
                                targetCount = 1,
                                currentCount = 0
                            )
                        ),
                        InteractionDialogueOption(
                            id = "opt_lead_mentor_youngsters",
                            text = "Ask him to take our promising academy prospects under his wing in training",
                            tone = DialogueTone.ENCOURAGING,
                            baseResponse = "Happy to do it, boss. I remember what it was like coming through as a youngster.",
                            trustDelta = 6,
                            moraleDelta = 8,
                            relationshipDelta = 8,
                            confidenceDelta = 8,
                            dressingRoomImpactDelta = 6
                        )
                    )
                )
            )
        }

        // -------------------------------------------------------------
        // 6. RETIREMENT & FUTURE CAREER PLANS
        // -------------------------------------------------------------
        if (player.age >= 33) {
            topics.add(
                InteractionTopic(
                    id = "topic_retirement_career",
                    category = InteractionCategory.RETIREMENT_CAREER,
                    title = "Discuss Future Career Plans & Potential Retirement",
                    managerPrompt = "At this stage of your decorated career, what are your thoughts regarding retirement and future plans?",
                    options = listOf(
                        InteractionDialogueOption(
                            id = "opt_ret_encourage_continue",
                            text = "Encourage him to keep playing, as his experience is invaluable to the club",
                            tone = DialogueTone.ENCOURAGING,
                            baseResponse = "That warms my heart boss. As long as my legs carry me, I want to keep playing here.",
                            trustDelta = 8,
                            moraleDelta = 10,
                            relationshipDelta = 10,
                            confidenceDelta = 8
                        ),
                        InteractionDialogueOption(
                            id = "opt_ret_offer_coaching_pathway",
                            text = "Suggest transitioning into our backroom coaching staff upon retirement",
                            tone = DialogueTone.SYMPATHETIC,
                            baseResponse = "That is something I have thought about deeply. Coaching at this club would be an ideal transition.",
                            trustDelta = 10,
                            moraleDelta = 12,
                            relationshipDelta = 12,
                            confidenceDelta = 10
                        )
                    )
                )
            )
        }

        // -------------------------------------------------------------
        // 7. TRAINING & DEVELOPMENT (Always available)
        // -------------------------------------------------------------
        topics.add(
            InteractionTopic(
                id = "topic_training_standards",
                category = InteractionCategory.TRAINING_DEVELOPMENT,
                title = "Review Training Performance & Development",
                managerPrompt = "I wanted to give you direct feedback regarding your application and development during training sessions.",
                options = listOf(
                    InteractionDialogueOption(
                        id = "opt_train_praise_workrate",
                        text = "Praise his intense work ethic and exemplary professional standards",
                        tone = DialogueTone.ENCOURAGING,
                        baseResponse = "Thank you boss. I always put 100% into every drill and practice match.",
                        trustDelta = 6,
                        moraleDelta = 8,
                        relationshipDelta = 8,
                        confidenceDelta = 6
                    ),
                    InteractionDialogueOption(
                        id = "opt_train_demand_intensity",
                        text = "Demand higher concentration and sharper intensity in tactical drills",
                        tone = DialogueTone.DEMANDING,
                        baseResponse = "Understood boss. I will raise my levels and push myself harder.",
                        trustDelta = 2,
                        moraleDelta = -2,
                        relationshipDelta = 2,
                        confidenceDelta = 4
                    ),
                    InteractionDialogueOption(
                        id = "opt_train_support_role",
                        text = "Offer tailored development advice and support for his specialist role",
                        tone = DialogueTone.SYMPATHETIC,
                        baseResponse = "I appreciate you taking the time to work with me individually, gaffer.",
                        trustDelta = 8,
                        moraleDelta = 10,
                        relationshipDelta = 10,
                        confidenceDelta = 8
                    )
                )
            )
        )

        // -------------------------------------------------------------
        // 8. TACTICAL INSTRUCTIONS & POSITIONS (Always available)
        // -------------------------------------------------------------
        topics.add(
            InteractionTopic(
                id = "topic_tactics_instructions",
                category = InteractionCategory.TACTICS_POSITION,
                title = "Discuss Tactical Instructions & Positional Duties",
                managerPrompt = "Let's review what is required from you tactically in your position for our tactical system.",
                options = listOf(
                    InteractionDialogueOption(
                        id = "opt_tactics_clarify_freedom",
                        text = "Give him tactical freedom to express his creative instincts on the pitch",
                        tone = DialogueTone.ENCOURAGING,
                        baseResponse = "Giving me that trust and freedom allows me to play my natural game boss.",
                        trustDelta = 8,
                        moraleDelta = 10,
                        relationshipDelta = 8,
                        confidenceDelta = 10
                    ),
                    InteractionDialogueOption(
                        id = "opt_tactics_strict_discipline",
                        text = "Instruct him to adhere strictly to team shape and defensive pressing triggers",
                        tone = DialogueTone.FIRM,
                        baseResponse = "I will stick to the tactical gameplan and do my job for the team structure.",
                        trustDelta = 4,
                        moraleDelta = 2,
                        relationshipDelta = 4,
                        confidenceDelta = 4
                    )
                )
            )
        )

        return topics
    }

    /**
     * Resolves the selected dialogue choice, applying personality-driven modifiers
     * and computing exact psychological standing changes.
     */
    fun resolveInteraction(
        player: Player,
        club: Club,
        currentRelationship: PlayerRelationship,
        topic: InteractionTopic,
        chosenOption: InteractionDialogueOption,
        currentMatchday: Int,
        seasonYear: Int
    ): InteractionResult {
        // Personality-driven reaction modifiers
        val personality = player.personality
        var trustMod = chosenOption.trustDelta
        var moraleMod = chosenOption.moraleDelta
        var relMod = chosenOption.relationshipDelta
        var confMod = chosenOption.confidenceDelta

        when (personality) {
            Personality.MODEL_PROFESSIONAL -> {
                if (chosenOption.tone == DialogueTone.FIRM) {
                    trustMod += 2
                    relMod += 2
                }
                if (chosenOption.tone == DialogueTone.PROMISSORY) {
                    // Cautious about promises, respects delivery
                    trustMod -= 1
                }
            }
            Personality.RESOLUTE -> {
                if (chosenOption.tone == DialogueTone.DEMANDING) {
                    // Thrives under pressure, doesn't mind tough demands
                    moraleMod += 4
                    confMod += 4
                }
            }
            Personality.AMBITIOUS -> {
                if (chosenOption.tone == DialogueTone.PROMISSORY) {
                    moraleMod += 5
                    trustMod += 3
                }
                if (chosenOption.tone == DialogueTone.DISMISSIVE) {
                    moraleMod -= 6
                    trustMod -= 6
                }
            }
            Personality.MERCENARY -> {
                if (topic.category == InteractionCategory.CONTRACT_TRANSFERS) {
                    moraleMod += 6
                    relMod += 4
                } else if (chosenOption.tone == DialogueTone.DEMANDING) {
                    moraleMod -= 4
                }
            }
            Personality.SPIRITED -> {
                if (chosenOption.tone == DialogueTone.ENCOURAGING) {
                    moraleMod += 6
                    confMod += 6
                }
                if (chosenOption.tone == DialogueTone.DISMISSIVE) {
                    moraleMod -= 8
                    relMod -= 6
                }
            }
            Personality.CASUAL -> {
                if (chosenOption.tone == DialogueTone.DEMANDING) {
                    moraleMod -= 6
                    relMod -= 5
                }
                if (chosenOption.tone == DialogueTone.SYMPATHETIC) {
                    moraleMod += 4
                }
            }
            Personality.DRIVEN -> {
                if (chosenOption.tone == DialogueTone.DEMANDING || chosenOption.tone == DialogueTone.FIRM) {
                    confMod += 5
                    moraleMod += 3
                }
            }
            Personality.BALANCED_PERSONALITY -> {
                // Steady standard response
            }
        }

        // Trust bias: high trust amplifies positive deltas; low trust dampens them
        if (currentRelationship.trustScore >= 80 && (trustMod > 0 || relMod > 0)) {
            trustMod = (trustMod * 1.25f).roundToInt()
            relMod = (relMod * 1.25f).roundToInt()
        } else if (currentRelationship.trustScore < 45 && (trustMod > 0 || relMod > 0)) {
            trustMod = (trustMod * 0.65f).roundToInt()
            relMod = (relMod * 0.65f).roundToInt()
        }

        val newTrust = (currentRelationship.trustScore + trustMod).coerceIn(5, 100)
        val newRel = (currentRelationship.relationshipLevel + relMod).coerceIn(5, 100)
        val newMorale = (currentRelationship.morale + moraleMod).coerceIn(5, 100)
        val newConf = (currentRelationship.confidence + confMod).coerceIn(5, 100)

        var transferReq = currentRelationship.transferRequestActive
        if (chosenOption.triggersTransferRequest || (newMorale < 30 && newTrust < 30)) {
            transferReq = true
        } else if (chosenOption.resolvesTransferRequest) {
            transferReq = false
        }

        val updatedRel = currentRelationship.copy(
            trustScore = newTrust,
            relationshipLevel = newRel,
            morale = newMorale,
            confidence = newConf,
            transferRequestActive = transferReq,
            lastInteractionMatchday = currentMatchday,
            sentimentSummary = when {
                newRel >= 80 -> "Extremely happy and loyal to the manager"
                newRel >= 65 -> "Receptive and positive towards team direction"
                newRel >= 45 -> "Professional relationship with standard expectations"
                else -> "Disgruntled and seeking change or clarity"
            }
        )

        val outcomeSummary = buildString {
            append("Relationship: ${if (relMod >= 0) "+$relMod" else "$relMod"} • ")
            append("Trust: ${if (trustMod >= 0) "+$trustMod" else "$trustMod"} • ")
            append("Morale: ${if (moraleMod >= 0) "+$moraleMod" else "$moraleMod"}")
            if (transferReq && !currentRelationship.transferRequestActive) {
                append(" • [TRANSFER REQUEST SUBMITTED]")
            } else if (!transferReq && currentRelationship.transferRequestActive) {
                append(" • [TRANSFER REQUEST WITHDRAWN]")
            }
        }

        val notification = if (transferReq && !currentRelationship.transferRequestActive) {
            "Transfer Request: ${player.name} has submitted an official transfer request following breakdown in talks."
        } else if (!transferReq && currentRelationship.transferRequestActive) {
            "Request Retracted: ${player.name} has withdrawn his transfer request after discussions."
        } else null

        return InteractionResult(
            updatedRelationship = updatedRel,
            newPromise = chosenOption.newPromise,
            playerResponseText = chosenOption.baseResponse,
            outcomeSummary = outcomeSummary,
            dressingRoomImpact = chosenOption.dressingRoomImpactDelta,
            notificationMessage = notification
        )
    }

    /**
     * Evaluates all active promises on matchday progression.
     */
    fun evaluatePromises(
        promises: List<PlayerPromise>,
        club: Club,
        currentMatchday: Int,
        currentRelationships: Map<String, PlayerRelationship>
    ): PromiseEvaluationResult {
        val updatedPromises = mutableListOf<PlayerPromise>()
        val updatedRelationships = currentRelationships.toMutableMap()
        val notifications = mutableListOf<String>()
        val starterIds = club.startingLineupIds.toSet()

        for (promise in promises) {
            if (promise.status != PromiseStatus.ACTIVE) {
                updatedPromises.add(promise)
                continue
            }

            var currentCount = promise.currentCount
            var isFulfilled = false

            when (promise.type) {
                PromiseType.MORE_PLAYING_TIME -> {
                    if (promise.playerId in starterIds) currentCount++
                    if (currentCount >= promise.targetCount) isFulfilled = true
                }
                PromiseType.NEW_CONTRACT -> {
                    val p = club.squad.firstOrNull { it.id == promise.playerId }
                    val requiredYear = if (promise.targetCount > 0) promise.targetCount else 2029
                    if (p != null && p.contractExpiryYear >= requiredYear) {
                        isFulfilled = true
                    }
                }
                PromiseType.SPECIFIC_SQUAD_ROLE -> {
                    val p = club.squad.firstOrNull { it.id == promise.playerId }
                    if (p != null && p.role.contains("Key", ignoreCase = true) || p?.role?.contains("Regular", ignoreCase = true) == true) {
                        isFulfilled = true
                    }
                }
                PromiseType.POSITION_CHANGE -> {
                    isFulfilled = true
                }
                PromiseType.FUTURE_CAPTAINCY -> {
                    if (club.captainPlayerId == promise.playerId) {
                        isFulfilled = true
                    }
                }
                PromiseType.DEVELOPMENT_SUPPORT -> {
                    if (promise.playerId in starterIds || currentMatchday >= promise.deadlineMatchday) {
                        isFulfilled = true
                    }
                }
                PromiseType.FIGHT_FOR_TITLE -> {
                    if (currentMatchday >= promise.deadlineMatchday) {
                        isFulfilled = true
                    }
                }
                PromiseType.AVOID_RELEGATION -> {
                    if (currentMatchday >= promise.deadlineMatchday) {
                        isFulfilled = true
                    }
                }
                PromiseType.ACCEPT_TRANSFER_OFFER -> {
                    if (currentMatchday >= promise.deadlineMatchday) {
                        isFulfilled = true
                    }
                }
            }

            val rel = updatedRelationships[promise.playerId] ?: getOrCreateRelationship(
                club.squad.firstOrNull { it.id == promise.playerId } ?: Player(
                    id = promise.playerId,
                    name = promise.playerName,
                    age = 24,
                    position = com.example.data.model.Position.CM,
                    pace = 70, passing = 70, shooting = 70, defending = 70, stamina = 70, morale = 70
                )
            )

            if (isFulfilled) {
                updatedPromises.add(promise.copy(currentCount = currentCount, status = PromiseStatus.FULFILLED))
                updatedRelationships[promise.playerId] = rel.copy(
                    trustScore = (rel.trustScore + 15).coerceAtMost(100),
                    relationshipLevel = (rel.relationshipLevel + 12).coerceAtMost(100),
                    morale = (rel.morale + 15).coerceAtMost(100),
                    fulfilledPromisesCount = rel.fulfilledPromisesCount + 1,
                    sentimentSummary = "Delighted: Manager delivered on commitment"
                )
                notifications.add("Promise Kept: ${promise.playerName} is delighted that you delivered on your promise (${promise.type.displayName}).")
            } else if (currentMatchday >= promise.deadlineMatchday) {
                // Broken promise!
                updatedPromises.add(promise.copy(currentCount = currentCount, status = PromiseStatus.BROKEN))
                val newBrokenCount = rel.brokenPromisesCount + 1
                val triggersTransfer = newBrokenCount >= 2
                updatedRelationships[promise.playerId] = rel.copy(
                    trustScore = (rel.trustScore - 25).coerceAtLeast(5),
                    relationshipLevel = (rel.relationshipLevel - 20).coerceAtLeast(5),
                    morale = (rel.morale - 25).coerceAtLeast(5),
                    brokenPromisesCount = newBrokenCount,
                    transferRequestActive = rel.transferRequestActive || triggersTransfer,
                    sentimentSummary = "Furious: Manager broke explicit promise"
                )
                notifications.add("Promise Broken: ${promise.playerName} is furious after your promise (${promise.type.displayName}) was broken.")
            } else {
                updatedPromises.add(promise.copy(currentCount = currentCount))
            }
        }

        return PromiseEvaluationResult(updatedPromises, updatedRelationships, notifications)
    }

    /**
     * Generates rich player-initiated requests appearing in the club's inbox/dressing room.
     */
    fun checkAndGeneratePlayerRequests(
        club: Club,
        currentMatchday: Int,
        activePromises: List<PlayerPromise>,
        relationships: Map<String, PlayerRelationship>,
        existingRequests: List<PlayerRequest>,
        seed: Long? = null
    ): List<PlayerRequest> {
        if (existingRequests.isNotEmpty()) return existingRequests

        val requests = mutableListOf<PlayerRequest>()
        val starterIds = club.startingLineupIds.toSet()
        val rng = Random(seed ?: (currentMatchday * 43L + club.id.hashCode()))

        // 1. Regular starter dropped / benched
        val benchedStar = club.squad.firstOrNull { player ->
            player.id !in starterIds &&
                    player.overall >= 76 &&
                    !player.injury.isInjured &&
                    !activePromises.any { it.playerId == player.id && it.status == PromiseStatus.ACTIVE }
        }

        if (benchedStar != null && (seed != null || (relationships[benchedStar.id]?.trustScore ?: 75) < 50 || rng.nextDouble() < 0.40)) {
            val reqId = "req_pt_${benchedStar.id}_$currentMatchday"
            requests.add(
                PlayerRequest(
                    id = reqId,
                    playerId = benchedStar.id,
                    playerName = benchedStar.name,
                    playerPosition = benchedStar.position.name,
                    playerOverall = benchedStar.overall,
                    subject = "Playing Time Frustration",
                    message = "Boss, I feel I'm at the peak of my career and sitting on the bench is hurting my momentum. I expect regular first-team football.",
                    urgencyLevel = 2,
                    availableResponses = listOf(
                        ManagerResponseOption(
                            id = "${reqId}_opt1",
                            text = "Promise to start in at least 2 of the next 3 fixtures",
                            outcomeDescription = "Player accepts the commitment. Starts must be delivered by matchday ${currentMatchday + 3}.",
                            immediateMoraleDelta = 12,
                            trustDelta = 8,
                            relationshipDelta = 8,
                            createdPromise = PlayerPromise(
                                id = "prom_pt_${benchedStar.id}_$currentMatchday",
                                playerId = benchedStar.id,
                                playerName = benchedStar.name,
                                type = PromiseType.MORE_PLAYING_TIME,
                                description = "Start in at least 2 of the next 3 matches",
                                createdMatchday = currentMatchday,
                                deadlineMatchday = currentMatchday + 3,
                                targetCount = 2,
                                currentCount = 0
                            )
                        ),
                        ManagerResponseOption(
                            id = "${reqId}_opt2",
                            text = "Explain tactical rotation and demand patience for upcoming fixtures",
                            outcomeDescription = "Player accepts the tactical explanation for now without an explicit promise.",
                            immediateMoraleDelta = 0,
                            trustDelta = 2,
                            relationshipDelta = 2
                        ),
                        ManagerResponseOption(
                            id = "${reqId}_opt3",
                            text = "Tell him to earn his spot on the training pitch and accept decisions",
                            outcomeDescription = "Player is frustrated by your blunt reaction. Morale and trust drop.",
                            immediateMoraleDelta = -14,
                            trustDelta = -10,
                            relationshipDelta = -12
                        )
                    )
                )
            )
        }

        // 2. High-performing player requesting improved contract
        val underpaidStar = club.squad.firstOrNull { player ->
            player.formRating >= 7.5f &&
                    player.overall >= 75 &&
                    player.weeklyWage < (player.overall * player.overall * 1.5).toLong() &&
                    !activePromises.any { it.playerId == player.id && it.type == PromiseType.NEW_CONTRACT && it.status == PromiseStatus.ACTIVE }
        }

        if (underpaidStar != null && requests.isEmpty() && rng.nextDouble() < 0.25) {
            val reqId = "req_contract_${underpaidStar.id}_$currentMatchday"
            requests.add(
                PlayerRequest(
                    id = reqId,
                    playerId = underpaidStar.id,
                    playerName = underpaidStar.name,
                    playerPosition = underpaidStar.position.name,
                    playerOverall = underpaidStar.overall,
                    subject = "Contract Renewal Request",
                    message = "Boss, my performances on the pitch have been consistent and I feel my current wage doesn't reflect my contribution to the team. I'd like a new deal.",
                    urgencyLevel = 2,
                    availableResponses = listOf(
                        ManagerResponseOption(
                            id = "${reqId}_opt1",
                            text = "Promise to offer a new and improved contract within the month",
                            outcomeDescription = "Player is pleased. Contract offer must be submitted by matchday ${currentMatchday + 4}.",
                            immediateMoraleDelta = 10,
                            trustDelta = 8,
                            relationshipDelta = 8,
                            createdPromise = PlayerPromise(
                                id = "prom_contract_${underpaidStar.id}_$currentMatchday",
                                playerId = underpaidStar.id,
                                playerName = underpaidStar.name,
                                type = PromiseType.NEW_CONTRACT,
                                description = "Submit contract renewal within 4 weeks",
                                createdMatchday = currentMatchday,
                                deadlineMatchday = currentMatchday + 4,
                                targetCount = 1,
                                currentCount = 0
                            )
                        ),
                        ManagerResponseOption(
                            id = "${reqId}_opt2",
                            text = "Explain that club wage budget constraints prevent new talks right now",
                            outcomeDescription = "Player is disappointed but respects financial transparency.",
                            immediateMoraleDelta = -4,
                            trustDelta = 0,
                            relationshipDelta = -2
                        )
                    )
                )
            )
        }

        // 3. Captain raising squad morale concerns
        val captain = club.squad.firstOrNull { it.id == club.captainPlayerId }
        val avgSquadMorale = if (club.squad.isNotEmpty()) club.squad.map { it.morale }.average() else 75.0
        if (captain != null && avgSquadMorale < 58.0 && requests.isEmpty() && rng.nextDouble() < 0.30) {
            val reqId = "req_capt_morale_${captain.id}_$currentMatchday"
            requests.add(
                PlayerRequest(
                    id = reqId,
                    playerId = captain.id,
                    playerName = captain.name,
                    playerPosition = captain.position.name,
                    playerOverall = captain.overall,
                    subject = "Captain's Concern: Dressing Room Morale",
                    message = "Boss, as captain I need to speak to you. The mood in the dressing room has dropped following recent results. The lads are feeling the pressure.",
                    urgencyLevel = 3,
                    availableResponses = listOf(
                        ManagerResponseOption(
                            id = "${reqId}_opt1",
                            text = "Hold a team meeting with the squad to address issues openly",
                            outcomeDescription = "The captain appreciates your decisive action. Dressing room harmony improves.",
                            immediateMoraleDelta = 8,
                            trustDelta = 10,
                            relationshipDelta = 10
                        ),
                        ManagerResponseOption(
                            id = "${reqId}_opt2",
                            text = "Ask the captain to lead the dressing room and rally the players personally",
                            outcomeDescription = "Captain agrees to step up and motivate the lads directly.",
                            immediateMoraleDelta = 6,
                            trustDelta = 8,
                            relationshipDelta = 8
                        )
                    )
                )
            )
        }

        return requests
    }

    /**
     * Calculates the overall dressing room atmosphere and leadership influence.
     */
    fun calculateDressingRoomAtmosphere(
        club: Club,
        relationships: Map<String, PlayerRelationship> = emptyMap()
    ): DressingRoomAtmosphere {
        val squad = club.squad
        if (squad.isEmpty()) return DressingRoomAtmosphere()

        val avgMorale = squad.map { relationships[it.id]?.morale ?: it.morale }.average().toInt()
        val leaders = squad
            .filter { it.overall >= 78 || it.personality == Personality.MODEL_PROFESSIONAL || it.id == club.captainPlayerId }
            .sortedByDescending { it.overall }
            .take(3)
            .map { it.name }

        val influential = squad
            .filter { it.name !in leaders && (it.overall >= 74 || it.stats.appearances >= 20) }
            .take(4)
            .map { it.name }

        val captain = squad.firstOrNull { it.id == club.captainPlayerId }
        val captainTrust = captain?.let { relationships[it.id]?.trustScore ?: 75 } ?: 75
        val leaderInfluenceBonus = if (captainTrust >= 75) 10 else if (captainTrust < 45) -10 else 0

        val harmonyScore = (avgMorale + leaderInfluenceBonus).coerceIn(10, 99)
        val teamConfidence = (harmonyScore * 0.9f + 10f).toInt().coerceIn(15, 99)

        val label = when {
            harmonyScore >= 80 -> "United & High Morale"
            harmonyScore >= 65 -> "Positive & Focused"
            harmonyScore >= 50 -> "Calm & Stable"
            harmonyScore >= 38 -> "Undercurrent of Tension"
            else -> "Divided & Frustrated"
        }

        return DressingRoomAtmosphere(
            harmonyScore = harmonyScore,
            teamConfidence = teamConfidence,
            atmosphereLabel = label,
            teamLeaders = leaders,
            influentialPlayers = influential,
            leaderInfluenceBonus = leaderInfluenceBonus
        )
    }
}
