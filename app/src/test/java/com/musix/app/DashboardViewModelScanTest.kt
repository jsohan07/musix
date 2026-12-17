package com.musix.app

import android.net.Uri
import com.google.common.truth.Truth.assertThat
import com.musix.app.data.model.Audiobook
import com.musix.app.data.model.AudiobookChapter
import com.musix.app.data.model.ChapterDownloadState
import com.musix.app.data.model.Song
import com.musix.app.data.preferences.ThemeMode
import com.musix.app.data.remote.AppUpdateChecker
import com.musix.app.data.remote.AppUpdateInfo
import com.musix.app.data.remote.AudiobookServiceException
import com.musix.app.data.remote.UpdateCheckResult
import com.musix.app.data.repository.AudioLibraryRepository
import com.musix.app.data.repository.AudiobookRepository
import com.musix.app.data.repository.PlaylistRepository
import com.musix.app.data.repository.ThemeRepository
import com.musix.app.playback.MusicControllerManager
import com.musix.app.playback.PlaybackUiState
import com.musix.app.playback.SleepTimerState
import com.musix.app.ui.dashboard.DashboardViewModel
import java.io.File
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelScanTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun fakeSong(id: Long, title: String): Song {
        val dummyUri = mock(Uri::class.java)
        return Song(
            id = id,
            title = title,
            artist = "Artist",
            album = "Album",
            duration = 120_000L,
            contentUri = dummyUri,
            albumArtUri = null
        )
    }

    private fun createViewModel(
        audioLibraryRepository: AudioLibraryRepository,
        audiobookRepository: AudiobookRepository? = null,
        appUpdateChecker: AppUpdateChecker? = null
    ): DashboardViewModel {
        val playlistRepository = mock(PlaylistRepository::class.java)
        `when`(playlistRepository.getPlaylists()).thenReturn(emptyList())

        val themeRepository = mock(ThemeRepository::class.java)
        `when`(themeRepository.getThemeMode()).thenReturn(ThemeMode.SYSTEM)

        val controllerManager = mock(MusicControllerManager::class.java)
        `when`(controllerManager.uiState).thenReturn(MutableStateFlow(PlaybackUiState()))
        `when`(controllerManager.sleepTimerState).thenReturn(MutableStateFlow(SleepTimerState()))
        `when`(controllerManager.getLastPlayedSongId()).thenReturn(null)

        return DashboardViewModel(
            audioLibraryRepository = audioLibraryRepository,
            playlistRepository = playlistRepository,
            themeRepository = themeRepository,
            audiobookRepository = audiobookRepository,
            appUpdateChecker = appUpdateChecker,
            controllerFactory = { controllerManager }
        )
    }

    @Test
    fun onPermissionResult_refreshesAudioFilesOnColdAndHotStart() = runTest(testDispatcher) {
        val song1 = fakeSong(1L, "Track One")
        val song2 = fakeSong(2L, "Track Two")
        var currentLibrary = listOf(song1)
        var scanCount = 0

        val repository = object : AudioLibraryRepository {
            override suspend fun scanAudioFiles(): List<Song> {
                scanCount++
                return currentLibrary
            }
        }

        val viewModel = createViewModel(repository)

        // Cold start: onStart -> onPermissionResult(true)
        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertThat(scanCount).isEqualTo(1)
        assertThat(viewModel.songs.value).containsExactly(song1)

        // Hot start after new audio file is added while app was backgrounded
        currentLibrary = listOf(song1, song2)
        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertThat(scanCount).isEqualTo(2)
        assertThat(viewModel.songs.value).containsExactly(song1, song2).inOrder()
    }

    @Test
    fun onPermissionResult_false_clearsSongsAndUpdatesPermissionState() = runTest(testDispatcher) {
        val song1 = fakeSong(1L, "Track One")
        val repository = object : AudioLibraryRepository {
            override suspend fun scanAudioFiles(): List<Song> = listOf(song1)
        }

        val viewModel = createViewModel(repository)

        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertThat(viewModel.hasStoragePermission.value).isTrue()
        assertThat(viewModel.songs.value).containsExactly(song1)

        viewModel.onPermissionResult(false)
        assertThat(viewModel.hasStoragePermission.value).isFalse()
        assertThat(viewModel.songs.value).isEmpty()
    }

    @Test
    fun loadExploreBooksIfNeeded_loadsCatalogAndBookChapters() = runTest(testDispatcher) {
        val book = Audiobook(id = "art_of_war_librivox", title = "The Art of War", author = "Sun Tzu")
        val chapter = AudiobookChapter(
            id = -100L,
            bookId = book.id,
            chapterNumber = 1,
            title = "01 Laying Plans",
            author = book.author,
            bookTitle = book.title,
            durationMs = 507_000L,
            streamUrl = "https://archive.org/download/art_of_war_librivox/art_of_war_01_sun_tzu.mp3",
            coverArtUrl = book.coverArtUrl,
            fileName = "art_of_war_01_sun_tzu.mp3"
        )

        val audioRepo = object : AudioLibraryRepository {
            override suspend fun scanAudioFiles(): List<Song> = emptyList()
        }
        val bookRepo = object : AudiobookRepository {
            override suspend fun browseAudiobooks(query: String, category: String?): List<Audiobook> = listOf(book)
            override suspend fun getBookDetailsWithChapters(book: Audiobook): Audiobook = book.copy(chapters = listOf(chapter))
            override suspend fun downloadChapter(book: Audiobook, chapter: AudiobookChapter, onProgress: (Float) -> Unit): File =
                throw UnsupportedOperationException()
            override fun deleteDownloadedChapter(bookId: String, fileName: String) {}
            override fun getDownloadedChapterFile(bookId: String, fileName: String): File? = null
            override fun getDownloadedBooks(): List<Audiobook> = emptyList()
        }

        val viewModel = createViewModel(audioRepo, bookRepo)
        viewModel.loadExploreBooksIfNeeded()
        advanceUntilIdle()

        assertThat(viewModel.exploreState.value.books).containsExactly(book)
        assertThat(viewModel.exploreState.value.errorMessage).isNull()

        viewModel.openBookDetails(book)
        advanceUntilIdle()

        assertThat(viewModel.exploreState.value.selectedBook?.chapters).containsExactly(chapter)
        assertThat(viewModel.exploreState.value.isLoadingChapters).isFalse()
    }

    @Test
    fun browseAndDownloadErrors_exposeFriendlyMessagesAndResetCleanly() = runTest(testDispatcher) {
        val book = Audiobook(id = "art_of_war_librivox", title = "The Art of War", author = "Sun Tzu")
        val chapter = AudiobookChapter(
            id = -100L,
            bookId = book.id,
            chapterNumber = 1,
            title = "01 Laying Plans",
            author = book.author,
            bookTitle = book.title,
            durationMs = 507_000L,
            streamUrl = "https://archive.org/download/art_of_war_librivox/art_of_war_01_sun_tzu.mp3",
            coverArtUrl = book.coverArtUrl,
            fileName = "art_of_war_01_sun_tzu.mp3"
        )
        var failWithOffline = true

        val audioRepo = object : AudioLibraryRepository {
            override suspend fun scanAudioFiles(): List<Song> = emptyList()
        }
        val bookRepo = object : AudiobookRepository {
            override suspend fun browseAudiobooks(query: String, category: String?): List<Audiobook> {
                if (failWithOffline) throw UnknownHostException("archive.org")
                throw AudiobookServiceException(503, "Service Unavailable")
            }

            override suspend fun getBookDetailsWithChapters(book: Audiobook): Audiobook =
                book.copy(chapters = listOf(chapter))

            override suspend fun downloadChapter(
                book: Audiobook,
                chapter: AudiobookChapter,
                onProgress: (Float) -> Unit
            ): File = throw UnknownHostException("archive.org")

            override fun deleteDownloadedChapter(bookId: String, fileName: String) {}
            override fun getDownloadedChapterFile(bookId: String, fileName: String): File? = null
            override fun getDownloadedBooks(): List<Audiobook> = emptyList()
        }

        val viewModel = createViewModel(audioRepo, bookRepo)
        viewModel.loadExploreBooksIfNeeded()
        advanceUntilIdle()

        assertThat(viewModel.exploreState.value.errorMessage).contains("offline")
        viewModel.dismissExploreError()
        assertThat(viewModel.exploreState.value.errorMessage).isNull()

        failWithOffline = false
        viewModel.refreshExploreBooks()
        advanceUntilIdle()
        assertThat(viewModel.exploreState.value.errorMessage).contains("temporarily busy")

        viewModel.downloadAudiobookChapter(book, chapter)
        advanceUntilIdle()
        assertThat(viewModel.exploreState.value.chapterDownloads[chapter.id])
            .isEqualTo(ChapterDownloadState.NotDownloaded)
        assertThat(viewModel.exploreState.value.downloadErrorMessage).contains("offline")

        viewModel.dismissDownloadError()
        assertThat(viewModel.exploreState.value.downloadErrorMessage).isNull()
    }

    @Test
    fun checkForAppUpdate_handlesOptionalForcedAndOfflineStates() = runTest(testDispatcher) {
        val audioRepo = object : AudioLibraryRepository {
            override suspend fun scanAudioFiles(): List<Song> = emptyList()
        }

        val optionalChecker = object : AppUpdateChecker(1) {
            override suspend fun checkForUpdate(manifestUrl: String): UpdateCheckResult {
                return UpdateCheckResult.UpdateAvailable(
                    info = AppUpdateInfo(
                        latestVersionCode = 2,
                        latestVersionName = "1.0.1",
                        minSupportedVersionCode = 1,
                        downloadUrl = "https://example.com/musix.apk",
                        releaseNotes = "Fixes"
                    ),
                    isForced = false
                )
            }
        }
        val optionalVm = createViewModel(audioRepo, appUpdateChecker = optionalChecker)
        optionalVm.checkForAppUpdate("https://example.com/version.json")
        advanceUntilIdle()
        assertThat(optionalVm.updatePrompt.value?.isForced).isFalse()

        optionalVm.dismissUpdatePrompt()
        assertThat(optionalVm.updatePrompt.value).isNull()

        val forcedChecker = object : AppUpdateChecker(1) {
            override suspend fun checkForUpdate(manifestUrl: String): UpdateCheckResult {
                return UpdateCheckResult.UpdateAvailable(
                    info = AppUpdateInfo(
                        latestVersionCode = 3,
                        latestVersionName = "1.1.0",
                        minSupportedVersionCode = 2,
                        downloadUrl = "https://example.com/musix.apk",
                        releaseNotes = "Required"
                    ),
                    isForced = true
                )
            }
        }
        val forcedVm = createViewModel(audioRepo, appUpdateChecker = forcedChecker)
        forcedVm.checkForAppUpdate("https://example.com/version.json")
        advanceUntilIdle()
        assertThat(forcedVm.updatePrompt.value?.isForced).isTrue()

        forcedVm.dismissUpdatePrompt()
        assertThat(forcedVm.updatePrompt.value).isNotNull()
    }
}
