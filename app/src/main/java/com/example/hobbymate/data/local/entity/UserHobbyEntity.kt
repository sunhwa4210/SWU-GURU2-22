package com.example.hobbymate.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_hobbies",
    indices = [Index(value = ["userId", "hobbyId"], unique = true)],
)
data class UserHobbyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val hobbyId: String,
    val status: String,
    val matchScore: Double,
    val selectedAt: Long = System.currentTimeMillis(),
)
