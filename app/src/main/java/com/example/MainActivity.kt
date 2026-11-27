package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.FirestoreRepository
import com.example.data.firebase.SonoraAuthHelper
import com.example.data.local.PreferencesRepository
import com.example.data.local.SonoraDatabase
import com.example.data.model.SonoraTrack
import com.example.data.offline.OfflineDownloadManager
import com.example.data.remote.AudiusApiService
import com.example.player.SonoraPlayerController
import com.example.ui.components.AddToPlaylistBottomSheet
import com.example.ui.components.CreateOrEditPlaylistDialog
import com.example.ui.player.MiniPlayerBar
import com.example.ui.player.NowPlayingFullScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OwnerAdminScreen
import com.example.ui.screens.ProfileAndUpdatesScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SonoraLoadingScreen
import com.example.ui.theme.SonoraEmerald
import com.example.ui.theme.SonoraEmeraldDeep
import com.example.ui.theme.SonoraObsidian
import com.example.ui.theme.SonoraSurface
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTheme
import com.example.ui.viewmodel.SonoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SonoraTheme {
                SonoraAppRoot()
            }
        }
    }
}

private enum class SonoraTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Library")
}

private sealed interface SonoraSubPage {
    data object None : SonoraSubPage
    data class PlaylistDetail(val playlistId: String) : SonoraSubPage
    data object LikedSongs : SonoraSubPage
    data object OfflineVault : SonoraSubPage
    data object ProfileAndUpdates : SonoraSubPage
    data object OwnerAdmin : SonoraSubPage
}

@Composable
private fun SonoraAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var offlineSanctuaryMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                offlineSanctuaryMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        SonoraAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = { /* Stay ready for AuthScreen */ },
            scope = scope
        )
        delay(1200L)
        showSplash = false
    }

    if (showSplash) {
        SonoraLoadingScreen()
        return
    }

    val user = currentUser
    if (user == null && !offlineSanctuaryMode) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onContinueOffline = { offlineSanctuaryMode = true }
        )
    } else {
        val sessionKey = user?.uid ?: "local_offline"
        key(sessionKey) {
            SonoraMainShell(
                user = user,
                sessionKey = sessionKey,
                onExitOfflineToSignIn = { offlineSanctuaryMode = false },
                onSignOut = {
                    SonoraAuthHelper.signOut(credentialManager, scope) {
                        offlineSanctuaryMode = false
                    }
                }
            )
        }
    }
}

