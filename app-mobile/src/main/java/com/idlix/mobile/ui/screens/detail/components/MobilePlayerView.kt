package com.idlix.mobile.ui.screens.detail.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.idlix.data.api.ApiClient
import com.idlix.data.model.ResolvedPlayback
import com.idlix.data.model.SubtitleTrack
import com.idlix.data.local.PlayerAppearanceStore
import com.idlix.data.local.PlayerSettingsStore
import com.idlix.data.model.EpisodeItem
import com.idlix.data.player.PlaybackSpeed
import com.idlix.data.player.UpNextQueue
import com.idlix.data.player.VideoInfo
import com.idlix.player.ui.SubtitleOverlay
import com.idlix.player.ui.rememberPlayerCues
import com.idlix.mobile.R
import com.idlix.mobile.download.HlsQualityOptions
import com.idlix.mobile.download.HlsVariantOption
import com.idlix.mobile.player.MediaSourceHelper
import com.idlix.mobile.player.PipController
import com.idlix.mobile.player.PlaybackService
import com.idlix.mobile.player.PlayerFilters
import com.idlix.mobile.ui.screens.detail.NextEpisodeInfo
import com.idlix.mobile.ui.theme.BackgroundElevated
import com.idlix.mobile.ui.theme.IdlixRed
import com.idlix.mobile.ui.theme.TextMuted
import com.idlix.mobile.ui.theme.TextWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val MAX_MASTER_PLAYLIST_BYTES = 1_048_576

