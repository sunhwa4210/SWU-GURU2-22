package com.example.hobbymate.di

import com.example.hobbymate.BuildConfig
import com.example.hobbymate.data.remote.analysis.VideoAnalysisApi
import com.example.hobbymate.data.remote.openai.OpenAiApi
import com.example.hobbymate.data.remote.youtube.YouTubeApi
import com.google.gson.Gson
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

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()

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

    @Provides
    @Singleton
    fun provideYouTubeApi(client: OkHttpClient): YouTubeApi =
        retrofit("https://www.googleapis.com/", client).create(YouTubeApi::class.java)

    @Provides
    @Singleton
    fun provideOpenAiApi(client: OkHttpClient): OpenAiApi =
        retrofit(BuildConfig.OPENAI_PROXY_BASE_URL, proxyClient(client))
            .create(OpenAiApi::class.java)

    @Provides
    @Singleton
    fun provideVideoAnalysisApi(client: OkHttpClient): VideoAnalysisApi =
        retrofit(BuildConfig.OPENAI_PROXY_BASE_URL, proxyClient(client))
            .create(VideoAnalysisApi::class.java)

    private fun proxyClient(client: OkHttpClient): OkHttpClient {
        if (BuildConfig.HOBBYMATE_PROXY_TOKEN.isBlank()) return client
        return client.newBuilder()
            .addInterceptor { chain ->
                val request = chain.request()
                    .newBuilder()
                    .header(
                        "X-HobbyMate-Proxy-Token",
                        BuildConfig.HOBBYMATE_PROXY_TOKEN,
                    )
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
}
