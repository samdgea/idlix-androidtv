package com.idlix.mobile.ui.screens.detail

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.idlix.data.model.CastMember
import com.idlix.data.model.EpisodeItem
import com.idlix.mobile.R
import com.idlix.mobile.download.DownloadStatus
import com.idlix.mobile.download.OfflineDownloadItem
import com.idlix.mobile.ui.screens.detail.components.MobilePlayerView
import com.idlix.mobile.ui.screens.detail.components.SubtitleModalBottomSheet
import com.idlix.mobile.ui.screens.detail.components.findActivity
import com.idlix.mobile.ui.screens.settings.SubtitlePositionEditorScreen
import com.idlix.mobile.ui.theme.BackgroundDark
import com.idlix.mobile.ui.theme.BackgroundElevated
import com.idlix.mobile.ui.theme.BorderDark
import com.idlix.mobile.ui.theme.GoldStar
import com.idlix.mobile.ui.theme.IdlixAccentCyan
import com.idlix.mobile.ui.theme.IdlixRed
import com.idlix.mobile.ui.theme.SurfaceDark
import com.idlix.mobile.ui.theme.TextMuted
import com.idlix.mobile.ui.theme.TextSecondary
import com.idlix.mobile.ui.theme.TextWhite
import com.idlix.player.ui.TurnstileVerificationActivity

