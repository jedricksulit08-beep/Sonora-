package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.BundledCatalog
import com.example.data.local.CachedCatalogTrackEntity
import com.example.data.local.CachedOwnerUpdateEntity
import com.example.data.local.LocalLikedTrackEntity
import com.example.data.local.LocalPlaylistEntity
import com.example.data.local.LocalPlaylistTrackEntity
import com.example.data.local.LocalSearchHistoryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RecentPlayedTrackEntity
import com.example.data.local.SonoraDao
import com.example.data.model.EqualizerPreset
import com.example.data.model.SonoraOwnerUpdate
import com.example.data.model.SonoraPlaylist
import com.example.data.model.SonoraSearchHistoryItem
import com.example.data.model.SonoraTrack
import com.example.data.model.TrackSource
import com.example.data.offline.OfflineDownloadManager
import com.example.data.remote.AudiusApiService
import com.example.player.PlayerUiState
import com.example.player.SonoraPlayerController
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SyncState<out T> {
    data object Loading : SyncState<Nothing>
    data class Ready<T>(val data: T) : SyncState<T>
    data class Error<T>(val message: String, val cached: T? = null) : SyncState<T>
}

data class SearchUiState(
    val query: String = "",
    val selectedFilter: String = "All",
    val isSearching: Boolean = false,
    val results: List<SonoraTrack> = emptyList(),
    val errorMessage: String? = null
)

