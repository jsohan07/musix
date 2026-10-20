package com.musix.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.FolderSpecial
import com.musix.app.data.model.Playlist
import com.musix.app.data.preferences.ThemeMode
import com.musix.app.ui.theme.MusixAccentPink
import com.musix.app.ui.theme.MusixTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.res.painterResource
import com.musix.app.R
import com.musix.app.playback.SleepTimerState
import java.util.Locale
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.musix.app.data.model.Song
import com.musix.app.playback.PlaybackUiState
import com.musix.app.util.TimeUtils

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onRequestPermission: () -> Unit
) {
    val colors = MusixTheme.colors
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val songs by viewModel.filteredSongs.collectAsStateWithLifecycle()
    val allSongs by viewModel.songs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasPermission by viewModel.hasStoragePermission.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(LibraryTab.TRACKS) }
    var songForAddToPlaylist by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedPlaylistForDetail by remember { mutableStateOf<Playlist?>(null) }
    var showQueueSheet by remember { mutableStateOf(false) }

    // Dialogs
    if (showQueueSheet) {
        CurrentQueueDialog(
            currentSong = playbackState.currentSong,
            queue = playbackState.currentPlaylist,
            isPlaying = playbackState.isPlaying,
            onSongClick = { song ->
                viewModel.playSongInQueue(song)
            },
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

    songForAddToPlaylist?.let { song ->
        AddToPlaylistDialog(
            song = song,
            playlists = playlists,
            onAddToPlaylist = { playlistId ->
                viewModel.addSongToPlaylist(playlistId, song.id)
                songForAddToPlaylist = null
            },
            onCreatePlaylistAndAdd = { name ->
                viewModel.createPlaylist(name)
                val created = viewModel.playlists.value.lastOrNull()
                if (created != null) {
                    viewModel.addSongToPlaylist(created.id, song.id)
                }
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
            onPlayAll = {
                viewModel.playPlaylist(currentPlaylistObj)
            },
            onPlaySong = { song ->
                viewModel.playPlaylist(currentPlaylistObj, song)
            },
            onRemoveSong = { songId ->
                viewModel.removeSongFromPlaylist(currentPlaylistObj.id, songId)
            },
            onDeletePlaylist = {
                viewModel.deletePlaylist(currentPlaylistObj.id)
                selectedPlaylistForDetail = null
            },
            onDismiss = { selectedPlaylistForDetail = null }
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header: Branding, Theme toggle & Scan action
            DashboardHeader(
                totalTracks = allSongs.size,
                isScanning = isScanning,
                themeMode = themeMode,
                onToggleTheme = viewModel::toggleThemeMode,
                onRefreshClick = {
                    if (hasPermission) {
                        viewModel.scanMusic()
                    } else {
                        onRequestPermission()
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            SearchBar(
                query = searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Permission Request Card if not granted
            if (!hasPermission) {
                PermissionRequestCard(onRequestPermission = onRequestPermission)
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Now Playing Hero Card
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
                onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
                onOpenQueue = { showQueueSheet = true },
                onStartSleepTimer = viewModel::startSleepTimer,
                onStartEndOfTrackSleepTimer = viewModel::startEndOfTrackSleepTimer,
                onAddSleepTimerMinutes = viewModel::addSleepTimerMinutes,
                onStopSleepTimer = viewModel::stopSleepTimer
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Library Navigation Switcher (Tracks vs Playlists)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { selectedTab = LibraryTab.TRACKS },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedTab == LibraryTab.TRACKS) colors.accent else Color.Transparent
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tracks (${songs.size})",
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == LibraryTab.TRACKS) Color.White else colors.secondaryText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Surface(
                    onClick = { selectedTab = LibraryTab.PLAYLISTS },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedTab == LibraryTab.PLAYLISTS) colors.accent else Color.Transparent
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Playlists (${playlists.size})",
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == LibraryTab.PLAYLISTS) Color.White else colors.secondaryText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == LibraryTab.TRACKS) {
                // Song List or Empty State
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
                        contentPadding = PaddingValues(bottom = 32.dp),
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
            } else {
                // Playlists Tab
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
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "New Playlist",
                            color = Color.White,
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
                                imageVector = Icons.Default.QueueMusic,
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
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { showCreatePlaylistDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Create Playlist", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    val songMap = allSongs.associateBy { it.id }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 32.dp),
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
        }
    }
}

@Composable
fun DashboardHeader(
    totalTracks: Int,
    isScanning: Boolean,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onRefreshClick: () -> Unit
) {
    val colors = MusixTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_musix_logo),
                contentDescription = "Musix Logo",
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Musix",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.primaryText
                )
                Text(
                    text = "$totalTracks songs indexed",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleTheme) {
                val icon = when (themeMode) {
                    ThemeMode.LIGHT -> Icons.Default.LightMode
                    ThemeMode.DARK -> Icons.Default.DarkMode
                    ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                }
                Icon(
                    imageVector = icon,
                    contentDescription = "Theme: ${themeMode.name}",
                    tint = colors.primaryText
                )
            }

            IconButton(
                onClick = onRefreshClick,
                enabled = !isScanning
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = colors.accent
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Scan MediaStore",
                        tint = colors.primaryText
                    )
                }
            }
        }
    }
}

