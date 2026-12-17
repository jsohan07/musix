package com.musix.app.data.repository

import com.musix.app.data.model.Song
import com.musix.app.data.scanner.AudioScanner

/**
 * Abstraction for accessing locally stored audio tracks.
 */
interface AudioLibraryRepository {
    suspend fun scanAudioFiles(): List<Song>
}

/**
 * MediaStore-backed implementation of [AudioLibraryRepository].
 */
class MediaStoreAudioLibraryRepository(
    private val audioScanner: AudioScanner
) : AudioLibraryRepository {
    override suspend fun scanAudioFiles(): List<Song> = audioScanner.scanAudioFiles()
}
