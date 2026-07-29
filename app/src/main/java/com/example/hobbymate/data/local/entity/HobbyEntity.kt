package com.example.hobbymate.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)],
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val displayOrder: Int,
)

@Entity(tableName = "hobbies")
data class HobbyEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val description: String,
    val estimatedCost: String,
    val difficulty: Int,
    val supplies: String,
    val environmentScore: Double,
    val socialScore: Double,
    val physicalScore: Double,
    val budgetScore: Double,
    val creativityScore: Double,
    val costMin: Int = 0,
    val costMax: Int = 0,
    val costTier: String = "",
    val locations: String = "",
    val targetTags: String = "",
    val hasOutput: Boolean = false,
    val outputType: String = "",
)
