package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.R
import com.example.data.model.RepeatModeState
import com.example.data.model.SonoraTrack
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PlayerUiState(
    val currentTrack: SonoraTrack? = null,
    val queue: List<SonoraTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val sleepTimerMinutesRemaining: Int? = null,
    val playbackError: String? = null
)

class SonoraPlayerController(
    context: Context,
    private val onTrackStarted: (SonoraTrack) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var activePlayer: Player? = null
    private var fallbackExoPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val trackLookup = mutableMapOf<String, SonoraTrack>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val duration = activePlayer?.duration?.takeIf { it > 0 }
                ?: _state.value.currentTrack?.durationMs ?: 0L
            _state.update { it.copy(isBuffering = buffering, durationMs = duration) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val player = activePlayer ?: return
            val index = player.currentMediaItemIndex
            val matched = mediaItem?.mediaId?.let { trackLookup[it] }
                ?: _state.value.queue.getOrNull(index)
            if (matched != null) {
                _state.update {
                    it.copy(
                        currentTrack = matched,
                        currentIndex = index,
                        durationMs = player.duration.takeIf { d -> d > 0 } ?: matched.durationMs,
                        playbackError = null
                    )
                }
                onTrackStarted(matched)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    playbackError = error.localizedMessage ?: "Unable to play this track right now."
                )
            }
        }
    }

    init {
        connectToSession()
        startProgressTicker()
    }

    private fun connectToSession() {
        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, SonoraPlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                attachPlayer(controller)
            } catch (_: Exception) {
                initFallbackPlayer()
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private fun initFallbackPlayer() {
        if (fallbackExoPlayer != null) return
        val exo = ExoPlayer.Builder(appContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .build()
        fallbackExoPlayer = exo
        attachPlayer(exo)
    }

    private fun attachPlayer(player: Player) {
        activePlayer?.removeListener(playerListener)
        activePlayer = player
        player.addListener(playerListener)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val player = activePlayer
                if (player != null && _state.value.currentTrack != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.takeIf { it > 0 }
                        ?: _state.value.currentTrack?.durationMs ?: 0L
                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = player.isPlaying
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    fun playTracks(
        tracks: List<SonoraTrack>,
        startIndex: Int = 0,
        offlineOnly: Boolean = false
    ) {
        if (tracks.isEmpty()) return
        val player = activePlayer ?: run {
            initFallbackPlayer()
            activePlayer ?: return
        }

        val playableTracks = if (offlineOnly) {
            tracks.filter { isPlayableOffline(it) }
        } else {
            tracks
        }
        if (playableTracks.isEmpty()) {
            _state.update {
                it.copy(playbackError = "No offline-ready tracks in this selection. Download a track or disable Offline Mode.")
            }
            return
        }

        val targetTrack = tracks.getOrNull(startIndex)
        val safeStartIndex = if (targetTrack != null) {
            playableTracks.indexOfFirst { it.id == targetTrack.id }.coerceAtLeast(0)
        } else {
            0
        }

        trackLookup.clear()
        playableTracks.forEach { trackLookup[it.id] = it }

        val mediaItems = playableTracks.mapNotNull { track ->
            resolveUri(track)?.let { uri ->
                MediaItem.Builder()
                    .setMediaId(track.id)
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(track.title)
                            .setArtist(track.artist)
                            .setAlbumTitle(track.album)
                            .setExtras(Bundle().apply { putString("genre", track.genre) })
                            .build()
                    )
                    .build()
            }
        }

        if (mediaItems.isEmpty()) {
            _state.update { it.copy(playbackError = "Unable to resolve audio source for playback.") }
            return
        }

        val clampedIndex = safeStartIndex.coerceIn(0, mediaItems.lastIndex)
        val selected = playableTracks[clampedIndex]

        player.setMediaItems(mediaItems, clampedIndex, 0L)
        player.prepare()
        player.play()

        _state.update {
            it.copy(
                currentTrack = selected,
                queue = playableTracks,
                currentIndex = clampedIndex,
                positionMs = 0L,
                durationMs = selected.durationMs,
                playbackError = null
            )
        }
        onTrackStarted(selected)
    }

    fun togglePlayPause() {
        val player = activePlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        activePlayer?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        val player = activePlayer ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else if (_state.value.queue.isNotEmpty()) {
            player.seekTo(0, 0L)
        }
    }

    fun skipPrevious() {
        val player = activePlayer ?: return
        if (player.currentPosition > 3000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val player = activePlayer ?: return
        val next = !_state.value.shuffleEnabled
        player.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val player = activePlayer ?: return
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        player.repeatMode = when (next) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutesRemaining = null) }
            return
        }
        _state.update { it.copy(sleepTimerMinutesRemaining = minutes) }
        sleepTimerJob = scope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerMinutesRemaining = remaining.takeIf { r -> r > 0 }) }
            }
            activePlayer?.pause()
            _state.update { it.copy(sleepTimerMinutesRemaining = null) }
        }
    }

    fun clearError() {
        _state.update { it.copy(playbackError = null) }
    }

    fun isPlayableOffline(track: SonoraTrack): Boolean {
        if (track.audioUrl.startsWith("raw:")) return true
        val localPath = track.localFilePath
        return !localPath.isNullOrBlank() && File(localPath).exists()
    }

    private fun resolveUri(track: SonoraTrack): Uri? {
        val localPath = track.localFilePath
        if (!localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (file.exists()) return Uri.fromFile(file)
        }
        if (track.audioUrl.startsWith("raw:")) {
            val rawName = track.audioUrl.removePrefix("raw:")
            val resId = rawNameToResId(rawName)
            if (resId != 0) {
                return Uri.parse("android.resource://${appContext.packageName}/$resId")
            }
        }
        return track.audioUrl.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    private fun rawNameToResId(name: String): Int = when (name) {
        "sonora_midnight_rain" -> R.raw.sonora_midnight_rain
        "sonora_velvet_horizon" -> R.raw.sonora_velvet_horizon
        "sonora_deep_focus" -> R.raw.sonora_deep_focus
        "sonora_afterglow_drive" -> R.raw.sonora_afterglow_drive
        "sonora_morning_mist" -> R.raw.sonora_morning_mist
        else -> 0
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        activePlayer?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        fallbackExoPlayer?.release()
        fallbackExoPlayer = null
    }
}
