package com.example.hobbymate.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.hobbymate.data.local.entity.PreferenceEntity
import com.example.hobbymate.data.local.entity.UserEntity
import com.example.hobbymate.data.local.entity.UserHobbyEntity
import com.example.hobbymate.data.local.entity.QuestionEntity
import com.example.hobbymate.data.local.entity.QuestionOptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDataDao {
    @Query("SELECT * FROM questions ORDER BY id")
    suspend fun getQuestions(): List<QuestionEntity>

    @Query("SELECT * FROM question_options ORDER BY questionId, optionIndex")
    suspend fun getQuestionOptions(): List<QuestionOptionEntity>

    @Upsert
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    @Upsert
    suspend fun upsertQuestionOptions(options: List<QuestionOptionEntity>)

    @Query("DELETE FROM question_options")
    suspend fun deleteQuestionOptions()

    @Query("DELETE FROM questions")
    suspend fun deleteQuestions()

    @Query("SELECT * FROM users ORDER BY id LIMIT 1")
    suspend fun getDefaultUser(): UserEntity?

    @Upsert
    suspend fun upsertUser(user: UserEntity): Long

    @Upsert
    suspend fun upsertPreference(preference: PreferenceEntity)

    @Query(
        "INSERT INTO user_onboardings(userId, questionId, optionIndex, tagScore, completedAt) " +
            "VALUES(:userId, :questionId, :optionIndex, :tagScore, :completedAt) " +
            "ON CONFLICT(userId, questionId) DO UPDATE SET " +
            "optionIndex = excluded.optionIndex, tagScore = excluded.tagScore, " +
            "completedAt = excluded.completedAt",
    )
    suspend fun upsertOnboardingAnswer(
        userId: Long,
        questionId: Int,
        optionIndex: Int,
        tagScore: Double,
        completedAt: Long = System.currentTimeMillis(),
    )

    @Query(
        "INSERT INTO user_hobbies(userId, hobbyId, status, matchScore, selectedAt) " +
            "VALUES(:userId, :hobbyId, :status, :matchScore, :selectedAt) " +
            "ON CONFLICT(userId, hobbyId) DO UPDATE SET " +
            "matchScore = excluded.matchScore, " +
            "status = CASE WHEN user_hobbies.status = 'SELECTED' THEN user_hobbies.status " +
            "ELSE excluded.status END",
    )
    suspend fun upsertUserHobby(
        userId: Long,
        hobbyId: String,
        status: String,
        matchScore: Double,
        selectedAt: Long = System.currentTimeMillis(),
    )

    @Query(
        "INSERT INTO user_hobbies(userId, hobbyId, status, matchScore, selectedAt) " +
            "VALUES(:userId, :hobbyId, 'SELECTED', 0.0, :selectedAt) " +
            "ON CONFLICT(userId, hobbyId) DO UPDATE SET " +
            "status = 'SELECTED', selectedAt = excluded.selectedAt",
    )
    suspend fun markHobbySelected(
        userId: Long,
        hobbyId: String,
        selectedAt: Long = System.currentTimeMillis(),
    )

    @Query("SELECT * FROM user_hobbies WHERE userId = :userId ORDER BY matchScore DESC")
    fun observeUserHobbies(userId: Long): Flow<List<UserHobbyEntity>>

    @Query(
        "UPDATE user_hobbies SET status = :status, selectedAt = :selectedAt " +
            "WHERE userId = :userId AND hobbyId = :hobbyId",
    )
    suspend fun updateHobbyStatus(
        userId: Long,
        hobbyId: String,
        status: String,
        selectedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM user_hobbies WHERE hobbyId = :hobbyId")
    suspend fun deleteHobby(hobbyId: String)
}
