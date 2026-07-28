package com.example.hobbymate.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "session_checklists",
    indices = [Index(value = ["sessionId", "stepNumber"], unique = true)],
)
data class SessionChecklistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val videoId: String = "",
    val stepNumber: Int,
    val content: String,
    val title: String = "",
    val description: String = "",
    val estimatedMinutes: Int = 0,
    val videoStartSeconds: Int? = null,
    val videoEndSeconds: Int? = null,
    val isCompleted: Boolean = false,
)

@Entity(
    tableName = "challenge_tags",
    indices = [Index(value = ["name"], unique = true)],
)
data class ChallengeTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)
