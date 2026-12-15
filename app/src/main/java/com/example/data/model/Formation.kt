package com.example.data.model

data class FormationSlot(
    val slotIndex: Int,
    val label: String,
    val preferredPosition: Position,
    val acceptablePositions: Set<Position>,
    val xPercent: Float, // 0.0 (left) to 1.0 (right)
    val yPercent: Float  // 0.0 (attack) to 1.0 (defense/GK)
)

enum class Formation(
    val displayName: String,
    val slots: List<FormationSlot>
) {
    F_4_4_2(
        displayName = "4-4-2",
        slots = listOf(
            FormationSlot(0, "GK", Position.GK, setOf(Position.GK), 0.50f, 0.88f),
            FormationSlot(1, "LB", Position.LB, setOf(Position.LB, Position.CB), 0.15f, 0.72f),
            FormationSlot(2, "CB", Position.CB, setOf(Position.CB, Position.LB, Position.RB, Position.DM), 0.38f, 0.74f),
            FormationSlot(3, "CB", Position.CB, setOf(Position.CB, Position.LB, Position.RB, Position.DM), 0.62f, 0.74f),
            FormationSlot(4, "RB", Position.RB, setOf(Position.RB, Position.CB), 0.85f, 0.72f),
            FormationSlot(5, "LM", Position.LW, setOf(Position.LW, Position.AM, Position.CM), 0.16f, 0.46f),
            FormationSlot(6, "CM", Position.CM, setOf(Position.CM, Position.DM, Position.AM), 0.38f, 0.48f),
            FormationSlot(7, "CM", Position.CM, setOf(Position.CM, Position.DM, Position.AM), 0.62f, 0.48f),
            FormationSlot(8, "RM", Position.RW, setOf(Position.RW, Position.AM, Position.CM), 0.84f, 0.46f),
            FormationSlot(9, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.36f, 0.18f),
            FormationSlot(10, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.64f, 0.18f)
        )
    ),
    F_4_3_3(
        displayName = "4-3-3",
        slots = listOf(
            FormationSlot(0, "GK", Position.GK, setOf(Position.GK), 0.50f, 0.88f),
            FormationSlot(1, "LB", Position.LB, setOf(Position.LB, Position.CB), 0.15f, 0.72f),
            FormationSlot(2, "CB", Position.CB, setOf(Position.CB, Position.LB, Position.RB, Position.DM), 0.38f, 0.74f),
            FormationSlot(3, "CB", Position.CB, setOf(Position.CB, Position.LB, Position.RB, Position.DM), 0.62f, 0.74f),
            FormationSlot(4, "RB", Position.RB, setOf(Position.RB, Position.CB), 0.85f, 0.72f),
            FormationSlot(5, "DM", Position.DM, setOf(Position.DM, Position.CM, Position.CB), 0.50f, 0.54f),
            FormationSlot(6, "CM", Position.CM, setOf(Position.CM, Position.DM, Position.AM), 0.32f, 0.44f),
            FormationSlot(7, "AM", Position.AM, setOf(Position.AM, Position.CM, Position.LW, Position.RW), 0.68f, 0.44f),
            FormationSlot(8, "LW", Position.LW, setOf(Position.LW, Position.ST, Position.AM), 0.18f, 0.22f),
            FormationSlot(9, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.50f, 0.15f),
            FormationSlot(10, "RW", Position.RW, setOf(Position.RW, Position.ST, Position.AM), 0.82f, 0.22f)
        )
    ),
    F_4_2_3_1(
        displayName = "4-2-3-1",
        slots = listOf(
            FormationSlot(0, "GK", Position.GK, setOf(Position.GK), 0.50f, 0.88f),
            FormationSlot(1, "LB", Position.LB, setOf(Position.LB, Position.CB), 0.15f, 0.72f),
            FormationSlot(2, "CB", Position.CB, setOf(Position.CB, Position.DM), 0.38f, 0.74f),
            FormationSlot(3, "CB", Position.CB, setOf(Position.CB, Position.DM), 0.62f, 0.74f),
            FormationSlot(4, "RB", Position.RB, setOf(Position.RB, Position.CB), 0.85f, 0.72f),
            FormationSlot(5, "DM", Position.DM, setOf(Position.DM, Position.CM, Position.CB), 0.38f, 0.56f),
            FormationSlot(6, "DM", Position.DM, setOf(Position.DM, Position.CM, Position.AM), 0.62f, 0.56f),
            FormationSlot(7, "LAM", Position.LW, setOf(Position.LW, Position.AM, Position.CM), 0.18f, 0.34f),
            FormationSlot(8, "CAM", Position.AM, setOf(Position.AM, Position.CM, Position.ST), 0.50f, 0.34f),
            FormationSlot(9, "RAM", Position.RW, setOf(Position.RW, Position.AM, Position.CM), 0.82f, 0.34f),
            FormationSlot(10, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.50f, 0.15f)
        )
    ),
    F_3_5_2(
        displayName = "3-5-2",
        slots = listOf(
            FormationSlot(0, "GK", Position.GK, setOf(Position.GK), 0.50f, 0.88f),
            FormationSlot(1, "CB", Position.CB, setOf(Position.CB, Position.LB), 0.25f, 0.74f),
            FormationSlot(2, "CB", Position.CB, setOf(Position.CB, Position.DM), 0.50f, 0.76f),
            FormationSlot(3, "CB", Position.CB, setOf(Position.CB, Position.RB), 0.75f, 0.74f),
            FormationSlot(4, "LM", Position.LW, setOf(Position.LW, Position.LB, Position.CM), 0.12f, 0.48f),
            FormationSlot(5, "DM", Position.DM, setOf(Position.DM, Position.CM, Position.CB), 0.35f, 0.54f),
            FormationSlot(6, "AM", Position.AM, setOf(Position.AM, Position.CM, Position.ST), 0.50f, 0.38f),
            FormationSlot(7, "CM", Position.CM, setOf(Position.CM, Position.DM, Position.AM), 0.65f, 0.54f),
            FormationSlot(8, "RM", Position.RW, setOf(Position.RW, Position.RB, Position.CM), 0.88f, 0.48f),
            FormationSlot(9, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.36f, 0.18f),
            FormationSlot(10, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.64f, 0.18f)
        )
    ),
    F_3_4_3(
        displayName = "3-4-3",
        slots = listOf(
            FormationSlot(0, "GK", Position.GK, setOf(Position.GK), 0.50f, 0.88f),
            FormationSlot(1, "CB", Position.CB, setOf(Position.CB, Position.LB), 0.25f, 0.74f),
            FormationSlot(2, "CB", Position.CB, setOf(Position.CB, Position.DM), 0.50f, 0.76f),
            FormationSlot(3, "CB", Position.CB, setOf(Position.CB, Position.RB), 0.75f, 0.74f),
            FormationSlot(4, "LM", Position.LW, setOf(Position.LW, Position.LB, Position.CM), 0.14f, 0.48f),
            FormationSlot(5, "CM", Position.CM, setOf(Position.CM, Position.DM), 0.38f, 0.50f),
            FormationSlot(6, "CM", Position.CM, setOf(Position.CM, Position.AM), 0.62f, 0.50f),
            FormationSlot(7, "RM", Position.RW, setOf(Position.RW, Position.RB, Position.CM), 0.86f, 0.48f),
            FormationSlot(8, "LW", Position.LW, setOf(Position.LW, Position.ST, Position.AM), 0.20f, 0.22f),
            FormationSlot(9, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.50f, 0.16f),
            FormationSlot(10, "RW", Position.RW, setOf(Position.RW, Position.ST, Position.AM), 0.80f, 0.22f)
        )
    ),
    F_5_3_2(
        displayName = "5-3-2",
        slots = listOf(
            FormationSlot(0, "GK", Position.GK, setOf(Position.GK), 0.50f, 0.88f),
            FormationSlot(1, "LWB", Position.LB, setOf(Position.LB, Position.LW), 0.12f, 0.66f),
            FormationSlot(2, "CB", Position.CB, setOf(Position.CB, Position.LB), 0.30f, 0.75f),
            FormationSlot(3, "CB", Position.CB, setOf(Position.CB, Position.DM), 0.50f, 0.77f),
            FormationSlot(4, "CB", Position.CB, setOf(Position.CB, Position.RB), 0.70f, 0.75f),
            FormationSlot(5, "RWB", Position.RB, setOf(Position.RB, Position.RW), 0.88f, 0.66f),
            FormationSlot(6, "CM", Position.CM, setOf(Position.CM, Position.DM), 0.32f, 0.48f),
            FormationSlot(7, "DM", Position.DM, setOf(Position.DM, Position.CM), 0.50f, 0.54f),
            FormationSlot(8, "CM", Position.CM, setOf(Position.CM, Position.AM), 0.68f, 0.48f),
            FormationSlot(9, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.36f, 0.18f),
            FormationSlot(10, "ST", Position.ST, setOf(Position.ST, Position.LW, Position.RW), 0.64f, 0.18f)
        )
    );

    companion object {
        fun fromName(name: String): Formation {
            return entries.find { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) } ?: F_4_4_2
        }
    }
}
