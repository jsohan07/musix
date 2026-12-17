package com.musix.app.data.model

import android.net.Uri
import java.io.File

/**
 * Represents a public-domain audiobook discovered via LibriVox / Internet Archive.
 */
data class Audiobook(
    val id: String,
    val title: String,
    val author: String,
    val description: String = "",
    val coverArtUrl: String = "https://archive.org/services/img/$id",
    val downloads: Long = 0L,
    val chapters: List<AudiobookChapter> = emptyList()
)

/**
 * Represents a playable or downloaded chapter within an [Audiobook].
 */
data class AudiobookChapter(
    val id: Long,
    val bookId: String,
    val chapterNumber: Int,
    val title: String,
    val author: String,
    val bookTitle: String,
    val durationMs: Long,
    val streamUrl: String,
    val coverArtUrl: String,
    val fileName: String,
    val sizeBytes: Long = 0L
) {
    /**
     * Converts this chapter into a [Song] for unified Media3 playback, bookmarking,
     * speed control, and sleep timer support. Uses [localFilePath] when available offline.
     */
    fun toSong(localFilePath: String? = null): Song {
        val playableUri = if (!localFilePath.isNullOrBlank()) {
            Uri.fromFile(File(localFilePath))
        } else {
            Uri.parse(streamUrl)
        }
        return Song(
            id = id,
            title = title,
            artist = author,
            album = bookTitle,
            duration = durationMs,
            contentUri = playableUri,
            albumArtUri = Uri.parse(coverArtUrl)
        )
    }
}

/**
 * Download state for a specific audiobook chapter.
 */
sealed class ChapterDownloadState {
    data object NotDownloaded : ChapterDownloadState()
    data class Downloading(val progress: Float) : ChapterDownloadState()
    data class Downloaded(val filePath: String) : ChapterDownloadState()
}
