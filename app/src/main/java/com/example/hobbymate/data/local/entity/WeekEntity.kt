package com.example.hobbymate.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "weeks",
    indices = [Index(value = ["guideId", "weekNumber"], unique = true)],
)
data class WeekEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val guideId: Long,
    val weekNumber: Int,
    val theme: String,
)
