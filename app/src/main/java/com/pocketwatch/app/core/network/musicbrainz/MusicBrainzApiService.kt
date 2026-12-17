package com.pocketwatch.app.core.network.musicbrainz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface MusicBrainzApiService {

    @GET("release-group/")
    suspend fun searchReleaseGroups(
        @Query("query") query: String,
        @Query("limit") limit: Int = 20,
        @Query("fmt") fmt: String = "json"
    ): MbReleaseGroupSearchResponse

    @GET("release-group/{mbid}")
    suspend fun getReleaseGroupDetails(
        @Path("mbid") mbid: String,
        @Query("inc") inc: String = "artists+releases+genres+tags",
        @Query("fmt") fmt: String = "json"
    ): MbReleaseGroupDetailResponse

    @GET("release/{releaseId}")
    suspend fun getReleaseTracks(
        @Path("releaseId") releaseId: String,
        @Query("inc") inc: String = "recordings",
        @Query("fmt") fmt: String = "json"
    ): MbReleaseDetailResponse
}

@Serializable
data class MbReleaseGroupSearchResponse(
    @SerialName("release-groups") val releaseGroups: List<MbReleaseGroupDto> = emptyList()
)

@Serializable
data class MbReleaseGroupDto(
    val id: String,
    val title: String,
    @SerialName("primary-type") val primaryType: String? = null,
    @SerialName("first-release-date") val firstReleaseDate: String? = null,
    @SerialName("artist-credit") val artistCredit: List<MbArtistCreditDto> = emptyList(),
    val tags: List<MbTagDto> = emptyList()
)

@Serializable
data class MbReleaseGroupDetailResponse(
    val id: String,
    val title: String,
    @SerialName("first-release-date") val firstReleaseDate: String? = null,
    @SerialName("artist-credit") val artistCredit: List<MbArtistCreditDto> = emptyList(),
    val releases: List<MbReleaseSummaryDto> = emptyList(),
    val genres: List<MbTagDto> = emptyList(),
    val tags: List<MbTagDto> = emptyList()
)

@Serializable
data class MbReleaseSummaryDto(
    val id: String,
    val title: String? = null,
    val date: String? = null
)

@Serializable
data class MbReleaseDetailResponse(
    val id: String,
    val title: String? = null,
    val media: List<MbMediumDto> = emptyList()
)

@Serializable
data class MbMediumDto(
    val tracks: List<MbTrackDto> = emptyList()
)

@Serializable
data class MbTrackDto(
    val title: String,
    val length: Long? = null
)

@Serializable
data class MbArtistCreditDto(
    val name: String? = null,
    val artist: MbArtistDto? = null
)

@Serializable
data class MbArtistDto(
    val id: String,
    val name: String
)

@Serializable
data class MbTagDto(
    val name: String,
    val count: Int? = null
)
