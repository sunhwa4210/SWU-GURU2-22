package com.example.hobbymate.ui.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hobbymate.data.repository.CatalogRepository
import com.example.hobbymate.data.repository.ReviewRepository
import com.example.hobbymate.data.repository.GuideRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RoadmapViewModel @Inject constructor(
    private val reviewRepository: ReviewRepository,
    private val guideRepository: GuideRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoadmapUiState())
    val uiState: StateFlow<RoadmapUiState> = _uiState.asStateFlow()
    private var observeJob: Job? = null
    private var observedHobbyId: String? = null

    fun observe(hobbyId: String) {
        if (observedHobbyId == hobbyId) return
        observedHobbyId = hobbyId
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            val hobby = catalogRepository.hobby(hobbyId)
            reviewRepository.observeAllDailyReviews(hobbyId).collect { reviews ->
                _uiState.value = RoadmapUiState(
                    reviews = reviews,
                    guidePlan = guideRepository.getStoredGuidePlan(hobbyId),
                    hobby = hobby,
                    isLoading = false,
                )
            }
        }
    }
}
