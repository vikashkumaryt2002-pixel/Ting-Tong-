package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ContentFormat
import com.example.data.CreatorSummary
import com.example.data.FeedReel
import com.example.data.ReelCategory
import com.example.data.formatCompactCount
import com.example.data.toCreatorSummary
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.ReelOverlayContent
import com.example.ui.components.ReelVideoPlayer
import com.example.ui.components.buildSharedReelPlayer
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextSecondary
import java.io.File

private val CardOverlayScrim = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color.Black.copy(alpha = 0.25f),
        0.5f to Color.Transparent,
        1.0f to Color.Black.copy(alpha = 0.85f),
    )
)

@Composable
fun DiscoverScreen(
    viewModel: TingTongViewModel,
    onlySaved: Boolean = false,
    autoFocusSearch: Boolean = false,
    onAutoFocusConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val forYou by viewModel.forYouFeed.collectAsStateWithLifecycle()
    val savedReels by viewModel.savedFeedReels.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ReelCategory?>(null) }
    var selectedFormat by remember { mutableStateOf<ContentFormat?>(null) }
    var selectedReelForPlayback by remember { mutableStateOf<FeedReel?>(null) }
    var viewingCreator by remember { mutableStateOf<CreatorSummary?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            searchFocusRequester.requestFocus()
            onAutoFocusConsumed()
        }
    }

    val sourceList = if (onlySaved) savedReels else forYou
    val filteredReels by remember(sourceList, searchQuery, selectedCategory, selectedFormat) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            sourceList.filter { reel ->
                val matchesCat = selectedCategory == null || reel.category == selectedCategory
                val matchesFormat = selectedFormat == null || reel.contentFormat == selectedFormat
                val matchesQuery = q.isEmpty() ||
                    reel.caption.lowercase().contains(q) ||
                    reel.authorHandle.lowercase().contains(q) ||
                    reel.authorName.lowercase().contains(q) ||
                    reel.musicTrack.lowercase().contains(q) ||
                    reel.hashtags.any { it.lowercase().contains(q) }
                matchesCat && matchesFormat && matchesQuery
            }
        }
    }

    val trendingTags = remember {
        listOf("#tingtong", "#dance", "#travel", "#food", "#music", "#viral")
    }

    if (viewingCreator != null) {
        CreatorProfileScreen(
            creator = viewingCreator!!,
            viewModel = viewModel,
            onBack = { viewingCreator = null },
        )
        return
    }

    if (selectedReelForPlayback != null) {
        BackHandler { selectedReelForPlayback = null }
        FullscreenReelOverlay(
            reel = selectedReelForPlayback!!,
            viewModel = viewModel,
            isMuted = isMuted,
            onClose = { selectedReelForPlayback = null },
        )
        return
    }

    val bgPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_app_backdrop_v2_1798636515214)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        AsyncImage(
            model = R.drawable.img_app_backdrop_v2_1798636515214,
            contentDescription = null,
            placeholder = bgPreview,
            error = bgPreview,
            contentScale = ContentScale.Crop,
            alpha = 0.18f,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (onlySaved) "Saved Reels" else "Discover",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
            )

            if (!onlySaved && filteredReels.isNotEmpty()) {
                Surface(
                    onClick = { selectedReelForPlayback = filteredReels.random() },
                    shape = RoundedCornerShape(50),
                    color = CoralRose.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, CoralRose),
                    modifier = Modifier.testTag("discover_random_play_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = CoralRose,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Surprise Me",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search creators, hashtags, reels...") },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberAqua,
                unfocusedBorderColor = ObsidianBorder,
                focusedContainerColor = ObsidianSurface,
                unfocusedContainerColor = ObsidianSurface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(searchFocusRequester)
                .testTag("discover_search_input"),
        )

        if (!onlySaved) {
            Spacer(modifier = Modifier.height(10.dp))

            // Format filter: All | Shorts | Videos
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = selectedFormat == null,
                    onClick = { selectedFormat = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberAqua,
                        selectedLabelColor = ObsidianBackground,
                        containerColor = ObsidianSurface,
                        labelColor = TextSecondary,
                    ),
                    border = null,
                    modifier = Modifier.testTag("filter_format_all"),
                )
                FilterChip(
                    selected = selectedFormat == ContentFormat.SHORT,
                    onClick = {
                        selectedFormat = if (selectedFormat == ContentFormat.SHORT) null else ContentFormat.SHORT
                    },
                    label = { Text(stringResource(R.string.filter_shorts)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CoralRose,
                        selectedLabelColor = Color.White,
                        containerColor = ObsidianSurface,
                        labelColor = TextSecondary,
                    ),
                    border = null,
                    modifier = Modifier.testTag("filter_format_short"),
                )
                FilterChip(
                    selected = selectedFormat == ContentFormat.VIDEO,
                    onClick = {
                        selectedFormat = if (selectedFormat == ContentFormat.VIDEO) null else ContentFormat.VIDEO
                    },
                    label = { Text(stringResource(R.string.filter_videos)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberAqua,
                        selectedLabelColor = ObsidianBackground,
                        containerColor = ObsidianSurface,
                        labelColor = TextSecondary,
                    ),
                    border = null,
                    modifier = Modifier.testTag("filter_format_video"),
                )
            }

            if (searchQuery.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    trendingTags.forEach { tag ->
                        Surface(
                            onClick = { searchQuery = tag },
                            shape = RoundedCornerShape(50),
                            color = CyberAqua.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, CyberAqua.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberAqua,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All Topics") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CoralRose,
                        selectedLabelColor = Color.White,
                        containerColor = ObsidianSurfaceVariant,
                        labelColor = TextSecondary,
                    ),
                    border = null,
                )
                ReelCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = if (selectedCategory == cat) null else cat
                        },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralRose,
                            selectedLabelColor = Color.White,
                            containerColor = ObsidianSurfaceVariant,
                            labelColor = TextSecondary,
                        ),
                        border = null,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredReels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (onlySaved) "No saved reels yet. Bookmark any reel to watch it here."
                    else "No matching reels found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(filteredReels, key = { it.id }) { reel ->
                    DiscoverReelCard(
                        reel = reel,
                        onClick = { selectedReelForPlayback = reel },
                        onCreatorClick = { viewingCreator = reel.toCreatorSummary() },
                    )
                }
            }
        }
    }
    }
}

