package com.example.hobbymate.ui.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hobbymate.data.repository.GuideRepository
import com.example.hobbymate.data.repository.MissingYouTubeApiKeyException
import com.example.hobbymate.data.repository.VideoRepository
import com.example.hobbymate.model.GuideRequest
import com.example.hobbymate.model.YouTubeVideo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.net.UnknownHostException
import javax.inject.Inject

@HiltViewModel
class GuideViewModel @Inject constructor(
    private val guideRepository: GuideRepository,
    private val videoRepository: VideoRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GuideUiState())
    val uiState: StateFlow<GuideUiState> = _uiState.asStateFlow()

    fun generateGuide(request: GuideRequest) {
        _uiState.value = _uiState.value.copy(
            request = request,
            isLoading = true,
            guidePlan = null,
            errorMessage = null,
        )
        viewModelScope.launch {
            runCatching { guideRepository.generateGuide(request) }
                .onSuccess { plan ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        guidePlan = plan,
                        errorMessage = null,
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message,
                    )
                }
        }
    }

    fun completeSession(sessionId: Long) {
        viewModelScope.launch { guideRepository.completeSession(sessionId) }
    }

    fun searchVideosForHobby(hobbyId: String) {
        val query =
            com.example.hobbymate.model.HobbyVideoTags.get(hobbyId).searchQuery
        searchVideos(query)
    }

    fun searchVideos(query: String, fallbackQuery: String = "") {
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            recommendedVideos = emptyList(),
            errorMessage = null,
        )
        viewModelScope.launch {
            runCatching {
                searchFirstAvailable(
                    listOf(
                        query,
                        fallbackQuery,
                        "$fallbackQuery 초보 튜토리얼",
                    ),
                )
            }.onSuccess { videos ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    recommendedVideos = videos,
                    errorMessage = if (videos.isEmpty()) {
                        "추천할 YouTube 영상을 찾지 못했어요. 잠시 후 다시 시도해 주세요."
                    } else {
                        null
                    },
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    recommendedVideos = emptyList(),
                    errorMessage = videoErrorMessage(error),
                )
            }
        }
    }

    private suspend fun searchFirstAvailable(
        candidates: List<String>,
    ): List<YouTubeVideo> {
        candidates
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
            .forEach { candidate ->
                val videos = videoRepository.search(candidate)
                if (videos.isNotEmpty()) return videos
            }
        return emptyList()
    }

    fun saveSelectedVideo(
        video: YouTubeVideo,
        hobbyId: String,
        weekNumber: Int,
        sessionId: Long,
    ) {
        viewModelScope.launch {
            runCatching {
                videoRepository.saveSelected(
                    video,
                    hobbyId,
                    weekNumber,
                    sessionId,
                )
            }
        }
    }

    private fun videoErrorMessage(error: Throwable): String = when (error) {
        is MissingYouTubeApiKeyException -> error.message.orEmpty()
        is UnknownHostException ->
            "인터넷 연결을 확인한 뒤 다시 시도해 주세요."
        is HttpException -> when (error.code()) {
            400 -> "YouTube 검색 요청이 올바르지 않아요."
            403 -> "YouTube API 키 또는 사용량 한도를 확인해 주세요."
            429 -> "검색 요청이 너무 많아요. 잠시 후 다시 시도해 주세요."
            else -> "YouTube 영상을 불러오지 못했어요. (${error.code()})"
        }
        else ->
            "YouTube 영상을 불러오지 못했어요. 잠시 후 다시 시도해 주세요."
    }
}
