package com.pocketwatch.app.core.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.pocketwatch.app.BuildConfig
import com.pocketwatch.app.core.network.googlebooks.GoogleBooksApiService
import com.pocketwatch.app.core.network.igdb.IgdbProxyApiService
import com.pocketwatch.app.core.network.musicbrainz.MusicBrainzApiService
import com.pocketwatch.app.core.network.tmdb.TmdbApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class MusicBrainzClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    @MusicBrainzClient
    fun provideMusicBrainzOkHttpClient(baseClient: OkHttpClient): OkHttpClient {
        var lastRequestTimeMs = 0L
        val lock = Any()
        val userAgentAndRateLimitInterceptor = Interceptor { chain ->
            synchronized(lock) {
                val elapsed = System.currentTimeMillis() - lastRequestTimeMs
                if (elapsed < 1100L) {
                    Thread.sleep(1100L - elapsed)
                }
                lastRequestTimeMs = System.currentTimeMillis()
            }
            val request = chain.request().newBuilder()
                .header("User-Agent", "Pocketwatch/1.0 (https://pocketwatch.local)")
                .header("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        return baseClient.newBuilder()
            .addInterceptor(userAgentAndRateLimitInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideTmdbApiService(client: OkHttpClient, json: Json): TmdbApiService {
        return Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TmdbApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideMusicBrainzApiService(
        @MusicBrainzClient client: OkHttpClient,
        json: Json
    ): MusicBrainzApiService {
        return Retrofit.Builder()
            .baseUrl("https://musicbrainz.org/ws/2/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MusicBrainzApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideGoogleBooksApiService(client: OkHttpClient, json: Json): GoogleBooksApiService {
        return Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/books/v1/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(GoogleBooksApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideIgdbProxyApiService(client: OkHttpClient, json: Json): IgdbProxyApiService {
        return Retrofit.Builder()
            .baseUrl("https://localhost/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(IgdbProxyApiService::class.java)
    }
}
