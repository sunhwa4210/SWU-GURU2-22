package com.example.hobbymate.ui.guide

import com.example.hobbymate.model.DailyReview
import com.example.hobbymate.model.GuidePlan

data class RoadmapUiState(
    val reviews: List<DailyReview> = emptyList(),
    val guidePlan: GuidePlan? = null,
    val isLoading: Boolean = true,
)
