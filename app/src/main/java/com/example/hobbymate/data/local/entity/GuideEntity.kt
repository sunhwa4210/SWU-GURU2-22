package com.example.hobbymate.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "guides")
data class GuideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hobbyId: String,
    val title: String,
    @ColumnInfo(defaultValue = "'first'") val level: String,
    val goal: String,
    val durationWeeks: Int,
    @ColumnInfo(defaultValue = "5") val sessionsPerWeek: Int,
    @ColumnInfo(defaultValue = "30") val minutesPerSession: Int,
    val createdAt: Long = System.currentTimeMillis(),
)
