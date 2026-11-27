package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RepeatModeState
import com.example.data.model.SonoraTrack
import com.example.data.model.TrackSource
import com.example.player.PlayerUiState
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.SonoraBorderSubtle
import com.example.ui.theme.SonoraEmerald
import com.example.ui.theme.SonoraEmeraldDeep
import com.example.ui.theme.SonoraIndigo
import com.example.ui.theme.SonoraObsidian
import com.example.ui.theme.SonoraSurface
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraSurfaceHigh
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    isLiked: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack ?: return
    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SonoraSurfaceHigh.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SonoraArtwork(
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 10.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SonoraTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = SonoraTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) SonoraEmerald else SonoraTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_play_pause")
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = SonoraEmerald,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = SonoraEmerald,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = SonoraEmerald,
                trackColor = SonoraSurfaceElevated
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingFullScreen(
    playerState: PlayerUiState,
    isLiked: Boolean,
    isDownloading: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onDownloadOffline: () -> Unit,
    onAddToPlaylist: (SonoraTrack) -> Unit,
    onSelectSleepTimer: (Int?) -> Unit,
    onPlayQueueItem: (Int) -> Unit
) {
    BackHandler(onBack = onCollapse)

    val track = playerState.currentTrack ?: return
    var isSeeking by remember { mutableStateOf(false) }
    var sliderDragMs by remember { mutableFloatStateOf(0f) }
    var showLyrics by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val duration = playerState.durationMs.coerceAtLeast(1L)
    val currentPos = if (isSeeking) sliderDragMs.toLong() else playerState.positionMs.coerceIn(0L, duration)

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = SonoraSurface,
            title = { Text("Sleep Timer", color = SonoraTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes")
                        .forEach { (mins, label) ->
                            Surface(
                                onClick = {
                                    onSelectSleepTimer(mins)
                                    showSleepDialog = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (playerState.sleepTimerMinutesRemaining == mins) SonoraEmeraldDeep else SonoraSurfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = label,
                                    color = if (playerState.sleepTimerMinutesRemaining == mins) SonoraEmerald else SonoraTextPrimary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("Close", color = SonoraEmerald)
                }
            }
        )
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = SonoraSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Up Next (${playerState.queue.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SonoraTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(playerState.queue) { index, qTrack ->
                        val isCurrent = index == playerState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) SonoraEmeraldDeep else Color.Transparent)
                                .clickable {
                                    onPlayQueueItem(index)
                                    showQueueSheet = false
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SonoraArtwork(
                                artworkUrl = qTrack.artworkUrl,
                                contentDescription = qTrack.title,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 8.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = qTrack.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) SonoraEmerald else SonoraTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${qTrack.artist} • ${formatDuration(qTrack.durationMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SonoraTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF142E33), Color(0xFF0D1722), SonoraObsidian)
                )
            )
            .safeDrawingPadding()
            .testTag("now_playing_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCollapse, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = SonoraTextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = SonoraEmerald
                    )
                    Text(
                        text = track.album.ifBlank { track.genre },
                        style = MaterialTheme.typography.labelMedium,
                        color = SonoraTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onAddToPlaylist(track) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = SonoraTextPrimary
                    )
                }
            }

            // Center Artwork OR Lyrics card
            if (showLyrics) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SonoraSurfaceElevated.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(22.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "LYRICS & SOUND NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonoraEmerald
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = track.lyrics.ifBlank {
                                "Full-length studio stream: ${track.title} by ${track.artist}.\n\nSit back, dim the lights, and enjoy uninterrupted dark-mode listening on Sonora."
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = SonoraTextPrimary
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SonoraArtwork(
                        artworkUrl = track.artworkUrl,
                        contentDescription = track.title,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f),
                        cornerRadius = 24.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    AmbientWaveformBar(isPlaying = playerState.isPlaying)
                }
            }

            // Track Metadata + Seekbar + Controls
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = SonoraTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (track.offlineReady || track.sourceType == TrackSource.BUNDLED) {
                                Icon(
                                    imageVector = Icons.Filled.OfflinePin,
                                    contentDescription = "Offline ready",
                                    tint = SonoraEmerald,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SonoraTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onToggleLike, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike song" else "Like song",
                            tint = if (isLiked) SonoraEmerald else SonoraTextSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Slider(
                    value = currentPos.toFloat(),
                    onValueChange = {
                        isSeeking = true
                        sliderDragMs = it
                    },
                    onValueChangeFinished = {
                        onSeekTo(sliderDragMs.toLong())
                        isSeeking = false
                    },
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = SonoraEmerald,
                        activeTrackColor = SonoraEmerald,
                        inactiveTrackColor = SonoraSurfaceHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(currentPos),
                        style = MaterialTheme.typography.labelMedium,
                        color = SonoraTextSecondary
                    )
                    Text(
                        text = formatDuration(duration),
                        style = MaterialTheme.typography.labelMedium,
                        color = SonoraTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Main transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playerState.shuffleEnabled) SonoraEmerald else SonoraTextMuted
                        )
                    }

                    IconButton(onClick = onSkipPrevious, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = SonoraTextPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = SonoraEmerald,
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("now_playing_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (playerState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = SonoraObsidian,
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                    tint = SonoraObsidian,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    IconButton(onClick = onSkipNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next track",
                            tint = SonoraTextPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(onClick = onCycleRepeat, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (playerState.repeatMode == RepeatModeState.ONE) {
                                Icons.Filled.RepeatOne
                            } else {
                                Icons.Filled.Repeat
                            },
                            contentDescription = "Repeat mode",
                            tint = if (playerState.repeatMode != RepeatModeState.OFF) SonoraEmerald else SonoraTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Utility row: Lyrics, Offline Download, Sleep Timer, Queue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(
                            imageVector = Icons.Filled.Lyrics,
                            contentDescription = "Lyrics and notes",
                            tint = if (showLyrics) SonoraEmerald else SonoraTextSecondary
                        )
                    }

                    if (track.sourceType != TrackSource.BUNDLED) {
                        IconButton(onClick = onDownloadOffline) {
                            if (isDownloading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = SonoraEmerald,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (track.offlineReady) Icons.Filled.CloudDone else Icons.Filled.Download,
                                    contentDescription = "Offline download",
                                    tint = if (track.offlineReady) SonoraEmerald else SonoraTextSecondary
                                )
                            }
                        }
                    }

                    IconButton(onClick = { showSleepDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Sleep timer",
                            tint = if (playerState.sleepTimerMinutesRemaining != null) SonoraIndigo else SonoraTextSecondary
                        )
                    }

                    IconButton(onClick = { showQueueSheet = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Play queue",
                            tint = SonoraTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientWaveformBar(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
        label = "phase"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.75f)
            .height(26.dp)
    ) {
        val barCount = 24
        val step = size.width / barCount
        for (i in 0 until barCount) {
            val amp = if (isPlaying) {
                0.25f + 0.7f * kotlin.math.abs(kotlin.math.sin(phase + i * 0.45f))
            } else {
                0.22f
            }
            val barH = size.height * amp
            val x = i * step + step / 2f
            drawLine(
                color = if (i % 3 == 0) SonoraIndigo.copy(alpha = 0.75f) else SonoraEmerald.copy(alpha = 0.78f),
                start = Offset(x, size.height / 2f - barH / 2f),
                end = Offset(x, size.height / 2f + barH / 2f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
