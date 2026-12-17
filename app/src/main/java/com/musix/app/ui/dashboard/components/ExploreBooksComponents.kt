package com.musix.app.ui.dashboard.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musix.app.data.model.Audiobook
import com.musix.app.data.model.AudiobookChapter
import com.musix.app.data.model.ChapterDownloadState
import com.musix.app.ui.dashboard.ExploreUiState
import com.musix.app.ui.theme.MusixTheme
import com.musix.app.util.TimeUtils
import java.util.Locale

private val EXPLORE_CATEGORIES = listOf(
    "Popular",
    "Downloaded",
    "Fiction",
    "Mystery",
    "Science Fiction",
    "Philosophy",
    "History",
    "Poetry"
)

@Composable
fun ExploreBooksSection(
    exploreState: ExploreUiState,
    onSelectCategory: (String) -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onBookClick: (Audiobook) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MusixTheme.colors
    val downloadedIds = exploreState.downloadedBooks.associateBy { it.id }

    val displayedBooks = if (exploreState.selectedCategory == "Downloaded") {
        val q = exploreState.searchQuery.trim()
        if (q.isEmpty()) {
            exploreState.downloadedBooks
        } else {
            exploreState.downloadedBooks.filter {
                it.title.contains(q, ignoreCase = true) || it.author.contains(q, ignoreCase = true)
            }
        }
    } else {
        exploreState.books
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(EXPLORE_CATEGORIES) { category ->
                val isSelected = exploreState.selectedCategory == category
                val label = if (category == "Downloaded" && exploreState.downloadedBooks.isNotEmpty()) {
                    "Downloaded (${exploreState.downloadedBooks.size})"
                } else {
                    category
                }
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) colors.secondaryContainer else colors.surface,
                    border = BorderStroke(
                        width = 0.8.dp,
                        color = if (isSelected) colors.secondary else colors.border
                    )
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.secondary else colors.secondaryText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (exploreState.isLoading && displayedBooks.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colors.accent,
                trackColor = colors.progressTrack
            )
        }

        if (exploreState.errorMessage != null && displayedBooks.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = colors.secondaryContainer,
                border = BorderStroke(0.8.dp, colors.secondary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = exploreState.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.secondary
                        )
                    }
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss error",
                            tint = colors.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        when {
            exploreState.isLoading && displayedBooks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = colors.accent)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Fetching free public-domain audiobooks…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            exploreState.errorMessage != null && displayedBooks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Could not reach LibriVox catalog",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = exploreState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry", color = colors.onAccent, fontWeight = FontWeight.Bold)
                            }
                            if (exploreState.downloadedBooks.isNotEmpty()) {
                                TextButton(onClick = { onSelectCategory("Downloaded") }) {
                                    Text(
                                        text = "View Downloaded",
                                        color = colors.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            displayedBooks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (exploreState.selectedCategory == "Downloaded") {
                                "No Downloaded Audiobooks"
                            } else {
                                "No Matching Audiobooks"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (exploreState.selectedCategory == "Downloaded") {
                                "Open any free book in Popular and download chapters for offline listening."
                            } else {
                                "Try another title, author, or category."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(displayedBooks, key = { it.id }) { book ->
                        val offlineCopy = downloadedIds[book.id]
                        AudiobookListItem(
                            book = book,
                            offlineChaptersCount = offlineCopy?.chapters?.size ?: 0,
                            onClick = { onBookClick(book) }
                        )
                    }
                    item {
                        Text(
                            text = "Free public-domain audiobooks powered by LibriVox & Internet Archive",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudiobookListItem(
    book: Audiobook,
    offlineChaptersCount: Int,
    onClick: () -> Unit
) {
    val colors = MusixTheme.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(0.8.dp, colors.border, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackCoverArt(
                albumArtUri = Uri.parse(book.coverArtUrl),
                contentDescription = book.title,
                modifier = Modifier.size(56.dp),
                cornerRadius = 10.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (offlineChaptersCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                text = "Offline • $offlineChaptersCount ch",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (book.downloads > 0L) {
                        Text(
                            text = "${formatPlayCount(book.downloads)} plays",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Open audiobook",
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AudiobookDetailDialog(
    book: Audiobook,
    isLoadingChapters: Boolean,
    chaptersError: String?,
    downloadErrorMessage: String?,
    currentPlayingSongId: Long?,
    isPlaying: Boolean,
    savedTrackPositions: Map<Long, Long>,
    chapterDownloads: Map<Long, ChapterDownloadState>,
    onRetryLoadChapters: () -> Unit,
    onDismissDownloadError: () -> Unit,
    onPlayChapter: (AudiobookChapter) -> Unit,
    onDownloadChapter: (AudiobookChapter) -> Unit,
    onDeleteChapter: (AudiobookChapter) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MusixTheme.colors
    val nestedSurface = colors.nestedSurface

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) colors.card else colors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackCoverArt(
                    albumArtUri = Uri.parse(book.coverArtUrl),
                    contentDescription = book.title,
                    modifier = Modifier.size(56.dp),
                    cornerRadius = 10.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = book.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (book.description.isNotBlank()) {
                    Text(
                        text = book.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (book.chapters.isNotEmpty()) {
                    Button(
                        onClick = { onPlayChapter(book.chapters.first()) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Play Book (${book.chapters.size} chapters)",
                            color = colors.onAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (downloadErrorMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.secondaryContainer,
                        border = BorderStroke(0.8.dp, colors.secondary)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = downloadErrorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = onDismissDownloadError,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss download error",
                                    tint = colors.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                when {
                    isLoadingChapters -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Loading chapters…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    }

                    chaptersError != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = chaptersError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TextButton(onClick = onRetryLoadChapters) {
                                Text("Retry", color = colors.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    book.chapters.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No playable MP3 chapters found for this book.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(book.chapters, key = { it.id }) { chapter ->
                                val isCurrent = currentPlayingSongId == chapter.id
                                val savedPos = savedTrackPositions[chapter.id] ?: 0L
                                val dlState = chapterDownloads[chapter.id] ?: ChapterDownloadState.NotDownloaded

                                Surface(
                                    onClick = { onPlayChapter(chapter) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrent) nestedSurface else colors.surface,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isCurrent) colors.accent else colors.border
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrent && isPlaying) {
                                                Icons.Default.GraphicEq
                                            } else {
                                                Icons.Default.PlayArrow
                                            },
                                            contentDescription = "Play chapter",
                                            tint = if (isCurrent) colors.accent else colors.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = chapter.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCurrent) colors.accent else colors.primaryText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (chapter.durationMs > 0L) {
                                                    Text(
                                                        text = TimeUtils.formatDuration(chapter.durationMs),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.secondaryText
                                                    )
                                                }
                                                if (savedPos > 3000L) {
                                                    Text(
                                                        text = "• Resume ${TimeUtils.formatDuration(savedPos)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.secondary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                if (dlState is ChapterDownloadState.Downloaded) {
                                                    Text(
                                                        text = "• Offline",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.secondary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        when (dlState) {
                                            is ChapterDownloadState.NotDownloaded -> {
                                                IconButton(
                                                    onClick = { onDownloadChapter(chapter) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Download,
                                                        contentDescription = "Download chapter",
                                                        tint = colors.accent,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }

                                            is ChapterDownloadState.Downloading -> {
                                                Box(
                                                    modifier = Modifier.size(32.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (dlState.progress > 0f) {
                                                        CircularProgressIndicator(
                                                            progress = { dlState.progress },
                                                            modifier = Modifier.size(20.dp),
                                                            strokeWidth = 2.dp,
                                                            color = colors.accent
                                                        )
                                                    } else {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(20.dp),
                                                            strokeWidth = 2.dp,
                                                            color = colors.accent
                                                        )
                                                    }
                                                }
                                            }

                                            is ChapterDownloadState.Downloaded -> {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "Downloaded",
                                                        tint = colors.secondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    IconButton(
                                                        onClick = { onDeleteChapter(chapter) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DeleteOutline,
                                                            contentDescription = "Remove download",
                                                            tint = colors.secondaryText,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = nestedSurface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Close", color = colors.primaryText)
            }
        }
    )
}

private fun formatPlayCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(Locale.US, "%.0fK", count / 1_000.0)
        else -> count.toString()
    }
}
