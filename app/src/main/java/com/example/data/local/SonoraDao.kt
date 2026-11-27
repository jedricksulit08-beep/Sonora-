package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SonoraDao {

    @Query("SELECT * FROM downloaded_tracks ORDER BY downloadedAt DESC")
    fun observeDownloadedTracks(): Flow<List<DownloadedTrackEntity>>

    @Query("SELECT * FROM downloaded_tracks WHERE trackId = :trackId LIMIT 1")
    suspend fun getDownloadedTrack(trackId: String): DownloadedTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedTrack(entity: DownloadedTrackEntity)

    @Query("DELETE FROM downloaded_tracks WHERE trackId = :trackId")
    suspend fun deleteDownloadedTrack(trackId: String)

    @Query("SELECT * FROM local_playlists WHERE ownerUid = :ownerUid ORDER BY updatedAtMillis DESC")
    fun observePlaylists(ownerUid: String): Flow<List<LocalPlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylists(playlists: List<LocalPlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: LocalPlaylistEntity)

    @Query("DELETE FROM local_playlists WHERE ownerUid = :ownerUid AND id NOT IN (:activeIds)")
    suspend fun deletePlaylistsNotIn(ownerUid: String, activeIds: List<String>)

    @Query("DELETE FROM local_playlists WHERE ownerUid = :ownerUid")
    suspend fun deleteAllPlaylistsForOwner(ownerUid: String)

    @Query("DELETE FROM local_playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: String)

    @Query("SELECT * FROM local_playlist_tracks WHERE playlistId = :playlistId ORDER BY addedAtMillis DESC")
    fun observePlaylistTracks(playlistId: String): Flow<List<LocalPlaylistTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTracks(entries: List<LocalPlaylistTrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTrack(entry: LocalPlaylistTrackEntity)

    @Query("DELETE FROM local_playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deleteAllTracksInPlaylist(playlistId: String)

    @Query("DELETE FROM local_playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deletePlaylistTrack(playlistId: String, trackId: String)

    @Query("SELECT * FROM local_liked_tracks WHERE ownerUid = :ownerUid ORDER BY likedAtMillis DESC")
    fun observeLikedTracks(ownerUid: String): Flow<List<LocalLikedTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLikedTracks(tracks: List<LocalLikedTrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLikedTrack(track: LocalLikedTrackEntity)

    @Query("DELETE FROM local_liked_tracks WHERE ownerUid = :ownerUid")
    suspend fun deleteAllLikedForOwner(ownerUid: String)

    @Query("DELETE FROM local_liked_tracks WHERE ownerUid = :ownerUid AND trackId = :trackId")
    suspend fun deleteLikedTrack(ownerUid: String, trackId: String)

    @Query("SELECT * FROM local_search_history WHERE ownerUid = :ownerUid ORDER BY searchedAtMillis DESC LIMIT 20")
    fun observeSearchHistory(ownerUid: String): Flow<List<LocalSearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchHistory(entries: List<LocalSearchHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: LocalSearchHistoryEntity)

    @Query("DELETE FROM local_search_history WHERE id = :id")
    suspend fun deleteSearchHistoryById(id: String)

    @Query("DELETE FROM local_search_history WHERE ownerUid = :ownerUid")
    suspend fun clearSearchHistory(ownerUid: String)

    @Query("SELECT * FROM cached_catalog_tracks ORDER BY updatedAtMillis DESC")
    fun observeCachedCatalogTracks(): Flow<List<CachedCatalogTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogTracks(tracks: List<CachedCatalogTrackEntity>)

    @Query("DELETE FROM cached_catalog_tracks WHERE sourceType = 'owner'")
    suspend fun clearOwnerCatalogTracks()

    @Query("SELECT * FROM cached_owner_updates ORDER BY pinned DESC, updatedAtMillis DESC")
    fun observeCachedOwnerUpdates(): Flow<List<CachedOwnerUpdateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwnerUpdates(updates: List<CachedOwnerUpdateEntity>)

    @Query("DELETE FROM cached_owner_updates")
    suspend fun clearOwnerUpdates()

    @Query("SELECT * FROM recent_played_tracks ORDER BY playedAtMillis DESC LIMIT 12")
    fun observeRecentPlayed(): Flow<List<RecentPlayedTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentPlayed(track: RecentPlayedTrackEntity)
}
