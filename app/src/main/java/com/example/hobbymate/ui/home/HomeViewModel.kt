package com.example.hobbymate.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hobbymate.data.local.SelectedHobbyStore
import com.example.hobbymate.data.local.ActiveGuideStore
import com.example.hobbymate.data.repository.CatalogRepository
import com.example.hobbymate.data.repository.GuideRepository
import com.example.hobbymate.data.repository.ReviewRepository
import com.example.hobbymate.data.repository.UserDataRepository
import com.example.hobbymate.model.fallbackHobby
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val selectedHobbyStore: SelectedHobbyStore,
    private val activeGuideStore: ActiveGuideStore,
    private val catalogRepository: CatalogRepository,
    guideRepository: GuideRepository,
    reviewRepository: ReviewRepository,
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        val activeGuides = combine(
            guideRepository.observeActiveGuides(),
            activeGuideStore.activeGuide,
        ) { storedGuides, legacyGuide ->
            if (
                legacyGuide != null &&
                storedGuides.none { it.hobbyId == legacyGuide.hobbyId }
            ) {
                listOf(legacyGuide) + storedGuides
            } else {
                storedGuides
            }
        }
        viewModelScope.launch {
            val catalog = catalogRepository.hobbies()
            val catalogById = catalog.associateBy { it.id }
            combine(
                selectedHobbyStore.selectedHobbyIds,
                activeGuides,
                reviewRepository.observeEveryDailyReview(),
            ) { selectedIds, activeGuides, reviews ->
                val resolvedHobbies = (
                    catalog + (selectedIds + activeGuides.map { it.hobbyId })
                        .distinct()
                        .map { hobbyId -> catalogById[hobbyId] ?: fallbackHobby(hobbyId) }
                    ).distinctBy { it.id }
                val selectedHobbies = selectedIds.map { hobbyId ->
                    catalogById[hobbyId] ?: fallbackHobby(hobbyId)
                }
                HomeUiState(
                    activeGuides = activeGuides,
                    activeReviews = reviews,
                    hobbies = resolvedHobbies,
                    selectedHobbies = selectedHobbies,
                    recommendations = catalog
                        .filterNot { hobby ->
                            hobby.id in selectedIds ||
                                activeGuides.any { it.hobbyId == hobby.id }
                        }
                        .take(RECOMMENDATION_COUNT),
                    isLoading = false,
                )
            }.collect {
                _uiState.value = it
            }
        }
    }

    fun deleteHobby(hobbyId: String) {
        viewModelScope.launch {
            userDataRepository.deleteHobby(hobbyId)
            selectedHobbyStore.remove(hobbyId)
            activeGuideStore.remove(hobbyId)
        }
    }

    private companion object {
        const val RECOMMENDATION_COUNT = 4
    }
}
