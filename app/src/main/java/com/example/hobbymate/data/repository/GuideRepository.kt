package com.example.hobbymate.data.repository

import com.example.hobbymate.data.local.dao.GuideDao
import com.example.hobbymate.model.GuideRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GuideRepository @Inject constructor(
    private val guideDao: GuideDao,
) {
    /**
     * [AI 가이드 프롬프트 생성]
     * 취미·목표·기간·학습 빈도를 AI 서버에 전달할 문장으로 구성한다.
     */
    suspend fun generateGuide(request: GuideRequest): String {
        return """
            ${request.hobbyId} 초보자를 위한 ${request.durationWeeks}주 가이드를 만들어 주세요.
            목표: ${request.goal}
            주 ${request.sessionsPerWeek}회, 회당 ${request.minutesPerSession}분
        """.trimIndent()
    }

    /** [학습 세션 완료 저장] 지정한 세션의 완료 상태를 Room 데이터베이스에 기록한다. */
    suspend fun completeSession(sessionId: Long) {
        guideDao.completeSession(sessionId)
    }
}
