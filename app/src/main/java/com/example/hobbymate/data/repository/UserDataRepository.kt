package com.example.hobbymate.data.repository

import androidx.room.withTransaction
import com.example.hobbymate.data.local.HobbyMateDatabase
import com.example.hobbymate.data.local.dao.UserDataDao
import com.example.hobbymate.data.local.dao.HobbyDao
import com.example.hobbymate.data.local.dao.GuideDao
import com.example.hobbymate.data.local.dao.ReviewDao
import com.example.hobbymate.data.local.dao.LearningRecordDao
import com.example.hobbymate.data.local.entity.HobbyEntity
import com.example.hobbymate.data.local.entity.PreferenceEntity
import com.example.hobbymate.data.local.entity.UserEntity
import com.example.hobbymate.model.Hobby
import com.example.hobbymate.model.UserPreference
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class UserDataRepository @Inject constructor(
    private val database: HobbyMateDatabase,
    private val userDataDao: UserDataDao,
    private val hobbyDao: HobbyDao,
    private val guideDao: GuideDao,
    private val reviewDao: ReviewDao,
    private val learningRecordDao: LearningRecordDao,
) {
    suspend fun saveRecommendationResult(
        preference: UserPreference,
        recommendations: List<Pair<Hobby, Int>>,
    ) = database.withTransaction {
        val userId = ensureDefaultUser()
        userDataDao.upsertPreference(
            PreferenceEntity(
                environmentScore = preference.environment,
                socialScore = preference.social,
                physicalScore = preference.physicalIntensity,
                budgetScore = preference.budget,
                creativityScore = preference.structureCreativity,
            ),
        )
        recommendations.forEach { (profile, match) ->
            userDataDao.upsertUserHobby(
                userId = userId,
                hobbyId = profile.id,
                status = STATUS_RECOMMENDED,
                matchScore = match.toDouble(),
            )
        }
    }

    suspend fun saveOnboardingAnswers(
        optionIndices: List<Int>,
        tagScores: List<Double>,
    ) = database.withTransaction {
        val userId = ensureDefaultUser()
        optionIndices.forEachIndexed { index, optionIndex ->
            userDataDao.upsertOnboardingAnswer(
                userId = userId,
                questionId = index + 1,
                optionIndex = optionIndex,
                tagScore = tagScores.getOrElse(index) { 0.0 },
            )
        }
    }

    suspend fun markSelected(hobbyIds: List<String>) {
        hobbyIds.forEach { markSelected(it) }
    }

    suspend fun markSelected(hobbyId: String) {
        val userId = ensureDefaultUser()
        userDataDao.upsertUserHobby(
            userId = userId,
            hobbyId = hobbyId,
            status = STATUS_SELECTED,
            matchScore = 0.0,
        )
    }

    suspend fun deleteHobby(hobbyId: String) = database.withTransaction {
        reviewDao.deleteDailyReviews(hobbyId)
        reviewDao.deleteWeeklyReviews(hobbyId)
        learningRecordDao.deleteChecklistsForHobby(hobbyId)
        learningRecordDao.deleteVideosForHobby(hobbyId)
        guideDao.deleteSessionsForHobby(hobbyId)
        guideDao.deleteWeeksForHobby(hobbyId)
        guideDao.deleteGuidesForHobby(hobbyId)
        userDataDao.deleteHobby(hobbyId)
    }

    private suspend fun ensureDefaultUser(): Long =
        userDataDao.getDefaultUser()?.id
            ?: userDataDao.upsertUser(UserEntity(name = DEFAULT_USER_NAME))

    private companion object {
        const val DEFAULT_USER_NAME = "로컬 사용자"
        const val STATUS_RECOMMENDED = "RECOMMENDED"
        const val STATUS_SELECTED = "SELECTED"
    }
}
