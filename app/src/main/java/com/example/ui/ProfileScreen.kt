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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FeedReel
import com.example.data.UiState
import com.example.data.formatCompactCount
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    viewModel: TingTongViewModel,
    onSignOutClick: () -> Unit,
    onNavigateToUpload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val myReels by viewModel.myFeedReels.collectAsStateWithLifecycle()
    val savedReels by viewModel.savedFeedReels.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var activeFullscreenReel by remember { mutableStateOf<FeedReel?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() } ?: viewModel.currentDisplayName()
    val handle = profile?.handle?.takeIf { it.isNotBlank() } ?: viewModel.currentHandle()
    val bio = profile?.bio?.takeIf { it.isNotBlank() } ?: "Creating short vibes on Ting Tong"
    val photoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() } ?: viewModel.currentPhotoUrl()

    if (showPrivacyPolicy) {
        PrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
        return
    }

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

    val shownReels = if (selectedTabIndex == 0) myReels else savedReels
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

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 118.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                    )
                    IconButton(
                        onClick = onSignOutClick,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.sign_out),
                            tint = CoralRose,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = CircleShape,
                    color = ObsidianSurface,
                    border = BorderStroke(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(listOf(CyberAqua, CoralRose)),
                    ),
                    modifier = Modifier.size(96.dp),
                ) {
                    if (photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Profile photo",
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
                )

                Spacer(modifier = Modifier.height(16.dp))

                // KPI stats strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ProfileStat(value = formatCompactCount(myReels.size.toLong()), label = "Reels")
                        ProfileStat(value = formatCompactCount(followingIds.size.toLong()), label = "Following")
                        ProfileStat(value = formatCompactCount(likedIds.size.toLong()), label = "Liked")
                        ProfileStat(value = formatCompactCount(savedReels.size.toLong()), label = "Saved")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_profile_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.edit_profile), color = Color.White)
                    }

                    OutlinedButton(
                        onClick = { showPrivacyPolicy = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberAqua.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_privacy_policy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Policy,
                            contentDescription = null,
                            tint = CyberAqua,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.privacy_policy_button),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                            color = CoralRose,
                        )
                    },
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("My Reels") },
                        icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Saved") },
                        icon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        if (shownReels.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (selectedTabIndex == 0) stringResource(R.string.no_reels_yet)
                        else stringResource(R.string.no_saved_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (selectedTabIndex == 0) {
                        Button(
                            onClick = onNavigateToUpload,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
                        ) {
                            Text(stringResource(R.string.upload_reel_title))
                        }
                    }
                }
            }
        } else {
            items(shownReels, key = { it.id }) { reel ->
                DiscoverReelCard(
                    reel = reel,
                    onClick = { activeFullscreenReel = reel },
                )
            }
        }
    }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = displayName,
            initialHandle = handle,
            initialBio = bio,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newHandle, newBio ->
                viewModel.updateProfile(newName, newHandle, newBio) {
                    showEditDialog = false
                }
            },
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String) {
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

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialHandle: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var handle by remember { mutableStateOf(initialHandle) }
    var bio by remember { mutableStateOf(initialBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_profile)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (it.length <= 40) handle = it },
                    label = { Text("Handle") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 160) bio = it },
                    label = { Text("Bio") },
                    minLines = 2,
                    maxLines = 3,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, handle, bio) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
                modifier = Modifier.testTag("save_profile_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
