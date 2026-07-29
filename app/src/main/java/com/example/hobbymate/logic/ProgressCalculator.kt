package com.example.hobbymate.logic

import com.example.hobbymate.model.DailySession

object ProgressCalculator {

    /** [세션 진행률 계산] 전체 세션 중 완료한 세션의 비율을 0~1 값으로 반환한다. */
    fun progress(sessions: List<DailySession>): Float {
        if (sessions.isEmpty()) return 0f
        return sessions.count { it.isCompleted }.toFloat() / sessions.size
    }

    /** [완료 학습 시간 계산] 완료된 세션의 예상 학습 시간을 모두 합산한다. */
    fun completedMinutes(sessions: List<DailySession>): Int =
        sessions.filter { it.isCompleted }.sumOf { it.estimatedMinutes }
}
