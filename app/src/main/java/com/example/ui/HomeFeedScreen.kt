package com.example.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CreatorSummary
import com.example.data.FeedReel
import com.example.data.toCreatorSummary
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.ReelOverlayContent
import com.example.ui.components.ReelVideoPlayer
import com.example.ui.components.buildSharedReelPlayer
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

enum class FeedTab(val labelRes: Int) {
    FOR_YOU(R.string.tab_for_you),
    RANDOM(R.string.tab_random),
    MY_FEED(R.string.tab_my_reels),
}

private val TopScrimBrush = Brush.verticalGradient(
    listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
)

@Composable
fun HomeFeedScreen(
    viewModel: TingTongViewModel,
    isScreenActive: Boolean,
    onNavigateToUpload: () -> Unit,
    onNavigateToSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val forYouReels by viewModel.forYouFeed.collectAsStateWithLifecycle()
    val randomReels by viewModel.randomFeed.collectAsStateWithLifecycle()
    val myReels by viewModel.myFeedReels.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val sampleComments by viewModel.sampleComments.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(FeedTab.FOR_YOU) }
    var activeCommentReel by remember { mutableStateOf<FeedReel?>(null) }
    var viewingCreator by remember { mutableStateOf<CreatorSummary?>(null) }
    var activeQualityBadge by remember { mutableStateOf<String?>(null) }

    // Single reused 4K-capable ExoPlayer eliminates per-swipe allocation & GC jank.
    val sharedPlayer = remember(context) { buildSharedReelPlayer(context) }

    DisposableEffect(sharedPlayer, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> sharedPlayer.playWhenReady = false
                Lifecycle.Event.ON_RESUME -> {
                    if (isScreenActive && viewingCreator == null) {
                        sharedPlayer.playWhenReady = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sharedPlayer.clearVideoSurface()
            sharedPlayer.stop()
            sharedPlayer.clearMediaItems()
            sharedPlayer.release()
        }
    }

    LaunchedEffect(sharedPlayer, isMuted) {
        sharedPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(sharedPlayer, isScreenActive, viewingCreator) {
        if (!isScreenActive || viewingCreator != null) {
            sharedPlayer.playWhenReady = false
        }
    }

    if (viewingCreator != null) {
        CreatorProfileScreen(
            creator = viewingCreator!!,
            viewModel = viewModel,
            onBack = { viewingCreator = null },
        )
        return
    }

    val reels = when (selectedTab) {
        FeedTab.FOR_YOU -> forYouReels
        FeedTab.RANDOM -> randomReels
        FeedTab.MY_FEED -> myReels
    }

    val pagerState = rememberPagerState(pageCount = { reels.size })
    val settledPage by remember(pagerState) { derivedStateOf { pagerState.settledPage } }
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.28f,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        if (reels.isEmpty()) {
            EmptyFeedState(
                onUploadClick = onNavigateToUpload,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            VerticalPager(
                state = pagerState,
                flingBehavior = flingBehavior,
                beyondViewportPageCount = 1,
                key = { index -> "${selectedTab.name}_${reels.getOrNull(index)?.id ?: index}" },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val reel = reels[page]
                val isCurrentPage = isScreenActive && settledPage == page
                val commentCount = if (reel.sampleFlag) {
                    sampleComments[reel.id]?.size?.toLong() ?: reel.commentsCount
                } else {
                    reel.commentsCount
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    ReelVideoPlayer(
                        reel = reel,
                        sharedPlayer = sharedPlayer,
                        isActive = isCurrentPage,
                        isMuted = isMuted,
                        onDoubleTapLike = {
                            if (reel.id !in likedIds) {
                                viewModel.toggleLike(reel)
                            }
                        },
                        onQualityDetected = { badge ->
                            if (isCurrentPage) {
                                activeQualityBadge = badge
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )

                    ReelOverlayContent(
                        reel = reel,
                        isLiked = reel.id in likedIds,
                        isSaved = reel.id in savedIds,
                        isOwnedByUser = !reel.sampleFlag && reel.authorId == viewModel.currentUserId,
                        commentCountDisplay = commentCount,
                        onLikeClick = { viewModel.toggleLike(reel) },
                        onCommentClick = { activeCommentReel = reel },
                        onSaveClick = { viewModel.toggleSave(reel) },
                        onShareClick = {
                            viewModel.recordShare(reel)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Watch this reel on Ting Tong: \"${reel.caption}\" by ${reel.authorHandle}",
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Reel"))
                        },
                        onDeleteClick = { viewModel.deleteReel(reel) },
                        isActive = isCurrentPage,
                        isFollowing = reel.authorId in followingIds,
                        qualityBadge = if (isCurrentPage) activeQualityBadge else null,
                        onCreatorClick = { viewingCreator = reel.toCreatorSummary() },
                        onFollowClick = { viewModel.toggleFollow(reel.toCreatorSummary()) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Subtle top gradient for legibility of floating switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .align(Alignment.TopCenter)
                .background(TopScrimBrush)
        )

        // Top floating switcher: For You | Random | My Feed + Shuffle + Mute
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = {
                    selectedTab = FeedTab.RANDOM
                    viewModel.shuffleRandomFeed()
                    scope.launch {
                        if (pagerState.pageCount > 0) pagerState.scrollToPage(0)
                    }
                },
                modifier = Modifier.testTag("feed_shuffle_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.shuffle),
                    tint = if (selectedTab == FeedTab.RANDOM) CyberAqua else Color.White,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FeedTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                selectedTab = tab
                                scope.launch {
                                    if (pagerState.pageCount > 0) pagerState.scrollToPage(0)
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("feed_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.titleSmall.copy(
                                shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), blurRadius = 6f)
                            ),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.65f),
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 24.dp else 0.dp)
                                .height(3.dp)
                                .background(
                                    color = if (tab == FeedTab.RANDOM) CyberAqua else CoralRose,
                                    shape = RoundedCornerShape(2.dp),
                                )
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateToSearch,
                    modifier = Modifier.testTag("feed_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.search_reels),
                        tint = Color.White,
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleMute() },
                    modifier = Modifier.testTag("feed_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                        else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.mute_toggle),
                        tint = Color.White,
                    )
                }
            }
        }

        // Small Random Shuffle pill when browsing Random tab
        if (selectedTab == FeedTab.RANDOM && reels.isNotEmpty()) {
            Surface(
                onClick = {
                    viewModel.shuffleRandomFeed()
                    scope.launch { pagerState.scrollToPage(0) }
                },
                shape = RoundedCornerShape(50),
                color = ObsidianBackground.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, CyberAqua.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 58.dp)
                    .testTag("random_pill_shuffle_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = CyberAqua,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Next Random Mix",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    activeCommentReel?.let { reel ->
        val commentsFlow = remember(reel.id) { viewModel.observeComments(reel) }
        val comments by commentsFlow.collectAsState(initial = emptyList())
        CommentsBottomSheet(
            reel = reel,
            comments = comments,
            onDismiss = { activeCommentReel = null },
            onPostComment = { text, onDone ->
                viewModel.postComment(reel, text, onDone)
            },
        )
    }
}

@Composable
private fun EmptyFeedState(
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.VideoLibrary,
            contentDescription = null,
            tint = CyberAqua,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = stringResource(R.string.no_reels_yet),
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onUploadClick,
            colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
            modifier = Modifier.testTag("empty_feed_upload_button"),
        ) {
            Text(stringResource(R.string.upload_reel_title))
        }
    }
}
