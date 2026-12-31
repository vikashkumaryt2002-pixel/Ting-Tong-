package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FeedReel
import com.example.data.ReelComment
import com.example.data.ReelVisibility
import com.example.data.formatCompactCount
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGold

private val BottomScrimBrush = Brush.verticalGradient(
    listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.45f),
        Color.Black.copy(alpha = 0.85f),
    )
)
private val AvatarGradientBrush = Brush.linearGradient(listOf(CoralRose, CyberAqua))
private val OverlayShadow = Shadow(color = Color.Black.copy(alpha = 0.75f), blurRadius = 8f)
private val LabelShadow = Shadow(color = Color.Black.copy(alpha = 0.75f), blurRadius = 6f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReelOverlayContent(
    reel: FeedReel,
    isLiked: Boolean,
    isSaved: Boolean,
    isOwnedByUser: Boolean,
    commentCountDisplay: Long,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    isFollowing: Boolean = false,
    qualityBadge: String? = null,
    onCreatorClick: () -> Unit = {},
    onFollowClick: () -> Unit = {},
) {
    val bodyTypography = MaterialTheme.typography.bodyMedium
    val shadowStyle = remember(bodyTypography) { bodyTypography.copy(shadow = OverlayShadow) }
    val titleTypography = MaterialTheme.typography.titleMedium
    val titleShadowStyle = remember(titleTypography) { titleTypography.copy(shadow = OverlayShadow) }
    val labelTypography = MaterialTheme.typography.labelMedium
    val labelShadowStyle = remember(labelTypography) { labelTypography.copy(shadow = LabelShadow) }
    val musicTypography = MaterialTheme.typography.bodySmall
    val musicShadowStyle = remember(musicTypography) { musicTypography.copy(shadow = LabelShadow) }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.18f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeBounce",
    )

    Box(modifier = modifier) {
        // Subtle bottom gradient scrim so white text stays crisp on any video frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(BottomScrimBrush)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 10.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left metadata stack
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Inline Creator Avatar (matches screenshot layout)
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1F1F2E),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.9f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clickable(onClick = onCreatorClick)
                            .testTag("reel_creator_avatar"),
                    ) {
                        if (reel.authorPhotoUrl.isNotBlank()) {
                            AsyncImage(
                                model = reel.authorPhotoUrl,
                                contentDescription = stringResource(R.string.view_profile),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.clip(CircleShape),
                            )
                        } else {
                            val initial = reel.authorName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T"
                            Box(
                                modifier = Modifier.background(AvatarGradientBrush),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Text(
                        text = reel.authorHandle,
                        style = titleShadowStyle,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable(onClick = onCreatorClick)
                            .testTag("reel_creator_handle"),
                    )

                    if (!isOwnedByUser) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isFollowing) CyberAqua.copy(alpha = 0.22f)
                            else Color.Black.copy(alpha = 0.22f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isFollowing) CyberAqua else Color.White.copy(alpha = 0.9f),
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onFollowClick)
                                .testTag("reel_quick_follow_button"),
                        ) {
                            Text(
                                text = if (isFollowing) stringResource(R.string.following)
                                else stringResource(R.string.follow),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    shadow = LabelShadow
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFollowing) CyberAqua else Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                // Compact format, category & live resolution pills below creator row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (reel.sampleFlag) CyberAqua.copy(alpha = 0.22f)
                        else CoralRose.copy(alpha = 0.26f),
                        border = BorderStroke(
                            0.75.dp,
                            if (reel.sampleFlag) CyberAqua.copy(alpha = 0.65f) else CoralRose,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (reel.visibility == ReelVisibility.PRIVATE)
                                    Icons.Rounded.Lock else Icons.Rounded.Public,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = "${reel.contentFormat.label} · ${reel.category.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }

                    if (qualityBadge != null) {
                        val isUltra = qualityBadge == "4K" || qualityBadge == "2K" || qualityBadge == "1080p"
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isUltra) Color.Black.copy(alpha = 0.55f)
                            else Color.Black.copy(alpha = 0.42f),
                            border = BorderStroke(
                                0.75.dp,
                                if (isUltra) CyberAqua.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.4f),
                            ),
                        ) {
                            Text(
                                text = qualityBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isUltra) CyberAqua else Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (reel.caption.isNotBlank()) {
                    Text(
                        text = reel.caption,
                        style = shadowStyle,
                        color = Color.White.copy(alpha = 0.95f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (reel.hashtags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        reel.hashtags.take(4).forEach { tag ->
                            Text(
                                text = tag,
                                style = labelShadowStyle,
                                color = CyberAqua,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = reel.musicTrack,
                        style = musicShadowStyle,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Right action rail (48dp accessible targets)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {

                ReelRailAction(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    tint = if (isLiked) CoralRose else Color.White,
                    label = formatCompactCount(reel.likesCount + if (isLiked && reel.sampleFlag) 1L else 0L),
                    contentDescription = stringResource(R.string.like_reel),
                    iconModifier = Modifier.graphicsLayer {
                        scaleX = likeScale
                        scaleY = likeScale
                    },
                    testTag = "reel_like_button",
                    onClick = onLikeClick,
                )

                ReelRailAction(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    tint = Color.White,
                    label = formatCompactCount(commentCountDisplay),
                    contentDescription = stringResource(R.string.open_comments),
                    testTag = "reel_comment_button",
                    onClick = onCommentClick,
                )

                ReelRailAction(
                    icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    tint = if (isSaved) WarmGold else Color.White,
                    label = if (isSaved) "Saved" else "Save",
                    contentDescription = stringResource(R.string.save_reel),
                    testTag = "reel_save_button",
                    onClick = onSaveClick,
                )

                ReelRailAction(
                    icon = Icons.Outlined.Share,
                    tint = Color.White,
                    label = formatCompactCount(reel.sharesCount),
                    contentDescription = stringResource(R.string.share_reel),
                    testTag = "reel_share_button",
                    onClick = onShareClick,
                )

                if (isOwnedByUser) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("reel_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.delete_reel),
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                // Isolated GPU-rotated sound vinyl disc (zero parent recompositions)
                SpinningMusicDisc(isSpinning = isActive)
            }
        }
    }
}

@Composable
private fun SpinningMusicDisc(isSpinning: Boolean) {
    val discModifier = if (isSpinning) {
        val discTransition = rememberInfiniteTransition(label = "discSpin")
        val discAngle = discTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "discAngle",
        )
        Modifier.graphicsLayer { rotationZ = discAngle.value }
    } else {
        Modifier
    }

    Surface(
        shape = CircleShape,
        color = Color(0xFF1A1A22),
        border = BorderStroke(
            width = 6.dp,
            color = Color(0xFF2B2B38),
        ),
        modifier = Modifier
            .size(44.dp)
            .then(discModifier),
    ) {
        Box(
            modifier = Modifier
                .padding(6.dp)
                .clip(CircleShape)
                .background(AvatarGradientBrush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun ReelRailAction(
    icon: ImageVector,
    tint: Color,
    label: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = iconModifier.size(30.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                shadow = Shadow(color = Color.Black.copy(alpha = 0.8f), blurRadius = 6f)
            ),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    reel: FeedReel,
    comments: List<ReelComment>,
    onDismiss: () -> Unit,
    onPostComment: (String, () -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "${stringResource(R.string.comments_title)} (${comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = ObsidianBorder)

            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No comments yet. Be the first to say hi!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 360.dp)
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(comments, key = { it.id.ifBlank { "${it.authorHandle}_${it.text}" } }) { cmt ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianSurfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cmt.authorName.firstOrNull()?.uppercaseChar()?.toString() ?: "C",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyberAqua,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cmt.authorHandle.ifBlank { cmt.authorName },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = cmt.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ObsidianBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 280) draft = it },
                    placeholder = { Text(stringResource(R.string.add_comment_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberAqua,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurfaceVariant,
                        unfocusedContainerColor = ObsidianSurfaceVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input"),
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onPostComment(draft) { draft = "" }
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (draft.isNotBlank()) CoralRose else ObsidianSurfaceVariant)
                        .testTag("comment_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.post),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}
