package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SonoraOwnerUpdate
import com.example.data.model.SonoraPlaylist
import com.example.data.model.SonoraTrack
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatDuration
import com.example.ui.theme.SonoraAmber
import com.example.ui.theme.SonoraBorderSubtle
import com.example.ui.theme.SonoraEmerald
import com.example.ui.theme.SonoraEmeraldDeep
import com.example.ui.theme.SonoraIndigo
import com.example.ui.theme.SonoraIndigoDeep
import com.example.ui.theme.SonoraObsidian
import com.example.ui.theme.SonoraSurface
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary
import java.util.Calendar

@Composable
fun HomeScreen(
    userDisplayName: String,
    isOwnerAdmin: Boolean,
    offlineModeEnabled: Boolean,
    isLoadingTrending: Boolean,
    bundledTracks: List<SonoraTrack>,
    catalogTracks: List<SonoraTrack>,
    trendingTracks: List<SonoraTrack>,
    recentTracks: List<SonoraTrack>,
    downloadedTracks: List<SonoraTrack>,
    likedTracks: List<SonoraTrack>,
    playlists: List<SonoraPlaylist>,
    ownerUpdates: List<SonoraOwnerUpdate>,
    currentTrackId: String?,
    isPlaying: Boolean,
    downloadingTrackIds: Set<String>,
    onToggleOfflineMode: () -> Unit,
    onRefreshTrending: () -> Unit,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
    onToggleLike: (SonoraTrack) -> Unit,
    onDownloadTrack: (SonoraTrack) -> Unit,
    onAddToPlaylist: (SonoraTrack) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenLikedSongs: () -> Unit,
    onOpenOfflineVault: () -> Unit,
    onOpenProfileAndUpdates: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            in 18..22 -> "Good evening"
            else -> "Midnight calm"
        }
    }

    val pinnedUpdate = ownerUpdates.firstOrNull { it.pinned } ?: ownerUpdates.firstOrNull()
    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF102229), SonoraObsidian, SonoraObsidian)
                )
            )
            .testTag("home_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding + 20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SonoraTextPrimary
                    )
                    Text(
                        text = userDisplayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonoraEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = onToggleOfflineMode,
                        label = {
                            Text(
                                text = if (offlineModeEnabled) "Offline" else "Online",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (offlineModeEnabled) Icons.Filled.CloudOff else Icons.Filled.OfflinePin,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (offlineModeEnabled) SonoraEmeraldDeep else SonoraSurfaceElevated,
                            labelColor = if (offlineModeEnabled) SonoraEmerald else SonoraTextPrimary,
                            leadingIconContentColor = if (offlineModeEnabled) SonoraEmerald else SonoraTextSecondary
                        ),
                        border = null,
                        modifier = Modifier.testTag("home_offline_chip")
                    )

                    if (isOwnerAdmin) {
                        IconButton(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_admin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Owner Admin Studio",
                                tint = SonoraAmber
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenProfileAndUpdates,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings and Owner Updates",
                            tint = SonoraTextPrimary
                        )
                    }
                }
            }
        }

        // Quick-access 2-column Spotify-style shortcut grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile(
                        title = "Liked Songs",
                        subtitle = "${likedTracks.size} tracks",
                        icon = Icons.Filled.Favorite,
                        accent = SonoraEmerald,
                        onClick = onOpenLikedSongs,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        title = "Offline Vault",
                        subtitle = "${bundledTracks.size + downloadedTracks.size} ready",
                        icon = Icons.Filled.OfflinePin,
                        accent = SonoraIndigo,
                        onClick = onOpenOfflineVault,
                        modifier = Modifier.weight(1f)
                    )
                }

                val firstTwo = playlists.take(2)
                if (firstTwo.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        firstTwo.forEach { pl ->
                            QuickArtworkTile(
                                title = pl.name,
                                artworkUrl = pl.coverKey,
                                onClick = { onOpenPlaylist(pl.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (firstTwo.size == 1 && bundledTracks.isNotEmpty()) {
                            val firstTrack = bundledTracks.first()
                            QuickArtworkTile(
                                title = firstTrack.title,
                                artworkUrl = firstTrack.artworkUrl,
                                onClick = { onPlayTrack(firstTrack, bundledTracks) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Pinned Owner Update Card (or Sonora Sanctuary Hero)
        item {
            if (pinnedUpdate != null) {
                Surface(
                    onClick = onOpenProfileAndUpdates,
                    shape = RoundedCornerShape(18.dp),
                    color = SonoraSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SonoraEmerald.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("owner_update_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SonoraEmeraldDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Campaign,
                                contentDescription = null,
                                tint = SonoraEmerald
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "OWNER UPDATE • ${pinnedUpdate.versionTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SonoraEmerald
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pinnedUpdate.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = SonoraTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pinnedUpdate.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonoraTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(132.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            bundledTracks.firstOrNull()?.let { onPlayTrack(it, bundledTracks) }
                        }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sonora_hero),
                        contentDescription = "Sonora Sanctuary Mix",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(SonoraObsidian.copy(alpha = 0.9f), Color.Transparent)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "SONORA NIGHT SANCTUARY",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonoraEmerald
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Full-Length Calm Mixes",
                            style = MaterialTheme.typography.titleLarge,
                            color = SonoraTextPrimary
                        )
                        Text(
                            text = "Tap to start soothing offline playback",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonoraTextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SonoraEmerald),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play sanctuary mix",
                            tint = SonoraObsidian
                        )
                    }
                }
            }
        }

        // Sonora Originals (Full-Length Offline Ready)
        item {
            SectionHeader(
                title = "Sonora Originals (Offline Ready)",
                subtitle = "Full-length relaxing studio tracks"
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(bundledTracks, key = { it.id }) { track ->
                    AlbumCarouselCard(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        onClick = { onPlayTrack(track, bundledTracks) }
                    )
                }
            }
        }

        // Owner's Curated Catalog Drops (added via Owner Admin Studio)
        if (catalogTracks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Owner's Curated Drops",
                    subtitle = "Handpicked full tracks from Sonora Admin"
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(catalogTracks, key = { it.id }) { track ->
                        AlbumCarouselCard(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            onClick = { onPlayTrack(track, catalogTracks) }
                        )
                    }
                }
            }
        }

        // Recently Played
        if (recentTracks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Jump Back In",
                    subtitle = "Recently played on Sonora"
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentTracks, key = { "recent_${it.id}" }) { track ->
                        AlbumCarouselCard(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            onClick = { onPlayTrack(track, recentTracks) }
                        )
                    }
                }
            }
        }

        // Trending Full-Length Online Tracks (Audius)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (offlineModeEnabled) "Offline Mode Active" else "Trending Full Songs",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SonoraTextPrimary
                    )
                    Text(
                        text = if (offlineModeEnabled) "Showing local & downloaded tracks" else "Full-length streams ready to play or download",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonoraTextSecondary
                    )
                }
                if (!offlineModeEnabled) {
                    IconButton(
                        onClick = onRefreshTrending,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        if (isLoadingTrending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = SonoraEmerald,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh trending tracks",
                                tint = SonoraTextSecondary
                            )
                        }
                    }
                }
            }
        }

        val feedList = if (offlineModeEnabled) {
            (bundledTracks + downloadedTracks).distinctBy { it.id }
        } else {
            trendingTracks.ifEmpty { bundledTracks }
        }

        items(feedList, key = { "feed_${it.id}" }) { track ->
            TrackRowItem(
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                isLiked = likedIds.contains(track.id),
                isDownloading = downloadingTrackIds.contains(track.id),
                onPlayClick = { onPlayTrack(track, feedList) },
                onLikeClick = { onToggleLike(track) },
                onDownloadClick = { onDownloadTrack(track) },
                onAddToPlaylistClick = { onAddToPlaylist(track) },
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = SonoraTextPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = SonoraTextSecondary
        )
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SonoraSurfaceElevated,
        modifier = modifier.height(60.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = SonoraTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SonoraTextSecondary
                )
            }
        }
    }
}

@Composable
private fun QuickArtworkTile(
    title: String,
    artworkUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SonoraSurfaceElevated,
        modifier = modifier.height(60.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SonoraArtwork(
                artworkUrl = artworkUrl,
                contentDescription = title,
                modifier = Modifier.size(60.dp),
                cornerRadius = 0.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = SonoraTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }
    }
}

@Composable
private fun AlbumCarouselCard(
    track: SonoraTrack,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(154.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(modifier = Modifier.size(146.dp)) {
            SonoraArtwork(
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 16.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isCurrent) SonoraEmerald else SonoraObsidian.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play ${track.title}",
                    tint = if (isCurrent) SonoraObsidian else SonoraEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isCurrent) SonoraEmerald else SonoraTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${track.artist} • ${formatDuration(track.durationMs)}",
            style = MaterialTheme.typography.labelMedium,
            color = SonoraTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
