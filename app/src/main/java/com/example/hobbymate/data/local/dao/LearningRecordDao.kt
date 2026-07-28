package com.example.hobbymate.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import com.example.hobbymate.data.local.entity.SessionChecklistEntity
import com.example.hobbymate.data.local.entity.VideoEntity

@Dao
interface LearningRecordDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVideo(video: VideoEntity)

    @Query(
        "UPDATE videos SET title = :title, thumbnailUrl = :thumbnailUrl, " +
            "channelName = :channelName, duration = :duration, description = :description, " +
            "savedAt = :savedAt WHERE videoId = :videoId",
    )
    suspend fun updateVideoMetadata(
        videoId: String,
        title: String,
        thumbnailUrl: String,
        channelName: String,
        duration: String,
        description: String,
        savedAt: Long,
    )

    @Query("UPDATE videos SET isSelected = 0 WHERE hobbyId = :hobbyId AND weekNumber = :weekNumber")
    suspend fun clearSelectedVideo(hobbyId: String, weekNumber: Int)

    @Upsert
    suspend fun upsertVideo(video: VideoEntity)

    @Query(
        "SELECT sessions.id FROM sessions " +
            "INNER JOIN weeks ON sessions.weekId = weeks.id " +
            "INNER JOIN guides ON weeks.guideId = guides.id " +
            "WHERE guides.hobbyId = :hobbyId AND weeks.weekNumber = :weekNumber " +
            "ORDER BY sessions.isCompleted ASC, sessions.dayNumber ASC LIMIT 1",
    )
    suspend fun findSessionId(hobbyId: String, weekNumber: Int): Long?

    @Query("DELETE FROM session_checklists WHERE videoId = :videoId")
    suspend fun deleteChecklist(videoId: String)

    @Upsert
    suspend fun upsertChecklist(steps: List<SessionChecklistEntity>)

    @Query(
        "UPDATE session_checklists SET isCompleted = 1 " +
            "WHERE videoId = :videoId AND stepNumber <= :completedCount",
    )
    suspend fun completeChecklistSteps(videoId: String, completedCount: Int)

    @Query("DELETE FROM session_checklists WHERE sessionId IN (SELECT sessions.id FROM sessions INNER JOIN weeks ON sessions.weekId = weeks.id INNER JOIN guides ON weeks.guideId = guides.id WHERE guides.hobbyId = :hobbyId)")
    suspend fun deleteChecklistsForHobby(hobbyId: String)

    @Query("DELETE FROM videos WHERE hobbyId = :hobbyId")
    suspend fun deleteVideosForHobby(hobbyId: String)
}
