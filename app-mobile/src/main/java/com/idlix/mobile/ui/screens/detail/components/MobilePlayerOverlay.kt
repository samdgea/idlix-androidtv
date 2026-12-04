package com.idlix.mobile.ui.screens.detail.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.media3.common.TrackGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.idlix.data.local.PlayerSettingsStore
import com.idlix.data.player.JumpToTime
import com.idlix.data.player.PlaybackSpeed
import com.idlix.data.player.VideoInfo
import com.idlix.mobile.R
import com.idlix.mobile.download.HlsVariantOption
import com.idlix.mobile.ui.screens.detail.NextEpisodeInfo
import com.idlix.mobile.ui.theme.IdlixRed
import com.idlix.mobile.ui.theme.TextMuted
import com.idlix.mobile.ui.theme.TextWhite

data class AudioTrackOption(
    val trackGroup: TrackGroup,
    val trackIndex: Int,
    val language: String?,
    val label: String
)

enum class PlayerAspectMode(val ratio: Float?) {
    ORIGINAL(null),
    RATIO_4_3(4f / 3f),
    RATIO_16_9(16f / 9f),
    RATIO_21_9(21f / 9f),
    STRETCH(null)
}

data class UpNextItem(val label: String)

@Composable
fun MobilePlayerOverlay(
    showControls: Boolean,
    title: String,
    subtitle: String?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isFullscreen: Boolean,
    isSubtitleEnabled: Boolean,
    playbackSpeed: Float = 1.0f,
    onPlaybackSpeedChange: (Float) -> Unit = {},
    qualityOptions: List<HlsVariantOption> = emptyList(),
    selectedQualityHeight: Int = 0,
    onQualitySelected: (Int) -> Unit = {},
    audioOptions: List<AudioTrackOption> = emptyList(),
    selectedAudioLanguage: String? = null,
    onAudioSelected: (AudioTrackOption?) -> Unit = {},
    isMuted: Boolean = false,
    onToggleMute: () -> Unit = {},
    isLocked: Boolean = false,
    onToggleLock: () -> Unit = {},
    nextEpisode: NextEpisodeInfo?,
    isNextEpisodeDismissed: Boolean,
    brightnessIndicator: Float?, // 0f..1f or null if not dragging
    volumeIndicator: Float?, // 0f..1f or null if not dragging
    doubleTapSeekFeedback: Int?, // -10 or +10 or null
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit = {},
    onOpenSubtitlePicker: () -> Unit,
    onBackClick: () -> Unit,
    onPlayNextEpisode: () -> Unit,
    onDismissNextEpisode: () -> Unit,
    onUserInteraction: () -> Unit,
    onPlayPreviousEpisode: () -> Unit = {},
    hasPreviousEpisode: Boolean = false,
    seekPreviewMs: Long? = null,
    aspectMode: PlayerAspectMode = PlayerAspectMode.ORIGINAL,
    onAspectSelected: (PlayerAspectMode) -> Unit = {},
    doubleTapIntervalSec: Int = PlayerSettingsStore.DEFAULT_DOUBLE_TAP_INTERVAL_SEC,
    onDoubleTapIntervalSelected: (Int) -> Unit = {},
    upNextItems: List<UpNextItem> = emptyList(),
    onPlayUpNextItem: (Int) -> Unit = {},
    pipButtonEnabled: Boolean = true,
    videoInfo: VideoInfo.Data? = null,
    modifier: Modifier = Modifier
) {
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showPlayerOptions by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showUpNextDialog by remember { mutableStateOf(false) }
    var showVideoInfoDialog by remember { mutableStateOf(false) }

    val effectivePos = (if (isScrubbing) scrubPositionMs.toLong() else currentPositionMs)
        .coerceIn(0L, durationMs.coerceAtLeast(0L))
    val remainingMs = if (durationMs > 0L) (durationMs - currentPositionMs).coerceAtLeast(0L) else Long.MAX_VALUE
    val isNearEnd = durationMs > 60_000L && remainingMs in 0L..90_000L
    val showNextEpisodeCard = !isLocked && isNearEnd && nextEpisode != null && !isNextEpisodeDismissed

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = showControls && !isLocked,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                            )
                        )
                        .then(
                            if (isFullscreen) {
                                Modifier
                                    .windowInsetsPadding(WindowInsets.displayCutout)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            } else {
                                Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = title,
                            color = TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = TextMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // CC Subtitle button
                    IconButton(
                        onClick = onOpenSubtitlePicker,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ClosedCaption,
                            contentDescription = stringResource(R.string.subtitles),
                            tint = if (isSubtitleEnabled) IdlixRed else Color.White.copy(alpha = 0.7f)
                        )
                    }

                    IconButton(
                        onClick = {
                            showPlayerOptions = true
                            onUserInteraction()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.player_options),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            onToggleLock()
                            onUserInteraction()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.lock_player),
                            tint = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onSeekBy(-10_000L) },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = stringResource(R.string.rewind_10s),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .size(64.dp)
                                .background(IdlixRed, CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        IconButton(
                            onClick = { onSeekBy(10_000L) },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forward10,
                                contentDescription = stringResource(R.string.forward_10s),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                onPlayPreviousEpisode()
                                onUserInteraction()
                            },
                            enabled = hasPreviousEpisode,
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = stringResource(R.string.previous_episode),
                                tint = Color.White.copy(
                                    alpha = if (hasPreviousEpisode) 1f else 0.35f
                                ),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                showJumpDialog = true
                                onUserInteraction()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = stringResource(R.string.jump_to_time),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                showUpNextDialog = true
                                onUserInteraction()
                            },
                            enabled = upNextItems.isNotEmpty(),
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatListBulleted,
                                contentDescription = stringResource(R.string.up_next),
                                tint = Color.White.copy(
                                    alpha = if (upNextItems.isNotEmpty()) 1f else 0.35f
                                ),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Bottom Bar: Progress Slider & Timestamps + Quick Fullscreen Toggle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                        .then(
                            if (isFullscreen) {
                                Modifier
                                    .windowInsetsPadding(WindowInsets.displayCutout)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            } else {
                                Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            }
                        )
                ) {
                    Slider(
                        value = effectivePos.toFloat(),
                        onValueChange = { newPos ->
                            isScrubbing = true
                            scrubPositionMs = newPos
                            onUserInteraction()
                        },
                        onValueChangeFinished = {
                            isScrubbing = false
                            onSeekTo(scrubPositionMs.toLong())
                            onUserInteraction()
                        },
                        valueRange = 0f..(durationMs.coerceAtLeast(1L).toFloat()),
                        colors = SliderDefaults.colors(
                            thumbColor = IdlixRed,
                            activeTrackColor = IdlixRed,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(IdlixRed, CircleShape)
                            )
                        },
                        track = { sliderState ->
                            val range = sliderState.valueRange
                            val fraction = (
                                (sliderState.value - range.start) /
                                    (range.endInclusive - range.start)
                                ).coerceIn(0f, 1f)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                            ) {
                                val centerY = size.height / 2f
                                drawLine(
                                    color = Color.White.copy(alpha = 0.3f),
                                    start = Offset(0f, centerY),
                                    end = Offset(size.width, centerY),
                                    strokeWidth = size.height,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = IdlixRed,
                                    start = Offset(0f, centerY),
                                    end = Offset(size.width * fraction, centerY),
                                    strokeWidth = size.height,
                                    cap = StrokeCap.Round
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${formatDuration(effectivePos)} / ${formatDuration(durationMs)}",
                                color = TextWhite,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    showSpeedMenu = true
                                    onUserInteraction()
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Text(
                                    text = PlaybackSpeed.format(playbackSpeed),
                                    color = TextWhite,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (pipButtonEnabled) {
                                IconButton(
                                    onClick = {
                                        onEnterPip()
                                        onUserInteraction()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureInPictureAlt,
                                        contentDescription = stringResource(R.string.picture_in_picture),
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    onToggleMute()
                                    onUserInteraction()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) stringResource(R.string.unmute) else stringResource(R.string.mute),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    onPlayNextEpisode()
                                    onUserInteraction()
                                },
                                enabled = nextEpisode != null,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = stringResource(R.string.next_episode_button_label),
                                    tint = Color.White.copy(
                                        alpha = if (nextEpisode != null) 1f else 0.35f
                                    ),
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = if (isFullscreen) stringResource(R.string.exit_fullscreen) else stringResource(R.string.fullscreen),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLocked && showControls) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                            )
                        )
                        .then(
                            if (isFullscreen) {
                                Modifier
                                    .windowInsetsPadding(WindowInsets.displayCutout)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            } else {
                                Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = Color.White
                        )
                    }

                    Text(
                        text = stringResource(R.string.player_locked),
                        color = TextWhite,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )

                    IconButton(
                        onClick = {
                            onToggleLock()
                            onUserInteraction()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = stringResource(R.string.unlock_player),
                            tint = Color.White
                        )
                    }
                }
            }
        }

        if (showSpeedMenu && !isLocked) {
            PlaybackSpeedMenu(
                currentSpeed = playbackSpeed,
                onSpeedSelected = { speed ->
                    showSpeedMenu = false
                    onPlaybackSpeedChange(speed)
                },
                onDismiss = { showSpeedMenu = false }
            )
        }

        if (showPlayerOptions && !isLocked) {
            PlayerOptionsDialog(
                qualityOptions = qualityOptions,
                selectedQualityHeight = selectedQualityHeight,
                onQualitySelected = { height ->
                    showPlayerOptions = false
                    onQualitySelected(height)
                },
                audioOptions = audioOptions,
                selectedAudioLanguage = selectedAudioLanguage,
                onAudioSelected = { choice ->
                    showPlayerOptions = false
                    onAudioSelected(choice)
                },
                aspectMode = aspectMode,
                onAspectSelected = { mode ->
                    showPlayerOptions = false
                    onAspectSelected(mode)
                },
                doubleTapIntervalSec = doubleTapIntervalSec,
                onDoubleTapIntervalSelected = { interval ->
                    showPlayerOptions = false
                    onDoubleTapIntervalSelected(interval)
                },
                onShowVideoInfo = {
                    showPlayerOptions = false
                    showVideoInfoDialog = true
                },
                onDismiss = { showPlayerOptions = false }
            )
        }

        if (showUpNextDialog && !isLocked) {
            UpNextDialog(
                items = upNextItems,
                onItemSelected = { index ->
                    showUpNextDialog = false
                    onPlayUpNextItem(index)
                    onUserInteraction()
                },
                onDismiss = { showUpNextDialog = false }
            )
        }

        if (showVideoInfoDialog && !isLocked) {
            VideoInfoDialog(
                videoInfo = videoInfo,
                onDismiss = { showVideoInfoDialog = false }
            )
        }

        if (showJumpDialog && !isLocked) {
            JumpToTimeDialog(
                durationMs = durationMs,
                currentPositionMs = currentPositionMs,
                onJumpTo = { targetMs ->
                    showJumpDialog = false
                    onSeekTo(targetMs)
                    onUserInteraction()
                },
                onDismiss = { showJumpDialog = false }
            )
        }

        val previewMs = if (isScrubbing) scrubPositionMs.toLong() else seekPreviewMs
        if (previewMs != null && !isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 116.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.seek_preview, JumpToTime.format(previewMs)),
                    color = TextWhite,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // HUD: Brightness Indicator (Left)
        if (brightnessIndicator != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.BrightnessMedium,
                        contentDescription = null,
                        tint = IdlixRed,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(80.dp)
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight(brightnessIndicator.coerceIn(0f, 1f))
                                .background(IdlixRed, RoundedCornerShape(3.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${(brightnessIndicator * 100).toInt()}%",
                        color = TextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // HUD: Volume Indicator (Right)
        if (volumeIndicator != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = IdlixRed,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(80.dp)
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight(volumeIndicator.coerceIn(0f, 1f))
                                .background(IdlixRed, RoundedCornerShape(3.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${(volumeIndicator * 100).toInt()}%",
                        color = TextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // HUD: Double Tap Seek Feedback Bubble
        if (doubleTapSeekFeedback != null) {
            val isForward = doubleTapSeekFeedback > 0
            Box(
                modifier = Modifier
                    .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (isForward) Icons.Default.Forward10 else Icons.Default.Replay10,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${if (isForward) "+" else ""}${doubleTapSeekFeedback}s",
                        color = TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Next Episode Prompt Card (Bottom Right Floating)
        if (showNextEpisodeCard) {
            val next = nextEpisode ?: return@Box
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.9f))
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.width(220.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.next_episode),
                            color = IdlixRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onDismissNextEpisode,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.dismiss),
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = next.episode.name,
                        color = TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onPlayNextEpisode,
                            colors = ButtonDefaults.buttonColors(containerColor = IdlixRed),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.play_next_episode),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackSpeedMenu(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var customText by remember(currentSpeed) {
        mutableStateOf(PlaybackSpeed.format(currentSpeed).removeSuffix("x"))
    }
    var showError by remember { mutableStateOf(false) }
    val applyCustom: () -> Unit = {
        val parsed = PlaybackSpeed.parseCustom(customText)
        if (parsed == null) {
            showError = true
        } else {
            onSpeedSelected(parsed)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.playback_speed),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            val textMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.5f
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .heightIn(max = textMaxHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                for (rowPresets in PlaybackSpeed.PRESETS.chunked(2)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (preset in rowPresets) {
                            val selected = preset == PlaybackSpeed.clamp(currentSpeed)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clickable { onSpeedSelected(preset) }
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = PlaybackSpeed.format(preset),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = IdlixRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        if (rowPresets.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.playback_speed_custom),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = {
                            customText = it
                            showError = false
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.playback_speed_hint),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        suffix = {
                            Text(
                                text = "x",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = showError,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = applyCustom) {
                        Text(
                            text = stringResource(R.string.apply),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                if (showError) {
                    Text(
                        text = stringResource(R.string.playback_speed_invalid),
                        color = IdlixRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
private fun PlayerOptionsDialog(
    qualityOptions: List<HlsVariantOption>,
    selectedQualityHeight: Int,
    onQualitySelected: (Int) -> Unit,
    audioOptions: List<AudioTrackOption>,
    selectedAudioLanguage: String?,
    onAudioSelected: (AudioTrackOption?) -> Unit,
    aspectMode: PlayerAspectMode,
    onAspectSelected: (PlayerAspectMode) -> Unit,
    doubleTapIntervalSec: Int,
    onDoubleTapIntervalSelected: (Int) -> Unit,
    onShowVideoInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.player_options),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.quality),
                    style = MaterialTheme.typography.labelLarge
                )
                OptionRow(
                    label = stringResource(R.string.quality_auto),
                    isSelected = selectedQualityHeight == 0,
                    onClick = { onQualitySelected(0) }
                )
                for (option in qualityOptions) {
                    OptionRow(
                        label = option.label,
                        isSelected = selectedQualityHeight == option.height,
                        onClick = { onQualitySelected(option.height) }
                    )
                }
                if (qualityOptions.isEmpty()) {
                    Text(
                        text = stringResource(R.string.quality_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.audio_track),
                    style = MaterialTheme.typography.labelLarge
                )
                OptionRow(
                    label = stringResource(R.string.audio_track_default),
                    isSelected = selectedAudioLanguage == null,
                    onClick = { onAudioSelected(null) }
                )
                for (option in audioOptions) {
                    val isSelected = selectedAudioLanguage != null &&
                        option.language != null &&
                        option.language.equals(selectedAudioLanguage, ignoreCase = true)
                    OptionRow(
                        label = option.label,
                        isSelected = isSelected,
                        onClick = { onAudioSelected(option) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.aspect_ratio),
                    style = MaterialTheme.typography.labelLarge
                )
                val aspectChoices = listOf(
                    PlayerAspectMode.ORIGINAL to stringResource(R.string.aspect_original),
                    PlayerAspectMode.RATIO_4_3 to "4:3",
                    PlayerAspectMode.RATIO_16_9 to "16:9",
                    PlayerAspectMode.RATIO_21_9 to "21:9",
                    PlayerAspectMode.STRETCH to stringResource(R.string.aspect_stretch)
                )
                for ((mode, label) in aspectChoices) {
                    OptionRow(
                        label = label,
                        isSelected = aspectMode == mode,
                        onClick = { onAspectSelected(mode) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.double_tap_interval),
                    style = MaterialTheme.typography.labelLarge
                )
                for (interval in PlayerSettingsStore.DOUBLE_TAP_INTERVAL_OPTIONS_SEC) {
                    OptionRow(
                        label = stringResource(R.string.double_tap_seconds, interval),
                        isSelected = doubleTapIntervalSec == interval,
                        onClick = { onDoubleTapIntervalSelected(interval) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onShowVideoInfo() }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.video_info),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = IdlixRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
private fun JumpToTimeDialog(
    durationMs: Long,
    currentPositionMs: Long,
    onJumpTo: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var timeText by remember(currentPositionMs) {
        mutableStateOf(JumpToTime.format(currentPositionMs))
    }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.jump_to_time),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = timeText,
                    onValueChange = {
                        timeText = it
                        showError = false
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.jump_to_time_hint),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showError,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Text(
                        text = stringResource(R.string.jump_to_time_invalid),
                        color = IdlixRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = JumpToTime.parse(timeText, durationMs)
                    if (parsed == null) {
                        showError = true
                    } else {
                        onJumpTo(parsed)
                    }
                }
            ) {
                Text(
                    text = stringResource(R.string.apply),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
private fun UpNextDialog(
    items: List<UpNextItem>,
    onItemSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.up_next),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (items.isEmpty()) {
                    Text(
                        text = stringResource(R.string.up_next_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
                for ((index, item) in items.withIndex()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onItemSelected(index) }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = IdlixRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
private fun VideoInfoDialog(
    videoInfo: VideoInfo.Data?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.video_info),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (videoInfo == null) {
                    Text(
                        text = stringResource(R.string.video_info_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                } else {
                    for ((labelRes, value) in listOf(
                        R.string.video_info_resolution to videoInfo.resolution,
                        R.string.video_info_codec to videoInfo.codec,
                        R.string.video_info_bitrate to videoInfo.bitrate,
                        R.string.video_info_frame_rate to videoInfo.frameRate,
                        R.string.video_info_audio to videoInfo.audio,
                        R.string.video_info_duration to videoInfo.duration
                    )) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
private fun OptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = IdlixRed,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
