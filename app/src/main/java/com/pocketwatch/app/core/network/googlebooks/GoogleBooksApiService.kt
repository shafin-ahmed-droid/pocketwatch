package com.pocketwatch.app.core.network.googlebooks

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface GoogleBooksApiService {

    @GET("volumes")
    suspend fun searchVolumes(
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 20,
        @Query("key") apiKey: String? = null
    ): GoogleBooksSearchResponse

    @GET("volumes/{volumeId}")
    suspend fun getVolumeDetails(
        @Path("volumeId") volumeId: String,
        @Query("key") apiKey: String? = null
    ): GoogleBookVolumeDto
}

@Serializable
data class GoogleBooksSearchResponse(
    val items: List<GoogleBookVolumeDto> = emptyList()
)

@Serializable
data class GoogleBookVolumeDto(
    val id: String,
    val volumeInfo: GoogleBookVolumeInfoDto = GoogleBookVolumeInfoDto()
)

@Serializable
data class GoogleBookVolumeInfoDto(
    val title: String = "",
    val authors: List<String> = emptyList(),
    val publishedDate: String? = null,
    val description: String? = null,
    val pageCount: Int? = null,
    val categories: List<String> = emptyList(),
    val imageLinks: GoogleBookImageLinksDto? = null,
    val industryIdentifiers: List<GoogleBookIdentifierDto> = emptyList()
)

@Serializable
data class GoogleBookImageLinksDto(
    val smallThumbnail: String? = null,
    val thumbnail: String? = null,
    val medium: String? = null,
    val large: String? = null
)

@Serializable
data class GoogleBookIdentifierDto(
    val type: String,
    val identifier: String
)
