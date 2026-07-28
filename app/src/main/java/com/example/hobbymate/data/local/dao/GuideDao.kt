package com.example.hobbymate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.hobbymate.data.local.entity.GuideEntity
import com.example.hobbymate.data.local.entity.SessionEntity
import com.example.hobbymate.data.local.entity.WeekEntity
import com.example.hobbymate.model.GuidePlan
import com.example.hobbymate.model.GuideRequest
import kotlinx.coroutines.flow.Flow

@Dao
interface GuideDao {

    @Query("SELECT * FROM guides ORDER BY createdAt DESC")
    fun observeGuides(): Flow<List<GuideEntity>>

    @Query("SELECT * FROM guides WHERE hobbyId = :hobbyId ORDER BY createdAt DESC LIMIT 1")
    suspend fun findLatestGuide(hobbyId: String): GuideEntity?

    @Query("SELECT * FROM weeks WHERE guideId = :guideId ORDER BY weekNumber")
    fun observeWeeks(guideId: Long): Flow<List<WeekEntity>>

    @Query("SELECT * FROM weeks WHERE guideId = :guideId ORDER BY weekNumber")
    suspend fun getWeeks(guideId: Long): List<WeekEntity>

    @Query("SELECT * FROM sessions WHERE weekId = :weekId ORDER BY dayNumber")
    fun observeSessions(weekId: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE weekId = :weekId ORDER BY dayNumber")
    suspend fun getSessions(weekId: Long): List<SessionEntity>

    @Insert
    suspend fun insertGuide(guide: GuideEntity): Long

    @Insert
    suspend fun insertWeeks(weeks: List<WeekEntity>): List<Long>

    @Insert
    suspend fun insertSessions(sessions: List<SessionEntity>)

    @Query("UPDATE sessions SET isCompleted = 1 WHERE id = :sessionId")
    suspend fun completeSession(sessionId: Long)

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("DELETE FROM sessions WHERE weekId IN (SELECT id FROM weeks WHERE guideId IN (SELECT id FROM guides WHERE hobbyId = :hobbyId))")
    suspend fun deleteSessionsForHobby(hobbyId: String)

    @Query("DELETE FROM weeks WHERE guideId IN (SELECT id FROM guides WHERE hobbyId = :hobbyId)")
    suspend fun deleteWeeksForHobby(hobbyId: String)

    @Query("DELETE FROM guides WHERE hobbyId = :hobbyId")
    suspend fun deleteGuidesForHobby(hobbyId: String)

    @Transaction
    suspend fun replaceGuide(request: GuideRequest, plan: GuidePlan): Long {
        deleteSessionsForHobby(request.hobbyId)
        deleteWeeksForHobby(request.hobbyId)
        deleteGuidesForHobby(request.hobbyId)
        val guideId = insertGuide(
            GuideEntity(
                hobbyId = request.hobbyId,
                title = plan.title,
                level = request.level,
                goal = request.goal,
                durationWeeks = request.durationWeeks,
                sessionsPerWeek = request.sessionsPerWeek,
                minutesPerSession = request.minutesPerSession,
            ),
        )
        plan.weeks.forEach { week ->
            val weekId = insertWeeks(
                listOf(
                    WeekEntity(
                        guideId = guideId,
                        weekNumber = week.weekNumber,
                        theme = week.theme,
                    ),
                ),
            ).single()
            insertSessions(
                week.sessions.map { session ->
                    SessionEntity(
                        weekId = weekId,
                        dayNumber = session.dayNumber,
                        title = session.title,
                        description = session.description,
                        estimatedMinutes = session.estimatedMinutes,
                        checklist = session.checklist.joinToString("\n"),
                        isCompleted = session.isCompleted,
                    )
                },
            )
        }
        return guideId
    }
}