@Composable
private fun SonoraMainShell(
    user: FirebaseUser?,
    sessionKey: String,
    onExitOfflineToSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val viewModel: SonoraViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbRoom = SonoraDatabase.getInstance(app)
                val dao = dbRoom.sonoraDao()
                val firestoreRepo = if (user != null) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    FirestoreRepository(firestore)
                } else {
                    null
                }
                val isAdmin = SonoraAuthHelper.isOwnerAdmin(user)
                val displayName = user?.displayName?.takeIf { it.isNotBlank() }
                    ?: user?.email?.substringBefore("@")
                    ?: "Offline Listener"
                val audiusApi = AudiusApiService.create()
                val downloadManager = OfflineDownloadManager(app, dao)
                val prefs = PreferencesRepository(app)
                val playerController = SonoraPlayerController(app)

                SonoraViewModel(
                    currentUserId = user?.uid,
                    userDisplayName = displayName,
                    userEmail = user?.email,
                    userPhotoUrl = user?.photoUrl?.toString(),
                    isOwnerAdmin = isAdmin,
                    firestoreRepo = firestoreRepo,
                    dao = dao,
                    audiusApi = audiusApi,
                    downloadManager = downloadManager,
                    preferencesRepo = prefs,
                    playerController = playerController
                )
            }
        }
    )

    // Ensure profile exists in Firestore when authenticated
    val context = LocalContext.current
    LaunchedEffect(user?.uid) {
        if (user != null) {
            val databaseId = context.getString(R.string.firestore_database_id)
            FirestoreRepository(FirebaseFirestore.getInstance(databaseId)).ensureUserProfile(user)
        }
    }

    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val offlineModeEnabled by viewModel.offlineModeEnabled.collectAsStateWithLifecycle()
    val equalizerPreset by viewModel.equalizerPreset.collectAsStateWithLifecycle()
    val highQualityStream by viewModel.highQualityStream.collectAsStateWithLifecycle()
    val isLoadingTrending by viewModel.isLoadingTrending.collectAsStateWithLifecycle()
    val catalogTracks by viewModel.catalogTracks.collectAsStateWithLifecycle()
    val trendingTracks by viewModel.trendingTracks.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentPlayedTracks.collectAsStateWithLifecycle()
    val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
    val allOfflineTracks by viewModel.allOfflineTracks.collectAsStateWithLifecycle()
    val ownerUpdates by viewModel.ownerUpdates.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val selectedPlaylistTracks by viewModel.selectedPlaylistTracks.collectAsStateWithLifecycle()
    val downloadingIds by viewModel.downloadingTrackIds.collectAsStateWithLifecycle()
    val offlineStorageBytes by viewModel.offlineStorageBytes.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(SonoraTab.HOME) }
    var subPage by remember { mutableStateOf<SonoraSubPage>(SonoraSubPage.None) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var trackPendingPlaylist by remember { mutableStateOf<SonoraTrack?>(null) }
    var showQuickCreatePlaylist by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(playerState.playbackError) {
        val err = playerState.playbackError
        if (err != null) {
            snackbarHostState.showSnackbar(err)
        }
    }

    if (showQuickCreatePlaylist) {
        CreateOrEditPlaylistDialog(
            onDismiss = { showQuickCreatePlaylist = false },
            onConfirm = { name, desc, cover ->
                showQuickCreatePlaylist = false
                viewModel.createPlaylist(name, desc, cover)
            }
        )
    }

    trackPendingPlaylist?.let { targetTrack ->
        AddToPlaylistBottomSheet(
            track = targetTrack,
            playlists = playlists,
            onDismiss = { trackPendingPlaylist = null },
            onSelectPlaylist = { playlist ->
                viewModel.addTrackToPlaylist(playlist.id, targetTrack)
                trackPendingPlaylist = null
            },
            onCreateNewPlaylistClick = {
                trackPendingPlaylist = null
                showQuickCreatePlaylist = true
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        Scaffold(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            containerColor = SonoraObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.background(SonoraObsidian)) {
                    if (playerState.currentTrack != null) {
                        val currentTrack = playerState.currentTrack!!
                        MiniPlayerBar(
                            playerState = playerState,
                            isLiked = likedIds.contains(currentTrack.id),
                            onExpand = { showNowPlaying = true },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onToggleLike = { viewModel.toggleLike(currentTrack) }
                        )
                    }
                    NavigationBar(
                        containerColor = SonoraSurface,
                        contentColor = SonoraTextPrimary,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        SonoraTab.entries.forEach { tab ->
                            val selected = currentTab == tab && subPage == SonoraSubPage.None
                            val icon = when (tab) {
                                SonoraTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                SonoraTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                                SonoraTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    subPage = SonoraSubPage.None
                                },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SonoraEmerald,
                                    selectedTextColor = SonoraEmerald,
                                    indicatorColor = SonoraEmeraldDeep,
                                    unselectedIconColor = SonoraTextMuted,
                                    unselectedTextColor = SonoraTextMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                val bottomPad = innerPadding.calculateBottomPadding()

                when (val activeSub = subPage) {
                    is SonoraSubPage.PlaylistDetail -> {
                        val playlist = playlists.firstOrNull { it.id == activeSub.playlistId }
                        CollectionDetailScreen(
                            title = playlist?.name ?: "Playlist",
                            subtitle = playlist?.description.orEmpty(),
                            coverKey = playlist?.coverKey ?: "preset:midnight_lofi",
                            tracks = selectedPlaylistTracks,
                            isEditablePlaylist = true,
                            likedIds = likedIds,
                            currentTrackId = playerState.currentTrack?.id,
                            isPlaying = playerState.isPlaying,
                            downloadingTrackIds = downloadingIds,
                            onBack = {
                                viewModel.selectPlaylist(null)
                                subPage = SonoraSubPage.None
                            },
                            onPlayAll = { shuffle -> viewModel.playQueue(selectedPlaylistTracks, shuffle) },
                            onDownloadAllOffline = { viewModel.downloadPlaylistForOffline(selectedPlaylistTracks) },
                            onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onDownloadTrack = { track ->
                                if (track.offlineReady) viewModel.removeOfflineDownload(track.id)
                                else viewModel.downloadTrackForOffline(track)
                            },
                            onAddToPlaylist = { trackPendingPlaylist = it },
                            onRemoveFromPlaylist = { trackId ->
                                viewModel.removeTrackFromPlaylist(activeSub.playlistId, trackId)
                            },
                            onEditPlaylist = { name, desc ->
                                viewModel.renamePlaylist(activeSub.playlistId, name, desc)
                            },
                            onDeletePlaylist = {
                                viewModel.deletePlaylist(activeSub.playlistId)
                                subPage = SonoraSubPage.None
                            },
                            bottomContentPadding = bottomPad
                        )
                    }

                    SonoraSubPage.LikedSongs -> {
                        CollectionDetailScreen(
                            title = "Liked Songs",
                            subtitle = "Your personal favorites synced across devices",
                            coverKey = "preset:midnight_lofi",
                            tracks = likedTracks,
                            isEditablePlaylist = false,
                            likedIds = likedIds,
                            currentTrackId = playerState.currentTrack?.id,
                            isPlaying = playerState.isPlaying,
                            downloadingTrackIds = downloadingIds,
                            onBack = { subPage = SonoraSubPage.None },
                            onPlayAll = { shuffle -> viewModel.playQueue(likedTracks, shuffle) },
                            onDownloadAllOffline = { viewModel.downloadPlaylistForOffline(likedTracks) },
                            onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onDownloadTrack = { track ->
                                if (track.offlineReady) viewModel.removeOfflineDownload(track.id)
                                else viewModel.downloadTrackForOffline(track)
                            },
                            onAddToPlaylist = { trackPendingPlaylist = it },
                            bottomContentPadding = bottomPad
                        )
                    }

                    SonoraSubPage.OfflineVault -> {
                        CollectionDetailScreen(
                            title = "Offline Vault",
                            subtitle = "Full-length songs ready anytime without internet",
                            coverKey = "preset:deep_focus",
                            tracks = allOfflineTracks,
                            isEditablePlaylist = false,
                            likedIds = likedIds,
                            currentTrackId = playerState.currentTrack?.id,
                            isPlaying = playerState.isPlaying,
                            downloadingTrackIds = downloadingIds,
                            onBack = { subPage = SonoraSubPage.None },
                            onPlayAll = { shuffle -> viewModel.playQueue(allOfflineTracks, shuffle) },
                            onDownloadAllOffline = { },
                            onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onDownloadTrack = { track -> viewModel.removeOfflineDownload(track.id) },
                            onAddToPlaylist = { trackPendingPlaylist = it },
                            bottomContentPadding = bottomPad
                        )
                    }

                    SonoraSubPage.ProfileAndUpdates -> {
                        ProfileAndUpdatesScreen(
                            userDisplayName = viewModel.userDisplayName,
                            userEmail = viewModel.userEmail,
                            isSignedIn = user != null,
                            isOwnerAdmin = viewModel.isOwnerAdmin,
                            offlineModeEnabled = offlineModeEnabled,
                            highQualityStream = highQualityStream,
                            equalizerPreset = equalizerPreset,
                            sleepTimerMinutes = playerState.sleepTimerMinutesRemaining,
                            offlineStorageBytes = offlineStorageBytes,
                            downloadedCount = downloadedTracks.size,
                            ownerUpdates = ownerUpdates,
                            onBack = { subPage = SonoraSubPage.None },
                            onToggleOfflineMode = { viewModel.setOfflineMode(it) },
                            onToggleHighQuality = { viewModel.setHighQualityStream(it) },
                            onSelectEqualizer = { viewModel.setEqualizerPreset(it) },
                            onSelectSleepTimer = { viewModel.setSleepTimer(it) },
                            onOpenAdminStudio = {
                                if (viewModel.isOwnerAdmin) {
                                    subPage = SonoraSubPage.OwnerAdmin
                                }
                            },
                            onSignOutOrSignIn = {
                                if (user != null) onSignOut() else onExitOfflineToSignIn()
                            },
                            bottomContentPadding = bottomPad
                        )
                    }

                    SonoraSubPage.OwnerAdmin -> {
                        OwnerAdminScreen(
                            isOwnerAdmin = viewModel.isOwnerAdmin,
                            catalogTracks = catalogTracks,
                            ownerUpdates = ownerUpdates,
                            onBack = { subPage = SonoraSubPage.ProfileAndUpdates },
                            onSaveTrack = { id, title, artist, album, genre, dur, art, audio, lyrics, feat, vis ->
                                viewModel.saveAdminCatalogTrack(
                                    trackId = id,
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    genre = genre,
                                    durationSeconds = dur,
                                    artworkUrl = art,
                                    audioUrl = audio,
                                    lyrics = lyrics,
                                    featured = feat,
                                    visibility = vis
                                )
                            },
                            onDeleteTrack = { viewModel.deleteAdminCatalogTrack(it) },
                            onSaveUpdate = { id, title, msg, ver, cat, pinned, vis ->
                                viewModel.saveAdminOwnerUpdate(
                                    updateId = id,
                                    title = title,
                                    message = msg,
                                    versionTag = ver,
                                    category = cat,
                                    pinned = pinned,
                                    visibility = vis
                                )
                            },
                            onDeleteUpdate = { viewModel.deleteAdminOwnerUpdate(it) },
                            bottomContentPadding = bottomPad
                        )
                    }

                    SonoraSubPage.None -> {
                        when (currentTab) {
                            SonoraTab.HOME -> HomeScreen(
                                userDisplayName = viewModel.userDisplayName,
                                isOwnerAdmin = viewModel.isOwnerAdmin,
                                offlineModeEnabled = offlineModeEnabled,
                                isLoadingTrending = isLoadingTrending,
                                bundledTracks = viewModel.bundledTracks,
                                catalogTracks = catalogTracks,
                                trendingTracks = trendingTracks,
                                recentTracks = recentTracks,
                                downloadedTracks = downloadedTracks,
                                likedTracks = likedTracks,
                                playlists = playlists,
                                ownerUpdates = ownerUpdates,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                downloadingTrackIds = downloadingIds,
                                onToggleOfflineMode = { viewModel.setOfflineMode(!offlineModeEnabled) },
                                onRefreshTrending = { viewModel.refreshTrendingTracks() },
                                onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onDownloadTrack = { track ->
                                    if (track.offlineReady) viewModel.removeOfflineDownload(track.id)
                                    else viewModel.downloadTrackForOffline(track)
                                },
                                onAddToPlaylist = { trackPendingPlaylist = it },
                                onOpenPlaylist = { playlistId ->
                                    viewModel.selectPlaylist(playlistId)
                                    subPage = SonoraSubPage.PlaylistDetail(playlistId)
                                },
                                onOpenLikedSongs = { subPage = SonoraSubPage.LikedSongs },
                                onOpenOfflineVault = { subPage = SonoraSubPage.OfflineVault },
                                onOpenProfileAndUpdates = { subPage = SonoraSubPage.ProfileAndUpdates },
                                onOpenAdminPanel = {
                                    if (viewModel.isOwnerAdmin) {
                                        subPage = SonoraSubPage.OwnerAdmin
                                    }
                                },
                                bottomContentPadding = bottomPad
                            )

                            SonoraTab.SEARCH -> SearchScreen(
                                searchState = searchState,
                                searchHistory = searchHistory,
                                likedTracks = likedTracks,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                downloadingTrackIds = downloadingIds,
                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                onSubmitSearch = { viewModel.submitSearchQuery(it) },
                                onFilterChange = { viewModel.updateSearchFilter(it) },
                                onDeleteHistoryItem = { viewModel.deleteSearchHistoryItem(it) },
                                onClearAllHistory = { viewModel.clearAllSearchHistory() },
                                onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onDownloadTrack = { track ->
                                    if (track.offlineReady) viewModel.removeOfflineDownload(track.id)
                                    else viewModel.downloadTrackForOffline(track)
                                },
                                onAddToPlaylist = { trackPendingPlaylist = it },
                                bottomContentPadding = bottomPad
                            )

                            SonoraTab.LIBRARY -> LibraryScreen(
                                playlists = playlists,
                                likedTracks = likedTracks,
                                offlineTracks = allOfflineTracks,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                downloadingTrackIds = downloadingIds,
                                onCreatePlaylist = { name, desc, cover ->
                                    viewModel.createPlaylist(name, desc, cover)
                                },
                                onOpenPlaylist = { playlistId ->
                                    viewModel.selectPlaylist(playlistId)
                                    subPage = SonoraSubPage.PlaylistDetail(playlistId)
                                },
                                onOpenLikedSongs = { subPage = SonoraSubPage.LikedSongs },
                                onOpenOfflineVault = { subPage = SonoraSubPage.OfflineVault },
                                onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onDownloadTrack = { track ->
                                    if (track.offlineReady) viewModel.removeOfflineDownload(track.id)
                                    else viewModel.downloadTrackForOffline(track)
                                },
                                onAddToPlaylist = { trackPendingPlaylist = it },
                                bottomContentPadding = bottomPad
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Now Playing Overlay
        AnimatedVisibility(
            visible = showNowPlaying && playerState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            val currentTrack = playerState.currentTrack
            if (currentTrack != null) {
                NowPlayingFullScreen(
                    playerState = playerState,
                    isLiked = likedIds.contains(currentTrack.id),
                    isDownloading = downloadingIds.contains(currentTrack.id),
                    onCollapse = { showNowPlaying = false },
                    onTogglePlayPause = { viewModel.togglePlayPause() },
                    onSeekTo = { viewModel.seekTo(it) },
                    onSkipNext = { viewModel.skipNext() },
                    onSkipPrevious = { viewModel.skipPrevious() },
                    onToggleShuffle = { viewModel.toggleShuffle() },
                    onCycleRepeat = { viewModel.cycleRepeatMode() },
                    onToggleLike = { viewModel.toggleLike(currentTrack) },
                    onDownloadOffline = {
                        if (currentTrack.offlineReady) viewModel.removeOfflineDownload(currentTrack.id)
                        else viewModel.downloadTrackForOffline(currentTrack)
                    },
                    onAddToPlaylist = { trackPendingPlaylist = it },
                    onSelectSleepTimer = { viewModel.setSleepTimer(it) },
                    onPlayQueueItem = { index ->
                        playerState.queue.getOrNull(index)?.let { qTrack ->
                            viewModel.playTrack(qTrack, playerState.queue)
                        }
                    }
                )
            }
        }
    }
}
