package com.example.data.model

enum class PositionCategory {
    GOALKEEPER,
    DEFENDER,
    MIDFIELDER,
    FORWARD
}

enum class Position(
    val shortName: String,
    val fullName: String,
    val category: PositionCategory
) {
    GK("GK", "Goalkeeper", PositionCategory.GOALKEEPER),
    RB("RB", "Right Back", PositionCategory.DEFENDER),
    CB("CB", "Centre Back", PositionCategory.DEFENDER),
    LB("LB", "Left Back", PositionCategory.DEFENDER),
    DM("DM", "Defensive Midfielder", PositionCategory.MIDFIELDER),
    CM("CM", "Central Midfielder", PositionCategory.MIDFIELDER),
    AM("AM", "Attacking Midfielder", PositionCategory.MIDFIELDER),
    RW("RW", "Right Winger", PositionCategory.FORWARD),
    LW("LW", "Left Winger", PositionCategory.FORWARD),
    ST("ST", "Striker", PositionCategory.FORWARD)
}
