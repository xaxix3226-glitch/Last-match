package com.example.domain.staff

import com.example.data.model.Personality

/**
 * 5 Departments across the football club backroom hierarchy.
 */
enum class StaffDepartment(val displayName: String) {
    MANAGEMENT("Management & Coaching"),
    MEDICAL_AND_SPORTS_SCIENCE("Medical & Sports Science"),
    TACTICAL_AND_TECHNICAL("Tactical & Technical"),
    RECRUITMENT("Recruitment & Scouting"),
    YOUTH_ACADEMY("Youth Academy");

    val title: String get() = displayName
    val maxQuota: Int get() = when (this) {
        MANAGEMENT -> 4
        MEDICAL_AND_SPORTS_SCIENCE -> 6
        TACTICAL_AND_TECHNICAL -> 3
        RECRUITMENT -> 6
        YOUTH_ACADEMY -> 3
    }
    val description: String get() = when (this) {
        MANAGEMENT -> "Tactical leadership, squad oversight and first-team coaching."
        MEDICAL_AND_SPORTS_SCIENCE -> "Injury management, rehabilitation, sports science and workload monitoring."
        TACTICAL_AND_TECHNICAL -> "Goalkeeping, set-piece analysis and technical director squad strategy."
        RECRUITMENT -> "Chief scout scouting network, senior recruitment and youth scouting."
        YOUTH_ACADEMY -> "Youth academy coaching and pathway into the first team."
    }
}

/**
 * 14 Backroom Staff Positions with specific roles and maximum department allowances.
 */