@Composable
fun DiscoverReelCard(
    reel: FeedReel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCreatorClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val thumbModel = remember(reel.thumbnailLocalPath, reel.fallbackThumbRes) {
        val rawData: Any = reel.thumbnailLocalPath
            .takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?: reel.fallbackThumbRes
        ImageRequest.Builder(context)
            .data(rawData)
            .size(360, 560)
            .crossfade(false)
            .error(reel.fallbackThumbRes)
            .build()
    }
    val previewPainter = if (isPreview) painterResource(reel.fallbackThumbRes) else null

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(9f / 14f)
            .clickable(onClick = onClick)
            .testTag("reel_card_${reel.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = thumbModel,
                contentDescription = reel.caption.ifBlank { "Reel thumbnail" },
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardOverlayScrim)
            )

            // Top-left SHORT / VIDEO format badge
            Surface(
                shape = RoundedCornerShape(50),
                color = if (reel.contentFormat == ContentFormat.SHORT)
                    CoralRose.copy(alpha = 0.82f)
                else CyberAqua.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = reel.contentFormat.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reel.contentFormat == ContentFormat.SHORT) Color.White else ObsidianBackground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }

            // Top duration pill
            if (reel.durationSec > 0L) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "${reel.durationSec}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Center subtle play badge
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }

            // Bottom details
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = reel.caption.ifBlank { reel.authorName },
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = reel.authorHandle,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberAqua,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (onCreatorClick != null) Modifier.clickable(onClick = onCreatorClick)
                                else Modifier
                            ),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = CoralRose,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = formatCompactCount(reel.likesCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FullscreenReelOverlay(
    reel: FeedReel,
    viewModel: TingTongViewModel,
    isMuted: Boolean,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val sampleComments by viewModel.sampleComments.collectAsStateWithLifecycle()
    var showComments by remember { mutableStateOf(false) }
    var viewingCreator by remember { mutableStateOf<CreatorSummary?>(null) }
    var qualityBadge by remember { mutableStateOf<String?>(null) }

    val sharedPlayer = remember(context) { buildSharedReelPlayer(context) }
    DisposableEffect(sharedPlayer) {
        onDispose {
            sharedPlayer.clearVideoSurface()
            sharedPlayer.stop()
            sharedPlayer.clearMediaItems()
            sharedPlayer.release()
        }
    }
    LaunchedEffect(sharedPlayer, isMuted) {
        sharedPlayer.volume = if (isMuted) 0f else 1f
    }

    if (viewingCreator != null) {
        CreatorProfileScreen(
            creator = viewingCreator!!,
            viewModel = viewModel,
            onBack = { viewingCreator = null },
        )
        return
    }

    val commentCount = if (reel.sampleFlag) {
        sampleComments[reel.id]?.size?.toLong() ?: reel.commentsCount
    } else reel.commentsCount

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        ReelVideoPlayer(
            reel = reel,
            sharedPlayer = sharedPlayer,
            isActive = true,
            isMuted = isMuted,
            onDoubleTapLike = {
                if (reel.id !in likedIds) viewModel.toggleLike(reel)
            },
            onQualityDetected = { qualityBadge = it },
            modifier = Modifier.fillMaxSize(),
        )

        ReelOverlayContent(
            reel = reel,
            isLiked = reel.id in likedIds,
            isSaved = reel.id in savedIds,
            isOwnedByUser = !reel.sampleFlag && reel.authorId == viewModel.currentUserId,
            commentCountDisplay = commentCount,
            onLikeClick = { viewModel.toggleLike(reel) },
            onCommentClick = { showComments = true },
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
            onDeleteClick = {
                viewModel.deleteReel(reel)
                onClose()
            },
            isFollowing = reel.authorId in followingIds,
            qualityBadge = qualityBadge,
            onCreatorClick = { viewingCreator = reel.toCreatorSummary() },
            onFollowClick = { viewModel.toggleFollow(reel.toCreatorSummary()) },
            modifier = Modifier.fillMaxSize(),
        )

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .testTag("fullscreen_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
            )
        }
    }

    if (showComments) {
        val commentsFlow = remember(reel.id) { viewModel.observeComments(reel) }
        val comments by commentsFlow.collectAsState(initial = emptyList())
        CommentsBottomSheet(
            reel = reel,
            comments = comments,
            onDismiss = { showComments = false },
            onPostComment = { text, onDone -> viewModel.postComment(reel, text, onDone) },
        )
    }
}
