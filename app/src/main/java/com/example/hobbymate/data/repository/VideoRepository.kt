package com.example.hobbymate.data.repository

import com.example.hobbymate.BuildConfig
import com.example.hobbymate.data.remote.youtube.YouTubeApi
import com.example.hobbymate.model.HobbyVideoTags
import com.example.hobbymate.model.YouTubeVideo
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoRepository @Inject constructor(
    private val youTubeApi: YouTubeApi,
) {
    /**
     * [취미별 영상 검색]
     * 취미 ID를 YouTube 검색어로 변환해 해당 취미의 학습 영상을 불러온다.
     */
    suspend fun searchByHobby(
        hobbyId: String,
        maxResults: Int = DEFAULT_MAX_RESULTS,
    ): List<YouTubeVideo> {
        val hobby = HobbyVideoTags.get(hobbyId)
        return search(hobby.searchQuery, maxResults)
    }

    /**
     * [YouTube 영상 검색]
     * API 키와 검색 개수를 검증하고 중복·잘못된 결과를 제거한 영상 목록을 반환한다.
     */
    suspend fun search(
        query: String,
        maxResults: Int = DEFAULT_MAX_RESULTS,
    ): List<YouTubeVideo> {
        val apiKey = BuildConfig.YOUTUBE_API_KEY
        if (apiKey.isBlank()) throw MissingYouTubeApiKeyException()

        return youTubeApi.search(
            query = query,
            apiKey = apiKey,
            maxResults = maxResults.coerceIn(1, MAX_RESULTS_LIMIT),
        ).items
            .filter { it.id.videoId.isNotBlank() }
            .distinctBy { it.id.videoId }
            .map { item ->
                YouTubeVideo(
                    videoId = item.id.videoId,
                    title = item.snippet.title,
                    thumbnailUrl = item.snippet.thumbnails.medium.url,
                    channelName = item.snippet.channelTitle,
                    description = item.snippet.description,
                )
            }
    }

    private companion object {
        const val DEFAULT_MAX_RESULTS = 5
        const val MAX_RESULTS_LIMIT = 50
    }
}

class MissingYouTubeApiKeyException : IllegalStateException(
    "local.properties에 YOUTUBE_API_KEY를 설정해 주세요.",
)
