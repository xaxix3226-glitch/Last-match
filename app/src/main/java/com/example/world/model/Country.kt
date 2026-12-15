package com.example.world.model

data class Country(
    val id: String,
    val name: String,
    val code: String, // 3-letter ISO code, e.g. "ENG", "FRA", "ESP"
    val continent: String,
    val reputation: Int // 1-100
)

data class Nationality(
    val id: String,
    val demonym: String, // e.g. "English", "French", "Spanish"
    val countryId: String,
    val firstNames: List<String>,
    val surnames: List<String>
)
