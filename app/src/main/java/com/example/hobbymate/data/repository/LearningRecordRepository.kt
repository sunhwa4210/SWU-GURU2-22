package com.example.hobbymate.data.repository

import androidx.room.withTransaction
import com.example.hobbymate.data.local.HobbyMateDatabase
import com.example.hobbymate.data.local.dao.LearningRecordDao
import com.example.hobbymate.data.local.entity.SessionChecklistEntity
import com.example.hobbymate.data.local.entity.VideoEntity
import com.example.hobbymate.model.VideoChecklist
import com.example.hobbymate.model.YouTubeVideo
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LearningRecordRepository @Inject constructor(
    private val database: HobbyMateDatabase,
    private val dao: LearningRecordDao,
) {
    suspend fun saveSearchResults(videos: List<YouTubeVideo>) {
        videos.forEach { video ->
            val entity = video.toEntity()
            dao.insertVideo(entity)
            dao.updateVideoMetadata(
                videoId = entity.videoId,
                title = entity.title,
                thumbnailUrl = entity.thumbnailUrl,
                channelName = entity.channelName,
                duration = entity.duration,
                description = entity.description,
                savedAt = entity.savedAt,
            )
        }
    }

    suspend fun saveSelectedVideo(
        video: YouTubeVideo,
        hobbyId: String,
        weekNumber: Int,
        requestedSessionId: Long = 0L,
    ) = database.withTransaction {
        val sessionId = requestedSessionId.takeIf { it > 0 }
            ?: dao.findSessionId(hobbyId, weekNumber)
            ?: 0L
        dao.clearSelectedVideo(hobbyId, weekNumber)
        dao.upsertVideo(
            video.toEntity().copy(
                sessionId = sessionId,
                hobbyId = hobbyId,
                weekNumber = weekNumber,
                isSelected = true,
            ),
        )
    }

    suspend fun saveChecklist(
        videoId: String,
        hobbyId: String,
        weekNumber: Int,
        requestedSessionId: Long = 0L,
        checklist: VideoChecklist,
    ) = database.withTransaction {
        val sessionId = requestedSessionId.takeIf { it > 0 }
            ?: dao.findSessionId(hobbyId, weekNumber)
            ?: 0L
        dao.deleteChecklist(videoId)
        dao.upsertChecklist(
            checklist.steps.mapIndexed { index, step ->
                SessionChecklistEntity(
                    sessionId = sessionId,
                    videoId = videoId,
                    stepNumber = index + 1,
                    content = listOf(step.title, step.description)
                        .filter(String::isNotBlank)
                        .joinToString("\n"),
                    title = step.title,
                    description = step.description,
                    estimatedMinutes = step.estimatedMinutes,
                )
            },
        )
    }

    suspend fun saveCompletedStep(videoId: String, completedCount: Int) {
        dao.completeChecklistSteps(videoId, completedCount)
    }

    private fun YouTubeVideo.toEntity() = VideoEntity(
        videoId = videoId,
        title = title,
        thumbnailUrl = thumbnailUrl,
        channelName = channelName,
        duration = duration,
        description = description,
    )
}
