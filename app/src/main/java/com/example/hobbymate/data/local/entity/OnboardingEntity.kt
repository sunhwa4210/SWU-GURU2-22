package com.example.hobbymate.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: Int,
    val questionText: String,
    val axis: String,
)

@Entity(tableName = "question_options", indices = [Index("questionId")])
data class QuestionOptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Int,
    val optionIndex: Int,
    val optionText: String,
    val tagScore: Double,
    val socialAdjustment: Double = 0.0,
)

@Entity(
    tableName = "user_onboardings",
    indices = [Index(value = ["userId", "questionId"], unique = true)],
)
data class UserOnboardingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val questionId: Int,
    val optionIndex: Int,
    val tagScore: Double,
    val completedAt: Long = System.currentTimeMillis(),
)
