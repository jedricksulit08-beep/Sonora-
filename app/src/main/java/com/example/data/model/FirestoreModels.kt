package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestorePlaylist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String? = null,
    val coverKey: String = "preset:midnight_lofi",
    val trackCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SonoraPlaylist = SonoraPlaylist(
        id = id,
        name = name,
        description = description.orEmpty(),
        coverKey = coverKey.ifBlank { "preset:midnight_lofi" },
        trackCount = trackCount.toInt(),
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestorePlaylistEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playlistId: String = "",
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val audioUrl: String = "",
    val sourceType: String = "bundled",
    @ServerTimestamp val addedAt: Timestamp? = null
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = trackId.ifBlank { id },
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl.orEmpty(),
        audioUrl = audioUrl,
        sourceType = TrackSource.fromWire(sourceType),
        offlineReady = TrackSource.fromWire(sourceType) == TrackSource.BUNDLED
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreLikedTrack(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val audioUrl: String = "",
    val sourceType: String = "bundled",
    @ServerTimestamp val likedAt: Timestamp? = null
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = trackId.ifBlank { id },
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl.orEmpty(),
        audioUrl = audioUrl,
        sourceType = TrackSource.fromWire(sourceType),
        offlineReady = TrackSource.fromWire(sourceType) == TrackSource.BUNDLED
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSearchHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    @ServerTimestamp val searchedAt: Timestamp? = null
) {
    fun toDomain(): SonoraSearchHistoryItem = SonoraSearchHistoryItem(
        id = id,
        query = query,
        searchedAtMillis = searchedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreCatalogTrack(
    @DocumentId val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val audioUrl: String = "",
    val lyrics: String? = null,
    val featured: Boolean = false,
    val visibility: String = "public",
    val ownerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl.orEmpty(),
        audioUrl = audioUrl,
        sourceType = TrackSource.OWNER,
        lyrics = lyrics.orEmpty(),
        featured = featured,
        visibility = visibility
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreOwnerUpdate(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val versionTag: String = "v1.0",
    val category: String = "release",
    val pinned: Boolean = false,
    val visibility: String = "public",
    val ownerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SonoraOwnerUpdate = SonoraOwnerUpdate(
        id = id,
        title = title,
        message = message,
        versionTag = versionTag,
        category = category,
        pinned = pinned,
        visibility = visibility,
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis()
    )
}

fun SonoraTrack.toFirestoreTrackPayload(
    userId: String,
    extraFields: Map<String, Any?> = emptyMap()
): Map<String, Any> {
    val safeTrackId = id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "track_item" }
    val base = mutableMapOf<String, Any?>(
        "userId" to userId,
        "trackId" to safeTrackId,
        "title" to title.trim().take(140).ifBlank { "Untitled Track" },
        "artist" to artist.trim().take(100).ifBlank { "Unknown Artist" },
        "album" to album.trim().take(120),
        "genre" to genre.trim().take(60).ifBlank { "Music" },
        "durationMs" to durationMs.coerceIn(0L, 7_200_000L),
        "artworkUrl" to artworkUrl.trim().take(600).takeIf { it.isNotEmpty() },
        "audioUrl" to audioUrl.trim().take(800).ifBlank { "raw:sonora_midnight_rain" },
        "sourceType" to sourceType.wireValue
    )
    base.putAll(extraFields)
    @Suppress("UNCHECKED_CAST")
    return base.filterValues { it != null } as Map<String, Any>
}

fun buildPlaylistCreatePayload(
    userId: String,
    name: String,
    description: String,
    coverKey: String
): Map<String, Any> {
    val map = mapOf<String, Any?>(
        "userId" to userId,
        "name" to name.trim().take(60),
        "description" to description.trim().take(200).takeIf { it.isNotEmpty() },
        "coverKey" to coverKey.trim().take(100).ifBlank { "preset:midnight_lofi" },
        "trackCount" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
}