private suspend fun fetchQualityOptions(masterUrl: String): List<HlsVariantOption> =
    withContext(Dispatchers.IO) {
        try {
            val connection = URL(masterUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36"
            )
            val origin = ApiClient.getOrigin()
            connection.setRequestProperty("Referer", "$origin/")
            connection.setRequestProperty("Origin", origin)
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    return@withContext emptyList()
                }
                val bytes = connection.inputStream.use { stream ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_MASTER_PLAYLIST_BYTES) {
                            return@withContext emptyList()
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
                HlsQualityOptions.listVariants(String(bytes, Charsets.UTF_8))
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

private fun selectedTrackFormat(tracks: Tracks?, trackType: Int): Format? {
    if (tracks == null) return null
    for (group in tracks.groups) {
        if (group.type != trackType || !group.isSelected) continue
        for (index in 0 until group.length) {
            if (group.isTrackSelected(index)) return group.getTrackFormat(index)
        }
        if (group.length > 0) return group.getTrackFormat(0)
    }
    return null
}

private fun supportedVideoTrack(tracks: Tracks?, height: Int): Pair<TrackGroup, Int>? {
    if (tracks == null || height <= 0) return null
    for (group in tracks.groups) {
        if (group.type != C.TRACK_TYPE_VIDEO) continue
        for (index in 0 until group.length) {
            if (group.getTrackFormat(index).height == height &&
                group.getTrackSupport(index) == C.FORMAT_HANDLED
            ) {
                return group.mediaTrackGroup to index
            }
        }
    }
    return null
}

private fun buildAudioOptions(tracks: Tracks?): List<AudioTrackOption> {
    if (tracks == null) return emptyList()
    val options = mutableListOf<AudioTrackOption>()
    for (group in tracks.groups) {
        if (group.type != C.TRACK_TYPE_AUDIO) continue
        for (index in 0 until group.length) {
            val format = group.getTrackFormat(index)
            val label = format.label?.takeIf { it.isNotBlank() }
                ?: format.language?.takeIf { it.isNotBlank() }?.uppercase()
                ?: "Audio ${options.size + 1}"
            options += AudioTrackOption(
                trackGroup = group.mediaTrackGroup,
                trackIndex = index,
                language = format.language,
                label = label
            )
        }
    }
    return options
}

@OptIn(UnstableApi::class)
@Composable
fun MobilePlayerView(
    title: String,
    subtitle: String?,
    resolvedStream: ResolvedPlayback?,
    isStreamLoading: Boolean,
    countdownSeconds: Int,
    streamError: String?,
    selectedSubtitle: SubtitleTrack?,
    isSubtitleEnabled: Boolean,
    initialPositionMs: Long,
    isFullscreen: Boolean,
    nextEpisode: NextEpisodeInfo?,
    isNextEpisodeDismissed: Boolean,
    previewImageUrl: String? = null,
    onPlayClick: () -> Unit = {},
    onToggleFullscreen: () -> Unit,
    onOpenSubtitlePicker: () -> Unit,
    onLockChange: (Boolean) -> Unit = {},
    onBackClick: () -> Unit,
    onPlayNextEpisode: () -> Unit,
    onPlayPreviousEpisode: () -> Unit = {},
    hasPreviousEpisode: Boolean = false,
    upNextEpisodes: List<EpisodeItem> = emptyList(),
    playingSeasonNumber: Int? = null,
    onPlayEpisode: (EpisodeItem) -> Unit = {},
    onDismissNextEpisode: () -> Unit,
    onRetryPlayback: () -> Unit,
    onSaveProgress: (currentPosMs: Long, durationMs: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isInPipMode by PipController.isInPipMode.collectAsState()
    val appearance by PlayerAppearanceStore.appearance.collectAsState()
    val playbackSpeed by PlayerSettingsStore.playbackSpeed.collectAsState()
    val qualityHeight by PlayerSettingsStore.qualityHeight.collectAsState()
    val audioLanguage by PlayerSettingsStore.audioLanguage.collectAsState()
    val autoHideDelayMs by PlayerSettingsStore.autoHideDelayMs.collectAsState()
    val doubleTapIntervalSec by PlayerSettingsStore.doubleTapIntervalSec.collectAsState()
    val backgroundPlayEnabled by PlayerSettingsStore.backgroundPlayEnabled.collectAsState()
    val pipButtonEnabled by PlayerSettingsStore.pipButtonEnabled.collectAsState()
    val matchRefreshRate by PlayerSettingsStore.matchRefreshRate.collectAsState()

    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var volumeBeforeMute by remember { mutableFloatStateOf(1f) }
    var playerTracks by remember { mutableStateOf<Tracks?>(null) }
    var qualityOptions by remember { mutableStateOf<List<HlsVariantOption>>(emptyList()) }

    // Gestures feedback state
    var brightnessIndicator by remember { mutableStateOf<Float?>(null) }
    var volumeIndicator by remember { mutableStateOf<Float?>(null) }
    var doubleTapSeekFeedback by remember { mutableStateOf<Int?>(null) }
    var aspectMode by remember { mutableStateOf(PlayerAspectMode.ORIGINAL) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var zoomOffset by remember { mutableStateOf(Offset.Zero) }
    var isPinching by remember { mutableStateOf(false) }
    var seekPreviewMs by remember { mutableStateOf<Long?>(null) }

    var userInteractionCount by remember { mutableIntStateOf(0) }
    var activePlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    var videoFps by remember { mutableFloatStateOf(0f) }
    var subtitleEffectHasRun by remember { mutableStateOf(false) }
    var lastRefreshRateKey by remember { mutableStateOf<Triple<Float, Boolean, Boolean>?>(null) }
    var lastRefreshRateApplied by remember { mutableStateOf<Float?>(null) }

    val supportedRates = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                context.display?.supportedModes?.map { it.refreshRate } ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    LaunchedEffect(showControls, isPlaying, userInteractionCount, autoHideDelayMs) {
        if (showControls && isPlaying) {
            delay(autoHideDelayMs.toLong())
            showControls = false
        }
    }

    // Keep PipController in sync with playback status
    LaunchedEffect(isPlaying, resolvedStream) {
        PipController.isPlaybackActive = (resolvedStream != null && isPlaying)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(appearance.backgroundColor))
    ) {
        if (isStreamLoading) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    color = IdlixRed,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                if (countdownSeconds > 0) {
                    Text(
                        text = stringResource(R.string.loading_secure_stream),
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.starting_in_seconds, countdownSeconds),
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.connecting_to_media),
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }
            }
        } else if (streamError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = streamError,
                    color = TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onRetryPlayback,
                        colors = ButtonDefaults.buttonColors(containerColor = IdlixRed)
                    ) {
                        Text(text = stringResource(R.string.try_again))
                    }
                    Button(
                        onClick = onBackClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f))
                    ) {
                        Text(text = stringResource(R.string.back))
                    }
                }
            }
        } else if (resolvedStream != null) {
            val tokenQuery = remember(resolvedStream.hlsMasterUrl) {
                try {
                    Uri.parse(resolvedStream.hlsMasterUrl).query.orEmpty()
                } catch (_: Exception) {
                    ""
                }
            }

            val httpDataSourceFactory = remember(tokenQuery) {
                MediaSourceHelper.createHttpDataSourceFactory(tokenQuery)
            }

            val exoPlayer = remember(context, resolvedStream.hlsMasterUrl) {
                val renderersFactory = MediaSourceHelper.createRenderersFactory(context)
                val loadControl = DefaultLoadControl.Builder()
                    .setBufferDurationsMs(15000, 50000, 2500, 5000)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()

                ExoPlayer.Builder(context, renderersFactory)
                    .setLoadControl(loadControl)
                    .setWakeMode(C.WAKE_MODE_LOCAL)
                    .build().apply {
                        val activeSub = if (isSubtitleEnabled) selectedSubtitle else null
                        val mediaSource = MediaSourceHelper.buildMediaSource(
                            context = context,
                            masterUrl = resolvedStream.hlsMasterUrl,
                            sub = activeSub,
                            httpDataSourceFactory = httpDataSourceFactory,
                            title = title
                        )
                        setMediaSource(mediaSource)

                        val prefLang = com.idlix.data.util.LocaleHelper.getPreferredLanguage()
                        val targetLang = activeSub?.lang ?: prefLang
                        trackSelectionParameters = trackSelectionParameters.buildUpon()
                            .setPreferredTextLanguage(targetLang)
                            .setSelectUndeterminedTextLanguage(true)
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !isSubtitleEnabled)
                            .setPreferredAudioLanguage(audioLanguage)
                            .setMaxVideoSize(
                                Int.MAX_VALUE,
                                if (qualityHeight > 0) qualityHeight else Int.MAX_VALUE
                            )
                            .build()

                        prepare()
                        if (initialPositionMs > 0L) {
                            seekTo(initialPositionMs)
                        }
                        playbackParameters = PlaybackParameters(playbackSpeed)
                        playWhenReady = true
                    }
            }

            LaunchedEffect(exoPlayer, playbackSpeed) {
                exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            }

            // The cap alone only constrains ABR, so without the track override ABR could still sit on 720p with 1080p selected.
            LaunchedEffect(exoPlayer, qualityHeight, playerTracks) {
                val selector = exoPlayer.trackSelectionParameters.buildUpon()
                    .setMaxVideoSize(
                        Int.MAX_VALUE,
                        if (qualityHeight > 0) qualityHeight else Int.MAX_VALUE
                    )
                if (qualityHeight > 0) {
                    val track = supportedVideoTrack(playerTracks, qualityHeight)
                    if (track != null) {
                        selector.setOverrideForType(
                            TrackSelectionOverride(track.first, track.second)
                        )
                    } else {
                        selector.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                    }
                } else {
                    selector.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                }
                exoPlayer.trackSelectionParameters = selector.build()
            }

            LaunchedEffect(exoPlayer, audioLanguage) {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                    .setPreferredAudioLanguage(audioLanguage)
                    .build()
            }

            LaunchedEffect(exoPlayer, isMuted, volumeBeforeMute) {
                exoPlayer.volume = if (isMuted) 0f else volumeBeforeMute
            }

            LaunchedEffect(resolvedStream.hlsMasterUrl) {
                qualityOptions = fetchQualityOptions(resolvedStream.hlsMasterUrl)
            }

            // Subtitle track updates without recreating ExoPlayer instance
            LaunchedEffect(selectedSubtitle, isSubtitleEnabled) {
                if (!subtitleEffectHasRun) {
                    subtitleEffectHasRun = true
                    return@LaunchedEffect
                }
                delay(300)
                try {
                    val currentTrack = if (isSubtitleEnabled) selectedSubtitle else null
                    val wasPlaying = exoPlayer.isPlaying
                    val currentPos = exoPlayer.currentPosition
                    val newSource = MediaSourceHelper.buildMediaSource(
                        context = context,
                        masterUrl = resolvedStream.hlsMasterUrl,
                        sub = currentTrack,
                        httpDataSourceFactory = httpDataSourceFactory,
                        title = title
                    )
                    exoPlayer.setMediaSource(newSource, currentPos)
                    val selector = exoPlayer.trackSelectionParameters.buildUpon()
                    if (currentTrack != null) {
                        selector
                            .setPreferredTextLanguage(currentTrack.lang)
                            .setSelectUndeterminedTextLanguage(true)
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    } else {
                        selector.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    }
                    exoPlayer.trackSelectionParameters = selector.build()
                    if (wasPlaying) {
                        exoPlayer.play()
                    }
                } catch (_: Exception) {}
            }

            LaunchedEffect(exoPlayer, backgroundPlayEnabled) {
                activePlayer = exoPlayer
                playerTracks = exoPlayer.currentTracks
                if (backgroundPlayEnabled) {
                    PlaybackService.attach(
                        context = context,
                        player = exoPlayer,
                        onSkipToNext = onPlayNextEpisode,
                        onSkipToPrevious = { exoPlayer.seekTo(0L) }
                    )
                } else {
                    PlaybackService.detach(exoPlayer)
                }
            }

            LaunchedEffect(isPlaying, activePlayer, backgroundPlayEnabled) {
                val player = activePlayer
                if (player == null) return@LaunchedEffect
                if (isPlaying && backgroundPlayEnabled) {
                    PlaybackService.attach(
                        context = context,
                        player = player,
                        onSkipToNext = onPlayNextEpisode,
                        onSkipToPrevious = { player.seekTo(0L) }
                    )
                } else if (!backgroundPlayEnabled) {
                    PlaybackService.detach(player)
                }
            }

            LaunchedEffect(exoPlayer) {
                var lastSavedPos = 0L
                while (true) {
                    currentPosMs = exoPlayer.currentPosition
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    isPlaying = exoPlayer.isPlaying
                    videoFps = exoPlayer.videoFormat?.frameRate ?: 0f
                    if (Math.abs(currentPosMs - lastSavedPos) >= 5000L && durationMs > 0) {
                        onSaveProgress(currentPosMs, durationMs)
                        lastSavedPos = currentPosMs
                    }
                    delay(500)
                }
            }

            val handleEnded = rememberUpdatedState {
                if (nextEpisode != null && !isNextEpisodeDismissed) {
                    onPlayNextEpisode()
                }
            }

            DisposableEffect(exoPlayer) {
                val listener = object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            handleEnded.value()
                        }
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        playerTracks = tracks
                    }
                }
                exoPlayer.addListener(listener)

                onDispose {
                    try {
                        exoPlayer.removeListener(listener)
                        val finalPos = exoPlayer.currentPosition
                        val finalDur = exoPlayer.duration
                        if (finalDur > 0) {
                            onSaveProgress(finalPos, finalDur)
                        }
                    } catch (_: Exception) {}
                    PipController.isPlaybackActive = false
                    activePlayer = null
                    playerTracks = null
                    lastRefreshRateKey = null
                    lastRefreshRateApplied = null
                    PlaybackService.detach(exoPlayer)
                    exoPlayer.release()
                }
            }

            val cues by rememberPlayerCues(exoPlayer)

            // The ratio must live on the wrapper: PlayerView has no setAspectRatio in Media3 1.5.1 and its internal frame ratio is overwritten on every video-size change.
            AndroidView(
                factory = { ctx ->
                    val playerView = PlayerFilters.createPlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        keepScreenOn = true
                        setBackgroundColor(appearance.backgroundColor)
                        setShutterBackgroundColor(appearance.backgroundColor)
                        subtitleView?.visibility = android.view.View.GONE
                    }
                    AspectRatioFrameLayout(ctx).apply {
                        addView(
                            playerView,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                update = { view ->
                    val playerView = view.getChildAt(0) as PlayerView
                    // The factory runs once, so re-attach the player here when it changes or the surface stays on the released old player.
                    if (playerView.player !== exoPlayer) playerView.player = exoPlayer
                    playerView.setBackgroundColor(appearance.backgroundColor)
                    playerView.setShutterBackgroundColor(appearance.backgroundColor)
                    playerView.resizeMode = if (aspectMode == PlayerAspectMode.STRETCH) {
                        AspectRatioFrameLayout.RESIZE_MODE_FILL
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    view.setAspectRatio(aspectMode.ratio ?: 0f)
                    view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    val refreshKey = Triple(videoFps, isFullscreen, matchRefreshRate)
                    if (isFullscreen && matchRefreshRate && videoFps > 0f) {
                        if (lastRefreshRateKey != refreshKey) {
                            lastRefreshRateApplied =
                                PlayerFilters.applyRefreshRate(playerView, videoFps, supportedRates)
                            lastRefreshRateKey = refreshKey
                        }
                    } else {
                        if (lastRefreshRateApplied != null) {
                            PlayerFilters.clearRefreshRate(playerView)
                            lastRefreshRateApplied = null
                        }
                        lastRefreshRateKey = null
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = zoomOffset.x
                        translationY = zoomOffset.y
                    }
            )

            // Custom Subtitle Overlay with free positioning & user appearance
            if (isSubtitleEnabled) {
                SubtitleOverlay(
                    cues = cues,
                    appearance = appearance,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Touch Gestures Layer (Single tap, Double tap seek, Vertical Drag for Brightness & Volume)
            if (!isInPipMode) {
                var dragStartX by remember { mutableFloatStateOf(0f) }
                var volumeAccumPx by remember { mutableFloatStateOf(0f) }
                var hideHudJob by remember { mutableStateOf<Job?>(null) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isLocked) {
                            detectTapGestures(
                                onTap = {
                                    if (isLocked) {
                                        showControls = true
                                    } else {
                                        showControls = !showControls
                                    }
                                    userInteractionCount++
                                },
                                onPress = { offset ->
                                    if (isLocked) return@detectTapGestures
                                    val holdJob = scope.launch {
                                        delay(450)
                                        if (isPinching) return@launch
                                        val width = size.width.toFloat()
                                        if (offset.x in width / 3f..width * 2f / 3f) {
                                            return@launch
                                        }
                                        val isRight = offset.x >= width / 2f
                                        var tick = 0
                                        var target = exoPlayer.currentPosition
                                        while (true) {
                                            if (isPinching) break
                                            val stepMs = (2_000L + tick * 1_000L)
                                                .coerceAtMost(10_000L)
                                            target = (target + if (isRight) stepMs else -stepMs)
                                                .coerceIn(
                                                    0L,
                                                    exoPlayer.duration.coerceAtLeast(0L)
                                                )
                                            exoPlayer.seekTo(target)
                                            seekPreviewMs = target
                                            userInteractionCount++
                                            tick++
                                            delay(250)
                                        }
                                    }
                                    try {
                                        awaitRelease()
                                    } finally {
                                        holdJob.cancel()
                                        seekPreviewMs = null
                                    }
                                },
                                onDoubleTap = { offset ->
                                    if (isLocked) return@detectTapGestures
                                    if (zoomScale > 1f) {
                                        zoomScale = 1f
                                        zoomOffset = Offset.Zero
                                        userInteractionCount++
                                        return@detectTapGestures
                                    }
                                    val width = size.width.toFloat()
                                    if (offset.x in width / 3f..width * 2f / 3f) {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                        userInteractionCount++
                                        return@detectTapGestures
                                    }
                                    val isRight = offset.x >= width / 2f
                                    val delta = if (isRight) {
                                        doubleTapIntervalSec * 1_000L
                                    } else {
                                        -doubleTapIntervalSec * 1_000L
                                    }
                                    val targetPos = (exoPlayer.currentPosition + delta).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
                                    exoPlayer.seekTo(targetPos)
                                    doubleTapSeekFeedback = if (isRight) {
                                        doubleTapIntervalSec
                                    } else {
                                        -doubleTapIntervalSec
                                    }
                                    userInteractionCount++
                                    scope.launch {
                                        delay(800)
                                        doubleTapSeekFeedback = null
                                    }
                                }
                            )
                        }
                        .pointerInput(isLocked) {
                            detectVerticalDragGestures(
                                onDragStart = { offset ->
                                    if (isLocked) return@detectVerticalDragGestures
                                    dragStartX = offset.x
                                    volumeAccumPx = 0f
                                    userInteractionCount++
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (isLocked) return@detectVerticalDragGestures
                                    change.consume()
                                    val isRight = dragStartX >= size.width / 2

                                    if (isRight && audioManager != null) {
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                        if (maxVol > 0) {
                                            val pxPerStep = size.height / maxVol.toFloat()
                                            volumeAccumPx += -dragAmount
                                            val steps = (volumeAccumPx / pxPerStep).toInt()
                                            if (steps != 0) {
                                                volumeAccumPx -= steps * pxPerStep
                                                val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                val newVol = (currentVol + steps).coerceIn(0, maxVol)
                                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                                                volumeIndicator = newVol.toFloat() / maxVol.toFloat()
                                            }
                                        }
                                    } else {
                                        val activity = context.findActivity()
                                        val window = activity?.window
                                        if (window != null) {
                                            val lp = window.attributes
                                            val currentBright = if (lp.screenBrightness < 0) 0.5f else lp.screenBrightness
                                            val delta = -dragAmount / size.height
                                            val newBright = (currentBright + delta).coerceIn(0.01f, 1f)
                                            lp.screenBrightness = newBright
                                            window.attributes = lp
                                            brightnessIndicator = newBright
                                        }
                                    }

                                    hideHudJob?.cancel()
                                    hideHudJob = scope.launch {
                                        delay(1500)
                                        volumeIndicator = null
                                        brightnessIndicator = null
                                    }
                                }
                            )
                        }
                        .pointerInput(isLocked) {
                            var swipeStartPosMs = 0L
                            var swipeAccumDx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    if (!isLocked) {
                                        swipeStartPosMs = exoPlayer.currentPosition
                                        swipeAccumDx = 0f
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (isLocked) return@detectHorizontalDragGestures
                                    change.consume()
                                    if (zoomScale > 1f) {
                                        val maxOffset = (zoomScale - 1f) * 400f
                                        zoomOffset = Offset(
                                            (zoomOffset.x + dragAmount).coerceIn(-maxOffset, maxOffset),
                                            zoomOffset.y
                                        )
                                        return@detectHorizontalDragGestures
                                    }
                                    swipeAccumDx += dragAmount
                                    val width = size.width.toFloat()
                                    val duration = exoPlayer.duration.coerceAtLeast(0L)
                                    if (width > 0f && duration > 0L) {
                                        seekPreviewMs = (swipeStartPosMs + swipeAccumDx / width * duration)
                                            .toLong().coerceIn(0L, duration)
                                    }
                                    userInteractionCount++
                                },
                                onDragEnd = {
                                    if (isLocked) return@detectHorizontalDragGestures
                                    val target = seekPreviewMs
                                    if (target != null && zoomScale <= 1f) {
                                        exoPlayer.seekTo(target)
                                    }
                                    seekPreviewMs = null
                                    userInteractionCount++
                                },
                                onDragCancel = {
                                    seekPreviewMs = null
                                }
                            )
                        }
                        .pointerInput(isLocked) {
                            awaitPointerEventScope {
                                var previousDistance = 0f
                                var previousCentroid = Offset.Zero
                                var tracking = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2 && !isLocked) {
                                        val first = pressed[0].position
                                        val second = pressed[1].position
                                        val distance = (first - second).getDistance()
                                        val centroid = (first + second) / 2f
                                        if (tracking && previousDistance > 0f) {
                                            val factor = distance / previousDistance
                                            zoomScale = (zoomScale * factor).coerceIn(1f, 3f)
                                            zoomOffset += centroid - previousCentroid
                                            val maxOffset = (zoomScale - 1f) * 400f
                                            zoomOffset = Offset(
                                                zoomOffset.x.coerceIn(-maxOffset, maxOffset),
                                                zoomOffset.y.coerceIn(-maxOffset, maxOffset)
                                            )
                                            pressed.forEach { it.consume() }
                                            userInteractionCount++
                                        }
                                        previousDistance = distance
                                        previousCentroid = centroid
                                        tracking = true
                                        isPinching = true
                                    } else {
                                        tracking = false
                                        previousDistance = 0f
                                        isPinching = false
                                    }
                                }
                            }
                        }
                )

                val videoInfoData = remember(playerTracks, durationMs) {
                    val videoFormat = selectedTrackFormat(playerTracks, C.TRACK_TYPE_VIDEO)
                    val audioFormat = selectedTrackFormat(playerTracks, C.TRACK_TYPE_AUDIO)
                    val videoSize = exoPlayer.videoSize
                    val width = videoFormat?.width?.takeIf { it > 0 }
                        ?: videoSize.width.takeIf { it > 0 } ?: 0
                    val height = videoFormat?.height?.takeIf { it > 0 }
                        ?: videoSize.height.takeIf { it > 0 } ?: 0
                    VideoInfo.build(
                        width = width,
                        height = height,
                        codec = videoFormat?.codecs?.takeIf { it.isNotBlank() }
                            ?: videoFormat?.sampleMimeType?.substringAfter('/')?.takeIf { it.isNotBlank() },
                        bitrateBps = videoFormat?.bitrate ?: 0,
                        frameRateFps = videoFormat?.frameRate ?: 0f,
                        audioCodec = audioFormat?.codecs?.takeIf { it.isNotBlank() }
                            ?: audioFormat?.sampleMimeType?.substringAfter('/')?.takeIf { it.isNotBlank() },
                        audioLanguage = audioFormat?.language,
                        durationMs = durationMs
                    )
                }

                // Overlay Controls & HUDs
                MobilePlayerOverlay(
                    showControls = showControls,
                    title = title,
                    subtitle = subtitle,
                    isPlaying = isPlaying,
                    currentPositionMs = currentPosMs,
                    durationMs = durationMs,
                    isFullscreen = isFullscreen,
                    isSubtitleEnabled = isSubtitleEnabled,
                    playbackSpeed = playbackSpeed,
                    onPlaybackSpeedChange = { speed ->
                        PlayerSettingsStore.setPlaybackSpeed(PlaybackSpeed.clamp(speed))
                        userInteractionCount++
                    },
                    qualityOptions = qualityOptions,
                    selectedQualityHeight = qualityHeight,
                    onQualitySelected = { height ->
                        PlayerSettingsStore.setQualityHeight(height)
                        userInteractionCount++
                    },
                    audioOptions = remember(playerTracks) { buildAudioOptions(playerTracks) },
                    selectedAudioLanguage = audioLanguage,
                    onAudioSelected = { choice ->
                        val selector = exoPlayer.trackSelectionParameters.buildUpon()
                        if (choice == null) {
                            selector.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                            PlayerSettingsStore.setAudioLanguage(null)
                        } else {
                            selector.setOverrideForType(
                                TrackSelectionOverride(choice.trackGroup, choice.trackIndex)
                            )
                            PlayerSettingsStore.setAudioLanguage(choice.language)
                        }
                        exoPlayer.trackSelectionParameters = selector.build()
                        userInteractionCount++
                    },
                    isMuted = isMuted,
                    onToggleMute = {
                        if (!isMuted) {
                            val currentVolume = exoPlayer.volume
                            volumeBeforeMute = if (currentVolume > 0f) currentVolume else 1f
                        }
                        isMuted = !isMuted
                        userInteractionCount++
                    },
                    isLocked = isLocked,
                    onToggleLock = {
                        isLocked = !isLocked
                        showControls = !isLocked
                        onLockChange(isLocked)
                        userInteractionCount++
                    },
                    nextEpisode = nextEpisode,
                    isNextEpisodeDismissed = isNextEpisodeDismissed,
                    brightnessIndicator = brightnessIndicator,
                    volumeIndicator = volumeIndicator,
                    doubleTapSeekFeedback = doubleTapSeekFeedback,
                    onTogglePlayPause = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        userInteractionCount++
                    },
                    onSeekBy = { deltaMs ->
                        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
                        exoPlayer.seekTo(target)
                        userInteractionCount++
                    },
                    onSeekTo = { targetMs ->
                        exoPlayer.seekTo(targetMs)
                        userInteractionCount++
                    },
                    onToggleFullscreen = onToggleFullscreen,
                    onEnterPip = {
                        context.findActivity()?.let { PipController.enterPip(it) }
                        userInteractionCount++
                    },
                    onOpenSubtitlePicker = onOpenSubtitlePicker,
                    onBackClick = onBackClick,
                    onPlayNextEpisode = onPlayNextEpisode,
                    onPlayPreviousEpisode = onPlayPreviousEpisode,
                    hasPreviousEpisode = hasPreviousEpisode,
                    onDismissNextEpisode = onDismissNextEpisode,
                    upNextItems = upNextEpisodes.map { episode ->
                        UpNextItem(
                            label = UpNextQueue.label(
                                playingSeasonNumber ?: 1,
                                episode.episodeNumber,
                                episode.name
                            )
                        )
                    },
                    onPlayUpNextItem = { index ->
                        upNextEpisodes.getOrNull(index)?.let { onPlayEpisode(it) }
                        userInteractionCount++
                    },
                    seekPreviewMs = seekPreviewMs,
                    aspectMode = aspectMode,
                    onAspectSelected = {
                        aspectMode = it
                        userInteractionCount++
                    },
                    doubleTapIntervalSec = doubleTapIntervalSec,
                    onDoubleTapIntervalSelected = {
                        PlayerSettingsStore.setDoubleTapIntervalSec(it)
                        userInteractionCount++
                    },
                    pipButtonEnabled = pipButtonEnabled,
                    videoInfo = videoInfoData,
                    onUserInteraction = { userInteractionCount++ }
                )
            }
        } else {
            // Idle state: Video not playing automatically, wait for manual user trigger
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onPlayClick)
            ) {
                if (!previewImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = previewImageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BackgroundElevated)
                    )
                }

                // Dark gradient scrim overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.75f)
                                )
                            )
                        )
                )

                // Top bar with Back Button
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .size(48.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Center Play Button
                Surface(
                    color = IdlixRed,
                    shape = CircleShape,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.play),
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Bottom Left Title / Subtitle preview badge
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = IdlixRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
