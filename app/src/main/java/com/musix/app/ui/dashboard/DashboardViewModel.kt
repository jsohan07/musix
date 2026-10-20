package com.musix.app.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musix.app.data.model.Playlist
import com.musix.app.data.model.Song
import com.musix.app.data.preferences.PlaylistPreferences
import com.musix.app.data.preferences.ThemeMode
import com.musix.app.data.preferences.ThemePreferences
import com.musix.app.data.scanner.AudioScanner
import com.musix.app.playback.MusicControllerManager
import com.musix.app.playback.PlaybackUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val audioScanner = AudioScanner(application)
    private val musicControllerManager = MusicControllerManager(application, viewModelScope)
    private val playlistPreferences = PlaylistPreferences(application)
    private val themePreferences = ThemePreferences(application)

    val playbackState: StateFlow<PlaybackUiState> = musicControllerManager.uiState

    private val _themeMode = MutableStateFlow(themePreferences.getThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    init {
        loadPlaylists()
    }

    fun loadPlaylists() {
        _playlists.value = playlistPreferences.getPlaylists()
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasStoragePermission = MutableStateFlow(false)
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    val filteredSongs: StateFlow<List<Song>> = combine(_songs, _searchQuery) { songList, query ->
        if (query.isBlank()) {
            songList
        } else {
            songList.filter { song ->
                song.title.contains(query, ignoreCase = true) ||
                song.artist.contains(query, ignoreCase = true) ||
                song.album.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sleepTimerState = musicControllerManager.sleepTimerState

    fun onPermissionResult(isGranted: Boolean) {
        _hasStoragePermission.value = isGranted
        if (isGranted) {
            scanMusic()
        }
    }

    fun scanMusic() {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val scanned = audioScanner.scanAudioFiles()
                _songs.value = scanned

                if (playbackState.value.currentSong == null) {
                    val lastSongId = musicControllerManager.getLastPlayedSongId()
                    if (lastSongId != null) {
                        val found = scanned.find { it.id == lastSongId }
                        if (found != null) {
                            val savedPos = musicControllerManager.getLastPlayedPosition()
                            musicControllerManager.restoreLastPlayed(found, savedPos)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun playSong(song: Song) {
        val currentList = filteredSongs.value.ifEmpty { _songs.value }
        musicControllerManager.playSong(song, currentList)
    }

    fun togglePlayPause() {
        val currentSong = playbackState.value.currentSong
        if (currentSong == null && _songs.value.isNotEmpty()) {
            playSong(_songs.value.first())
        } else {
            musicControllerManager.togglePlayPause()
        }
    }

    fun seekTo(positionMs: Long) {
        musicControllerManager.seekTo(positionMs)
    }

    fun seekForward30() {
        musicControllerManager.seekForward30()
    }

    fun seekBackward30() {
        musicControllerManager.seekBackward30()
    }

    fun playSongInQueue(song: Song) {
        musicControllerManager.playSongInQueue(song)
    }

    fun createPlaylist(name: String) {
        playlistPreferences.createPlaylist(name)
        loadPlaylists()
    }

    fun deletePlaylist(playlistId: String) {
        playlistPreferences.deletePlaylist(playlistId)
        loadPlaylists()
    }

    fun addSongToPlaylist(playlistId: String, songId: Long): Boolean {
        val result = playlistPreferences.addSongToPlaylist(playlistId, songId)
        loadPlaylists()
        return result
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long): Boolean {
        val result = playlistPreferences.removeSongFromPlaylist(playlistId, songId)
        loadPlaylists()
        return result
    }

    fun playPlaylist(playlist: Playlist, startSong: Song? = null) {
        val songMap = _songs.value.associateBy { it.id }
        val playlistSongs = playlist.songIds.mapNotNull { songMap[it] }
        if (playlistSongs.isNotEmpty()) {
            val songToPlay = startSong ?: playlistSongs.first()
            musicControllerManager.playSong(songToPlay, playlistSongs)
        }
    }

    fun skipNext() {
        musicControllerManager.skipToNext()
    }

    fun skipPrevious() {
        musicControllerManager.skipToPrevious()
    }

    fun toggleShuffle() {
        musicControllerManager.toggleShuffle()
    }

    fun toggleRepeat() {
        musicControllerManager.toggleRepeat()
    }

    fun setPlaybackSpeed(speed: Float) {
        musicControllerManager.setPlaybackSpeed(speed)
    }

    fun startSleepTimer(minutes: Int) {
        musicControllerManager.startSleepTimer(minutes)
    }

    fun startEndOfTrackSleepTimer() {
        musicControllerManager.startEndOfTrackSleepTimer()
    }

    fun addSleepTimerMinutes(minutes: Int) {
        musicControllerManager.addSleepTimerMinutes(minutes)
    }

    fun stopSleepTimer() {
        musicControllerManager.stopSleepTimer()
    }

    fun getSavedPosition(songId: Long): Long {
        return musicControllerManager.getSavedPosition(songId)
    }

    fun toggleThemeMode() {
        val nextMode = when (_themeMode.value) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(nextMode)
    }

    fun setThemeMode(mode: ThemeMode) {
        themePreferences.setThemeMode(mode)
        _themeMode.value = mode
    }

    override fun onCleared() {
        musicControllerManager.release()
        super.onCleared()
    }
}
