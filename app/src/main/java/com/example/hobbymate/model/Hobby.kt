package com.example.hobbymate.model

data class Hobby(
    val id: String,
    val name: String,
    val category: HobbyCategory = HobbyCategory.ETC,
    val categoryLabel: String = "",
    val description: String,
    val estimatedCost: String,
    val difficulty: Int,
    val supplies: List<String>,
    val locations: List<String> = emptyList(),
    val targetTags: List<String> = emptyList(),
    val preferenceVector: UserPreference,
)
