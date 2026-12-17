package com.musix.app

import android.app.Application
import android.content.Context
import com.musix.app.data.preferences.PlaylistPreferences
import com.musix.app.data.preferences.ThemePreferences
import com.musix.app.data.remote.AppUpdateChecker
import com.musix.app.data.remote.LibriVoxApiClient
import com.musix.app.data.repository.AudioLibraryRepository
import com.musix.app.data.repository.AudiobookRepository
import com.musix.app.data.repository.LibriVoxAudiobookRepository
import com.musix.app.data.repository.LocalPlaylistRepository
import com.musix.app.data.repository.LocalThemeRepository
import com.musix.app.data.repository.MediaStoreAudioLibraryRepository
import com.musix.app.data.repository.PlaylistRepository
import com.musix.app.data.repository.ThemeRepository
import com.musix.app.data.scanner.AudioScanner
import com.musix.app.playback.MusicControllerManager
import kotlinx.coroutines.CoroutineScope

/**
 * Lightweight dependency container providing shared repositories and controllers
 * across the application lifecycle.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val audioLibraryRepository: AudioLibraryRepository by lazy {
        MediaStoreAudioLibraryRepository(AudioScanner(appContext))
    }

    val playlistRepository: PlaylistRepository by lazy {
        LocalPlaylistRepository(PlaylistPreferences(appContext))
    }

    val themeRepository: ThemeRepository by lazy {
        LocalThemeRepository(ThemePreferences(appContext))
    }

    val audiobookRepository: AudiobookRepository by lazy {
        LibriVoxAudiobookRepository(LibriVoxApiClient(), appContext)
    }

    val appUpdateChecker: AppUpdateChecker by lazy {
        AppUpdateChecker()
    }

    fun createMusicControllerManager(scope: CoroutineScope): MusicControllerManager {
        return MusicControllerManager(appContext, scope)
    }
}

/**
 * Application entry point initializing the [AppContainer].
 */
class MusixApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
