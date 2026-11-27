package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.SonoraOwnerUpdate
import com.example.data.model.SonoraPlaylist
import com.example.data.model.SonoraSearchHistoryItem
import com.example.data.model.SonoraTrack
import com.example.data.model.TrackSource

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val remoteAudioUrl: String,
    val localFilePath: String,
    val sourceType: String,
    val lyrics: String,
    val downloadedAt: Long
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        audioUrl = remoteAudioUrl,
        sourceType = TrackSource.fromWire(sourceType),
        lyrics = lyrics,
        offlineReady = true,
        localFilePath = localFilePath
    )
}

@Entity(tableName = "local_playlists")
data class LocalPlaylistEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val description: String,
    val coverKey: String,
    val trackCount: Int,
    val updatedAtMillis: Long
) {
    fun toDomain(): SonoraPlaylist = SonoraPlaylist(
        id = id,
        name = name,
        description = description,
        coverKey = coverKey,
        trackCount = trackCount,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "local_playlist_tracks", primaryKeys = ["playlistId", "trackId"])
data class LocalPlaylistTrackEntity(
    val playlistId: String,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val audioUrl: String,
    val sourceType: String,
    val addedAtMillis: Long
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        audioUrl = audioUrl,
        sourceType = TrackSource.fromWire(sourceType),
        offlineReady = TrackSource.fromWire(sourceType) == TrackSource.BUNDLED
    )
}

@Entity(tableName = "local_liked_tracks")
data class LocalLikedTrackEntity(
    @PrimaryKey val trackId: String,
    val ownerUid: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val audioUrl: String,
    val sourceType: String,
    val likedAtMillis: Long
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        audioUrl = audioUrl,
        sourceType = TrackSource.fromWire(sourceType),
        offlineReady = TrackSource.fromWire(sourceType) == TrackSource.BUNDLED
    )
}

@Entity(tableName = "local_search_history")
data class LocalSearchHistoryEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val query: String,
    val searchedAtMillis: Long
) {
    fun toDomain(): SonoraSearchHistoryItem = SonoraSearchHistoryItem(
        id = id,
        query = query,
        searchedAtMillis = searchedAtMillis
    )
}

@Entity(tableName = "cached_catalog_tracks")
data class CachedCatalogTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val audioUrl: String,
    val sourceType: String,
    val lyrics: String,
    val featured: Boolean,
    val updatedAtMillis: Long
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        audioUrl = audioUrl,
        sourceType = TrackSource.fromWire(sourceType),
        lyrics = lyrics,
        featured = featured,
        offlineReady = TrackSource.fromWire(sourceType) == TrackSource.BUNDLED
    )
}

@Entity(tableName = "cached_owner_updates")
data class CachedOwnerUpdateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String,
    val versionTag: String,
    val category: String,
    val pinned: Boolean,
    val visibility: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): SonoraOwnerUpdate = SonoraOwnerUpdate(
        id = id,
        title = title,
        message = message,
        versionTag = versionTag,
        category = category,
        pinned = pinned,
        visibility = visibility,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "recent_played_tracks")
data class RecentPlayedTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val audioUrl: String,
    val sourceType: String,
    val playedAtMillis: Long
) {
    fun toDomain(): SonoraTrack = SonoraTrack(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        audioUrl = audioUrl,
        sourceType = TrackSource.fromWire(sourceType),
        offlineReady = TrackSource.fromWire(sourceType) == TrackSource.BUNDLED
    )
}
