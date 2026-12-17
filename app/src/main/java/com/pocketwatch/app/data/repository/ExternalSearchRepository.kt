package com.pocketwatch.app.data.repository

import com.pocketwatch.app.BuildConfig
import com.pocketwatch.app.core.datastore.UserPreferencesManager
import com.pocketwatch.app.core.network.googlebooks.GoogleBookVolumeDto
import com.pocketwatch.app.core.network.googlebooks.GoogleBooksApiService
import com.pocketwatch.app.core.network.igdb.IgdbGameDto
import com.pocketwatch.app.core.network.igdb.IgdbProxyApiService
import com.pocketwatch.app.core.network.musicbrainz.MusicBrainzApiService
import com.pocketwatch.app.core.network.tmdb.TmdbApiService
import com.pocketwatch.app.domain.model.ExternalSearchResult
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExternalSearchRepository @Inject constructor(
    private val tmdbApi: TmdbApiService,
    private val musicBrainzApi: MusicBrainzApiService,
    private val googleBooksApi: GoogleBooksApiService,
    private val igdbProxyApi: IgdbProxyApiService,
    private val preferencesManager: UserPreferencesManager
) {
    private val searchCache = ConcurrentHashMap<String, List<ExternalSearchResult>>()
    private val detailCache = ConcurrentHashMap<String, ExternalSearchResult>()

    private suspend fun resolveTmdbApiKey(): String {
        val override = preferencesManager.preferences.first().tmdbApiKeyOverride
        return override.ifBlank { BuildConfig.TMDB_API_KEY }
    }

    private suspend fun resolveIgdbProxyUrl(): String {
        val override = preferencesManager.preferences.first().igdbProxyBaseUrlOverride
        return override.ifBlank { BuildConfig.IGDB_PROXY_BASE_URL }.trimEnd('/')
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
                MediaCategory.MUSIC_ALBUM -> searchMusicAlbums(trimmed)
                MediaCategory.BOOK -> searchBooks(trimmed)
                MediaCategory.VIDEO_GAME -> searchGames(trimmed)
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
            val enriched = when (category) {
                MediaCategory.MOVIE -> {
                    val apiKey = resolveTmdbApiKey()
                    if (apiKey.isBlank()) throw IllegalStateException("TMDB API key is not configured.")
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
                    val apiKey = resolveTmdbApiKey()
                    if (apiKey.isBlank()) throw IllegalStateException("TMDB API key is not configured.")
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
                MediaCategory.MUSIC_ALBUM -> {
                    val rg = musicBrainzApi.getReleaseGroupDetails(externalId)
                    val firstReleaseId = rg.releases.firstOrNull()?.id
                    val tracks = if (firstReleaseId != null) {
                        runCatching {
                            musicBrainzApi.getReleaseTracks(firstReleaseId)
                                .media.flatMap { it.tracks }.map { it.title }
                        }.getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                    val artist = rg.artistCredit.joinToString(", ") {
                        it.name ?: it.artist?.name.orEmpty()
                    }.ifBlank { null }
                    val genres = (rg.genres + rg.tags)
                        .sortedByDescending { it.count ?: 0 }
                        .map { it.name.replaceFirstChar { c -> c.uppercase() } }
                        .distinct()
                        .take(5)
                    ExternalSearchResult(
                        externalSource = ExternalSource.MUSICBRAINZ,
                        externalId = rg.id,
                        category = MediaCategory.MUSIC_ALBUM,
                        title = rg.title,
                        subtitleOrCreator = artist,
                        releaseYear = rg.firstReleaseDate?.take(4)?.toIntOrNull(),
                        releaseDate = rg.firstReleaseDate,
                        genres = genres,
                        trackList = tracks,
                        posterUrl = "https://coverartarchive.org/release-group/${rg.id}/front-500"
                    )
                }
                MediaCategory.BOOK -> {
                    val apiKey = BuildConfig.GOOGLE_BOOKS_API_KEY.takeIf { it.isNotBlank() }
                    val volume = googleBooksApi.getVolumeDetails(externalId, apiKey)
                    volume.toSearchResult()
                }
                MediaCategory.VIDEO_GAME -> {
                    val proxyUrl = resolveIgdbProxyUrl()
                    if (proxyUrl.isBlank()) {
                        return@runCatching existing ?: throw IllegalStateException(
                            "IGDB proxy URL is not configured."
                        )
                    }
                    igdbProxyApi.getGameDetails("$proxyUrl/games/$externalId").toSearchResult()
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
                "TMDB API key is missing. Add TMDB_API_KEY in local.properties or Settings."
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
                "TMDB API key is missing. Add TMDB_API_KEY in local.properties or Settings."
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

    private suspend fun searchMusicAlbums(query: String): List<ExternalSearchResult> {
        return musicBrainzApi.searchReleaseGroups(query).releaseGroups.map { rg ->
            val artist = rg.artistCredit.joinToString(", ") {
                it.name ?: it.artist?.name.orEmpty()
            }.ifBlank { null }
            ExternalSearchResult(
                externalSource = ExternalSource.MUSICBRAINZ,
                externalId = rg.id,
                category = MediaCategory.MUSIC_ALBUM,
                title = rg.title,
                subtitleOrCreator = artist,
                releaseYear = rg.firstReleaseDate?.take(4)?.toIntOrNull(),
                releaseDate = rg.firstReleaseDate,
                genres = rg.tags.take(4).map { it.name },
                posterUrl = "https://coverartarchive.org/release-group/${rg.id}/front-500"
            )
        }
    }

    private suspend fun searchBooks(query: String): List<ExternalSearchResult> {
        val apiKey = BuildConfig.GOOGLE_BOOKS_API_KEY.takeIf { it.isNotBlank() }
        return googleBooksApi.searchVolumes(query = query, apiKey = apiKey).items.map {
            it.toSearchResult()
        }
    }

    private suspend fun searchGames(query: String): List<ExternalSearchResult> {
        val proxyUrl = resolveIgdbProxyUrl()
        if (proxyUrl.isBlank()) {
            throw IllegalStateException(
                "IGDB proxy URL is not configured. Set IGDB_PROXY_BASE_URL in local.properties or Settings to keep Twitch credentials off-device."
            )
        }
        return igdbProxyApi.searchGames("$proxyUrl/games/search", query).map {
            it.toSearchResult()
        }
    }

    private fun GoogleBookVolumeDto.toSearchResult(): ExternalSearchResult {
        val info = volumeInfo
        val rawCover = info.imageLinks?.large
            ?: info.imageLinks?.medium
            ?: info.imageLinks?.thumbnail
            ?: info.imageLinks?.smallThumbnail
        val httpsCover = rawCover?.replace("http://", "https://")
        val isbn = info.industryIdentifiers
            .firstOrNull { it.type == "ISBN_13" }?.identifier
            ?: info.industryIdentifiers.firstOrNull()?.identifier

        return ExternalSearchResult(
            externalSource = ExternalSource.GOOGLE_BOOKS,
            externalId = id,
            category = MediaCategory.BOOK,
            title = info.title,
            subtitleOrCreator = info.authors.joinToString(", ").ifBlank { null },
            releaseYear = info.publishedDate?.take(4)?.toIntOrNull(),
            releaseDate = info.publishedDate,
            description = info.description?.replace(Regex("<[^>]*>"), ""),
            genres = info.categories,
            pageCount = info.pageCount,
            isbn = isbn,
            posterUrl = httpsCover
        )
    }

    private fun IgdbGameDto.toSearchResult(): ExternalSearchResult {
        val year = firstReleaseDateEpochSeconds?.let { sec ->
            Instant.ofEpochSecond(sec).atZone(ZoneOffset.UTC).year
        }
        val coverUrl = cover?.imageId?.let { id ->
            "https://images.igdb.com/igdb/image/upload/t_cover_big/$id.jpg"
        } ?: cover?.url?.let { url ->
            if (url.startsWith("//")) "https:$url" else url
        }
        val developer = involvedCompanies.firstOrNull { it.developer }?.company?.name
        return ExternalSearchResult(
            externalSource = ExternalSource.IGDB,
            externalId = id.toString(),
            category = MediaCategory.VIDEO_GAME,
            title = name,
            subtitleOrCreator = developer,
            releaseYear = year,
            description = summary,
            genres = genres.map { it.name },
            platforms = platforms.map { it.name },
            posterUrl = coverUrl
        )
    }
}