enum class StaffPosition(
    val title: String,
    val department: StaffDepartment,
    val maxAllowedPerClub: Int,
    val description: String,
    val attributeNames: List<String>
) {
    // A. Management
    ASSISTANT_MANAGER(
        "Assistant Manager",
        StaffDepartment.MANAGEMENT,
        1,
        "Tactical recommendations, squad assessments, player feedback, training oversight and assisting the manager.",
        listOf(
            "Tactical Knowledge",
            "Judging Player Ability",
            "Judging Player Potential",
            "Man Management",
            "Motivating",
            "People Management",
            "Adaptability",
            "Discipline"
        )
    ),
    FIRST_TEAM_COACH(
        "First-Team Coach",
        StaffDepartment.MANAGEMENT,
        3,
        "Delivers first-team training sessions and drives individual player improvements.",
        listOf(
            "Attacking",
            "Defending",
            "Tactical",
            "Technical",
            "Mental",
            "Fitness",
            "Working With Players",
            "Motivating"
        )
    ),

    // B. Medical and Sports Science
    HEAD_OF_MEDICAL(
        "Head of Medical",
        StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE,
        1,
        "Leads the medical department, assesses injuries, recommends treatment and determines medical readiness.",
        listOf(
            "Medical Knowledge",
            "Injury Assessment",
            "Treatment Planning",
            "Rehabilitation Knowledge",
            "Judgement",
            "Communication",
            "Attention to Detail"
        )
    ),
    PHYSIOTHERAPIST(
        "Physiotherapist",
        StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE,
        2,
        "Executes individual rehabilitation programmes, recovery monitoring and injury prevention.",
        listOf(
            "Physiotherapy",
            "Rehabilitation",
            "Injury Assessment",
            "Recovery Planning",
            "Communication",
            "Attention to Detail"
        )
    ),
    SPORTS_SCIENTIST(
        "Sports Scientist",
        StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE,
        1,
        "Monitors player workload, accumulated fatigue, fitness readiness and reinjury risk.",
        listOf(
            "Sports Science",
            "Workload Management",
            "Fitness Assessment",
            "Data Analysis",
            "Injury Prevention",
            "Recovery Monitoring"
        )
    ),
    FITNESS_COACH(
        "Fitness Coach",
        StaffDepartment.MEDICAL_AND_SPORTS_SCIENCE,
        2,
        "Drives physical conditioning, stamina retention, strength development and training planning.",
        listOf(
            "Fitness Coaching",
            "Strength",
            "Endurance",
            "Speed",
            "Conditioning",
            "Motivation",
            "Training Planning"
        )
    ),

    // C. Tactical and Technical Department
    GOALKEEPING_COACH(
        "Goalkeeping Coach",
        StaffDepartment.TACTICAL_AND_TECHNICAL,
        1,
        "Specialist goalkeeper training, reflex sharpening and individual shot-stopping development.",
        listOf(
            "Goalkeeping",
            "Shot Stopping",
            "Handling",
            "Distribution",
            "Reflexes",
            "Communication",
            "Player Development"
        )
    ),
    SET_PIECE_COACH(
        "Set-Piece Coach",
        StaffDepartment.TACTICAL_AND_TECHNICAL,
        1,
        "Organises attacking corner kicks, free kicks, penalties and defensive set-piece structures.",
        listOf(
            "Attacking Set Pieces",
            "Defensive Set Pieces",
            "Tactical Knowledge",
            "Opposition Analysis",
            "Communication",
            "Coaching"
        )
    ),
    TECHNICAL_DIRECTOR(
        "Technical Director / Sporting Director",
        StaffDepartment.TACTICAL_AND_TECHNICAL,
        1,
        "Leads long-term squad planning, transfer market strategy, recruitment coordination and contract negotiations.",
        listOf(
            "Judging Player Ability",
            "Judging Player Potential",
            "Negotiating",
            "Squad Planning",
            "Recruitment Strategy",
            "Financial Judgement",
            "Market Knowledge",
            "Strategic Planning"
        )
    ),

    // D. Recruitment Department
    CHIEF_SCOUT(
        "Chief Scout",
        StaffDepartment.RECRUITMENT,
        1,
        "Manages the scouting network, evaluates incoming reports and assigns scouting priorities.",
        listOf(
            "Judging Player Ability",
            "Judging Player Potential",
            "Tactical Knowledge",
            "Judging Staff Ability",
            "Judging Staff Potential",
            "Adaptability",
            "Recruitment Knowledge"
        )
    ),
    FIRST_TEAM_SCOUT(
        "First-Team Scout",
        StaffDepartment.RECRUITMENT,
        3,
        "Identifies and evaluates immediate first-team transfer targets across domestic and foreign leagues.",
        listOf(
            "Judging Player Ability",
            "Judging Player Potential",
            "Tactical Knowledge",
            "Knowledge of Assigned Regions",
            "Adaptability",
            "Report Accuracy"
        )
    ),
    YOUTH_SCOUT(
        "Youth Scout",
        StaffDepartment.RECRUITMENT,
        2,
        "Discovers youth prospects and evaluates regional academy recruitment opportunities.",
        listOf(
            "Judging Player Ability",
            "Judging Player Potential",
            "Youth Recruitment Knowledge",
            "Regional Knowledge",
            "Adaptability",
            "Report Accuracy"
        )
    ),

    // E. Youth Department
    HEAD_OF_YOUTH_DEVELOPMENT(
        "Head of Youth Development",
        StaffDepartment.YOUTH_ACADEMY,
        1,
        "Manages academy development, youth intake recruitment strategy and pathway into the first team.",
        listOf(
            "Working With Young Players",
            "Judging Player Potential",
            "Player Development",
            "Mental Coaching",
            "Technical Coaching",
            "People Management",
            "Youth Recruitment Knowledge"
        )
    ),
    YOUTH_COACH(
        "Youth Coach",
        StaffDepartment.YOUTH_ACADEMY,
        2,
        "Trains academy prospects and mentors individual youth development.",
        listOf(
            "Technical Coaching",
            "Mental Coaching",
            "Physical Coaching",
            "Working With Young Players",
            "Player Development",
            "Motivation"
        )
    );

    val maxQuotaInClub: Int get() = maxAllowedPerClub
}

/**
 * Historical record of staff employment across clubs.
 */
