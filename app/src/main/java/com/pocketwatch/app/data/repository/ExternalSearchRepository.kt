package com.pocketwatch.app.data.repository

import com.pocketwatch.app.BuildConfig
import com.pocketwatch.app.core.datastore.UserPreferencesManager
import com.pocketwatch.app.core.network.tmdb.TmdbApiService
import com.pocketwatch.app.domain.model.ExternalSearchResult
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExternalSearchRepository @Inject constructor(
    private val tmdbApi: TmdbApiService,
    private val preferencesManager: UserPreferencesManager
) {
    private val searchCache = ConcurrentHashMap<String, List<ExternalSearchResult>>()
    private val detailCache = ConcurrentHashMap<String, ExternalSearchResult>()

    private suspend fun resolveTmdbApiKey(): String {
        val override = preferencesManager.preferences.first().tmdbApiKeyOverride
        return override.ifBlank { BuildConfig.TMDB_API_KEY }
    }

    suspend fun search(
        category: MediaCategory,
        query: String
    ): Result<List<ExternalSearchResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())

        val cacheKey = "${category.name}::$trimmed"
        searchCache[cacheKey]?.let { cached ->
            return@withContext Result.success(cached)
        }

        runCatching {
            val results = when (category) {
                MediaCategory.MOVIE -> searchMovies(trimmed)
                MediaCategory.TV_SHOW -> searchTvShows(trimmed)
            }
            searchCache[cacheKey] = results
            results.forEach { detailCache["${it.category.name}_${it.externalId}"] = it }
            results
        }
    }

    fun getCachedResult(category: MediaCategory, externalId: String): ExternalSearchResult? {
        return detailCache["${category.name}_$externalId"]
    }

    suspend fun fetchFullDetails(
        category: MediaCategory,
        externalId: String
    ): Result<ExternalSearchResult> = withContext(Dispatchers.IO) {
        val key = "${category.name}_$externalId"
        val existing = detailCache[key]

        runCatching {
            val apiKey = resolveTmdbApiKey()
            if (apiKey.isBlank()) throw IllegalStateException("TMDB API key is not configured.")

            val enriched = when (category) {
                MediaCategory.MOVIE -> {
                    val d = tmdbApi.getMovieDetails(externalId.toLong(), apiKey)
                    val director = d.credits?.crew?.firstOrNull { it.job == "Director" }?.name
                    val cast = d.credits?.cast?.take(6)?.map { it.name }.orEmpty()
                    ExternalSearchResult(
                        externalSource = ExternalSource.TMDB,
                        externalId = d.id.toString(),
                        category = MediaCategory.MOVIE,
                        title = d.title,
                        subtitleOrCreator = director,
                        releaseYear = d.releaseDate?.take(4)?.toIntOrNull(),
                        releaseDate = d.releaseDate,
                        description = d.overview,
                        genres = d.genres.map { it.name },
                        runtimeOrDurationMinutes = d.runtime,
                        castOrCrew = cast,
                        posterUrl = d.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                        backdropUrl = d.backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
                    )
                }
                MediaCategory.TV_SHOW -> {
                    val d = tmdbApi.getTvDetails(externalId.toLong(), apiKey)
                    val cast = d.credits?.cast?.take(6)?.map { it.name }.orEmpty()
                    ExternalSearchResult(
                        externalSource = ExternalSource.TMDB,
                        externalId = d.id.toString(),
                        category = MediaCategory.TV_SHOW,
                        title = d.name,
                        subtitleOrCreator = d.numberOfSeasons?.let { "$it Seasons" },
                        releaseYear = d.firstAirDate?.take(4)?.toIntOrNull(),
                        releaseDate = d.firstAirDate,
                        description = d.overview,
                        genres = d.genres.map { it.name },
                        runtimeOrDurationMinutes = d.episodeRunTime.firstOrNull(),
                        castOrCrew = cast,
                        posterUrl = d.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                        backdropUrl = d.backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
                    )
                }
            }
            detailCache[key] = enriched
            enriched
        }.recoverCatching { err ->
            existing ?: throw err
        }
    }

    private suspend fun searchMovies(query: String): List<ExternalSearchResult> {
        val apiKey = resolveTmdbApiKey()
        if (apiKey.isBlank()) {
            throw IllegalStateException(
                "TMDB API key is missing. Add your free TMDB key in Settings to search movies."
            )
        }
        return tmdbApi.searchMovies(apiKey, query).results.map { m ->
            ExternalSearchResult(
                externalSource = ExternalSource.TMDB,
                externalId = m.id.toString(),
                category = MediaCategory.MOVIE,
                title = m.title,
                releaseYear = m.releaseDate?.take(4)?.toIntOrNull(),
                releaseDate = m.releaseDate,
                description = m.overview,
                posterUrl = m.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                backdropUrl = m.backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
            )
        }
    }

    private suspend fun searchTvShows(query: String): List<ExternalSearchResult> {
        val apiKey = resolveTmdbApiKey()
        if (apiKey.isBlank()) {
            throw IllegalStateException(
                "TMDB API key is missing. Add your free TMDB key in Settings to search TV shows."
            )
        }
        return tmdbApi.searchTvShows(apiKey, query).results.map { tv ->
            ExternalSearchResult(
                externalSource = ExternalSource.TMDB,
                externalId = tv.id.toString(),
                category = MediaCategory.TV_SHOW,
                title = tv.name,
                releaseYear = tv.firstAirDate?.take(4)?.toIntOrNull(),
                releaseDate = tv.firstAirDate,
                description = tv.overview,
                posterUrl = tv.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                backdropUrl = tv.backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
            )
        }
    }
}
