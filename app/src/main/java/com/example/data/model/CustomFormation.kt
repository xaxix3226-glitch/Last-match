package com.example.data.model

import java.util.UUID

/**
 * Custom formation model allowing managers to freely position players on the pitch,
 * create asymmetric shapes, assign custom roles and duties, and save/load them.
 */
data class CustomFormation(
    val id: String = "cf_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val slots: List<FormationSlot>,
    val baseTemplate: Formation = Formation.F_4_3_3,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun fromTemplate(template: Formation, customName: String? = null): CustomFormation {
            return CustomFormation(
                name = customName ?: "Custom ${template.displayName}",
                slots = template.slots.map { it.copy() },
                baseTemplate = template
            )
        }
    }
}
