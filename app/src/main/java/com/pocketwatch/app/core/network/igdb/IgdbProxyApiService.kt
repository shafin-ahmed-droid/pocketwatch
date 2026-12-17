package com.pocketwatch.app.core.network.igdb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface IgdbProxyApiService {

    @GET
    suspend fun searchGames(
        @Url fullUrl: String,
        @Query("q") query: String
    ): List<IgdbGameDto>

    @GET
    suspend fun getGameDetails(
        @Url fullUrl: String
    ): IgdbGameDto
}

@Serializable
data class IgdbGameDto(
    val id: Long,
    val name: String,
    val summary: String? = null,
    @SerialName("first_release_date") val firstReleaseDateEpochSeconds: Long? = null,
    val cover: IgdbImageDto? = null,
    val genres: List<IgdbNamedDto> = emptyList(),
    val platforms: List<IgdbNamedDto> = emptyList(),
    @SerialName("involved_companies") val involvedCompanies: List<IgdbInvolvedCompanyDto> = emptyList()
)

@Serializable
data class IgdbImageDto(
    @SerialName("image_id") val imageId: String? = null,
    val url: String? = null
)

@Serializable
data class IgdbNamedDto(
    val id: Long? = null,
    val name: String
)

@Serializable
data class IgdbInvolvedCompanyDto(
    val company: IgdbNamedDto? = null,
    val developer: Boolean = false
)
