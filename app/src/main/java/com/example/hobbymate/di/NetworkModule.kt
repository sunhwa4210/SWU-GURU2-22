package com.example.hobbymate.di

import com.example.hobbymate.BuildConfig
import com.example.hobbymate.data.remote.analysis.VideoAnalysisApi
import com.example.hobbymate.data.remote.youtube.YouTubeApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton
import java.util.concurrent.TimeUnit

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /**
     * [HTTP 클라이언트 생성]
     * YouTube 검색과 AI 분석 요청이 공유할 타임아웃·로그 정책을 설정한다.
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(75, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            },
        )
        .build()

    /**
     * [YouTube API 생성]
     * YouTube Data API 전용 Retrofit 구현체를 제공한다.
     */
    @Provides
    @Singleton
    fun provideYouTubeApi(client: OkHttpClient): YouTubeApi =
        retrofit("https://www.googleapis.com/", client).create(YouTubeApi::class.java)

    /**
     * [영상 분석 API 생성]
     * OpenAI 키를 앱에 넣지 않고 BuildConfig에 지정된 프록시 서버로 요청한다.
     */
    @Provides
    @Singleton
    fun provideVideoAnalysisApi(client: OkHttpClient): VideoAnalysisApi =
        retrofit(BuildConfig.OPENAI_PROXY_BASE_URL, client)
            .create(VideoAnalysisApi::class.java)

    /**
     * [Retrofit 공통 구성]
     * API별 기본 주소에 공통 HTTP 클라이언트와 Gson 변환기를 연결한다.
     */
    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
}
