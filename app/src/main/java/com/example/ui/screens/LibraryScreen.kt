package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SonoraPlaylist
import com.example.data.model.SonoraTrack
import com.example.ui.components.CreateOrEditPlaylistDialog
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatDuration
import com.example.ui.theme.SonoraBorderSubtle
import com.example.ui.theme.SonoraEmerald
import com.example.ui.theme.SonoraEmeraldDeep
import com.example.ui.theme.SonoraIndigo
import com.example.ui.theme.SonoraObsidian
import com.example.ui.theme.SonoraSurface
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary

@Composable
fun LibraryScreen(
    playlists: List<SonoraPlaylist>,
    likedTracks: List<SonoraTrack>,
    offlineTracks: List<SonoraTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    downloadingTrackIds: Set<String>,
    onCreatePlaylist: (name: String, desc: String, coverKey: String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenLikedSongs: () -> Unit,
    onOpenOfflineVault: () -> Unit,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
    onToggleLike: (SonoraTrack) -> Unit,
    onDownloadTrack: (SonoraTrack) -> Unit,
    onAddToPlaylist: (SonoraTrack) -> Unit,
    bottomContentPadding: Dp
) {
    var selectedTab by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }
    val tabs = listOf("All", "Playlists", "Liked Songs", "Offline Ready")

    if (showCreateDialog) {
        CreateOrEditPlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, cover ->
                showCreateDialog = false
                onCreatePlaylist(name, desc, cover)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraObsidian)
            .testTag("library_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineMedium,
                color = SonoraTextPrimary
            )
            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SonoraEmerald,
                    contentColor = SonoraObsidian
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("create_playlist_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Playlist", style = MaterialTheme.typography.labelLarge)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs) { tab ->
                val selected = selectedTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    label = { Text(tab) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SonoraEmeraldDeep,
                        selectedLabelColor = SonoraEmerald,
                        containerColor = SonoraSurface,
                        labelColor = SonoraTextSecondary
                    ),
                    border = null
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedTab == "All" || selectedTab == "Playlists") {
                // Liked Songs Smart Collection
                item {
                    SmartCollectionRow(
                        title = "Liked Songs",
                        subtitle = "Playlist • ${likedTracks.size} tracks",
                        icon = Icons.Filled.Favorite,
                        accent = SonoraEmerald,
                        onClick = onOpenLikedSongs
                    )
                }

                // Offline Vault Smart Collection
                item {
                    SmartCollectionRow(
                        title = "Offline Vault",
                        subtitle = "Available without internet • ${offlineTracks.size} tracks",
                        icon = Icons.Filled.OfflinePin,
                        accent = SonoraIndigo,
                        onClick = onOpenOfflineVault
                    )
                }

                if (playlists.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SonoraSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = SonoraEmerald,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Create your first Sonora playlist",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SonoraTextPrimary
                                )
                                Text(
                                    text = "Organize your favorite full-length songs for online or offline listening.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SonoraTextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(playlist.id) }
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SonoraArtwork(
                                artworkUrl = playlist.coverKey,
                                contentDescription = playlist.name,
                                modifier = Modifier.size(62.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SonoraTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (playlist.description.isNotBlank()) {
                                        "Playlist • ${playlist.trackCount} songs • ${playlist.description}"
                                    } else {
                                        "Playlist • ${playlist.trackCount} songs"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SonoraTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTab == "Liked Songs") {
                if (likedTracks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tap the heart on any song to save it here.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SonoraTextMuted
                            )
                        }
                    }
                } else {
                    items(likedTracks, key = { "liked_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrentTrack = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isLiked = true,
                            isDownloading = downloadingTrackIds.contains(track.id),
                            onPlayClick = { onPlayTrack(track, likedTracks) },
                            onLikeClick = { onToggleLike(track) },
                            onDownloadClick = { onDownloadTrack(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }

            if (selectedTab == "Offline Ready") {
                items(offlineTracks, key = { "off_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrentTrack = track.id == currentTrackId,
                        isPlaying = isPlaying && track.id == currentTrackId,
                        isLiked = likedIds.contains(track.id),
                        isDownloading = downloadingTrackIds.contains(track.id),
                        onPlayClick = { onPlayTrack(track, offlineTracks) },
                        onLikeClick = { onToggleLike(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onAddToPlaylistClick = { onAddToPlaylist(track) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartCollectionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(accent.copy(alpha = 0.35f), SonoraSurfaceElevated)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SonoraTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SonoraTextSecondary
            )
        }
    }
}

@Composable
fun CollectionDetailScreen(
    title: String,
    subtitle: String,
    coverKey: String,
    tracks: List<SonoraTrack>,
    isEditablePlaylist: Boolean,
    likedIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    downloadingTrackIds: Set<String>,
    onBack: () -> Unit,
    onPlayAll: (shuffle: Boolean) -> Unit,
    onDownloadAllOffline: () -> Unit,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
    onToggleLike: (SonoraTrack) -> Unit,
    onDownloadTrack: (SonoraTrack) -> Unit,
    onAddToPlaylist: (SonoraTrack) -> Unit,
    onRemoveFromPlaylist: ((String) -> Unit)? = null,
    onEditPlaylist: ((String, String) -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    bottomContentPadding: Dp
) {
    BackHandler(onBack = onBack)

    var showEditDialog by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val totalMs = remember(tracks) { tracks.sumOf { it.durationMs } }

    if (showEditDialog && onEditPlaylist != null) {
        CreateOrEditPlaylistDialog(
            initialName = title,
            initialDescription = subtitle,
            isEditing = true,
            onDismiss = { showEditDialog = false },
            onConfirm = { newName, newDesc, _ ->
                showEditDialog = false
                onEditPlaylist(newName, newDesc)
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF142B30), SonoraObsidian, SonoraObsidian)
                )
            )
            .testTag("collection_detail_screen"),
        contentPadding = PaddingValues(bottom = bottomContentPadding + 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = SonoraTextPrimary
                    )
                }

                if (isEditablePlaylist) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Playlist options", tint = SonoraTextPrimary)
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = SonoraSurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit playlist details", color = SonoraTextPrimary) },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = SonoraEmerald) },
                                onClick = {
                                    menuOpen = false
                                    showEditDialog = true
                                }
                            )
                            if (onDeletePlaylist != null) {
                                DropdownMenuItem(
                                    text = { Text("Delete playlist", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onDeletePlaylist()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SonoraArtwork(
                    artworkUrl = coverKey,
                    contentDescription = title,
                    modifier = Modifier.size(184.dp),
                    cornerRadius = 20.dp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = SonoraTextPrimary
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonoraTextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${tracks.size} songs • ${formatDuration(totalMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SonoraTextMuted
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onPlayAll(false) },
                        enabled = tracks.isNotEmpty(),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SonoraEmerald,
                            contentColor = SonoraObsidian
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onPlayAll(true) },
                        enabled = tracks.isNotEmpty(),
                        shape = RoundedCornerShape(24.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SonoraBorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SonoraTextPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, tint = SonoraEmerald)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Shuffle")
                    }

                    IconButton(
                        onClick = onDownloadAllOffline,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SonoraSurfaceElevated)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Download all for offline",
                            tint = SonoraEmerald
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (tracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No songs here yet. Search or browse Home to add full tracks.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = SonoraTextSecondary
                    )
                }
            }
        } else {
            items(tracks, key = { "col_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrentTrack = track.id == currentTrackId,
                    isPlaying = isPlaying && track.id == currentTrackId,
                    isLiked = likedIds.contains(track.id),
                    isDownloading = downloadingTrackIds.contains(track.id),
                    onPlayClick = { onPlayTrack(track, tracks) },
                    onLikeClick = { onToggleLike(track) },
                    onDownloadClick = { onDownloadTrack(track) },
                    onAddToPlaylistClick = { onAddToPlaylist(track) },
                    onRemoveFromPlaylistClick = onRemoveFromPlaylist?.let { fn -> { fn(track.id) } },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}
