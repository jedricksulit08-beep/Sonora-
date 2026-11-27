package com.example.data.remote

import com.example.data.model.SonoraTrack
import com.example.data.model.TrackSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AudiusTrackListResponse(
    val data: List<AudiusTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AudiusTrackDto(
    val id: String = "",
    val title: String = "",
    val genre: String? = null,
    val mood: String? = null,
    val duration: Long = 0L,
    val description: String? = null,
    val user: AudiusUserDto? = null,
    val artwork: AudiusArtworkDto? = null,
    @Json(name = "is_streamable") val isStreamable: Boolean? = true
) {
    fun toDomain(): SonoraTrack? {
        if (id.isBlank() || title.isBlank() || isStreamable == false) return null
        val safeGenre = genre?.takeIf { it.isNotBlank() } ?: mood?.takeIf { it.isNotBlank() } ?: "Music"
        val art = artwork?.medium ?: artwork?.large ?: artwork?.small ?: ""
        return SonoraTrack(
            id = "audius_$id",
            title = title,
            artist = user?.name?.takeIf { it.isNotBlank() } ?: "Independent Artist",
            album = mood?.takeIf { it.isNotBlank() } ?: "Sonora Stream",
            genre = safeGenre,
            durationMs = (duration * 1000L).coerceAtLeast(30_000L),
            artworkUrl = art,
            audioUrl = "https://api.audius.co/v1/tracks/$id/stream?app_name=Sonora",
            sourceType = TrackSource.AUDIUS,
            lyrics = description.orEmpty(),
            offlineReady = false,
            featured = false
        )
    }
}

@JsonClass(generateAdapter = true)
data class AudiusUserDto(
    val name: String? = null,
    val handle: String? = null
)

@JsonClass(generateAdapter = true)
data class AudiusArtworkDto(
    @Json(name = "150x150") val small: String? = null,
    @Json(name = "480x480") val medium: String? = null,
    @Json(name = "1000x1000") val large: String? = null
)

interface AudiusApiService {
    @GET("v1/tracks/trending")
    suspend fun getTrendingTracks(
        @Query("app_name") appName: String = "Sonora",
        @Query("time") time: String = "week",
        @Query("genre") genre: String? = null,
        @Query("limit") limit: Int = 25
    ): AudiusTrackListResponse

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("app_name") appName: String = "Sonora",
        @Query("limit") limit: Int = 30
    ): AudiusTrackListResponse

    companion object {
        fun create(client: OkHttpClient = defaultOkHttpClient()): AudiusApiService {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl("https://api.audius.co/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(AudiusApiService::class.java)
        }

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
