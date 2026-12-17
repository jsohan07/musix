package com.musix.app.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.musix.app.data.model.Song
import com.musix.app.data.preferences.PlaybackPreferences
import com.musix.app.service.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * State representing playback details for the UI.
 */
data class PlaybackUiState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSpeed: Float = 1.0f,
    val currentPlaylist: List<Song> = emptyList(),
    val savedTrackPositions: Map<Long, Long> = emptyMap(),
    val playbackError: String? = null
)

/**
 * Manages the connection between the UI layer and the PlaybackService via Jetpack Media3 MediaController.
 */
class MusicControllerManager(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    val preferences = PlaybackPreferences(context)
    val sleepTimerManager = SleepTimerManager(coroutineScope) {
        controller?.pause()
    }
    val sleepTimerState: StateFlow<SleepTimerState> = sleepTimerManager.timerState

    private val _uiState = MutableStateFlow(
        PlaybackUiState(savedTrackPositions = preferences.getAllSavedPositions())
    )
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var progressTrackingJob: Job? = null
    private var lastPersistedTimeMs = 0L
    private var playlistSongsMap = mutableMapOf<String, Song>()

    init {
        initializeController()
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun initializeController() {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future

        future.addListener(
            {
                try {
                    val mediaController = future.get()
                    controller = mediaController
                    mediaController.addListener(PlayerListener())
                    syncStateWithController()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    private inner class PlayerListener : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.value = _uiState.value.copy(
                isPlaying = isPlaying,
                playbackError = if (isPlaying) null else _uiState.value.playbackError
            )
            if (isPlaying) {
                startProgressTracker()
            } else {
                stopProgressTracker()
                _uiState.value.currentSong?.id?.let { songId ->
                    val pos = controller?.currentPosition?.coerceAtLeast(0L) ?: _uiState.value.currentPositionMs
                    val dur = controller?.duration?.coerceAtLeast(0L) ?: _uiState.value.totalDurationMs
                    if (dur > 0L && pos < dur - 3000L) {
                        preferences.saveTrackPosition(songId, pos)
                        preferences.saveLastPlayedTrack(songId, pos)
                    }
                }
                _uiState.value = _uiState.value.copy(
                    savedTrackPositions = preferences.getAllSavedPositions()
                )
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val isBuffering = playbackState == Player.STATE_BUFFERING
            val duration = controller?.duration?.coerceAtLeast(0L) ?: 0L
            _uiState.value = _uiState.value.copy(
                isBuffering = isBuffering,
                totalDurationMs = if (duration > 0L) duration else _uiState.value.totalDurationMs
            )
            if (playbackState == Player.STATE_ENDED) {
                _uiState.value.currentSong?.id?.let { preferences.clearTrackPosition(it) }
                _uiState.value = _uiState.value.copy(
                    savedTrackPositions = preferences.getAllSavedPositions()
                )
                sleepTimerManager.onTrackEnded()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val song = mediaItem?.mediaId?.let { playlistSongsMap[it] }
            val duration = controller?.duration?.coerceAtLeast(0L) ?: song?.duration ?: 0L
            _uiState.value = _uiState.value.copy(
                currentSong = song,
                currentPositionMs = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                totalDurationMs = duration
            )
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                sleepTimerManager.onTrackEnded()
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _uiState.value = _uiState.value.copy(isShuffleEnabled = shuffleModeEnabled)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _uiState.value = _uiState.value.copy(repeatMode = repeatMode)
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _uiState.value = _uiState.value.copy(playbackSpeed = playbackParameters.speed)
        }

        override fun onPlayerError(error: PlaybackException) {
            stopProgressTracker()
            val message = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "Network error while streaming audio. Check your connection or download chapters for offline playback."
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                    "Audio file could not be loaded (unavailable or removed)."
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
                    "This audio format is not supported on this device."
                else -> "Playback interrupted. Tap Play to retry."
            }
            _uiState.value = _uiState.value.copy(
                isPlaying = false,
                isBuffering = false,
                playbackError = message
            )
        }
    }

    private fun syncStateWithController() {
        val activeController = controller ?: return
        val currentMediaId = activeController.currentMediaItem?.mediaId
        val song = currentMediaId?.let { playlistSongsMap[it] }

        val duration = if (activeController.duration > 0L) {
            activeController.duration
        } else {
            song?.duration ?: 0L
        }

        _uiState.value = _uiState.value.copy(
            currentSong = song ?: _uiState.value.currentSong,
            isPlaying = activeController.isPlaying,
            isBuffering = activeController.playbackState == Player.STATE_BUFFERING,
            currentPositionMs = activeController.currentPosition.coerceAtLeast(0L),
            totalDurationMs = duration,
            isShuffleEnabled = activeController.shuffleModeEnabled,
            repeatMode = activeController.repeatMode,
            playbackSpeed = activeController.playbackParameters.speed,
            savedTrackPositions = preferences.getAllSavedPositions()
        )

        if (activeController.isPlaying) {
            startProgressTracker()
        }
    }

    private fun startProgressTracker() {
        progressTrackingJob?.cancel()
        progressTrackingJob = coroutineScope.launch(Dispatchers.Main) {
            while (isActive) {
                controller?.let { player ->
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    _uiState.value = _uiState.value.copy(
                        currentPositionMs = pos,
                        totalDurationMs = if (dur > 0L) dur else _uiState.value.totalDurationMs
                    )
                    val now = System.currentTimeMillis()
                    if (now - lastPersistedTimeMs >= 2000L) {
                        lastPersistedTimeMs = now
                        _uiState.value.currentSong?.id?.let { songId ->
                            if (dur > 0L && pos < dur - 3000L) {
                                preferences.saveTrackPosition(songId, pos)
                                preferences.saveLastPlayedTrack(songId, pos)
                            } else if (dur > 0L && pos >= dur - 3000L) {
                                preferences.clearTrackPosition(songId)
                            }
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressTracker() {
        progressTrackingJob?.cancel()
        progressTrackingJob = null
    }

    fun playSong(song: Song, playlist: List<Song>, customStartPositionMs: Long? = null) {
        val player = controller ?: return

        playlistSongsMap.clear()
        playlist.forEach { s -> playlistSongsMap[s.id.toString()] = s }

        val mediaItems = playlist.map { it.toMediaItem() }
        val targetIndex = playlist.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

        val savedPos = customStartPositionMs ?: preferences.getTrackPosition(song.id)
        val startPositionMs = if (savedPos > 3000L && (song.duration <= 0L || savedPos < song.duration - 3000L)) {
            savedPos
        } else {
            0L
        }

        player.setMediaItems(mediaItems, targetIndex, startPositionMs)
        player.setPlaybackSpeed(_uiState.value.playbackSpeed)
        player.prepare()
        player.play()

        _uiState.value = _uiState.value.copy(
            currentSong = song,
            currentPlaylist = playlist,
            totalDurationMs = song.duration,
            currentPositionMs = startPositionMs,
            isPlaying = true,
            savedTrackPositions = preferences.getAllSavedPositions(),
            playbackError = null
        )
        startProgressTracker()
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            _uiState.value = _uiState.value.copy(playbackError = null)
            if (player.playbackState == Player.STATE_IDLE || player.mediaItemCount == 0) {
                val song = _uiState.value.currentSong
                if (song != null) {
                    val playlist = _uiState.value.currentPlaylist.ifEmpty { listOf(song) }
                    playSong(song, playlist, _uiState.value.currentPositionMs)
                    return
                }
            }
            player.play()
        }
    }

    fun dismissPlaybackError() {
        _uiState.value = _uiState.value.copy(playbackError = null)
    }

    fun seekTo(positionMs: Long) {
        val player = controller ?: return
        player.seekTo(positionMs)
        _uiState.value = _uiState.value.copy(currentPositionMs = positionMs)
        _uiState.value.currentSong?.id?.let { songId ->
            preferences.saveTrackPosition(songId, positionMs)
            preferences.saveLastPlayedTrack(songId, positionMs)
        }
    }

    fun seekForward30() {
        val player = controller ?: return
        val currentPos = player.currentPosition.coerceAtLeast(0L)
        val duration = if (player.duration > 0L) player.duration else _uiState.value.totalDurationMs
        val targetPos = if (duration > 0L) (currentPos + 30_000L).coerceAtMost(duration) else currentPos + 30_000L
        seekTo(targetPos)
    }

    fun seekBackward30() {
        val player = controller ?: return
        val currentPos = player.currentPosition.coerceAtLeast(0L)
        val targetPos = (currentPos - 30_000L).coerceAtLeast(0L)
        seekTo(targetPos)
    }

    fun playSongInQueue(song: Song) {
        val player = controller ?: return
        val currentList = _uiState.value.currentPlaylist
        val index = currentList.indexOfFirst { it.id == song.id }
        if (index != -1 && player.mediaItemCount > index) {
            val savedPos = preferences.getTrackPosition(song.id)
            val startPositionMs = if (savedPos > 3000L && (song.duration <= 0L || savedPos < song.duration - 3000L)) {
                savedPos
            } else {
                0L
            }
            player.seekTo(index, startPositionMs)
            player.play()
            _uiState.value = _uiState.value.copy(
                currentSong = song,
                currentPositionMs = startPositionMs,
                totalDurationMs = song.duration,
                isPlaying = true
            )
        } else {
            playSong(song, currentList.ifEmpty { listOf(song) })
        }
    }

    fun skipToNext() {
        val player = controller ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        }
    }

    fun skipToPrevious() {
        val player = controller ?: return
        if (player.currentPosition > 3000L) {
            player.seekTo(0L)
            _uiState.value = _uiState.value.copy(currentPositionMs = 0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(0L)
            _uiState.value = _uiState.value.copy(currentPositionMs = 0L)
        }
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun toggleRepeat() {
        val player = controller ?: return
        val nextMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = nextMode
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.50f)
        controller?.setPlaybackSpeed(clamped)
        _uiState.value = _uiState.value.copy(playbackSpeed = clamped)
    }

    fun restoreLastPlayed(song: Song, positionMs: Long) {
        if (controller?.isPlaying == true || (controller?.mediaItemCount ?: 0) > 0) return
        _uiState.value = _uiState.value.copy(
            currentSong = song,
            currentPositionMs = positionMs,
            totalDurationMs = song.duration,
            savedTrackPositions = preferences.getAllSavedPositions()
        )
    }

    fun getSavedPosition(songId: Long): Long = preferences.getTrackPosition(songId)

    fun getLastPlayedSongId(): Long? = preferences.getLastPlayedSongId()

    fun getLastPlayedPosition(): Long = preferences.getLastPlayedPosition()

    fun startSleepTimer(minutes: Int) = sleepTimerManager.startTimer(minutes)

    fun startEndOfTrackSleepTimer() = sleepTimerManager.startEndOfTrackTimer()

    fun addSleepTimerMinutes(minutes: Int) = sleepTimerManager.addMinutes(minutes)

    fun stopSleepTimer() = sleepTimerManager.stopTimer()

    fun release() {
        stopProgressTracker()
        sleepTimerManager.stopTimer()
        controllerFuture?.let { future ->
            MediaController.releaseFuture(future)
        }
        controller = null
    }
}