@Composable
fun DetailScreen(
    contentType: String,
    slug: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = false,
    resumeContentId: String? = null,
    resumeSeasonNumber: Int? = null,
    resumeEpisodeNumber: Int? = null,
    viewModel: DetailViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var isOverviewExpanded by remember { mutableStateOf(false) }
    var isBookmarked by rememberSaveable { mutableStateOf(false) }
    var isEditingPosition by remember { mutableStateOf(false) }
    var selectedDownloadSheetContentId by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val activity = remember(context) { context.findActivity() }

    // Load media detail
    LaunchedEffect(contentType, slug, resumeContentId) {
        viewModel.loadDetail(
            contentType = contentType,
            slug = slug,
            autoPlay = autoPlay,
            resumeContentId = resumeContentId,
            resumeSeasonNumber = resumeSeasonNumber,
            resumeEpisodeNumber = resumeEpisodeNumber
        )
    }

    // Handle orientation & system bars for Fullscreen Mode
    LaunchedEffect(isFullscreen) {
        activity?.let { act ->
            val windowInsetsController = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (isFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                windowInsetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Cleanup orientation and system bars on exit
    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val windowInsetsController = WindowCompat.getInsetsController(act.window, act.window.decorView)
                windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Intercept Back Press: If editing position, close editor; if fullscreen, exit fullscreen; if inline, pop back
    BackHandler(enabled = isEditingPosition || isFullscreen) {
        if (isEditingPosition) {
            isEditingPosition = false
        } else {
            isFullscreen = false
        }
    }

    val title = uiState.movie?.title ?: uiState.series?.title ?: ""
    val overview = uiState.movie?.overview ?: uiState.series?.overview ?: ""
    val rawVoteAverage = uiState.movie?.voteAverage ?: uiState.series?.voteAverage
    val rating = rawVoteAverage?.toDoubleOrNull()?.let { String.format("%.1f", it) } ?: "N/A"
    val year = (uiState.movie?.releaseDate ?: uiState.series?.firstAirDate)?.take(4) ?: ""
    val durationText = uiState.movie?.runtime?.let { "$it min" }
        ?: uiState.series?.numberOfSeasons?.let { "$it Seasons" }
        ?: ""
    val genres = (uiState.movie?.genres ?: uiState.series?.genres ?: emptyList()).map { it.name }
    val castList = uiState.movie?.cast ?: uiState.series?.cast ?: emptyList()

    val currentSubtitle = if (uiState.series != null) {
        val playingEp = uiState.playingEpisode
        val playingSNum = uiState.playingSeasonNumber
        if (playingEp != null) {
            "S${playingSNum ?: (uiState.selectedSeason?.seasonNumber ?: 1)}E${playingEp.episodeNumber}: ${playingEp.name}"
        } else if (uiState.selectedEpisode != null) {
            val sNum = uiState.selectedSeason?.seasonNumber ?: 1
            "S${sNum}E${uiState.selectedEpisode!!.episodeNumber}: ${uiState.selectedEpisode!!.name}"
        } else {
            null
        }
    } else {
        null
    }

    val previewImageUrl = if (uiState.series != null) {
        uiState.selectedEpisode?.fullStillUrl?.takeIf { it.isNotBlank() }
            ?: uiState.series?.fullBackdropUrl
            ?: uiState.series?.fullPosterUrl
    } else {
        uiState.movie?.fullBackdropUrl ?: uiState.movie?.fullPosterUrl
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Player Box (Inline 16:9 or Fullscreen Landscape)
            Box(
                modifier = if (isFullscreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                }
            ) {
                MobilePlayerView(
                    title = title,
                    subtitle = currentSubtitle,
                    resolvedStream = uiState.resolvedStream,
                    isStreamLoading = uiState.isStreamLoading,
                    countdownSeconds = uiState.countdownSeconds,
                    streamError = uiState.streamError,
                    selectedSubtitle = uiState.selectedSubtitle,
                    isSubtitleEnabled = uiState.isSubtitleEnabled,
                    initialPositionMs = uiState.initialPositionMs,
                    isFullscreen = isFullscreen,
                    previewImageUrl = previewImageUrl,
                    onPlayClick = { viewModel.playCurrentMedia() },
                    nextEpisode = uiState.nextEpisode,
                    isNextEpisodeDismissed = uiState.isNextEpisodeDismissed,
                    onToggleFullscreen = { isFullscreen = !isFullscreen },
                    onOpenSubtitlePicker = { viewModel.openSubtitlePicker() },
                    onLockChange = { locked ->
                        if (locked) viewModel.closeSubtitlePicker()
                    },
                    onBackClick = {
                        if (isFullscreen) {
                            isFullscreen = false
                        } else {
                            onBackClick()
                        }
                    },
                    onPlayNextEpisode = { viewModel.playNextEpisode() },
                    onPlayPreviousEpisode = { viewModel.playPreviousEpisode() },
                    hasPreviousEpisode = uiState.episodes.indexOfFirst {
                        it.id == uiState.playingEpisode?.id
                    } > 0,
                    upNextEpisodes = run {
                        val playingIndex = uiState.episodes.indexOfFirst {
                            it.id == uiState.playingEpisode?.id
                        }
                        if (playingIndex >= 0) {
                            uiState.episodes.drop(playingIndex + 1)
                        } else {
                            emptyList()
                        }
                    },
                    playingSeasonNumber = uiState.playingSeasonNumber,
                    onPlayEpisode = { episode -> viewModel.selectEpisode(episode) },
                    onDismissNextEpisode = { viewModel.dismissNextEpisode() },
                    onRetryPlayback = { viewModel.retryPlayback() },
                    onSaveProgress = { pos, dur -> viewModel.saveProgress(pos, dur) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Scrollable Content (hidden when in fullscreen)
            if (!isFullscreen) {
                if (uiState.isLoadingDetail) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = IdlixRed, strokeWidth = 2.dp)
                    }
                } else if (uiState.detailError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.detailError ?: stringResource(R.string.loading_error),
                            color = TextWhite,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    // Scrollable Media Metadata, Episodes, and Cast
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Title
                        item {
                            Text(
                                text = title,
                                color = TextWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Badges Row (Year, Rating, Duration, Quality)
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (year.isNotBlank()) {
                                    Text(text = year, color = TextMuted, fontSize = 13.sp)
                                }

                                if (rating != "N/A") {
                                    Surface(
                                        color = GoldStar.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = GoldStar,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = rating,
                                                color = GoldStar,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                if (durationText.isNotBlank()) {
                                    Text(text = durationText, color = TextMuted, fontSize = 13.sp)
                                }

                                Surface(
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "HD",
                                        color = TextWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Primary Play / Watch Now CTA Button
                        item {
                            Button(
                                onClick = { viewModel.playCurrentMedia() },
                                colors = ButtonDefaults.buttonColors(containerColor = IdlixRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val buttonText = if (uiState.isStreamLoading) {
                                    stringResource(R.string.connecting_to_media)
                                } else if (uiState.series != null) {
                                    val playingEp = uiState.playingEpisode
                                    val selectedEp = uiState.selectedEpisode ?: uiState.episodes.firstOrNull()
                                    if (uiState.resolvedStream != null && playingEp != null) {
                                        "Sedang Diputar: S${uiState.playingSeasonNumber ?: (uiState.selectedSeason?.seasonNumber ?: 1)}E${playingEp.episodeNumber}"
                                    } else if (selectedEp != null) {
                                        "Putar S${uiState.selectedSeason?.seasonNumber ?: 1}E${selectedEp.episodeNumber}: ${selectedEp.name}"
                                    } else {
                                        stringResource(R.string.play_now)
                                    }
                                } else {
                                    if (uiState.resolvedStream != null) {
                                        "Sedang Diputar"
                                    } else {
                                        stringResource(R.string.play_now)
                                    }
                                }
                                Text(
                                    text = buttonText,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Actions Row (Download Offline, Watchlist, Share)
                        item {
                            val activeTargetId = if (uiState.series != null) {
                                (uiState.playingEpisode ?: uiState.selectedEpisode ?: uiState.episodes.firstOrNull())?.id
                            } else {
                                uiState.movie?.id
                            }
                            val activeDownloadItem = activeTargetId?.let { uiState.downloadsByContentId[it] }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Offline Download Action Button (Mobile Only)
                                Surface(
                                    color = if (activeDownloadItem?.status == DownloadStatus.COMPLETED) {
                                        IdlixAccentCyan.copy(alpha = 0.14f)
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = if (activeDownloadItem?.status == DownloadStatus.COMPLETED) {
                                        BorderStroke(1.dp, IdlixAccentCyan.copy(alpha = 0.45f))
                                    } else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (activeDownloadItem != null) {
                                                selectedDownloadSheetContentId = activeDownloadItem.contentId
                                            } else {
                                                ensureNotificationPermission()
                                                if (uiState.movie != null) {
                                                    viewModel.downloadMovie(uiState.movie!!)
                                                } else if (uiState.series != null) {
                                                    val ep = uiState.playingEpisode
                                                        ?: uiState.selectedEpisode
                                                        ?: uiState.episodes.firstOrNull()
                                                    if (ep != null) {
                                                        viewModel.downloadEpisode(ep)
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        when (activeDownloadItem?.status) {
                                            DownloadStatus.QUEUED,
                                            DownloadStatus.RESOLVING -> {
                                                CircularProgressIndicator(
                                                    color = IdlixRed,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${activeDownloadItem.progressPercent}%",
                                                    color = TextWhite,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                            DownloadStatus.DOWNLOADING -> {
                                                CircularProgressIndicator(
                                                    progress = { (activeDownloadItem.progressPercent / 100f).coerceIn(0.05f, 1f) },
                                                    color = IdlixRed,
                                                    trackColor = Color.White.copy(alpha = 0.2f),
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${activeDownloadItem.progressPercent}%",
                                                    color = TextWhite,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                            DownloadStatus.PAUSED -> {
                                                Icon(
                                                    imageVector = Icons.Default.Pause,
                                                    contentDescription = null,
                                                    tint = GoldStar,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.download_paused_label, activeDownloadItem.progressPercent),
                                                    color = GoldStar,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            DownloadStatus.COMPLETED -> {
                                                Icon(
                                                    imageVector = Icons.Default.DownloadDone,
                                                    contentDescription = null,
                                                    tint = IdlixAccentCyan,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.download_downloaded),
                                                    color = TextWhite,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            DownloadStatus.FAILED -> {
                                                Icon(
                                                    imageVector = Icons.Default.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = IdlixRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.download_failed_retry),
                                                    color = IdlixRed,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            null -> {
                                                Icon(
                                                    imageVector = Icons.Default.Download,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.download_action),
                                                    color = TextWhite,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    color = Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isBookmarked = !isBookmarked }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = null,
                                            tint = if (isBookmarked) IdlixRed else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isBookmarked) stringResource(R.string.in_my_list) else stringResource(R.string.my_list),
                                            color = TextWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    color = Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val shareTitle = context.getString(R.string.share)
                                            val shareType = if (uiState.series != null) "series" else "movie"
                                            val shareSlug = uiState.series?.slug?.ifBlank { slug }
                                                ?: uiState.movie?.slug?.ifBlank { slug }
                                                ?: slug
                                            val shareText = context.getString(R.string.share_movie_text, title, "https://idlixku.com/$shareType/$shareSlug")
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, shareTitle))
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.share),
                                            color = TextWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Genres Chips
                        if (genres.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    genres.forEach { genre ->
                                        Surface(
                                            color = Color.White.copy(alpha = 0.06f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = genre,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }

                        // Overview (Expandable)
                        if (overview.isNotBlank()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize()
                                        .clickable { isOverviewExpanded = !isOverviewExpanded }
                                ) {
                                    Text(
                                        text = overview,
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        maxLines = if (isOverviewExpanded) Int.MAX_VALUE else 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isOverviewExpanded) "Tutup" else "Selengkapnya",
                                        color = IdlixRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }

                        // TV Series: Season Selector & Episodes List
                        if (uiState.series != null) {
                            val seasons = uiState.series!!.seasons
                            if (seasons.isNotEmpty()) {
                                item {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = Color.White.copy(alpha = 0.1f)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.episodes),
                                            color = TextWhite,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val allCompleted = uiState.episodes.isNotEmpty() &&
                                            uiState.episodes.all {
                                                uiState.downloadsByContentId[it.id]?.status == DownloadStatus.COMPLETED
                                            }
                                        Surface(
                                            color = Color.White.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = !allCompleted) {
                                                    ensureNotificationPermission()
                                                    viewModel.downloadAllEpisodes()
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Download,
                                                    contentDescription = null,
                                                    tint = if (allCompleted) TextSecondary.copy(alpha = 0.5f) else TextWhite,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.download_all),
                                                    color = if (allCompleted) TextSecondary.copy(alpha = 0.5f) else TextWhite,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Season Chips Row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        seasons.forEach { season ->
                                            val isSelected = uiState.selectedSeason?.seasonNumber == season.seasonNumber
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.selectSeason(season) },
                                                label = {
                                                    Text(
                                                        text = season.name.ifBlank { "Season ${season.seasonNumber}" },
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = IdlixRed,
                                                    selectedLabelColor = Color.White,
                                                    containerColor = Color.White.copy(alpha = 0.08f),
                                                    labelColor = TextSecondary
                                                ),
                                                border = null
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }

                            // Episode Cards
                            items(uiState.episodes) { episode ->
                                val isSelected = (uiState.playingEpisode?.id ?: uiState.selectedEpisode?.id) == episode.id
                                val epDownload = uiState.downloadsByContentId[episode.id]
                                EpisodeCardItem(
                                    episode = episode,
                                    isSelected = isSelected,
                                    downloadItem = epDownload,
                                    onClick = { viewModel.selectEpisode(episode) },
                                    onDownloadClick = {
                                        if (epDownload != null) {
                                            selectedDownloadSheetContentId = epDownload.contentId
                                        } else {
                                            ensureNotificationPermission()
                                            viewModel.downloadEpisode(episode)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }

                        // Cast Section
                        if (castList.isNotEmpty()) {
                            item {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = Color.White.copy(alpha = 0.1f)
                                )

                                Text(
                                    text = stringResource(R.string.cast),
                                    color = TextWhite,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(castList) { cast ->
                                        CastItem(cast = cast)
                                    }
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }

        // Subtitle Picker Modal Bottom Sheet
        SubtitleModalBottomSheet(
            isVisible = uiState.isSubtitlePickerVisible,
            availableSubtitles = uiState.resolvedStream?.subtitles ?: emptyList(),
            selectedSubtitle = uiState.selectedSubtitle,
            isSubtitleEnabled = uiState.isSubtitleEnabled,
            subdlSubtitles = uiState.subdlSubtitles,
            isSearchingSubdl = uiState.isSearchingSubdl,
            subdlCandidates = uiState.subdlCandidates,
            subdlError = uiState.subdlError,
            subdlActiveQuery = uiState.subdlActiveQuery,
            isManualSearchOpen = uiState.isManualSearchOpen,
            manualTitle = uiState.manualTitle,
            manualYear = uiState.manualYear,
            manualSeason = uiState.manualSeason,
            manualEpisode = uiState.manualEpisode,
            isUsingSessionOverride = uiState.isUsingSessionOverride,
            isSeries = uiState.series != null,
            onToggleSubtitle = { viewModel.toggleSubtitle() },
            onSelectTrack = { viewModel.selectSubtitleTrack(it) },
            onSelectSubdl = { viewModel.selectSubdlSubtitle(it) {} },
            onSearchSubdl = { viewModel.searchSubdlSubtitles() },
            onOpenManualSearch = { viewModel.openManualSearch() },
            onCloseManualSearch = { viewModel.closeManualSearch() },
            onManualTitleChange = { viewModel.updateManualTitle(it) },
            onManualYearChange = { viewModel.updateManualYear(it) },
            onManualSeasonChange = { viewModel.updateManualSeason(it) },
            onManualEpisodeChange = { viewModel.updateManualEpisode(it) },
            onSubmitManualSearch = { viewModel.submitManualSearch() },
            onSelectCandidate = { viewModel.selectSubdlCandidate(it) },
            onRestoreOriginalTitle = { viewModel.restoreOriginalTitle() },
            onOpenPositionEditor = {
                viewModel.closeSubtitlePicker()
                isEditingPosition = true
            },
            onDismiss = { viewModel.closeSubtitlePicker() }
        )

        // Fullscreen in-player position editor overlay
        if (isEditingPosition) {
            SubtitlePositionEditorScreen(
                onBack = { isEditingPosition = false }
            )
        }

        // Security Verification (Cloudflare Turnstile in isolated :verify process)
        val verificationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val token = result.data?.getStringExtra(TurnstileVerificationActivity.EXTRA_TOKEN)
            if (result.resultCode == Activity.RESULT_OK && !token.isNullOrBlank()) {
                viewModel.submitVerificationToken(token)
            } else {
                viewModel.cancelVerification()
            }
        }

        LaunchedEffect(uiState.verificationChallenge) {
            val challenge = uiState.verificationChallenge ?: return@LaunchedEffect
            verificationLauncher.launch(
                TurnstileVerificationActivity.createIntent(
                    context = context,
                    siteKey = challenge.siteKey,
                    action = challenge.action,
                    originUrl = challenge.originUrl,
                    title = context.getString(R.string.security_verification),
                    desc = context.getString(R.string.security_verification_desc),
                    cancelLabel = context.getString(R.string.cancel),
                    retryLabel = context.getString(R.string.try_again),
                    failedFormat = context.getString(R.string.verification_failed)
                )
            )
        }

        // Offline Download Action Sheet
        val sheetDownloadItem = selectedDownloadSheetContentId?.let { uiState.downloadsByContentId[it] }
        if (sheetDownloadItem != null) {
            OfflineDownloadActionSheet(
                item = sheetDownloadItem,
                onPlayOffline = {
                    selectedDownloadSheetContentId = null
                    if (sheetDownloadItem.contentType == "episode") {
                        val matchedEp = uiState.episodes.firstOrNull { it.id == sheetDownloadItem.contentId }
                        if (matchedEp != null) {
                            viewModel.selectEpisode(matchedEp)
                        } else {
                            viewModel.playCurrentMedia()
                        }
                    } else {
                        viewModel.playCurrentMedia()
                    }
                },
                onPause = {
                    viewModel.pauseDownload(sheetDownloadItem.contentId)
                },
                onResume = {
                    ensureNotificationPermission()
                    viewModel.resumeDownload(sheetDownloadItem.contentId)
                },
                onDelete = {
                    viewModel.cancelOrRemoveDownload(sheetDownloadItem.contentId)
                    selectedDownloadSheetContentId = null
                },
                onDismiss = {
                    selectedDownloadSheetContentId = null
                }
            )
        }
    }
}

@Composable
private fun EpisodeCardItem(
    episode: EpisodeItem,
    isSelected: Boolean,
    downloadItem: OfflineDownloadItem?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    Surface(
        color = if (isSelected) IdlixRed.copy(alpha = 0.15f) else BackgroundElevated,
        shape = RoundedCornerShape(8.dp),
        border = if (isSelected) BorderStroke(1.5.dp, IdlixRed) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Still Image
            Box(
                modifier = Modifier
                    .width(100.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.3f))
            ) {
                AsyncImage(
                    model = episode.fullStillUrl,
                    contentDescription = episode.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = IdlixRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${episode.episodeNumber}. ${episode.name}",
                    color = if (isSelected) IdlixRed else TextWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val epOverview = episode.overview
                if (!epOverview.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = epOverview,
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val epRuntime = episode.runtime
                    if (epRuntime != null && epRuntime > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$epRuntime min",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    if (downloadItem?.status == DownloadStatus.COMPLETED) {
                        Text(
                            text = "${downloadItem.qualityLabel} • ${downloadItem.formattedSize}",
                            color = IdlixAccentCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (downloadItem != null && downloadItem.isActive) {
                        Text(
                            text = "${downloadItem.progressPercent}% • ${downloadItem.formattedSize}",
                            color = IdlixRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onDownloadClick,
                modifier = Modifier.size(44.dp)
            ) {
                when (downloadItem?.status) {
                    DownloadStatus.QUEUED,
                    DownloadStatus.RESOLVING -> {
                        CircularProgressIndicator(
                            color = IdlixRed,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DownloadStatus.DOWNLOADING -> {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { (downloadItem.progressPercent / 100f).coerceIn(0.05f, 1f) },
                                color = IdlixRed,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "${downloadItem.progressPercent}",
                                color = TextWhite,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    DownloadStatus.PAUSED -> {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = stringResource(R.string.download_resume),
                            tint = GoldStar,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    DownloadStatus.COMPLETED -> {
                        Icon(
                            imageVector = Icons.Default.DownloadDone,
                            contentDescription = stringResource(R.string.download_downloaded),
                            tint = IdlixAccentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    DownloadStatus.FAILED -> {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = stringResource(R.string.download_failed_retry),
                            tint = IdlixRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    null -> {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = stringResource(R.string.download_action),
                            tint = TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineDownloadActionSheet(
    item: OfflineDownloadItem,
    onPlayOffline: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.download_sheet_title),
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.title,
                color = TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))

            val statusText = when (item.status) {
                DownloadStatus.QUEUED -> stringResource(R.string.download_status_queued)
                DownloadStatus.RESOLVING -> stringResource(R.string.download_status_resolving)
                DownloadStatus.DOWNLOADING -> stringResource(
                    R.string.download_status_downloading,
                    item.progressPercent,
                    item.formattedSize
                )
                DownloadStatus.PAUSED -> stringResource(
                    R.string.download_status_paused,
                    item.progressPercent,
                    item.formattedSize
                )
                DownloadStatus.COMPLETED -> stringResource(
                    R.string.download_status_completed,
                    "${item.qualityLabel} • ${item.formattedSize}"
                )
                DownloadStatus.FAILED -> stringResource(
                    R.string.download_status_failed,
                    item.errorMessage ?: ""
                )
            }

            Text(
                text = statusText,
                color = when (item.status) {
                    DownloadStatus.COMPLETED -> IdlixAccentCyan
                    DownloadStatus.FAILED -> IdlixRed
                    DownloadStatus.PAUSED -> GoldStar
                    else -> TextSecondary
                },
                fontSize = 13.sp
            )

            if (item.status != DownloadStatus.COMPLETED) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = IdlixRed,
                    trackColor = BorderDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (item.status == DownloadStatus.COMPLETED) {
                Button(
                    onClick = onPlayOffline,
                    colors = ButtonDefaults.buttonColors(containerColor = IdlixRed),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.download_play_offline),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else if (item.isActive) {
                Button(
                    onClick = onPause,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = null,
                        tint = TextWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.download_pause),
                        color = TextWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else if (item.status == DownloadStatus.PAUSED || item.status == DownloadStatus.FAILED) {
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = IdlixRed),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.download_resume),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedButton(
                onClick = onDelete,
                border = BorderStroke(1.dp, IdlixRed.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = IdlixRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (item.status == DownloadStatus.COMPLETED) {
                        stringResource(R.string.download_delete)
                    } else {
                        stringResource(R.string.download_cancel)
                    },
                    color = IdlixRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CastItem(cast: CastMember) {
    Column(
        modifier = Modifier.width(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = cast.fullProfileUrl,
            contentDescription = cast.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.1f))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = cast.name,
            color = TextWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val castChar = cast.character
        if (!castChar.isNullOrBlank()) {
            Text(
                text = castChar,
                color = TextMuted,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