@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val colors = MusixTheme.colors
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        placeholder = {
            Text(
                text = "Search tracks, artists, albums…",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = colors.secondaryText
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear search",
                        tint = colors.secondaryText
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.border,
            focusedTextColor = colors.primaryText,
            unfocusedTextColor = colors.primaryText
        )
    )
}

@Composable
fun PermissionRequestCard(
    onRequestPermission: () -> Unit
) {
    val colors = MusixTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        colors = CardDefaults.cardColors(containerColor = colors.card)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.FolderSpecial,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Permission Required",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText
                )
                Text(
                    text = "Allow audio storage access to discover your local MP3 files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) {
                Text("Grant", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun NowPlayingHeroCard(
    playbackState: PlaybackUiState,
    sleepTimerState: SleepTimerState,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekForward30: () -> Unit,
    onSeekBackward30: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onOpenQueue: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onStartEndOfTrackSleepTimer: () -> Unit,
    onAddSleepTimerMinutes: (Int) -> Unit,
    onStopSleepTimer: () -> Unit
) {
    val colors = MusixTheme.colors
    val song = playbackState.currentSong
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragPosition by remember { mutableFloatStateOf(0f) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    if (showSpeedDialog) {
        PlaybackSpeedDialog(
            currentSpeed = playbackState.playbackSpeed,
            onSpeedSelected = onSetPlaybackSpeed,
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            sleepTimerState = sleepTimerState,
            onStartTimer = onStartSleepTimer,
            onStartEndOfTrackTimer = onStartEndOfTrackSleepTimer,
            onAddMinutes = onAddSleepTimerMinutes,
            onStopTimer = onStopSleepTimer,
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (colors.isDark) 12.dp else 4.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, colors.border),
        colors = CardDefaults.cardColors(containerColor = colors.card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Track Info Row: Album Art + Titles
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Artwork with fallback
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    if (song?.albumArtUri != null) {
                        AsyncImage(
                            model = song.albumArtUri,
                            contentDescription = "Album Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "No Song Selected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song?.let { "${it.artist} • ${it.album}" } ?: "Tap a track below to play",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val savedPos = song?.id?.let { playbackState.savedTrackPositions[it] } ?: 0L
                    if (!playbackState.isPlaying && savedPos > 3000L) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Resume: ${TimeUtils.formatDuration(savedPos)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Badges Row: Queue, Speed, Sleep Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Queue Pill / Badge
                Surface(
                    onClick = onOpenQueue,
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = "Playback Queue",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (playbackState.currentPlaylist.isNotEmpty()) "Queue (${playbackState.currentPlaylist.size})" else "Queue",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                    }
                }

                // Speed Pill / Badge
                val isSpeedCustom = playbackState.playbackSpeed != 1.0f
                Surface(
                    onClick = { showSpeedDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSpeedCustom) colors.accent.copy(alpha = 0.15f) else colors.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isSpeedCustom) colors.accent else colors.border
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "Playback Speed",
                            tint = if (isSpeedCustom) colors.accent else colors.secondaryText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatSpeedLabel(playbackState.playbackSpeed),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSpeedCustom) colors.accent else colors.primaryText
                        )
                    }
                }

                // Sleep Timer Pill / Badge
                val isTimerActive = sleepTimerState.isActive
                Surface(
                    onClick = { showSleepTimerDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTimerActive) colors.accent.copy(alpha = 0.15f) else colors.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isTimerActive) colors.accent else colors.border
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = "Sleep Timer",
                            tint = if (isTimerActive) colors.accent else colors.secondaryText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isTimerActive) {
                                if (sleepTimerState.isEndOfTrack) "End Track"
                                else formatTimerDuration(sleepTimerState.remainingSeconds)
                            } else "Timer",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isTimerActive) colors.accent else colors.primaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Seekbar / Slider
            val totalDuration = playbackState.totalDurationMs.coerceAtLeast(1L)
            val currentPos = if (isDraggingSlider) sliderDragPosition.toLong() else playbackState.currentPositionMs

            Slider(
                value = (if (isDraggingSlider) sliderDragPosition else currentPos.toFloat()).coerceIn(0f, totalDuration.toFloat()),
                onValueChange = { newValue ->
                    isDraggingSlider = true
                    sliderDragPosition = newValue
                },
                onValueChangeFinished = {
                    onSeek(sliderDragPosition.toLong())
                    isDraggingSlider = false
                },
                valueRange = 0f..totalDuration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = colors.progressFilled,
                    activeTrackColor = colors.progressFilled,
                    inactiveTrackColor = colors.progressTrack
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Timestamps (Dynamic speed adaptation and decreasing countdown)
            val speed = playbackState.playbackSpeed.coerceAtLeast(0.1f)
            val remainingMs = ((totalDuration - currentPos).coerceAtLeast(0L) / speed).toLong()
            val speedAdaptedTotalMs = (totalDuration / speed).toLong()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TimeUtils.formatDuration(currentPos),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText
                )
                Text(
                    text = if (playbackState.playbackSpeed != 1.0f) {
                        "-${TimeUtils.formatDuration(remainingMs)} (${TimeUtils.formatDuration(speedAdaptedTotalMs)})"
                    } else {
                        "-${TimeUtils.formatDuration(remainingMs)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (playbackState.playbackSpeed != 1.0f) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (playbackState.playbackSpeed != 1.0f) colors.accent else colors.mutedText
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Controls Row: Shuffle, Prev, -30s, Play/Pause, +30s, Next, Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.isShuffleEnabled) colors.accent else colors.mutedText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Previous
                IconButton(onClick = onSkipPrevious) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Seek Backward 30s
                IconButton(onClick = onSeekBackward30) {
                    Icon(
                        imageVector = Icons.Default.Replay30,
                        contentDescription = "Rewind 30s",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Play / Pause FAB
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(colors.accentGradientStart, colors.accentGradientEnd)
                            )
                        )
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Seek Forward 30s
                IconButton(onClick = onSeekForward30) {
                    Icon(
                        imageVector = Icons.Default.Forward30,
                        contentDescription = "Fast Forward 30s",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Next
                IconButton(onClick = onSkipNext) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Repeat
                IconButton(onClick = onToggleRepeat) {
                    val icon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                    val tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) colors.accent else colors.mutedText
                    Icon(
                        imageVector = icon,
                        contentDescription = "Repeat",
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SongListItem(
    song: Song,
    isCurrentPlaying: Boolean,
    isPlaying: Boolean,
    savedPositionMs: Long = 0L,
    onSongClick: () -> Unit,
    onAddToPlaylistClick: (() -> Unit)? = null
) {
    val colors = MusixTheme.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSongClick)
            .then(
                if (isCurrentPlaying) {
                    Modifier.border(1.5.dp, colors.accent, RoundedCornerShape(14.dp))
                } else {
                    Modifier.border(1.dp, colors.border, RoundedCornerShape(14.dp))
                }
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentPlaying) colors.card else (if (colors.isDark) colors.surface else colors.card)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art Thumbnail
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                if (song.albumArtUri != null) {
                    AsyncImage(
                        model = song.albumArtUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (isCurrentPlaying) colors.accent else colors.mutedText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Title & Artist
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCurrentPlaying) colors.accent else colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${song.artist} • ${song.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (savedPositionMs > 3000L && (song.duration <= 0L || savedPositionMs < song.duration - 3000L)) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• Resume ${TimeUtils.formatDuration(savedPositionMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Duration or Equalizer Indicator
            if (isCurrentPlaying && isPlaying) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = "Playing",
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = TimeUtils.formatDuration(song.duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText
                )
            }

            if (onAddToPlaylistClick != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onAddToPlaylistClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    hasPermission: Boolean,
    isScanning: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit
) {
    val colors = MusixTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = colors.mutedText,
                modifier = Modifier.size(54.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (!hasPermission) "Storage Permission Required" else "No Music Files Found",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (!hasPermission) {
                    "Grant access to scan MP3s stored on this device."
                } else {
                    "Place audio files on your device and tap Scan."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (!hasPermission) onRequestPermission() else onRefresh()
                },
                enabled = !isScanning,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (!hasPermission) "Grant Permission" else "Scan MediaStore",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun PlaybackSpeedDialog(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MusixTheme.colors
    val presets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    var sliderSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Playback Speed",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Current Speed Callout
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatSpeedLabel(sliderSpeed),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accent
                        )
                        if (Math.abs(sliderSpeed - 1.0f) < 0.01f) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(Normal)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Presets Label
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.secondaryText
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Horizontal scrollable preset chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isSelected = Math.abs(preset - sliderSpeed) < 0.01f
                        Surface(
                            onClick = {
                                sliderSpeed = preset
                                onSpeedSelected(preset)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) colors.accent else colors.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colors.accent else colors.border
                            )
                        ) {
                            Text(
                                text = formatSpeedLabel(preset),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else colors.primaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Fine variable slider Label & Range
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fine Tune (Variable)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.secondaryText
                    )
                    Text(
                        text = "0.25x – 2.50x",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText
                    )
                }

                Slider(
                    value = sliderSpeed.coerceIn(0.25f, 2.50f),
                    onValueChange = { rawValue ->
                        val stepped = Math.round(rawValue * 20f) / 20f
                        sliderSpeed = stepped
                        onSpeedSelected(stepped)
                    },
                    valueRange = 0.25f..2.50f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.progressTrack
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    sliderSpeed = 1.0f
                    onSpeedSelected(1.0f)
                }
            ) {
                Text("Reset (1x)", color = MusixAccentPink, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

fun formatSpeedLabel(speed: Float): String {
    val rounded = (Math.round(speed * 100.0) / 100.0).toFloat()
    return if (rounded == rounded.toLong().toFloat()) {
        "${rounded.toLong()}x"
    } else {
        "${rounded}x"
    }
}

@Composable
fun SleepTimerDialog(
    sleepTimerState: SleepTimerState,
    onStartTimer: (Int) -> Unit,
    onStartEndOfTrackTimer: () -> Unit,
    onAddMinutes: (Int) -> Unit,
    onStopTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MusixTheme.colors
    var selectedMinutes by remember { mutableFloatStateOf(30f) }
    val presets = listOf(15, 30, 45, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Bedtime,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sleep Timer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (sleepTimerState.isActive) {
                    // Active countdown banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (sleepTimerState.isEndOfTrack) {
                                    "Stops at end of track"
                                } else {
                                    formatTimerDuration(sleepTimerState.remainingSeconds)
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accent
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Audio will pause automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!sleepTimerState.isEndOfTrack) {
                        Text(
                            text = "Add More Time",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onAddMinutes(5) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surface)
                            ) {
                                Text("+5 min", color = colors.primaryText)
                            }
                            Button(
                                onClick = { onAddMinutes(15) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surface)
                            ) {
                                Text("+15 min", color = colors.primaryText)
                            }
                        }
                    }
                } else {
                    // Timer inactive - setup controls
                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.secondaryText
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { minutes ->
                            val isSelected = selectedMinutes.toInt() == minutes
                            Surface(
                                onClick = { selectedMinutes = minutes.toFloat() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.accent else colors.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) colors.accent else colors.border
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${minutes}m",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else colors.primaryText,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // End of Track option
                    Surface(
                        onClick = {
                            onStartEndOfTrackTimer()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "End of current track",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.primaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Custom slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Custom Duration",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.secondaryText
                        )
                        Text(
                            text = "${selectedMinutes.toInt()} minutes",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accent
                        )
                    }

                    Slider(
                        value = selectedMinutes,
                        onValueChange = { selectedMinutes = it },
                        valueRange = 5f..120f,
                        steps = 22,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.progressTrack
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (sleepTimerState.isActive) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Close", color = colors.primaryText)
                }
            } else {
                Button(
                    onClick = {
                        onStartTimer(selectedMinutes.toInt())
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Start Timer", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (sleepTimerState.isActive) {
                TextButton(
                    onClick = {
                        onStopTimer()
                        onDismiss()
                    }
                ) {
                    Text("Turn Off Timer", color = MusixAccentPink, fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.mutedText)
                }
            }
        }
    )
}

fun formatTimerDuration(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return if (mins >= 60) {
        val hrs = mins / 60
        val remainingMins = mins % 60
        String.format(Locale.US, "%d:%02d:%02d", hrs, remainingMins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

enum class LibraryTab {
    TRACKS,
    PLAYLISTS
}

@Composable
fun PlaylistItemCard(
    playlist: Playlist,
    songCount: Int,
    totalDurationMs: Long,
    onPlaylistClick: () -> Unit,
    onPlayClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = MusixTheme.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlaylistClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.dp),
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QueueMusic,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$songCount tracks • ${TimeUtils.formatDuration(totalDurationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            IconButton(onClick = onPlayClick, enabled = songCount > 0) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play playlist",
                    tint = if (songCount > 0) colors.accent else colors.mutedText,
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete playlist",
                    tint = MusixAccentPink,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun CurrentQueueDialog(
    currentSong: Song?,
    queue: List<Song>,
    isPlaying: Boolean,
    onSongClick: (Song) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MusixTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QueueMusic,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Current Queue",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Text(
                        text = "${queue.size} tracks playing",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
        },
        text = {
            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Queue is empty",
                        color = colors.mutedText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(queue) { song ->
                        val isCurrent = currentSong?.id == song.id
                        Surface(
                            onClick = {
                                onSongClick(song)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrent) colors.surface else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) colors.accent else Color.Transparent
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isCurrent && isPlaying) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = if (isCurrent) colors.accent else colors.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isCurrent) colors.accent else colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = song.artist,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TimeUtils.formatDuration(song.duration),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.mutedText
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun CreatePlaylistDialog(
    initialName: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MusixTheme.colors
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Playlist",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText
                )
            }
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Playlist name (e.g. Chill, Study, Audiobook)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Create", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.mutedText)
            }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    song: Song,
    playlists: List<Playlist>,
    onAddToPlaylist: (String) -> Unit,
    onCreatePlaylistAndAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MusixTheme.colors
    var showCreateSubDialog by remember { mutableStateOf(false) }

    if (showCreateSubDialog) {
        CreatePlaylistDialog(
            onConfirm = { name ->
                onCreatePlaylistAndAdd(name)
                showCreateSubDialog = false
            },
            onDismiss = { showCreateSubDialog = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PlaylistAdd,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Add to Playlist",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Text(
                        text = song.title,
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
                Button(
                    onClick = { showCreateSubDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("+ Create New Playlist", color = colors.accent, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (playlists.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No playlists found",
                            color = colors.mutedText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(playlists) { playlist ->
                            val alreadyInPlaylist = playlist.songIds.contains(song.id)
                            Surface(
                                onClick = {
                                    if (!alreadyInPlaylist) {
                                        onAddToPlaylist(playlist.id)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (alreadyInPlaylist) colors.surface.copy(alpha = 0.5f) else colors.surface,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QueueMusic,
                                        contentDescription = null,
                                        tint = if (alreadyInPlaylist) colors.accent else colors.mutedText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = "${playlist.songIds.size} tracks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                    if (alreadyInPlaylist) {
                                        Text(
                                            text = "Added",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.accent
                                        )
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
                colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Done", color = colors.primaryText)
            }
        }
    )
}

@Composable
fun PlaylistDetailDialog(
    playlist: Playlist,
    songs: List<Song>,
    currentPlayingSongId: Long?,
    isPlaying: Boolean,
    onPlayAll: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onRemoveSong: (Long) -> Unit,
    onDeletePlaylist: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MusixTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.QueueMusic,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val totalDuration = songs.sumOf { it.duration }
                        Text(
                            text = "${songs.size} tracks • ${TimeUtils.formatDuration(totalDuration)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
                IconButton(onClick = onDeletePlaylist) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Playlist",
                        tint = MusixAccentPink
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (songs.isNotEmpty()) {
                    Button(
                        onClick = onPlayAll,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play All", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (songs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "This playlist is empty.\nAdd tracks from the Library tab.",
                            color = colors.mutedText,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(songs, key = { it.id }) { song ->
                            val isCurrent = currentPlayingSongId == song.id
                            Surface(
                                onClick = { onPlaySong(song) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) colors.surface else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) colors.accent else colors.border.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCurrent && isPlaying) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = if (isCurrent) colors.accent else colors.mutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isCurrent) colors.accent else colors.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${song.artist} • ${TimeUtils.formatDuration(song.duration)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveSong(song.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Remove from playlist",
                                            tint = colors.mutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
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
                colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Close", color = colors.primaryText)
            }
        }
    )
}



