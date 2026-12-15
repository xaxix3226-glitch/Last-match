package com.example.world.model

data class Manager(
    val id: String,
    val name: String,
    val age: Int,
    val nationalityId: String,
    val clubId: String,
    val reputation: Int, // 1-100
    val preferredFormation: String = "4-4-2",
    val preferredMentality: String = "Balanced"
)
