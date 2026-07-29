package com.example.hobbymate.ui.home

import com.example.hobbymate.model.ActiveGuideConfig
import com.example.hobbymate.model.DailyReview
import com.example.hobbymate.model.Hobby

data class HomeUiState(
    val activeGuides: List<ActiveGuideConfig> = emptyList(),
    val activeReviews: List<DailyReview> = emptyList(),
    val hobbies: List<Hobby> = emptyList(),
    val selectedHobbies: List<Hobby> = emptyList(),
    val recommendations: List<Hobby> = emptyList(),
    val isLoading: Boolean = true,
)