data class StaffEmploymentRecord(
    val clubName: String,
    val positionTitle: String,
    val startYear: Int,
    val endYear: Int? = null,
    val achievements: String = ""
)

/**
 * Backroom staff entity with position-specific attributes rated on a strict 0–20 scale.
 */
data class StaffMember(
    val id: String,
    val name: String,
    val age: Int,
    val nationality: String,
    val position: StaffPosition,
    val attributes: Map<String, Int>, // Strictly position-specific 0–20 values
    val personality: Personality = Personality.BALANCED_PERSONALITY,
    val reputation: Int = 60, // 1–100 scale
    val weeklySalary: Long = 3_500L,
    val contractExpiryYear: Int = 2028,
    val currentAbility: Int = 120, // 1–200 scale
    val potentialAbility: Int = 140, // 1–200 scale
    val relationshipWithManager: Int = 70, // 0–100 scale
    val employmentHistory: List<StaffEmploymentRecord> = emptyList(),
    val notes: String = ""
) {
    val firstName: String get() = name.substringBefore(" ")
    val lastName: String get() = name.substringAfter(" ", "")
    val department: StaffDepartment get() = position.department
    val managerRelationship: Int get() = relationshipWithManager

    /**
     * Average rating of position-specific attributes on the 0–20 scale.
     */
    val averageAttributeRating: Float
        get() {
            if (attributes.isEmpty()) return 10.0f
            return attributes.values.average().toFloat()
        }

    /**
     * Retrieves an attribute value safely, defaulting to 10 if missing.
     */
    fun getAttribute(attributeName: String): Int {
        return attributes[attributeName]?.coerceIn(0, 20) ?: 10
    }
}

/**
 * Board evaluation and approval result for staff requests.
 */
data class BoardApprovalResult(
    val isApproved: Boolean,
    val decisionTitle: String,
    val explanation: String,
    val financialImpact: Long = 0L,
    val projectedWeeklySpend: Long = 0L,
    val boardSatisfactionDelta: Int = 0
) {
    val reason: String get() = if (explanation.isNotBlank()) "$decisionTitle: $explanation" else decisionTitle
    val financialBreakdown: String get() = if (financialImpact < 0) {
        "Severance payout: £${"%,d".format(-financialImpact)}. Projected weekly spend: £${"%,d".format(projectedWeeklySpend)}/wk."
    } else {
        "Financial impact: £${"%,d".format(financialImpact)}. Projected weekly spend: £${"%,d".format(projectedWeeklySpend)}/wk."
    }
}

/**
 * Manager request submitted to the Board of Directors.
 */
enum class BoardStaffRequestType {
    HIRE,
    DISMISS,
    RENEW_CONTRACT
}

data class BoardStaffRequest(
    val id: String,
    val requestType: BoardStaffRequestType,
    val targetStaffMember: StaffMember,
    val proposedSalary: Long,
    val proposedContractYears: Int,
    val requestedMatchday: Int,
    val dateSubmitted: String,
    val isProcessed: Boolean = false,
    val result: BoardApprovalResult? = null
)

/**
 * Consequential interaction between backroom staff and the manager.
 */
enum class StaffInteractionType {
    TACTICAL_ADVICE,
    MEDICAL_DISPUTE,
    WORKLOAD_WARNING,
    SCOUT_RECOMMENDATION,
    ACADEMY_UPGRADE_REQUEST,
    CONTRACT_DEMAND
}

data class StaffInteractionOption(
    val id: String,
    val label: String,
    val description: String,
    val effectDescription: String = "",
    val financialCost: Long = 0L
)

data class StaffInteraction(
    val id: String,
    val staffId: String,
    val staffName: String,
    val staffPosition: StaffPosition,
    val type: StaffInteractionType,
    val subject: String,
    val message: String,
    val matchday: Int,
    val date: String,
    val options: List<StaffInteractionOption>,
    val selectedOptionId: String? = null,
    val isResolved: Boolean = false
) {
    val detail: String get() = message
}
