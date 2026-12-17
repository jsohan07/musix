package com.musix.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.musix.app.MusixApplication
import com.musix.app.data.model.Audiobook
import com.musix.app.data.model.AudiobookChapter
import com.musix.app.data.model.ChapterDownloadState
import com.musix.app.data.model.Playlist
import com.musix.app.data.model.Song
import com.musix.app.data.preferences.ThemeMode
import com.musix.app.data.remote.AppUpdateChecker
import com.musix.app.data.remote.AudiobookServiceException
import com.musix.app.data.remote.UpdateCheckResult
import com.musix.app.data.repository.AudioLibraryRepository
import com.musix.app.data.repository.AudiobookRepository
import com.musix.app.data.repository.PlaylistRepository
import com.musix.app.data.repository.ThemeRepository
import com.musix.app.playback.MusicControllerManager
import com.musix.app.playback.PlaybackUiState
import com.musix.app.playback.SleepTimerState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class ExploreUiState(
    val books: List<Audiobook> = emptyList(),
    val downloadedBooks: List<Audiobook> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "Popular",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedBook: Audiobook? = null,
    val isLoadingChapters: Boolean = false,
    val chaptersError: String? = null,
    val downloadErrorMessage: String? = null,
    val chapterDownloads: Map<Long, ChapterDownloadState> = emptyMap()
)

