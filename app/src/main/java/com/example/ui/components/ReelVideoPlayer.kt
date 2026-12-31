package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.FeedReel
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ObsidianBackground
import kotlinx.coroutines.delay
import java.io.File

/**
 * Builds a single reusable ExoPlayer tuned for up to 4K UHD playback,
 * decoder fallback stability, and instant reel-to-reel switching without GC spikes.
 */
@OptIn(UnstableApi::class)
fun buildSharedReelPlayer(context: Context): ExoPlayer {
    val trackSelector = DefaultTrackSelector(context).apply {
        setParameters(
            buildUponParameters()
                .setMaxVideoSize(3840, 2160) // Full 4K UHD ceiling
                .setForceHighestSupportedBitrate(true)
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
        )
    }
    val audioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
        .build()
    val httpFactory = DefaultHttpDataSource.Factory()
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(8_000)
        .setReadTimeoutMs(12_000)
    val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 4_000,
            /* maxBufferMs = */ 15_000,
            /* bufferForPlaybackMs = */ 500,
            /* bufferForPlaybackAfterRebufferMs = */ 1_200,
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()
    val renderersFactory = DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)
    return ExoPlayer.Builder(context, renderersFactory)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
        .setHandleAudioBecomingNoisy(true)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 1f
        }
}

fun formatQualityBadge(videoSize: VideoSize): String? {
    val maxDim = maxOf(videoSize.width, videoSize.height)
    val minDim = minOf(videoSize.width, videoSize.height)
    if (maxDim <= 0 || minDim <= 0) return null
    return when {
        maxDim >= 3840 || minDim >= 2160 -> "4K"
        maxDim >= 2560 || minDim >= 1440 -> "2K"
        maxDim >= 1920 || minDim >= 1080 -> "1080p"
        maxDim >= 1280 || minDim >= 720 -> "720p"
        minDim >= 480 -> "HD"
        else -> null
    }
}

