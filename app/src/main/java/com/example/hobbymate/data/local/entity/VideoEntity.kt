package com.example.hobbymate.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val videoId: String,
    val sessionId: Long = 0,
    val hobbyId: String = "",
    val weekNumber: Int = 0,
    val title: String,
    val thumbnailUrl: String,
    val channelName: String,
    val duration: String,
    val description: String = "",
    val isSelected: Boolean = false,
    val savedAt: Long = System.currentTimeMillis(),
)