class DashboardViewModel(
    private val audioLibraryRepository: AudioLibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val themeRepository: ThemeRepository,
    private val audiobookRepository: AudiobookRepository? = null,
    private val appUpdateChecker: AppUpdateChecker? = null,
    controllerFactory: (CoroutineScope) -> MusicControllerManager
) : ViewModel() {

    private val musicControllerManager: MusicControllerManager = controllerFactory(viewModelScope)

    val playbackState: StateFlow<PlaybackUiState> = musicControllerManager.uiState
    val sleepTimerState: StateFlow<SleepTimerState> = musicControllerManager.sleepTimerState

    private val _themeMode = MutableStateFlow(themeRepository.getThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasStoragePermission = MutableStateFlow(false)
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    private val _exploreState = MutableStateFlow(ExploreUiState())
    val exploreState: StateFlow<ExploreUiState> = _exploreState.asStateFlow()

    private val _updatePrompt = MutableStateFlow<UpdateCheckResult.UpdateAvailable?>(null)
    val updatePrompt: StateFlow<UpdateCheckResult.UpdateAvailable?> = _updatePrompt.asStateFlow()

    private var lastUpdateCheckTimeMs = 0L
    private var scanJob: Job? = null
    private var exploreLoadJob: Job? = null
    private var exploreSearchJob: Job? = null
    private var chapterLoadJob: Job? = null
    private val activeDownloadJobs = mutableMapOf<Long, Job>()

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

    init {
        loadPlaylists()
        refreshDownloadedBooks()
    }

    fun loadPlaylists() {
        _playlists.value = playlistRepository.getPlaylists()
    }

    fun onPermissionResult(isGranted: Boolean) {
        _hasStoragePermission.value = isGranted
        if (isGranted) {
            scanMusic()
        } else {
            scanJob?.cancel()
            _isScanning.value = false
            _songs.value = emptyList()
        }
    }

    fun scanMusic() {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            _isScanning.value = true
            try {
                val scanned = audioLibraryRepository.scanAudioFiles()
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

    fun createPlaylist(name: String): Playlist {
        val created = playlistRepository.createPlaylist(name)
        loadPlaylists()
        return created
    }

    fun deletePlaylist(playlistId: String) {
        playlistRepository.deletePlaylist(playlistId)
        loadPlaylists()
    }

    fun addSongToPlaylist(playlistId: String, songId: Long): Boolean {
        val result = playlistRepository.addSongToPlaylist(playlistId, songId)
        loadPlaylists()
        return result
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long): Boolean {
        val result = playlistRepository.removeSongFromPlaylist(playlistId, songId)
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
        themeRepository.setThemeMode(mode)
        _themeMode.value = mode
    }

    // --- Explore Free Audiobooks (LibriVox / Internet Archive) ---

    fun refreshDownloadedBooks() {
        val repo = audiobookRepository ?: return
        val downloaded = repo.getDownloadedBooks()
        _exploreState.value = _exploreState.value.copy(downloadedBooks = downloaded)
    }

    fun loadExploreBooksIfNeeded() {
        refreshDownloadedBooks()
        val state = _exploreState.value
        if (state.books.isEmpty() && !state.isLoading && state.selectedCategory != "Downloaded") {
            fetchExploreBooks(query = state.searchQuery, category = state.selectedCategory)
        }
    }

    fun refreshExploreBooks() {
        refreshDownloadedBooks()
        val state = _exploreState.value
        if (state.selectedCategory != "Downloaded") {
            fetchExploreBooks(query = state.searchQuery, category = state.selectedCategory)
        }
    }

    fun onExploreSearchQueryChanged(query: String) {
        _exploreState.value = _exploreState.value.copy(searchQuery = query)
        exploreSearchJob?.cancel()
        if (_exploreState.value.selectedCategory == "Downloaded") return
        exploreSearchJob = viewModelScope.launch {
            delay(400L)
            fetchExploreBooks(query = query, category = _exploreState.value.selectedCategory)
        }
    }

    fun selectExploreCategory(category: String) {
        _exploreState.value = _exploreState.value.copy(
            selectedCategory = category,
            errorMessage = null
        )
        refreshDownloadedBooks()
        if (category == "Downloaded") {
            exploreLoadJob?.cancel()
            _exploreState.value = _exploreState.value.copy(isLoading = false)
        } else {
            fetchExploreBooks(query = _exploreState.value.searchQuery, category = category)
        }
    }

    private fun fetchExploreBooks(query: String, category: String) {
        val repo = audiobookRepository ?: return
        exploreLoadJob?.cancel()
        exploreLoadJob = viewModelScope.launch {
            _exploreState.value = _exploreState.value.copy(
                isLoading = true,
                errorMessage = null
            )
            try {
                val apiCategory = if (category == "Popular" || category == "Downloaded") null else category
                val fetched = repo.browseAudiobooks(query = query, category = apiCategory)
                _exploreState.value = _exploreState.value.copy(
                    books = fetched,
                    isLoading = false,
                    errorMessage = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _exploreState.value = _exploreState.value.copy(
                    isLoading = false,
                    errorMessage = toFriendlyNetworkError(
                        e,
                        "Unable to load free audiobooks. Please try again."
                    )
                )
            }
        }
    }

    fun openBookDetails(book: Audiobook) {
        val repo = audiobookRepository ?: return
        chapterLoadJob?.cancel()

        val initialChapters = book.chapters
        _exploreState.value = _exploreState.value.copy(
            selectedBook = book,
            isLoadingChapters = initialChapters.isEmpty(),
            chaptersError = null,
            chapterDownloads = resolveDownloadStates(initialChapters, _exploreState.value.chapterDownloads)
        )

        if (initialChapters.isNotEmpty()) return

        chapterLoadJob = viewModelScope.launch {
            try {
                val detailed = repo.getBookDetailsWithChapters(book)
                _exploreState.value = _exploreState.value.copy(
                    selectedBook = detailed,
                    isLoadingChapters = false,
                    chaptersError = null,
                    chapterDownloads = resolveDownloadStates(detailed.chapters, _exploreState.value.chapterDownloads)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Fallback to offline downloaded chapters if available
                val offlineBook = repo.getDownloadedBooks().find { it.id == book.id }
                if (offlineBook != null && offlineBook.chapters.isNotEmpty()) {
                    _exploreState.value = _exploreState.value.copy(
                        selectedBook = offlineBook,
                        isLoadingChapters = false,
                        chaptersError = null,
                        chapterDownloads = resolveDownloadStates(offlineBook.chapters, _exploreState.value.chapterDownloads)
                    )
                } else {
                    _exploreState.value = _exploreState.value.copy(
                        isLoadingChapters = false,
                        chaptersError = toFriendlyNetworkError(
                            e,
                            "Unable to load audiobook chapters. Please try again."
                        )
                    )
                }
            }
        }
    }

    fun dismissBookDetails() {
        chapterLoadJob?.cancel()
        _exploreState.value = _exploreState.value.copy(
            selectedBook = null,
            isLoadingChapters = false,
            chaptersError = null,
            downloadErrorMessage = null
        )
    }

    fun dismissExploreError() {
        _exploreState.value = _exploreState.value.copy(errorMessage = null)
    }

    fun dismissDownloadError() {
        _exploreState.value = _exploreState.value.copy(downloadErrorMessage = null)
    }

    fun dismissPlaybackError() {
        musicControllerManager.dismissPlaybackError()
    }

    fun checkForAppUpdate(manifestUrl: String, forceCheck: Boolean = false) {
        val checker = appUpdateChecker ?: return
        if (!manifestUrl.trim().startsWith("https://")) return
        if (_updatePrompt.value != null) return

        val now = System.currentTimeMillis()
        if (!forceCheck && lastUpdateCheckTimeMs > 0L && now - lastUpdateCheckTimeMs < 15 * 60 * 1000L) {
            return
        }
        lastUpdateCheckTimeMs = now

        viewModelScope.launch {
            try {
                when (val result = checker.checkForUpdate(manifestUrl)) {
                    is UpdateCheckResult.UpdateAvailable -> _updatePrompt.value = result
                    is UpdateCheckResult.UpToDate -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Allow retry on next foreground if previous attempt failed offline
                lastUpdateCheckTimeMs = 0L
            }
        }
    }

    fun dismissUpdatePrompt() {
        if (_updatePrompt.value?.isForced == false) {
            _updatePrompt.value = null
        }
    }

    fun playAudiobookChapter(book: Audiobook, chapter: AudiobookChapter) {
        val chapters = book.chapters.ifEmpty { listOf(chapter) }
        val chapterSongs = chapters.map { ch ->
            val localFile = audiobookRepository?.getDownloadedChapterFile(book.id, ch.fileName)
            ch.toSong(localFilePath = localFile?.absolutePath)
        }
        val targetSong = chapterSongs.find { it.id == chapter.id } ?: chapterSongs.first()
        musicControllerManager.playSong(targetSong, chapterSongs)
    }

    fun downloadAudiobookChapter(book: Audiobook, chapter: AudiobookChapter) {
        val repo = audiobookRepository ?: return
        if (activeDownloadJobs[chapter.id]?.isActive == true) return

        activeDownloadJobs[chapter.id] = viewModelScope.launch {
            _exploreState.value = _exploreState.value.copy(downloadErrorMessage = null)
            updateChapterDownloadState(chapter.id, ChapterDownloadState.Downloading(0f))
            try {
                val file = repo.downloadChapter(book, chapter) { progress ->
                    updateChapterDownloadState(chapter.id, ChapterDownloadState.Downloading(progress))
                }
                updateChapterDownloadState(chapter.id, ChapterDownloadState.Downloaded(file.absolutePath))
                refreshDownloadedBooks()
            } catch (e: CancellationException) {
                updateChapterDownloadState(chapter.id, ChapterDownloadState.NotDownloaded)
                throw e
            } catch (e: Exception) {
                updateChapterDownloadState(chapter.id, ChapterDownloadState.NotDownloaded)
                _exploreState.value = _exploreState.value.copy(
                    downloadErrorMessage = toFriendlyNetworkError(
                        e,
                        "Failed to download \"${chapter.title}\". Please try again."
                    )
                )
            } finally {
                activeDownloadJobs.remove(chapter.id)
            }
        }
    }

    fun deleteDownloadedChapter(book: Audiobook, chapter: AudiobookChapter) {
        val repo = audiobookRepository ?: return
        activeDownloadJobs.remove(chapter.id)?.cancel()
        repo.deleteDownloadedChapter(book.id, chapter.fileName)
        updateChapterDownloadState(chapter.id, ChapterDownloadState.NotDownloaded)
        refreshDownloadedBooks()

        if (_exploreState.value.selectedCategory == "Downloaded") {
            val updatedOfflineBook = _exploreState.value.downloadedBooks.find { it.id == book.id }
            if (updatedOfflineBook == null) {
                dismissBookDetails()
            } else if (_exploreState.value.selectedBook?.id == book.id) {
                _exploreState.value = _exploreState.value.copy(selectedBook = updatedOfflineBook)
            }
        }
    }

    private fun resolveDownloadStates(
        chapters: List<AudiobookChapter>,
        existing: Map<Long, ChapterDownloadState>
    ): Map<Long, ChapterDownloadState> {
        val repo = audiobookRepository ?: return existing
        val updated = existing.toMutableMap()
        chapters.forEach { ch ->
            val current = updated[ch.id]
            if (current !is ChapterDownloadState.Downloading) {
                val file = repo.getDownloadedChapterFile(ch.bookId, ch.fileName)
                updated[ch.id] = if (file != null) {
                    ChapterDownloadState.Downloaded(file.absolutePath)
                } else {
                    ChapterDownloadState.NotDownloaded
                }
            }
        }
        return updated
    }

    private fun updateChapterDownloadState(chapterId: Long, state: ChapterDownloadState) {
        val updated = _exploreState.value.chapterDownloads.toMutableMap()
        updated[chapterId] = state
        _exploreState.value = _exploreState.value.copy(chapterDownloads = updated)
    }

    private fun toFriendlyNetworkError(e: Exception, fallback: String): String {
        return when (e) {
            is UnknownHostException,
            is ConnectException -> "You appear to be offline. Check your internet connection and try again."
            is SocketTimeoutException -> "LibriVox took too long to respond. Please try again."
            is AudiobookServiceException -> when (e.statusCode) {
                404 -> "This audiobook is currently unavailable on LibriVox."
                429, in 500..599 -> "LibriVox service is temporarily busy. Please try again shortly."
                else -> fallback
            }
            is JSONException -> "Received an unexpected response from LibriVox. Please try again."
            else -> fallback
        }
    }

    override fun onCleared() {
        musicControllerManager.release()
        super.onCleared()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[APPLICATION_KEY]) as MusixApplication
                val container = app.container
                return DashboardViewModel(
                    audioLibraryRepository = container.audioLibraryRepository,
                    playlistRepository = container.playlistRepository,
                    themeRepository = container.themeRepository,
                    audiobookRepository = container.audiobookRepository,
                    appUpdateChecker = container.appUpdateChecker,
                    controllerFactory = container::createMusicControllerManager
                ) as T
            }
        }
    }
}
