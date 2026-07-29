package com.example.hobbymate.ui.guide

import com.example.hobbymate.model.DailyReview
import com.example.hobbymate.model.GuidePlan
import com.example.hobbymate.model.Hobby

data class RoadmapUiState(
    val reviews: List<DailyReview> = emptyList(),
    val guidePlan: GuidePlan? = null,
    val hobby: Hobby? = null,
    val isLoading: Boolean = true,
)
