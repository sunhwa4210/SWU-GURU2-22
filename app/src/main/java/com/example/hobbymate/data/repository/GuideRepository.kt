package com.example.hobbymate.data.repository

import androidx.room.withTransaction
import com.example.hobbymate.data.local.HobbyMateDatabase
import com.example.hobbymate.data.local.dao.GuideDao
import com.example.hobbymate.data.local.dao.LearningRecordDao
import com.example.hobbymate.data.local.dao.ReviewDao
import com.example.hobbymate.data.remote.openai.OpenAiApi
import com.example.hobbymate.data.remote.openai.dto.GuideGenerationRequestDto
import com.example.hobbymate.logic.RoadmapValidator
import com.example.hobbymate.model.DailySession
import com.example.hobbymate.model.GuidePlan
import com.example.hobbymate.model.GuideRequest
import com.example.hobbymate.model.WeekPlan
import com.example.hobbymate.model.ActiveGuideConfig
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GuideRepository @Inject constructor(
    private val database: HobbyMateDatabase,
    private val guideDao: GuideDao,
    private val reviewDao: ReviewDao,
    private val learningRecordDao: LearningRecordDao,
    private val openAiApi: OpenAiApi,
    private val gson: Gson,
    private val catalogRepository: CatalogRepository,
) {
    fun observeActiveGuides(): Flow<List<ActiveGuideConfig>> =
        guideDao.observeGuides().map { guides ->
            guides.map { guide ->
                ActiveGuideConfig(
                    hobbyId = guide.hobbyId,
                    level = guide.level,
                    levelLabel = levelLabel(guide.level),
                    goal = guide.goal,
                    durationWeeks = guide.durationWeeks,
                    minutesPerSession = guide.minutesPerSession,
                    sessionsPerWeek = guide.sessionsPerWeek,
                    createdAt = guide.createdAt,
                )
            }
        }

    suspend fun getStoredGuidePlan(hobbyId: String): GuidePlan? {
        val guide = guideDao.findLatestGuide(hobbyId) ?: return null
        val weeks = guideDao.getWeeks(guide.id).map { week ->
            WeekPlan(
                weekNumber = week.weekNumber,
                theme = week.theme,
                sessions = guideDao.getSessions(week.id).map { session ->
                    DailySession(
                        id = session.id,
                        dayNumber = session.dayNumber,
                        title = session.title,
                        description = session.description,
                        estimatedMinutes = session.estimatedMinutes,
                        checklist = session.checklist.lines().filter(String::isNotBlank),
                        isCompleted = session.isCompleted,
                    )
                },
            )
        }
        return GuidePlan(
            id = guide.id,
            hobbyId = guide.hobbyId,
            title = guide.title,
            weeks = weeks,
        )
    }

    suspend fun generateGuide(request: GuideRequest): GuidePlan {
        val hobby = catalogRepository.hobby(request.hobbyId)

        val response = openAiApi.generateGuide(
            request = GuideGenerationRequestDto(
                input = roadmapPrompt(
                    request = request,
                    hobbyName = hobby?.name ?: request.hobbyId,
                    hobbyDescription = hobby?.description.orEmpty(),
                    hobbyTags = hobby?.targetTags.orEmpty(),
                ),
            ),
        )
        val payload = response.outputText()
        if (payload.isBlank()) throw InvalidRoadmapResponseException()

        val generated = runCatching {
            gson.fromJson(payload, GeneratedRoadmapDto::class.java)
        }.getOrElse { throw InvalidRoadmapResponseException(it) }
        val plan = generated.toGuidePlan(request)
        if (!RoadmapValidator.validate(plan, request)) {
            throw InvalidRoadmapResponseException()
        }
        database.withTransaction {
            reviewDao.deleteDailyReviews(request.hobbyId)
            reviewDao.deleteWeeklyReviews(request.hobbyId)
            learningRecordDao.deleteChecklistsForHobby(request.hobbyId)
            learningRecordDao.deleteVideosForHobby(request.hobbyId)
            guideDao.replaceGuide(request, plan)
        }
        return plan
    }

    suspend fun completeSession(sessionId: Long) {
        guideDao.completeSession(sessionId)
    }

    private fun roadmapPrompt(
        request: GuideRequest,
        hobbyName: String,
        hobbyDescription: String,
        hobbyTags: List<String>,
    ): String = """
        취미 이름: $hobbyName
        취미 설명: $hobbyDescription
        취미 태그: ${hobbyTags.joinToString(", ")}
        한국어 취미 학습 앱의 주간 로드맵을 작성하세요.
        취미 ID: ${request.hobbyId}
        현재 수준: ${request.level}
        최종 목표: ${request.goal}
        전체 기간: ${request.durationWeeks}주
        주당 횟수: ${request.sessionsPerWeek}회
        회당 시간: ${request.minutesPerSession}분

        weeklyRoadmap 배열은 정확히 ${request.durationWeeks}개여야 합니다.
        week는 1부터 순서대로 작성하고, sessionsPerWeek와 minutesPerSession은
        사용자 입력값을 모든 주차에 그대로 사용하세요.
        theme은 해당 주차에 YouTube 학습 영상을 검색해도 좋은 구체적인 한국어 문구로 작성하세요.
    """.trimIndent()

    private fun levelLabel(level: String): String = when (level) {
        "some" -> "조금 해봤어요"
        "regular" -> "꾸준히 하고 있어요"
        "expert" -> "숙련자"
        else -> "완전 처음"
    }
}

private data class GeneratedRoadmapDto(
    val title: String = "",
    val weeklyRoadmap: List<GeneratedWeekDto> = emptyList(),
) {
    fun toGuidePlan(request: GuideRequest): GuidePlan = GuidePlan(
        hobbyId = request.hobbyId,
        title = title.ifBlank { "${request.goal} 로드맵" },
        weeks = weeklyRoadmap.map { week ->
            WeekPlan(
                weekNumber = week.week,
                theme = week.theme,
                sessions = (1..week.sessionsPerWeek).map { day ->
                    DailySession(
                        dayNumber = day,
                        title = "${week.theme} ${day}일차",
                        description = week.theme,
                        estimatedMinutes = week.minutesPerSession,
                        checklist = emptyList(),
                    )
                },
            )
        },
    )
}

private data class GeneratedWeekDto(
    val week: Int = 0,
    val theme: String = "",
    val sessionsPerWeek: Int = 0,
    val minutesPerSession: Int = 0,
)

class InvalidRoadmapResponseException(cause: Throwable? = null) :
    IllegalStateException("주간 로드맵 응답 형식이 올바르지 않아요.", cause)