@OptIn(UnstableApi::class)
@Composable
fun ReelVideoPlayer(
    reel: FeedReel,
    sharedPlayer: ExoPlayer,
    isActive: Boolean,
    isMuted: Boolean,
    onDoubleTapLike: () -> Unit,
    onQualityDetected: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    var isPausedByUser by remember(reel.id) { mutableStateOf(false) }
    var isBuffering by remember(reel.id) { mutableStateOf(isActive) }
    var isFirstFrameRendered by remember(reel.id) { mutableStateOf(false) }
    var playbackError by remember(reel.id) { mutableStateOf<String?>(null) }
    var retryToken by remember(reel.id) { mutableStateOf(0) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var hasAudioTrack by remember(reel.id) { mutableStateOf<Boolean?>(null) }

    val latestIsMuted by rememberUpdatedState(isMuted)
    val latestIsPausedByUser by rememberUpdatedState(isPausedByUser)
    val latestOnQualityDetected by rememberUpdatedState(onQualityDetected)

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    val heartScale by animateFloatAsState(
        targetValue = if (showHeartBurst) 1.25f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "heartBurstScale",
    )

    // GPU-only cover fade (no layout pass or saveLayer overhead during fast VerticalPager swipes)
    val coverAlpha by animateFloatAsState(
        targetValue = if (!isFirstFrameRendered || isPreview || playbackError != null) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "coverFade",
    )

    val thumbModel = remember(reel.thumbnailLocalPath, reel.fallbackThumbRes) {
        val rawData: Any = reel.thumbnailLocalPath
            .takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?: reel.fallbackThumbRes
        ImageRequest.Builder(context)
            .data(rawData)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .error(reel.fallbackThumbRes)
            .build()
    }
    val previewPainter = if (isPreview) painterResource(reel.fallbackThumbRes) else null

    // Attach listener and start/reuse media item on the single shared ExoPlayer when settled.
    DisposableEffect(reel.id, retryToken, isActive, sharedPlayer) {
        if (!isActive || isPreview) {
            isFirstFrameRendered = false
            isBuffering = false
            onQualityDetected(null)
            return@DisposableEffect onDispose {}
        }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                latestOnQualityDetected(formatQualityBadge(videoSize))
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (tracks.groups.isNotEmpty()) {
                    hasAudioTrack = tracks.containsType(C.TRACK_TYPE_AUDIO)
                }
            }

            override fun onRenderedFirstFrame() {
                isFirstFrameRendered = true
                isBuffering = false
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                val cause = error.cause
                playbackError = if (cause is HttpDataSource.InvalidResponseCodeException) {
                    "Video source blocked (HTTP ${cause.responseCode})."
                } else {
                    "Video unavailable right now."
                }
            }
        }
        sharedPlayer.addListener(listener)

        onDispose {
            sharedPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(reel.id, retryToken, isActive, sharedPlayer) {
        if (!isActive || isPreview) return@LaunchedEffect
        isBuffering = true
        playbackError = null
        // Let the settled page frame commit before swapping media.
        withFrameNanos { }

        val currentMediaId = sharedPlayer.currentMediaItem?.mediaId
        if (currentMediaId != reel.id || retryToken > 0) {
            isFirstFrameRendered = false
            onQualityDetected(null)
            val mediaItem = MediaItem.Builder()
                .setMediaId(reel.id)
                .setUri(Uri.parse(reel.videoSource))
                .build()
            sharedPlayer.setMediaItem(mediaItem)
            sharedPlayer.prepare()
        } else if (sharedPlayer.playbackState == Player.STATE_READY) {
            isFirstFrameRendered = true
            isBuffering = false
            hasAudioTrack = sharedPlayer.currentTracks.containsType(C.TRACK_TYPE_AUDIO)
            onQualityDetected(formatQualityBadge(sharedPlayer.videoSize))
        }
        sharedPlayer.volume = if (latestIsMuted) 0f else 1f
        sharedPlayer.playWhenReady = !latestIsPausedByUser
    }

    LaunchedEffect(sharedPlayer, isActive, isPausedByUser) {
        if (isActive) {
            sharedPlayer.playWhenReady = !isPausedByUser
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .pointerInput(reel.id) {
                detectTapGestures(
                    onTap = {
                        if (playbackError == null) {
                            isPausedByUser = !isPausedByUser
                        }
                    },
                    onDoubleTap = {
                        showHeartBurst = true
                        onDoubleTapLike()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // Attach the single TextureView PlayerView strictly to the active settled page.
        if (isActive && !isPreview) {
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_reel_player, null, false) as PlayerView
                    view.player = sharedPlayer
                    view
                },
                update = { view ->
                    if (view.player !== sharedPlayer) {
                        view.player = sharedPlayer
                    }
                },
                onRelease = { view ->
                    // Only detach if this view still owns the currently active media item.
                    if (sharedPlayer.currentMediaItem?.mediaId == reel.id) {
                        view.player = null
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Cover thumbnail pre-cached for offscreen pages; GPU alpha fade on first video frame.
        AsyncImage(
            model = thumbModel,
            contentDescription = "Reel cover thumbnail",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = coverAlpha },
        )

        // Honest subtle badge only if the video file genuinely contains no audio track.
        if (isActive && hasAudioTrack == false && playbackError == null) {
            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 104.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "No audio track in this video",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = "No audio",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
        }

        // Buffering spinner
        if (isBuffering && isActive && playbackError == null && !isPausedByUser) {
            CircularProgressIndicator(
                color = Color.White.copy(alpha = 0.85f),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(34.dp),
            )
        }

        // Paused indicator
        AnimatedVisibility(
            visible = isPausedByUser && playbackError == null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
        }

        // Error fallback with retry button
        if (playbackError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = playbackError ?: "Could not load video",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            playbackError = null
                            isBuffering = true
                            retryToken++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Retry")
                    }
                }
            }
        }

        // Double-tap animated heart burst
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = CoralRose,
                modifier = Modifier
                    .size(108.dp)
                    .graphicsLayer {
                        scaleX = heartScale
                        scaleY = heartScale
                        alpha = 0.95f
                    },
            )
        }
    }
}
