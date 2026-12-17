package com.musix.app.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.musix.app.playback.PlaybackUiState
import com.musix.app.playback.SleepTimerState
import com.musix.app.ui.dashboard.formatSpeedLabel
import com.musix.app.ui.dashboard.formatTimerDuration
import com.musix.app.ui.theme.MusixTheme
import com.musix.app.util.TimeUtils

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
    onOpenSpeedDialog: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimerDialog: () -> Unit
) {
    val colors = MusixTheme.colors
    val song = playbackState.currentSong
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragPosition by remember { mutableFloatStateOf(0f) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (colors.isDark) 10.dp else 4.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(0.8.dp, colors.border),
        colors = CardDefaults.cardColors(containerColor = colors.miniPlayerFill)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Track Info Row: Album Art (with generic fallback) + Titles
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackCoverArt(
                    albumArtUri = song?.albumArtUri,
                    contentDescription = song?.title ?: "Musix Cover Art",
                    modifier = Modifier.size(64.dp),
                    cornerRadius = 14.dp
                )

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
                            color = colors.secondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fixed-slot Action Badges Row: Queue, Speed, Sleep Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionBadgePill(
                    modifier = Modifier.weight(1.1f),
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = "Playback Queue",
                    label = if (playbackState.currentPlaylist.isNotEmpty()) {
                        "Queue (${playbackState.currentPlaylist.size})"
                    } else {
                        "Queue"
                    },
                    isHighlighted = false,
                    onClick = onOpenQueue
                )

                val isSpeedCustom = kotlin.math.abs(playbackState.playbackSpeed - 1.0f) >= 0.01f
                ActionBadgePill(
                    modifier = Modifier.weight(0.85f),
                    icon = Icons.Default.Speed,
                    contentDescription = "Playback Speed",
                    label = formatSpeedLabel(playbackState.playbackSpeed),
                    isHighlighted = isSpeedCustom,
                    onClick = onOpenSpeedDialog
                )

                val isTimerActive = sleepTimerState.isActive
                ActionBadgePill(
                    modifier = Modifier.weight(1.05f),
                    icon = Icons.Default.Bedtime,
                    contentDescription = "Sleep Timer",
                    label = if (isTimerActive) {
                        if (sleepTimerState.isEndOfTrack) "End Track"
                        else formatTimerDuration(sleepTimerState.remainingSeconds)
                    } else {
                        "Timer"
                    },
                    isHighlighted = isTimerActive,
                    onClick = onOpenSleepTimerDialog
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Seekbar / Slider (brightens elapsed fill while dragging)
            val totalDuration = playbackState.totalDurationMs.coerceAtLeast(1L)
            val currentPos = if (isDraggingSlider) sliderDragPosition.toLong() else playbackState.currentPositionMs
            val activeProgressColor = if (isDraggingSlider) colors.progressFilledDragging else colors.progressFilled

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
                    thumbColor = activeProgressColor,
                    activeTrackColor = activeProgressColor,
                    inactiveTrackColor = colors.progressTrack
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Timestamps (Dynamic speed adaptation and decreasing countdown)
            val speed = playbackState.playbackSpeed.coerceAtLeast(0.1f)
            val remainingMs = ((totalDuration - currentPos).coerceAtLeast(0L) / speed).toLong()
            val speedAdaptedTotalMs = (totalDuration / speed).toLong()
            val isSpeedModified = kotlin.math.abs(playbackState.playbackSpeed - 1.0f) >= 0.01f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TimeUtils.formatDuration(currentPos),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.secondaryText,
                    maxLines = 1
                )
                Text(
                    text = if (isSpeedModified) {
                        "-${TimeUtils.formatDuration(remainingMs)} (${TimeUtils.formatDuration(speedAdaptedTotalMs)})"
                    } else {
                        "-${TimeUtils.formatDuration(remainingMs)}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (isSpeedModified) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSpeedModified) colors.accent else colors.secondaryText,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Controls Row: Shuffle (mode pill), Prev, -30s, Play/Pause, +30s, Next, Repeat (mode pill)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModePillIconButton(
                    icon = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    isActive = playbackState.isShuffleEnabled,
                    onClick = onToggleShuffle
                )

                IconButton(onClick = onSkipPrevious) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(onClick = onSeekBackward30) {
                    Icon(
                        imageVector = Icons.Default.Replay30,
                        contentDescription = "Rewind 30s",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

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
                            color = colors.onAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = colors.onAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                IconButton(onClick = onSeekForward30) {
                    Icon(
                        imageVector = Icons.Default.Forward30,
                        contentDescription = "Fast Forward 30s",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(onClick = onSkipNext) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = colors.primaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                val repeatIcon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Default.RepeatOne
                } else {
                    Icons.Default.Repeat
                }
                ModePillIconButton(
                    icon = repeatIcon,
                    contentDescription = "Repeat",
                    isActive = playbackState.repeatMode != Player.REPEAT_MODE_OFF,
                    onClick = onToggleRepeat
                )
            }
        }
    }
}

@Composable
fun NowPlayingCompactBar(
    playbackState: PlaybackUiState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onExpand: () -> Unit
) {
    val colors = MusixTheme.colors
    val song = playbackState.currentSong ?: return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.8.dp, colors.border),
        colors = CardDefaults.cardColors(containerColor = colors.miniPlayerFill),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackCoverArt(
                albumArtUri = song.albumArtUri,
                contentDescription = song.title,
                modifier = Modifier.size(40.dp),
                cornerRadius = 8.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText,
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
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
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
                        modifier = Modifier.size(18.dp),
                        color = colors.onAccent,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = colors.onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(
                onClick = onSkipNext,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next",
                    tint = colors.primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onExpand,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = "Show full player",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ModePillIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val colors = MusixTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.size(38.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) colors.activeModePill else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) colors.secondary else colors.secondaryText,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun ActionBadgePill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    contentDescription: String,
    label: String,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val colors = MusixTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (isHighlighted) colors.secondaryContainer else colors.tertiaryContainer,
        border = BorderStroke(0.8.dp, if (isHighlighted) colors.secondary else colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isHighlighted) colors.secondary else colors.tertiary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = if (isHighlighted) colors.onSecondaryContainer else colors.onTertiaryContainer,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
