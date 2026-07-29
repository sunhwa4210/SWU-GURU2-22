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

fun fallbackHobby(hobbyId: String): Hobby {
    val legacy = HobbyProfileCatalog.find(hobbyId)
    if (legacy != null) {
        return Hobby(
            id = legacy.id,
            name = legacy.displayName,
            categoryLabel = HobbyProfileCatalog.categoryLabel(legacy.id),
            description = legacy.sampleGoal,
            estimatedCost = legacy.estimatedCost,
            difficulty = when {
                "어려움" in legacy.difficulty -> 4
                "보통" in legacy.difficulty -> 3
                else -> 2
            },
            supplies = legacy.supplies.split("·").filter(String::isNotBlank),
            locations = legacy.requiredPlace.split("·").filter(String::isNotBlank),
            targetTags = listOf(legacy.sampleGoal),
            preferenceVector = UserPreference(),
        )
    }
    return Hobby(
        id = hobbyId,
        name = hobbyId.removePrefix("hobby_")
            .replace("_", " ")
            .ifBlank { "알 수 없는 취미" },
        categoryLabel = "기타",
        description = "",
        estimatedCost = "",
        difficulty = 1,
        supplies = emptyList(),
        preferenceVector = UserPreference(),
    )
}
