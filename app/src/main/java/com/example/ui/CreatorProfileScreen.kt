package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CreatorSummary
import com.example.data.FeedReel
import com.example.data.formatCompactCount
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary

/**
 * Public creator profile screen allowing users to inspect any creator's bio, stats,
 * videos & shorts, follow/unfollow them, and like/heart the creator or their reels.
 */
@Composable
fun CreatorProfileScreen(
    creator: CreatorSummary,
    viewModel: TingTongViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val forYouFeed by viewModel.forYouFeed.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val likedCreatorIds by viewModel.likedCreatorIds.collectAsStateWithLifecycle()
    val likedReelIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()

    val creatorProfileFlow = remember(creator.id) { viewModel.observeCreatorProfile(creator) }
    val remoteProfile by creatorProfileFlow.collectAsState(initial = null)

    var activeFullscreenReel by remember { mutableStateOf<FeedReel?>(null) }

    if (activeFullscreenReel != null) {
        BackHandler { activeFullscreenReel = null }
        FullscreenReelOverlay(
            reel = activeFullscreenReel!!,
            viewModel = viewModel,
            isMuted = isMuted,
            onClose = { activeFullscreenReel = null },
        )
        return
    }

    val isSelf = creator.id == viewModel.currentUserId
    val isFollowing = creator.id in followingIds
    val isCreatorLiked = creator.id in likedCreatorIds

    val creatorReels = remember(forYouFeed, creator.id) {
        forYouFeed.filter { it.authorId == creator.id }
    }

    val displayName = remoteProfile?.displayName?.takeIf { it.isNotBlank() } ?: creator.displayName
    val handle = remoteProfile?.handle?.takeIf { it.isNotBlank() } ?: creator.handle
    val photoUrl = remoteProfile?.photoUrl?.takeIf { it.isNotBlank() } ?: creator.photoUrl
    val bio = remoteProfile?.bio?.takeIf { it.isNotBlank() }
        ?: if (creator.sampleFlag) "Featured Ting Tong creator · Short reels & fresh vibes"
        else "Creating videos & shorts on Ting Tong"

    val baseFollowers = remoteProfile?.followersCount ?: if (creator.sampleFlag) {
        ((creator.id.hashCode().toLong().let { if (it < 0) -it else it } % 42000L) + 1250L)
    } else 0L
    val shownFollowers = (baseFollowers + if (creator.sampleFlag && isFollowing) 1L else 0L).coerceAtLeast(0L)

    val totalReelLikes = remember(creatorReels, likedReelIds, isCreatorLiked) {
        creatorReels.sumOf { it.likesCount + if (it.id in likedReelIds && it.sampleFlag) 1L else 0L } +
            if (isCreatorLiked) 1L else 0L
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
            alpha = 0.16f,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("creator_profile_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
                Text(
                    text = handle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 118.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Large Avatar
                        Surface(
                            shape = CircleShape,
                            color = ObsidianSurface,
                            border = BorderStroke(
                                width = 2.5.dp,
                                brush = Brush.linearGradient(listOf(CoralRose, CyberAqua)),
                            ),
                            modifier = Modifier.size(96.dp),
                        ) {
                            if (photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "$displayName photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(CoralRose, CyberAqua))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "T",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = handle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberAqua,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // KPI Stats Row: Videos | Followers | Likes
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianSurface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                CreatorStat(formatCompactCount(shownFollowers), stringResource(R.string.followers_label))
                                CreatorStat(formatCompactCount(totalReelLikes), stringResource(R.string.likes_label))
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Follow + Like Creator Buttons
                        if (!isSelf) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isFollowing) {
                                    OutlinedButton(
                                        onClick = { viewModel.toggleFollow(creator) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.25.dp, CyberAqua),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = CyberAqua.copy(alpha = 0.14f),
                                            contentColor = CyberAqua,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("creator_follow_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.following),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.toggleFollow(creator) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CoralRose,
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("creator_follow_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.follow),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { viewModel.toggleLikeCreator(creator) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = 1.25.dp,
                                        color = if (isCreatorLiked) CoralRose else ObsidianBorder,
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isCreatorLiked) CoralRose.copy(alpha = 0.18f)
                                        else ObsidianSurface.copy(alpha = 0.9f),
                                        contentColor = if (isCreatorLiked) CoralRose else Color.White,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("creator_like_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isCreatorLiked) Icons.Rounded.Favorite
                                        else Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isCreatorLiked) stringResource(R.string.liked_creator)
                                        else stringResource(R.string.like_creator),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = CyberAqua.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, CyberAqua.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = "This is your profile",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyberAqua,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = CyberAqua,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.creator_videos_tab),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }

                if (creatorReels.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.no_creator_reels),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                        )
                    }
                } else {
                    items(creatorReels, key = { it.id }) { reel ->
                        DiscoverReelCard(
                            reel = reel,
                            onClick = { activeFullscreenReel = reel },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
    }
}