class SonoraViewModel(
    private val currentUserId: String?,
    val userDisplayName: String,
    val userEmail: String?,
    val userPhotoUrl: String?,
    val isOwnerAdmin: Boolean,
    private val firestoreRepo: FirestoreRepository?,
    private val dao: SonoraDao,
    private val audiusApi: AudiusApiService,
    private val downloadManager: OfflineDownloadManager,
    private val preferencesRepo: PreferencesRepository,
    private val playerController: SonoraPlayerController
) : ViewModel() {

    private val effectiveLocalOwnerId: String = currentUserId ?: "local_offline"

    val playerState: StateFlow<PlayerUiState> = playerController.state

    val offlineModeEnabled: StateFlow<Boolean> = preferencesRepo.offlineModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val equalizerPreset: StateFlow<EqualizerPreset> = preferencesRepo.equalizerPresetFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), EqualizerPreset.WARM_STUDIO)

    val highQualityStream: StateFlow<Boolean> = preferencesRepo.highQualityStreamFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val downloadedTracks: StateFlow<List<SonoraTrack>> = dao.observeDownloadedTracks()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentPlayedTracks: StateFlow<List<SonoraTrack>> = combine(
        dao.observeRecentPlayed().map { list -> list.map { it.toDomain() } },
        downloadedTracks
    ) { recent, downloads ->
        val dlMap = downloads.associateBy { it.id }
        recent.map { track ->
            val dl = dlMap[track.id]
            if (dl != null) track.copy(offlineReady = true, localFilePath = dl.localFilePath)
            else track
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _trendingTracks = MutableStateFlow<List<SonoraTrack>>(emptyList())
    private val _isLoadingTrending = MutableStateFlow(false)
    val isLoadingTrending: StateFlow<Boolean> = _isLoadingTrending.asStateFlow()

    val bundledTracks: List<SonoraTrack> = BundledCatalog.bundledTracks

    val catalogTracks: StateFlow<List<SonoraTrack>> = run {
        val remoteFlow = if (firestoreRepo != null && currentUserId != null) {
            val stream = if (isOwnerAdmin) {
                firestoreRepo.observeAllCatalogTracksForAdmin()
            } else {
                firestoreRepo.observePublicCatalogTracks()
            }
            stream.map { list -> list.map { it.toDomain() } }
                .onEach { tracks ->
                    dao.clearOwnerCatalogTracks()
                    dao.upsertCatalogTracks(
                        tracks.map { t ->
                            CachedCatalogTrackEntity(
                                trackId = t.id,
                                title = t.title,
                                artist = t.artist,
                                album = t.album,
                                genre = t.genre,
                                durationMs = t.durationMs,
                                artworkUrl = t.artworkUrl,
                                audioUrl = t.audioUrl,
                                sourceType = t.sourceType.wireValue,
                                lyrics = t.lyrics,
                                featured = t.featured,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Falling back to cached catalog tracks", firestoreError ?: error)
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }

        combine(
            remoteFlow,
            dao.observeCachedCatalogTracks().map { list -> list.map { it.toDomain() } },
            downloadedTracks
        ) { remote, cached, downloads ->
            val base = if (remote.isNotEmpty()) remote else cached
            val dlMap = downloads.associateBy { it.id }
            base.map { t ->
                val dl = dlMap[t.id]
                if (dl != null) t.copy(offlineReady = true, localFilePath = dl.localFilePath) else t
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val trendingTracks: StateFlow<List<SonoraTrack>> = combine(
        _trendingTracks,
        downloadedTracks
    ) { trending, downloads ->
        val dlMap = downloads.associateBy { it.id }
        trending.map { t ->
            val dl = dlMap[t.id]
            if (dl != null) t.copy(offlineReady = true, localFilePath = dl.localFilePath) else t
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allOfflineTracks: StateFlow<List<SonoraTrack>> = downloadedTracks
        .map { downloads ->
            val map = LinkedHashMap<String, SonoraTrack>()
            BundledCatalog.bundledTracks.forEach { map[it.id] = it }
            downloads.forEach { map[it.id] = it }
            map.values.toList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), BundledCatalog.bundledTracks)

    val ownerUpdates: StateFlow<List<SonoraOwnerUpdate>> = run {
        val remoteFlow = if (firestoreRepo != null && currentUserId != null) {
            val stream = if (isOwnerAdmin) {
                firestoreRepo.observeAllOwnerUpdatesForAdmin()
            } else {
                firestoreRepo.observePublicOwnerUpdates()
            }
            stream.map { list ->
                list.map { it.toDomain() }
                    .sortedWith(compareByDescending<SonoraOwnerUpdate> { it.pinned }.thenByDescending { it.updatedAtMillis })
            }.onEach { updates ->
                dao.clearOwnerUpdates()
                dao.upsertOwnerUpdates(
                    updates.map { u ->
                        CachedOwnerUpdateEntity(
                            id = u.id,
                            title = u.title,
                            message = u.message,
                            versionTag = u.versionTag,
                            category = u.category,
                            pinned = u.pinned,
                            visibility = u.visibility,
                            updatedAtMillis = u.updatedAtMillis
                        )
                    }
                )
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Falling back to cached owner updates", firestoreError ?: error)
                emit(emptyList())
            }
        } else {
            flowOf(emptyList())
        }

        combine(
            remoteFlow,
            dao.observeCachedOwnerUpdates().map { list -> list.map { it.toDomain() } }
        ) { remote, cached ->
            if (remote.isNotEmpty()) remote else cached
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val playlists: StateFlow<List<SonoraPlaylist>> = run {
        val remoteFlow = if (firestoreRepo != null && currentUserId != null) {
            firestoreRepo.observePlaylists(currentUserId)
                .map { list -> list.map { it.toDomain() }.sortedByDescending { it.updatedAtMillis } }
                .onEach { pls ->
                    dao.deleteAllPlaylistsForOwner(effectiveLocalOwnerId)
                    dao.upsertPlaylists(
                        pls.map { p ->
                            LocalPlaylistEntity(
                                id = p.id,
                                ownerUid = effectiveLocalOwnerId,
                                name = p.name,
                                description = p.description,
                                coverKey = p.coverKey,
                                trackCount = p.trackCount,
                                updatedAtMillis = p.updatedAtMillis
                            )
                        }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Using cached playlists", firestoreError ?: error)
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }

        combine(
            remoteFlow,
            dao.observePlaylists(effectiveLocalOwnerId).map { list -> list.map { it.toDomain() } }
        ) { remote, local ->
            if (firestoreRepo != null && remote.isNotEmpty()) remote else local
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val likedTracks: StateFlow<List<SonoraTrack>> = run {
        val remoteFlow = if (firestoreRepo != null && currentUserId != null) {
            firestoreRepo.observeLikedTracks(currentUserId)
                .map { list -> list.map { it.toDomain() } }
                .onEach { liked ->
                    dao.deleteAllLikedForOwner(effectiveLocalOwnerId)
                    dao.upsertLikedTracks(
                        liked.map { t ->
                            LocalLikedTrackEntity(
                                trackId = t.id,
                                ownerUid = effectiveLocalOwnerId,
                                title = t.title,
                                artist = t.artist,
                                album = t.album,
                                genre = t.genre,
                                durationMs = t.durationMs,
                                artworkUrl = t.artworkUrl,
                                audioUrl = t.audioUrl,
                                sourceType = t.sourceType.wireValue,
                                likedAtMillis = System.currentTimeMillis()
                            )
                        }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Using cached liked tracks", firestoreError ?: error)
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }

        combine(
            remoteFlow,
            dao.observeLikedTracks(effectiveLocalOwnerId).map { list -> list.map { it.toDomain() } },
            downloadedTracks
        ) { remote, local, downloads ->
            val base = if (firestoreRepo != null && remote.isNotEmpty()) remote else local
            val dlMap = downloads.associateBy { it.id }
            base.map { t ->
                val dl = dlMap[t.id]
                if (dl != null) t.copy(offlineReady = true, localFilePath = dl.localFilePath) else t
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val searchHistory: StateFlow<List<SonoraSearchHistoryItem>> = run {
        val remoteFlow = if (firestoreRepo != null && currentUserId != null) {
            firestoreRepo.observeSearchHistory(currentUserId)
                .map { list -> list.map { it.toDomain() }.sortedByDescending { it.searchedAtMillis } }
                .onEach { history ->
                    dao.clearSearchHistory(effectiveLocalOwnerId)
                    dao.upsertSearchHistory(
                        history.map { h ->
                            LocalSearchHistoryEntity(
                                id = h.id,
                                ownerUid = effectiveLocalOwnerId,
                                query = h.query,
                                searchedAtMillis = h.searchedAtMillis
                            )
                        }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Using local search history", firestoreError ?: error)
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }

        combine(
            remoteFlow,
            dao.observeSearchHistory(effectiveLocalOwnerId).map { list -> list.map { it.toDomain() } }
        ) { remote, local ->
            if (firestoreRepo != null && remote.isNotEmpty()) remote else local
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    private val _selectedPlaylistId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedPlaylistTracks: StateFlow<List<SonoraTrack>> = _selectedPlaylistId
        .flatMapLatest { playlistId ->
            if (playlistId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                val remoteFlow = if (firestoreRepo != null && currentUserId != null) {
                    firestoreRepo.observePlaylistEntries(currentUserId, playlistId)
                        .map { list -> list.map { it.toDomain() } }
                        .onEach { tracks ->
                            dao.deleteAllTracksInPlaylist(playlistId)
                            dao.upsertPlaylistTracks(
                                tracks.map { t ->
                                    LocalPlaylistTrackEntity(
                                        playlistId = playlistId,
                                        trackId = t.id,
                                        title = t.title,
                                        artist = t.artist,
                                        album = t.album,
                                        genre = t.genre,
                                        durationMs = t.durationMs,
                                        artworkUrl = t.artworkUrl,
                                        audioUrl = t.audioUrl,
                                        sourceType = t.sourceType.wireValue,
                                        addedAtMillis = System.currentTimeMillis()
                                    )
                                }
                            )
                        }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            emit(emptyList())
                        }
                } else {
                    flowOf(emptyList())
                }

                combine(
                    remoteFlow,
                    dao.observePlaylistTracks(playlistId).map { list -> list.map { it.toDomain() } },
                    downloadedTracks
                ) { remote, local, downloads ->
                    val base = if (firestoreRepo != null && remote.isNotEmpty()) remote else local
                    val dlMap = downloads.associateBy { it.id }
                    base.map { t ->
                        val dl = dlMap[t.id]
                        if (dl != null) t.copy(offlineReady = true, localFilePath = dl.localFilePath) else t
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _downloadingTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingTrackIds: StateFlow<Set<String>> = _downloadingTrackIds.asStateFlow()

    private val _offlineStorageBytes = MutableStateFlow(0L)
    val offlineStorageBytes: StateFlow<Long> = _offlineStorageBytes.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshTrendingTracks()
        refreshStorageBytes()
    }

    fun refreshStorageBytes() {
        viewModelScope.launch {
            _offlineStorageBytes.value = downloadManager.totalOfflineStorageBytes()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun refreshTrendingTracks(genre: String? = null) {
        if (offlineModeEnabled.value) return
        viewModelScope.launch {
            _isLoadingTrending.value = true
            try {
                val response = audiusApi.getTrendingTracks(genre = genre, limit = 25)
                val mapped = response.data.mapNotNull { it.toDomain() }
                if (mapped.isNotEmpty()) {
                    _trendingTracks.value = mapped
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Audius trending unavailable (offline or network): ${e.message}")
            } finally {
                _isLoadingTrending.value = false
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query, errorMessage = null) }
        performSearch(query, saveToHistory = false)
    }

    fun submitSearchQuery(query: String) {
        val trimmed = query.trim()
        _searchState.update { it.copy(query = trimmed, errorMessage = null) }
        if (trimmed.isNotEmpty()) {
            saveSearchHistoryEntry(trimmed)
        }
        performSearch(trimmed, saveToHistory = true)
    }

    fun updateSearchFilter(filter: String) {
        _searchState.update { it.copy(selectedFilter = filter) }
        performSearch(_searchState.value.query, saveToHistory = false)
    }

    private fun performSearch(rawQuery: String, saveToHistory: Boolean) {
        val query = rawQuery.trim()
        val filter = _searchState.value.selectedFilter
        if (query.isEmpty()) {
            _searchState.update { it.copy(isSearching = false, results = emptyList(), errorMessage = null) }
            return
        }

        viewModelScope.launch {
            _searchState.update { it.copy(isSearching = true, errorMessage = null) }

            val localPool = (BundledCatalog.bundledTracks + catalogTracks.value + downloadedTracks.value + _trendingTracks.value)
                .distinctBy { it.id }

            val localMatches = localPool.filter { track ->
                track.title.contains(query, ignoreCase = true) ||
                    track.artist.contains(query, ignoreCase = true) ||
                    track.album.contains(query, ignoreCase = true) ||
                    track.genre.contains(query, ignoreCase = true)
            }

            if (offlineModeEnabled.value || filter == "Offline Ready") {
                val offlineFiltered = localMatches.filter { playerController.isPlayableOffline(it) }
                _searchState.update {
                    it.copy(isSearching = false, results = offlineFiltered)
                }
                return@launch
            }

            val combined = LinkedHashMap<String, SonoraTrack>()
            localMatches.forEach { combined[it.id] = it }

            try {
                val remote = audiusApi.searchTracks(query = query, limit = 25)
                remote.data.mapNotNull { it.toDomain() }.forEach { track ->
                    if (!combined.containsKey(track.id)) {
                        combined[track.id] = track
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (combined.isEmpty()) {
                    _searchState.update {
                        it.copy(
                            isSearching = false,
                            results = emptyList(),
                            errorMessage = "Offline or unable to reach catalog right now."
                        )
                    }
                    return@launch
                }
            }

            val dlMap = downloadedTracks.value.associateBy { it.id }
            val finalResults = combined.values.map { t ->
                val dl = dlMap[t.id]
                if (dl != null) t.copy(offlineReady = true, localFilePath = dl.localFilePath) else t
            }.let { list ->
                when (filter) {
                    "Artists" -> list.sortedBy { it.artist }
                    "Full Songs" -> list.filter { it.durationMs >= 60_000L }
                    else -> list
                }
            }

            _searchState.update {
                it.copy(isSearching = false, results = finalResults)
            }
        }
    }

    private fun saveSearchHistoryEntry(query: String) {
        viewModelScope.launch {
            val safeId = "q_${query.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(100)}"
            dao.insertSearchHistory(
                LocalSearchHistoryEntity(
                    id = safeId,
                    ownerUid = effectiveLocalOwnerId,
                    query = query.take(100),
                    searchedAtMillis = System.currentTimeMillis()
                )
            )
            if (firestoreRepo != null && currentUserId != null) {
                firestoreRepo.saveSearchHistory(currentUserId, query)
            }
        }
    }

    fun deleteSearchHistoryItem(historyId: String) {
        viewModelScope.launch {
            dao.deleteSearchHistoryById(historyId)
            if (firestoreRepo != null && currentUserId != null) {
                firestoreRepo.deleteSearchHistory(currentUserId, historyId)
            }
        }
    }

    fun clearAllSearchHistory() {
        viewModelScope.launch {
            dao.clearSearchHistory(effectiveLocalOwnerId)
            if (firestoreRepo != null && currentUserId != null) {
                firestoreRepo.clearSearchHistory(currentUserId)
            }
        }
    }

    fun playTrack(track: SonoraTrack, contextList: List<SonoraTrack>) {
        val queue = if (contextList.any { it.id == track.id }) contextList else listOf(track) + contextList
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playerController.playTracks(
            tracks = queue,
            startIndex = index,
            offlineOnly = offlineModeEnabled.value
        )
        recordRecentPlayed(track)
    }

    fun playQueue(tracks: List<SonoraTrack>, shuffleFirst: Boolean = false) {
        if (tracks.isEmpty()) return
        val ordered = if (shuffleFirst) tracks.shuffled() else tracks
        playerController.playTracks(
            tracks = ordered,
            startIndex = 0,
            offlineOnly = offlineModeEnabled.value
        )
        recordRecentPlayed(ordered.first())
    }

    private fun recordRecentPlayed(track: SonoraTrack) {
        viewModelScope.launch {
            dao.upsertRecentPlayed(
                RecentPlayedTrackEntity(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    genre = track.genre,
                    durationMs = track.durationMs,
                    artworkUrl = track.artworkUrl,
                    audioUrl = track.audioUrl,
                    sourceType = track.sourceType.wireValue,
                    playedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun skipNext() = playerController.skipNext()
    fun skipPrevious() = playerController.skipPrevious()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()
    fun setSleepTimer(minutes: Int?) {
        playerController.setSleepTimer(minutes)
        _statusMessage.value = if (minutes == null) "Sleep timer turned off" else "Sleep timer set for $minutes min"
    }

    fun isTrackLiked(trackId: String): Boolean = likedTracks.value.any { it.id == trackId }

    fun toggleLike(track: SonoraTrack) {
        val currentlyLiked = isTrackLiked(track.id)
        viewModelScope.launch {
            if (currentlyLiked) {
                dao.deleteLikedTrack(effectiveLocalOwnerId, track.id)
            } else {
                dao.upsertLikedTrack(
                    LocalLikedTrackEntity(
                        trackId = track.id,
                        ownerUid = effectiveLocalOwnerId,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        genre = track.genre,
                        durationMs = track.durationMs,
                        artworkUrl = track.artworkUrl,
                        audioUrl = track.audioUrl,
                        sourceType = track.sourceType.wireValue,
                        likedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            if (firestoreRepo != null && currentUserId != null) {
                firestoreRepo.toggleLikeTrack(currentUserId, track, currentlyLiked)
            }
            _statusMessage.value = if (currentlyLiked) "Removed from Liked Songs" else "Added to Liked Songs"
        }
    }

    fun selectPlaylist(playlistId: String?) {
        _selectedPlaylistId.value = playlistId
    }

    fun createPlaylist(name: String, description: String, coverKey: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (firestoreRepo != null && currentUserId != null) {
                val res = firestoreRepo.createPlaylist(currentUserId, trimmed, description, coverKey)
                res.onSuccess {
                    _statusMessage.value = "Playlist \"$trimmed\" created"
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to create playlist"
                }
            } else {
                val localId = "pl_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                dao.upsertPlaylist(
                    LocalPlaylistEntity(
                        id = localId,
                        ownerUid = effectiveLocalOwnerId,
                        name = trimmed.take(60),
                        description = description.trim().take(200),
                        coverKey = coverKey,
                        trackCount = 0,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                _statusMessage.value = "Offline playlist \"$trimmed\" created"
            }
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = playlists.value.firstOrNull { it.id == playlistId }
            if (existing != null) {
                dao.upsertPlaylist(
                    LocalPlaylistEntity(
                        id = playlistId,
                        ownerUid = effectiveLocalOwnerId,
                        name = trimmed.take(60),
                        description = description.trim().take(200),
                        coverKey = existing.coverKey,
                        trackCount = existing.trackCount,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            if (firestoreRepo != null && currentUserId != null) {
                firestoreRepo.updatePlaylistDetails(currentUserId, playlistId, trimmed, description)
            }
            _statusMessage.value = "Playlist updated"
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            dao.deleteAllTracksInPlaylist(playlistId)
            dao.deletePlaylistById(playlistId)
            if (firestoreRepo != null && currentUserId != null) {
                firestoreRepo.deletePlaylist(currentUserId, playlistId)
            }
            _statusMessage.value = "Playlist deleted"
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: SonoraTrack) {
        viewModelScope.launch {
            dao.upsertPlaylistTrack(
                LocalPlaylistTrackEntity(
                    playlistId = playlistId,
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    genre = track.genre,
                    durationMs = track.durationMs,
                    artworkUrl = track.artworkUrl,
                    audioUrl = track.audioUrl,
                    sourceType = track.sourceType.wireValue,
                    addedAtMillis = System.currentTimeMillis()
                )
            )
            if (firestoreRepo != null && currentUserId != null) {
                val res = firestoreRepo.addTrackToPlaylist(currentUserId, playlistId, track)
                res.onSuccess {
                    _statusMessage.value = "Added \"${track.title}\" to playlist"
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Unable to add track to playlist"
                }
            } else {
                val existing = playlists.value.firstOrNull { it.id == playlistId }
                if (existing != null) {
                    dao.upsertPlaylist(
                        LocalPlaylistEntity(
                            id = existing.id,
                            ownerUid = effectiveLocalOwnerId,
                            name = existing.name,
                            description = existing.description,
                            coverKey = existing.coverKey,
                            trackCount = existing.trackCount + 1,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
                _statusMessage.value = "Added \"${track.title}\" to offline playlist"
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            dao.deletePlaylistTrack(playlistId, trackId)
            if (firestoreRepo != null && currentUserId != null) {
                firestoreRepo.removeTrackFromPlaylist(currentUserId, playlistId, trackId)
            } else {
                val existing = playlists.value.firstOrNull { it.id == playlistId }
                if (existing != null) {
                    dao.upsertPlaylist(
                        LocalPlaylistEntity(
                            id = existing.id,
                            ownerUid = effectiveLocalOwnerId,
                            name = existing.name,
                            description = existing.description,
                            coverKey = existing.coverKey,
                            trackCount = (existing.trackCount - 1).coerceAtLeast(0),
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
            _statusMessage.value = "Removed from playlist"
        }
    }

    fun downloadTrackForOffline(track: SonoraTrack) {
        if (track.sourceType == TrackSource.BUNDLED) {
            _statusMessage.value = "Already bundled for offline listening"
            return
        }
        if (_downloadingTrackIds.value.contains(track.id)) return
        viewModelScope.launch {
            _downloadingTrackIds.update { it + track.id }
            val result = downloadManager.downloadTrack(track)
            _downloadingTrackIds.update { it - track.id }
            refreshStorageBytes()
            result.onSuccess {
                _statusMessage.value = "Saved \"${track.title}\" for offline playback"
            }.onFailure { err ->
                _statusMessage.value = "Offline download failed: ${err.localizedMessage ?: "Network error"}"
            }
        }
    }

    fun removeOfflineDownload(trackId: String) {
        viewModelScope.launch {
            downloadManager.removeDownloadedTrack(trackId)
            refreshStorageBytes()
            _statusMessage.value = "Removed from offline storage"
        }
    }

    fun downloadPlaylistForOffline(tracks: List<SonoraTrack>) {
        tracks.filter { !playerController.isPlayableOffline(it) }.forEach { track ->
            downloadTrackForOffline(track)
        }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setOfflineMode(enabled)
            _statusMessage.value = if (enabled) "Offline Mode enabled — playing local & downloaded tracks" else "Online streaming restored"
            if (!enabled) refreshTrendingTracks()
        }
    }

    fun setEqualizerPreset(preset: EqualizerPreset) {
        viewModelScope.launch {
            preferencesRepo.setEqualizerPreset(preset)
            _statusMessage.value = "Sound profile: ${preset.label}"
        }
    }

    fun setHighQualityStream(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setHighQualityStream(enabled)
        }
    }

    // --- OWNER ADMIN ACTIONS (strictly guarded by isOwnerAdmin) ---

    fun saveAdminCatalogTrack(
        trackId: String?,
        title: String,
        artist: String,
        album: String,
        genre: String,
        durationSeconds: Long,
        artworkUrl: String,
        audioUrl: String,
        lyrics: String,
        featured: Boolean,
        visibility: String
    ) {
        if (!isOwnerAdmin || firestoreRepo == null) {
            _statusMessage.value = "Owner authorization required"
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.saveCatalogTrack(
                trackId = trackId,
                title = title,
                artist = artist,
                album = album,
                genre = genre,
                durationMs = (durationSeconds.coerceAtLeast(30L) * 1000L),
                artworkUrl = artworkUrl,
                audioUrl = audioUrl,
                lyrics = lyrics,
                featured = featured,
                visibility = visibility
            )
            result.onSuccess {
                _statusMessage.value = if (trackId == null) "Track published to Sonora Catalog" else "Catalog track updated"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save catalog track"
            }
        }
    }

    fun deleteAdminCatalogTrack(trackId: String) {
        if (!isOwnerAdmin || firestoreRepo == null) return
        viewModelScope.launch {
            firestoreRepo.deleteCatalogTrack(trackId).onSuccess {
                _statusMessage.value = "Track removed from Sonora Catalog"
            }
        }
    }

    fun saveAdminOwnerUpdate(
        updateId: String?,
        title: String,
        message: String,
        versionTag: String,
        category: String,
        pinned: Boolean,
        visibility: String
    ) {
        if (!isOwnerAdmin || firestoreRepo == null) {
            _statusMessage.value = "Owner authorization required"
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.saveOwnerUpdate(
                updateId = updateId,
                title = title,
                message = message,
                versionTag = versionTag,
                category = category,
                pinned = pinned,
                visibility = visibility
            )
            result.onSuccess {
                _statusMessage.value = if (updateId == null) "Owner Update published!" else "Owner Update saved!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save update"
            }
        }
    }

    fun deleteAdminOwnerUpdate(updateId: String) {
        if (!isOwnerAdmin || firestoreRepo == null) return
        viewModelScope.launch {
            firestoreRepo.deleteOwnerUpdate(updateId).onSuccess {
                _statusMessage.value = "Owner update deleted"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }

    private companion object {
        const val TAG = "SonoraVM"
    }
}
