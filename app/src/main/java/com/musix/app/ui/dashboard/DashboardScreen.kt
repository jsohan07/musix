package com.musix.app.ui.dashboard

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musix.app.R
import com.musix.app.data.model.Playlist
import com.musix.app.data.model.Song
import com.musix.app.ui.dashboard.components.AboutPrivacyDialog
import com.musix.app.ui.dashboard.components.AddToPlaylistDialog
import com.musix.app.ui.dashboard.components.AppUpdateDialog
import com.musix.app.ui.dashboard.components.AudiobookDetailDialog
import com.musix.app.ui.dashboard.components.CreatePlaylistDialog
import com.musix.app.ui.dashboard.components.CurrentQueueDialog
import com.musix.app.ui.dashboard.components.DashboardHeader
import com.musix.app.ui.dashboard.components.EmptyStateView
import com.musix.app.ui.dashboard.components.ExploreBooksSection
import com.musix.app.ui.dashboard.components.LibraryTab
import com.musix.app.ui.dashboard.components.NowPlayingCompactBar
import com.musix.app.ui.dashboard.components.NowPlayingHeroCard
import com.musix.app.ui.dashboard.components.PermissionRequestCard
import com.musix.app.ui.dashboard.components.PlaybackSpeedDialog
import com.musix.app.ui.dashboard.components.PlaylistDetailDialog
import com.musix.app.ui.dashboard.components.PlaylistItemCard
import com.musix.app.ui.dashboard.components.SearchBar
import com.musix.app.ui.dashboard.components.SleepTimerDialog
import com.musix.app.ui.dashboard.components.SongListItem
import com.musix.app.ui.theme.MusixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onRequestPermission: () -> Unit
) {
    val colors = MusixTheme.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val idleFocusRequester = remember { FocusRequester() }
    var searchBarBounds by remember { mutableStateOf<Rect?>(null) }
    val isImeVisible = WindowInsets.isImeVisible
    var wasImeVisible by remember { mutableStateOf(false) }

    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val songs by viewModel.filteredSongs.collectAsStateWithLifecycle()
    val allSongs by viewModel.songs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasPermission by viewModel.hasStoragePermission.collectAsStateWithLifecycle()
    val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
    val updatePrompt by viewModel.updatePrompt.collectAsStateWithLifecycle()
    val updateCheckUrl = stringResource(id = R.string.update_check_url)
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableStateOf(LibraryTab.TRACKS) }
    var isLibraryExpanded by remember { mutableStateOf(false) }
    var songForAddToPlaylist by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedPlaylistForDetail by remember { mutableStateOf<Playlist?>(null) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showAboutPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        idleFocusRequester.requestFocus()
        focusManager.clearFocus(force = true)
    }

    DisposableEffect(lifecycleOwner, updateCheckUrl) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START && updateCheckUrl.startsWith("https://")) {
                viewModel.checkForAppUpdate(updateCheckUrl)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }

    LaunchedEffect(selectedTab) {
        focusManager.clearFocus()
        if (selectedTab == LibraryTab.EXPLORE) {
            viewModel.loadExploreBooksIfNeeded()
        }
    }

    // Predictive-back friendly dismissal of active search filter before exiting app
    val activeSearchQuery = if (selectedTab == LibraryTab.EXPLORE) exploreState.searchQuery else searchQuery
    BackHandler(enabled = activeSearchQuery.isNotEmpty()) {
        if (selectedTab == LibraryTab.EXPLORE) {
            viewModel.onExploreSearchQueryChanged("")
        } else {
            viewModel.onSearchQueryChanged("")
        }
        focusManager.clearFocus()
    }

    if (showSpeedDialog) {
        PlaybackSpeedDialog(
            currentSpeed = playbackState.playbackSpeed,
            onSpeedSelected = viewModel::setPlaybackSpeed,
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            sleepTimerState = sleepTimerState,
            onStartTimer = viewModel::startSleepTimer,
            onStartEndOfTrackTimer = viewModel::startEndOfTrackSleepTimer,
            onAddMinutes = viewModel::addSleepTimerMinutes,
            onStopTimer = viewModel::stopSleepTimer,
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    if (showQueueSheet) {
        CurrentQueueDialog(
            currentSong = playbackState.currentSong,
            queue = playbackState.currentPlaylist,
            isPlaying = playbackState.isPlaying,
            onSongClick = viewModel::playSongInQueue,
            onDismiss = { showQueueSheet = false }
        )
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreatePlaylistDialog = false
            },
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }

    if (showAboutPrivacyDialog) {
        AboutPrivacyDialog(
            onOpenPrivacyPolicyUrl = { url ->
                try {
                    uriHandler.openUri(url)
                } catch (_: Exception) {
                }
            },
            onDismiss = { showAboutPrivacyDialog = false }
        )
    }

    songForAddToPlaylist?.let { song ->
        AddToPlaylistDialog(
            song = song,
            playlists = playlists,
            onAddToPlaylist = { playlistId ->
                viewModel.addSongToPlaylist(playlistId, song.id)
                songForAddToPlaylist = null
            },
            onCreatePlaylistAndAdd = { name ->
                val created = viewModel.createPlaylist(name)
                viewModel.addSongToPlaylist(created.id, song.id)
                songForAddToPlaylist = null
            },
            onDismiss = { songForAddToPlaylist = null }
        )
    }

    selectedPlaylistForDetail?.let { playlist ->
        val currentPlaylistObj = playlists.find { it.id == playlist.id } ?: playlist
        val songMap = allSongs.associateBy { it.id }
        val playlistSongs = currentPlaylistObj.songIds.mapNotNull { songMap[it] }

        PlaylistDetailDialog(
            playlist = currentPlaylistObj,
            songs = playlistSongs,
            currentPlayingSongId = playbackState.currentSong?.id,
            isPlaying = playbackState.isPlaying,
            onPlayAll = { viewModel.playPlaylist(currentPlaylistObj) },
            onPlaySong = { song -> viewModel.playPlaylist(currentPlaylistObj, song) },
            onRemoveSong = { songId -> viewModel.removeSongFromPlaylist(currentPlaylistObj.id, songId) },
            onDeletePlaylist = {
                viewModel.deletePlaylist(currentPlaylistObj.id)
                selectedPlaylistForDetail = null
            },
            onDismiss = { selectedPlaylistForDetail = null }
        )
    }

    exploreState.selectedBook?.let { selectedBook ->
        AudiobookDetailDialog(
            book = selectedBook,
            isLoadingChapters = exploreState.isLoadingChapters,
            chaptersError = exploreState.chaptersError,
            downloadErrorMessage = exploreState.downloadErrorMessage,
            currentPlayingSongId = playbackState.currentSong?.id,
            isPlaying = playbackState.isPlaying,
            savedTrackPositions = playbackState.savedTrackPositions,
            chapterDownloads = exploreState.chapterDownloads,
            onRetryLoadChapters = { viewModel.openBookDetails(selectedBook) },
            onDismissDownloadError = viewModel::dismissDownloadError,
            onPlayChapter = { chapter -> viewModel.playAudiobookChapter(selectedBook, chapter) },
            onDownloadChapter = { chapter -> viewModel.downloadAudiobookChapter(selectedBook, chapter) },
            onDeleteChapter = { chapter -> viewModel.deleteDownloadedChapter(selectedBook, chapter) },
            onDismiss = viewModel::dismissBookDetails
        )
    }

    updatePrompt?.let { update ->
        AppUpdateDialog(
            update = update,
            onUpdateClick = { url ->
                try {
                    uriHandler.openUri(url)
                } catch (_: Exception) {
                }
            },
            onDismiss = viewModel::dismissUpdatePrompt
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) {
                            val pressPos = event.changes.firstOrNull()?.position
                            val bounds = searchBarBounds
                            if (pressPos != null && bounds != null && !bounds.contains(pressPos)) {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        }
                    }
                }
                @Suppress("RedundantUnitExpression")
                Unit
            }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
            // Neutral focus anchor before SearchBar so initial window focus does not activate the input cursor
            Box(
                modifier = Modifier
                    .size(0.dp)
                    .focusRequester(idleFocusRequester)
                    .focusable()
            )
            DashboardHeader(
                totalTracks = allSongs.size,
                isScanning = if (selectedTab == LibraryTab.EXPLORE) exploreState.isLoading else isScanning,
                themeMode = themeMode,
                onToggleTheme = viewModel::toggleThemeMode,
                onRefreshClick = {
                    if (selectedTab == LibraryTab.EXPLORE) {
                        viewModel.refreshExploreBooks()
                    } else if (hasPermission) {
                        viewModel.scanMusic()
                    } else {
                        onRequestPermission()
                    }
                },
                onOpenAboutPrivacy = { showAboutPrivacyDialog = true }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SearchBar(
                query = if (selectedTab == LibraryTab.EXPLORE) exploreState.searchQuery else searchQuery,
                onQueryChange = { query ->
                    if (selectedTab == LibraryTab.EXPLORE) {
                        viewModel.onExploreSearchQueryChanged(query)
                    } else {
                        viewModel.onSearchQueryChanged(query)
                    }
                },
                placeholder = if (selectedTab == LibraryTab.EXPLORE) {
                    "Search free audiobooks, authors…"
                } else {
                    "Search tracks, artists, albums…"
                },
                onBoundsChanged = { searchBarBounds = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasPermission && selectedTab != LibraryTab.EXPLORE) {
                PermissionRequestCard(
                    onRequestPermission = onRequestPermission,
                    onOpenSettings = {
                        try {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            playbackState.playbackError?.let { playbackError ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryContainer,
                    border = BorderStroke(0.8.dp, colors.secondary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = playbackError,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = viewModel::togglePlayPause,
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
                            onClick = viewModel::dismissPlaybackError,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss playback error",
                                tint = colors.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isLibraryExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    NowPlayingHeroCard(
                        playbackState = playbackState,
                        sleepTimerState = sleepTimerState,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSeek = viewModel::seekTo,
                        onSeekForward30 = viewModel::seekForward30,
                        onSeekBackward30 = viewModel::seekBackward30,
                        onSkipNext = viewModel::skipNext,
                        onSkipPrevious = viewModel::skipPrevious,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onToggleRepeat = viewModel::toggleRepeat,
                        onOpenSpeedDialog = { showSpeedDialog = true },
                        onOpenQueue = { showQueueSheet = true },
                        onOpenSleepTimerDialog = { showSleepTimerDialog = true }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            AnimatedVisibility(
                visible = isLibraryExpanded && playbackState.currentSong != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    NowPlayingCompactBar(
                        playbackState = playbackState,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipNext,
                        onExpand = { isLibraryExpanded = false }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Draggable library header (pill grip + Tracks / Playlists / Books switcher)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var accumulatedDrag = 0f
                        detectVerticalDragGestures(
                            onDragStart = { accumulatedDrag = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                accumulatedDrag += dragAmount
                                if (accumulatedDrag < -32f) {
                                    isLibraryExpanded = true
                                } else if (accumulatedDrag > 32f) {
                                    isLibraryExpanded = false
                                }
                            }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isLibraryExpanded = !isLibraryExpanded }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.secondaryText.copy(alpha = 0.35f))
                    )
                }

                // Library Navigation Switcher (Tracks vs Playlists vs Books)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .border(0.8.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            selectedTab = LibraryTab.TRACKS
                            isLibraryExpanded = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedTab == LibraryTab.TRACKS) colors.accent else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tracks (${songs.size})",
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == LibraryTab.TRACKS) colors.onAccent else colors.secondaryText,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            selectedTab = LibraryTab.PLAYLISTS
                            isLibraryExpanded = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedTab == LibraryTab.PLAYLISTS) colors.accent else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Playlists (${playlists.size})",
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == LibraryTab.PLAYLISTS) colors.onAccent else colors.secondaryText,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            selectedTab = LibraryTab.EXPLORE
                            isLibraryExpanded = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedTab == LibraryTab.EXPLORE) colors.accent else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Books",
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == LibraryTab.EXPLORE) colors.onAccent else colors.secondaryText,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                LibraryTab.TRACKS -> {
                    if (songs.isEmpty()) {
                        EmptyStateView(
                            hasPermission = hasPermission,
                            isScanning = isScanning,
                            onRequestPermission = onRequestPermission,
                            onRefresh = viewModel::scanMusic
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(songs, key = { it.id }) { song ->
                                val isCurrent = playbackState.currentSong?.id == song.id
                                val savedPos = playbackState.savedTrackPositions[song.id] ?: 0L
                                SongListItem(
                                    song = song,
                                    isCurrentPlaying = isCurrent,
                                    isPlaying = isCurrent && playbackState.isPlaying,
                                    savedPositionMs = savedPos,
                                    onSongClick = { viewModel.playSong(song) },
                                    onAddToPlaylistClick = { songForAddToPlaylist = song }
                                )
                            }
                        }
                    }
                }

                LibraryTab.PLAYLISTS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your Playlists",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                        Button(
                            onClick = { showCreatePlaylistDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = colors.onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "New Playlist",
                                color = colors.onAccent,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (playlists.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = colors.mutedText,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No Playlists Yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Create playlists to organize audiobooks, songs, or sleep mixes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { showCreatePlaylistDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Create Playlist", color = colors.onAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val songMap = allSongs.associateBy { it.id }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(playlists, key = { it.id }) { playlist ->
                                val playlistSongs = playlist.songIds.mapNotNull { songMap[it] }
                                val totalDuration = playlistSongs.sumOf { it.duration }
                                PlaylistItemCard(
                                    playlist = playlist,
                                    songCount = playlist.songIds.size,
                                    totalDurationMs = totalDuration,
                                    onPlaylistClick = { selectedPlaylistForDetail = playlist },
                                    onPlayClick = { viewModel.playPlaylist(playlist) },
                                    onDeleteClick = { viewModel.deletePlaylist(playlist.id) }
                                )
                            }
                        }
                    }
                }

                LibraryTab.EXPLORE -> {
                    ExploreBooksSection(
                        exploreState = exploreState,
                        onSelectCategory = viewModel::selectExploreCategory,
                        onRetry = viewModel::refreshExploreBooks,
                        onDismissError = viewModel::dismissExploreError,
                        onBookClick = viewModel::openBookDetails,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        }
    }
}
